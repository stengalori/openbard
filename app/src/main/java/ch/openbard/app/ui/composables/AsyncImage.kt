package ch.openbard.app.ui.composables

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.player.ArtworkLoader

private const val FALLBACK_ICON_FRACTION = 0.42f
private const val DEFAULT_ARTWORK_SIZE_PX = 256

private val MaxFallbackIconSize = 96.dp

@Composable
internal fun rememberArtwork(
    sourceUri: String?,
    albumId: Long,
    requestSizePx: Int,
): ArtworkState {
    val context = LocalContext.current
    val state by
        produceState<ArtworkState>(
            initialValue = ArtworkState.Loading,
            key1 = sourceUri,
            key2 = albumId,
            key3 = requestSizePx,
        ) {
            value =
                if (sourceUri == null) {
                    ArtworkState.Unavailable
                } else {
                    ArtworkLoader
                        .load(context, sourceUri, albumId, requestSizePx)
                        ?.let { ArtworkState.Success(it) }
                        ?: ArtworkState.Unavailable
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
        ArtworkState.Loading -> if (showFallback) ArtworkLoading(modifier = modifier)
        ArtworkState.Unavailable -> if (showFallback) ArtworkUnavailable(modifier = modifier)
        is ArtworkState.Success ->
            Image(
                bitmap = state.image,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = ContentScale.Crop,
            )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ArtworkLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        ContainedLoadingIndicator(modifier = Modifier.clearAndSetSemantics {})
    }
}

@Composable
private fun ArtworkUnavailable(modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val iconSize = minOf(maxWidth * FALLBACK_ICON_FRACTION, MaxFallbackIconSize)
        Icon(
            painter = painterResource(R.drawable.ic_image),
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}
