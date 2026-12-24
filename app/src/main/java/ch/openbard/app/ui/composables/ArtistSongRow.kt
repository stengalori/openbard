package ch.openbard.app.ui.composables

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ch.openbard.app.extensions.toHhMmSs
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.artists.ArtistSong
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlin.time.DurationUnit
import kotlin.time.toDuration

private val ItemContentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
private val TrackNumberMinWidth = 24.dp

@Composable
fun ArtistSongRow(
    song: ArtistSong,
    modifier: Modifier = Modifier,
    supportingArtist: String? = null,
    onClick: () -> Unit = {},
) {
    val trackNumber = song.song.trackNumber?.takeIf { it > 0 }
    val supportingContent: (@Composable () -> Unit)? =
        if (supportingArtist != null) {
            { ArtistSubtitle(supportingArtist) }
        } else {
            null
        }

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
        supportingContent = supportingContent,
        leadingContent = {
            if (trackNumber != null) {
                Text(
                    text = trackNumber.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(min = TrackNumberMinWidth),
                )
            }
        },
        trailingContent = {
            song.song.duration?.let { duration ->
                Text(
                    text = duration.toDuration(DurationUnit.MILLISECONDS).toHhMmSs(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        Text(
            text = song.song.title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ArtistSubtitle(artist: String) {
    Text(
        text = artist,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        ArtistSongRow(
            song =
                ArtistSong(
                    id = 1L,
                    song =
                        Song(
                            title = "Test Song",
                            artist = "Test Artist",
                            sourceUrl = "http://example.com",
                            duration = 180000,
                            trackNumber = 4,
                        ),
                ),
            supportingArtist = "Featured Artist",
        )
    }
}
