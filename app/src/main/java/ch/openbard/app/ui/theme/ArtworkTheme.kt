package ch.openbard.app.ui.theme

import android.content.Context
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalContext
import ch.openbard.app.player.ArtworkLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val NO_ALBUM_ID = 0L
private const val SEED_ARTWORK_SIZE_PX = 128
private const val SEED_CACHE_SIZE = 128
private const val ALBUM_KEY_PREFIX = "album:"
private const val URI_KEY_PREFIX = "uri:"

private val seedDispatcher = Dispatchers.Default

private sealed interface SeedOutcome {
    data class Seeded(
        val seed: ArtworkSeed,
    ) : SeedOutcome

    data object Neutral : SeedOutcome
}

private object ArtworkSeedCache {
    private val cache = LruCache<String, SeedOutcome>(SEED_CACHE_SIZE)

    fun get(key: String): SeedOutcome? = cache.get(key)

    suspend fun load(
        context: Context,
        key: String,
        sourceUri: String,
        albumId: Long,
    ): SeedOutcome {
        cache.get(key)?.let { return it }
        val cached = ArtworkLoader.getCachedArtwork(sourceUri, albumId)
        val outcome =
            withContext(seedDispatcher) {
                val image =
                    cached
                        ?: ArtworkLoader.load(
                            context,
                            sourceUri,
                            albumId,
                            SEED_ARTWORK_SIZE_PX,
                        )
                val seed = image?.let { extractArtworkSeed(it.toPixelMap()) }
                seed?.let(SeedOutcome::Seeded) ?: SeedOutcome.Neutral
            }
        cache.put(key, outcome)
        return outcome
    }
}

internal suspend fun prefetchArtworkSeed(
    context: Context,
    uri: String?,
    albumId: Long,
) {
    val sourceUri = uri ?: return
    val key = artworkKey(sourceUri, albumId) ?: return
    ArtworkSeedCache.load(context, key, sourceUri, albumId)
}

@Composable
fun ArtworkTheme(
    uri: String?,
    albumId: Long,
    content: @Composable () -> Unit,
) {
    OpenBardTheme(
        colorScheme = rememberArtworkColorScheme(uri, albumId),
        content = content,
    )
}

@Composable
private fun rememberArtworkColorScheme(
    uri: String?,
    albumId: Long,
): ColorScheme {
    val context = LocalContext.current.applicationContext
    val fallback = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val key = remember(uri, albumId) { artworkKey(uri, albumId) }
    var outcome by remember(key) {
        mutableStateOf(
            key?.let { ArtworkSeedCache.get(it) }
                ?: if (key == null) SeedOutcome.Neutral else null,
        )
    }
    LaunchedEffect(key) {
        if (key != null && uri != null && outcome == null) {
            outcome = ArtworkSeedCache.load(context, key, uri, albumId)
        }
    }
    val target =
        remember(outcome, isDark, fallback) {
            when (val resolved = outcome) {
                is SeedOutcome.Seeded -> artworkColorScheme(resolved.seed, isDark, fallback)
                SeedOutcome.Neutral -> fallback
                null -> null
            }
        }
    return rememberAnimatedColorScheme(target, fallback)
}

@Composable
private fun rememberAnimatedColorScheme(
    target: ColorScheme?,
    fallback: ColorScheme,
): ColorScheme {
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val initial = target ?: fallback
    var from by remember { mutableStateOf(initial) }
    var to by remember { mutableStateOf(initial) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(target) {
        val next = target ?: return@LaunchedEffect
        if (next == to) return@LaunchedEffect
        from = lerpColorScheme(from, to, progress.value)
        to = next
        progress.snapTo(0f)
        progress.animateTo(1f, effectsSpec)
    }
    return lerpColorScheme(from, to, progress.value)
}

private fun artworkKey(
    uri: String?,
    albumId: Long,
): String? =
    uri?.let {
        if (albumId != NO_ALBUM_ID) "$ALBUM_KEY_PREFIX$albumId" else "$URI_KEY_PREFIX$it"
    }
