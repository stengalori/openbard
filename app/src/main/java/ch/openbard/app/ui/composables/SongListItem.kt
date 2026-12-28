package ch.openbard.app.ui.composables

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.extensions.toHhMmSs
import ch.openbard.app.model.Song
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlin.time.DurationUnit
import kotlin.time.toDuration

private val ItemContentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
private val AlbumArtSize = 56.dp
private const val ARTWORK_SIZE_PX = 128

@Composable
fun SongListItem(
    song: Song,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    ListItem(
        onClick = onClick,
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { role = Role.Button },
        shapes =
            ListItemDefaults.shapes(
                shape = MaterialTheme.shapes.large,
                pressedShape = MaterialTheme.shapes.medium,
                focusedShape = MaterialTheme.shapes.medium,
            ),
        colors =
            ListItemDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        elevation = ListItemDefaults.elevation(),
        contentPadding = ItemContentPadding,
        leadingContent = {
            AlbumArt(
                modifier = Modifier.size(AlbumArtSize),
                uri = song.sourceUrl,
                albumId = song.albumId,
                requestSizePx = ARTWORK_SIZE_PX,
                shape = MaterialTheme.shapes.medium,
                contentDescription = stringResource(R.string.album_art, song.title),
            )
        },
        trailingContent = {
            song.duration?.let { duration ->
                Text(
                    text = duration.toDuration(DurationUnit.MILLISECONDS).toHhMmSs(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        supportingContent = {
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    ) {
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        SongListItem(
            Song(
                title = "Test Song",
                artist = "Test Artist",
                sourceUrl = "http://example.com",
                duration = 180000,
            ),
        )
    }
}
