package ch.openbard.app.ui.composables

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ch.openbard.app.ui.theme.OpenBardTheme

private const val ARTWORK_SCALE_FROM = 0.94f

@Composable
fun AlbumArt(
    modifier: Modifier = Modifier,
    uri: String? = null,
    albumId: Long = 0L,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    contentDescription: String? = null,
) {
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier =
            modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val requestSizePx = with(density) { maxWidth.roundToPx() }.coerceAtLeast(1)
        AnimatedContent(
            targetState = uri,
            transitionSpec = {
                val enter =
                    fadeIn(animationSpec = effectsSpec) +
                        scaleIn(initialScale = ARTWORK_SCALE_FROM, animationSpec = spatialSpec)
                val exit = fadeOut(animationSpec = effectsSpec)
                enter togetherWith exit
            },
            contentAlignment = Alignment.Center,
            label = "AlbumArt",
        ) { artworkUri ->
            AsyncImage(
                modifier = Modifier.fillMaxSize(),
                uri = artworkUri,
                albumId = albumId,
                requestSizePx = requestSizePx,
                contentDescription = contentDescription,
            )
        }
    }
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        AlbumArt(
            modifier = Modifier.aspectRatio(1f),
        )
    }
}

@Composable
@Preview(name = "Loading")
@PreviewLightDark
@PreviewDynamicColors
private fun LoadingPreview() {
    OpenBardTheme {
        AlbumArt(
            modifier = Modifier.aspectRatio(1f),
            contentDescription = "Album art",
        )
    }
}
