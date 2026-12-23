package ch.openbard.app.player

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ArtworkLoader {
    private const val CACHE_DIVISOR = 8
    private const val NO_ALBUM_ID = 0L
    private const val MIN_REQUEST_SIZE_PX = 1
    private const val BYTES_PER_PIXEL = 4
    private const val BYTES_PER_KB = 1024
    private const val SAMPLE_STEP = 2

    private val cache =
        object : LruCache<String, ImageBitmap>(maxCacheSizeKb()) {
            override fun sizeOf(
                key: String,
                value: ImageBitmap,
            ): Int = (value.width * value.height * BYTES_PER_PIXEL) / BYTES_PER_KB
        }

    suspend fun load(
        context: Context,
        sourceUri: String?,
        albumId: Long,
        requestSizePx: Int,
    ): ImageBitmap? =
        withContext(Dispatchers.IO) {
            if (sourceUri == null) return@withContext null
            val sizePx = requestSizePx.coerceAtLeast(MIN_REQUEST_SIZE_PX)
            val cacheKey =
                "${albumId.takeIf { it != NO_ALBUM_ID } ?: sourceUri}:$sizePx"
            cache.get(cacheKey)?.let { return@withContext it }

            val resolver = context.contentResolver
            val bitmap =
                loadThumbnail(resolver, sourceUri, sizePx)
                    ?: loadLegacy(resolver, albumId, sizePx)
                    ?: return@withContext null
            val image = bitmap.asImageBitmap()
            cache.put(cacheKey, image)
            image
        }

    private fun loadThumbnail(
        resolver: ContentResolver,
        sourceUri: String,
        sizePx: Int,
    ): Bitmap? =
        runCatching {
            resolver.loadThumbnail(
                Uri.parse(sourceUri),
                Size(sizePx, sizePx),
                null,
            )
        }.getOrNull()

    private fun loadLegacy(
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

    private fun maxCacheSizeKb(): Int {
        val maxMemoryKb = Runtime.getRuntime().maxMemory() / BYTES_PER_KB
        return (maxMemoryKb / CACHE_DIVISOR).toInt()
    }
}
