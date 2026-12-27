package ch.openbard.app.ui.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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

@Composable
fun AlbumArt(
    modifier: Modifier = Modifier,
    uri: String? = null,
    albumId: Long = 0L,
    requestSizePx: Int? = null,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    contentDescription: String? = null,
) {
    if (requestSizePx != null) {
        AlbumArtBox(
            modifier = modifier,
            uri = uri,
            albumId = albumId,
            requestSizePx = requestSizePx,
            shape = shape,
            contentDescription = contentDescription,
        )
    } else {
        val density = LocalDensity.current
        BoxWithConstraints(
            modifier =
                modifier
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            AlbumArtImage(
                uri = uri,
                albumId = albumId,
                requestSizePx = with(density) { maxWidth.roundToPx() }.coerceAtLeast(1),
                contentDescription = contentDescription,
            )
        }
    }
}

@Composable
private fun AlbumArtBox(
    modifier: Modifier,
    uri: String?,
    albumId: Long,
    requestSizePx: Int,
    shape: Shape,
    contentDescription: String?,
) {
    Box(
        modifier =
            modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        AlbumArtImage(
            uri = uri,
            albumId = albumId,
            requestSizePx = requestSizePx,
            contentDescription = contentDescription,
        )
    }
}

@Composable
private fun AlbumArtImage(
    uri: String?,
    albumId: Long,
    requestSizePx: Int,
    contentDescription: String?,
) {
    AsyncImage(
        modifier = Modifier.fillMaxSize(),
        uri = uri,
        albumId = albumId,
        requestSizePx = requestSizePx,
        contentDescription = contentDescription,
    )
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
