package ch.openbard.app.player

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.CancellationSignal
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object ArtworkLoader {
    private const val CACHE_DIVISOR = 8
    private const val NO_ALBUM_ID = 0L
    private const val MIN_REQUEST_SIZE_PX = 1
    private const val BYTES_PER_PIXEL = 4
    private const val BYTES_PER_KB = 1024
    private const val UNAVAILABLE_CACHE_SIZE = 2048
    private const val SMALL_SIZE_PX = 128
    private const val MEDIUM_SIZE_PX = 256
    private const val LARGE_SIZE_PX = 384

    private val inFlightMutex = Mutex()
    private val inFlight = mutableMapOf<String, CompletableDeferred<ImageBitmap?>>()
    private val cachedSizesPx =
        listOf(SMALL_SIZE_PX, MEDIUM_SIZE_PX, LARGE_SIZE_PX, MEDIUM_SIZE_PX * 2)

    private val cache =
        object : LruCache<String, ImageBitmap>(maxCacheSizeKb()) {
            override fun sizeOf(
                key: String,
                value: ImageBitmap,
            ): Int = (value.width * value.height * BYTES_PER_PIXEL) / BYTES_PER_KB
        }

    private val unavailableCache =
        object : LruCache<String, Unit>(UNAVAILABLE_CACHE_SIZE) {}

    fun normalizeSize(requestSizePx: Int): Int {
        val size = requestSizePx.coerceAtLeast(MIN_REQUEST_SIZE_PX)
        return when {
            size <= SMALL_SIZE_PX -> SMALL_SIZE_PX
            size <= MEDIUM_SIZE_PX -> MEDIUM_SIZE_PX
            size <= LARGE_SIZE_PX -> LARGE_SIZE_PX
            else -> MEDIUM_SIZE_PX * 2
        }
    }

    fun getCached(
        sourceUri: String?,
        albumId: Long,
        requestSizePx: Int,
    ): ImageBitmap? {
        if (sourceUri == null) return null
        return cache.get(cacheKey(sourceUri, albumId, normalizeSize(requestSizePx)))
    }

    fun getCachedArtwork(
        sourceUri: String?,
        albumId: Long,
    ): ImageBitmap? =
        sourceUri?.let { uri ->
            cachedSizesPx.firstNotNullOfOrNull { sizePx ->
                cache.get(cacheKey(uri, albumId, sizePx))
            }
        }

    fun isUnavailable(
        sourceUri: String?,
        albumId: Long,
        requestSizePx: Int,
    ): Boolean {
        if (sourceUri == null) return true

        val cache = unavailableCache.get(cacheKey(sourceUri, albumId, normalizeSize(requestSizePx)))
        return cache != null
    }

    suspend fun load(
        context: Context,
        sourceUri: String?,
        albumId: Long,
        requestSizePx: Int,
    ): ImageBitmap? {
        if (sourceUri == null) return null
        val sizePx = normalizeSize(requestSizePx)
        val key = cacheKey(sourceUri, albumId, sizePx)
        val cached = cache.get(key)
        return when {
            cached != null -> cached
            unavailableCache.get(key) != null -> null
            else -> loadOrJoin(context.applicationContext, sourceUri, albumId, sizePx, key)
        }
    }

    private suspend fun loadOrJoin(
        context: Context,
        sourceUri: String,
        albumId: Long,
        sizePx: Int,
        key: String,
    ): ImageBitmap? {
        val [shared, isOwner] =
            inFlightMutex.withLock {
                val existing = inFlight[key]
                if (existing != null) {
                    existing to false
                } else {
                    CompletableDeferred<ImageBitmap?>().also { created ->
                        inFlight[key] = created
                    } to true
                }
            }
        if (!isOwner) return shared.await()

        return try {
            val bitmap =
                withContext(Dispatchers.IO) {
                    loadBitmap(context, sourceUri, albumId, sizePx)
                }.also { loaded ->
                    if (loaded == null) {
                        unavailableCache.put(key, Unit)
                    } else {
                        cache.put(key, loaded)
                        unavailableCache.remove(key)
                    }
                }
            shared.complete(bitmap)
            bitmap
        } catch (e: CancellationException) {
            shared.cancel(e)
            throw e
        } finally {
            withContext(NonCancellable) {
                inFlightMutex.withLock {
                    if (inFlight[key] === shared) {
                        inFlight.remove(key)
                    }
                }
            }
        }
    }

    private suspend fun loadBitmap(
        context: Context,
        sourceUri: String,
        albumId: Long,
        sizePx: Int,
    ): ImageBitmap? {
        currentCoroutineContext().ensureActive()
        val resolver = context.contentResolver
        val signal = CancellationSignal()
        val completionHandle =
            currentCoroutineContext().job.invokeOnCompletion { cause ->
                if (cause != null) signal.cancel()
            }
        try {
            val bitmap =
                loadThumbnail(resolver, sourceUri, sizePx, signal)
                    ?: LegacyArtworkDecoder.decode(resolver, albumId, sizePx)
            return bitmap?.asImageBitmap()
        } finally {
            completionHandle.dispose()
        }
    }

    private fun loadThumbnail(
        resolver: ContentResolver,
        sourceUri: String,
        sizePx: Int,
        signal: CancellationSignal,
    ): Bitmap? =
        runCatching {
            resolver.loadThumbnail(
                sourceUri.toUri(),
                Size(sizePx, sizePx),
                signal,
            )
        }.getOrNull()

    private fun cacheKey(
        sourceUri: String,
        albumId: Long,
        sizePx: Int,
    ): String = "${albumId.takeIf { it != NO_ALBUM_ID } ?: sourceUri}:$sizePx"

    private fun maxCacheSizeKb(): Int {
        val maxMemoryKb = Runtime.getRuntime().maxMemory() / BYTES_PER_KB
        return (maxMemoryKb / CACHE_DIVISOR).toInt()
    }
}

private object LegacyArtworkDecoder {
    private const val NO_ALBUM_ID = 0L
    private const val SAMPLE_STEP = 2

    fun decode(
        resolver: ContentResolver,
        albumId: Long,
        sizePx: Int,
    ): Bitmap? {
        if (albumId == NO_ALBUM_ID) return null
        val uri = ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, albumId)
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val options =
                BitmapFactory.Options().apply {
                    inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, sizePx)
                }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull()
    }

    private fun calculateSampleSize(
        width: Int,
        height: Int,
        requestedSize: Int,
    ): Int {
        var sampleSize = 1
        var sampledWidth = width
        var sampledHeight = height
        while (
            sampledWidth / SAMPLE_STEP >= requestedSize &&
            sampledHeight / SAMPLE_STEP >= requestedSize
        ) {
            sampleSize *= SAMPLE_STEP
            sampledWidth /= SAMPLE_STEP
            sampledHeight /= SAMPLE_STEP
        }
        return sampleSize
    }
}
