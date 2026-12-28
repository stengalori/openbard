@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ch.openbard.app.ui.composables

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ch.openbard.app.player.ArtworkLoader

private const val FALLBACK_SHAPE_FRACTION = 0.5f
private const val DEFAULT_ARTWORK_SIZE_PX = 256

private val MaxFallbackShapeSize = 128.dp

private val FallbackShapes =
    listOf(
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Sunny,
        MaterialShapes.SoftBurst,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Flower,
        MaterialShapes.Burst,
        MaterialShapes.Puffy,
        MaterialShapes.Gem,
    )

@Composable
internal fun rememberArtwork(
    sourceUri: String?,
    albumId: Long,
    requestSizePx: Int,
): ArtworkState {
    val context = LocalContext.current
    val normalizedSize = ArtworkLoader.normalizeSize(requestSizePx)
    val initialState =
        remember(sourceUri, albumId, normalizedSize) {
            when {
                sourceUri == null -> {
                    ArtworkState.Unavailable
                }

                else -> {
                    val cached =
                        ArtworkLoader.getCached(sourceUri, albumId, normalizedSize)
                    when {
                        cached != null -> {
                            ArtworkState.Success(cached)
                        }

                        ArtworkLoader.isUnavailable(sourceUri, albumId, normalizedSize) -> {
                            ArtworkState.Unavailable
                        }

                        else -> {
                            ArtworkState.Loading
                        }
                    }
                }
            }
        }
    var state by remember(sourceUri, albumId, normalizedSize) { mutableStateOf(initialState) }

    LaunchedEffect(sourceUri, albumId, normalizedSize) {
        if (state is ArtworkState.Loading) {
            val image =
                ArtworkLoader.load(context, sourceUri, albumId, normalizedSize)
            state =
                if (image != null) {
                    ArtworkState.Success(image)
                } else {
                    ArtworkState.Unavailable
                }
        }
    }
    return state
}

internal sealed interface ArtworkState {
    data object Loading : ArtworkState

    data object Unavailable : ArtworkState

    data class Success(
        val image: ImageBitmap,
    ) : ArtworkState
}

@Composable
fun AsyncImage(
    modifier: Modifier = Modifier,
    uri: String? = null,
    albumId: Long = 0L,
    requestSizePx: Int = DEFAULT_ARTWORK_SIZE_PX,
    contentDescription: String? = null,
    showFallback: Boolean = true,
) {
    when (val state = rememberArtwork(uri, albumId, requestSizePx)) {
        ArtworkState.Loading -> {
            if (showFallback) Box(modifier = modifier.fillMaxSize())
        }

        ArtworkState.Unavailable -> {
            if (showFallback) {
                ArtworkUnavailable(
                    modifier = modifier,
                    seed = albumId.takeIf { it != 0L } ?: uri?.hashCode()?.toLong() ?: 0L,
                )
            }
        }

        is ArtworkState.Success -> {
            Image(
                bitmap = state.image,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ArtworkUnavailable(
    modifier: Modifier = Modifier,
    seed: Long,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val shape =
            remember(seed) {
                FallbackShapes[Math.floorMod(seed.hashCode(), FallbackShapes.size)]
            }
        val shapeSize =
            minOf(minOf(maxWidth, maxHeight) * FALLBACK_SHAPE_FRACTION, MaxFallbackShapeSize)
        Box(
            modifier =
                Modifier
                    .size(shapeSize)
                    .clip(shape.toShape())
                    .background(MaterialTheme.colorScheme.primaryContainer),
        )
    }
}
