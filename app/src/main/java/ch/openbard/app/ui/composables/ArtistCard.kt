package ch.openbard.app.ui.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.artists.Artist
import ch.openbard.app.ui.artists.ArtistAlbum
import ch.openbard.app.ui.artists.ArtistSong
import ch.openbard.app.ui.artists.displayName
import ch.openbard.app.ui.theme.OpenBardTheme

private const val ARTWORK_SIZE_PX = 384
private val CardPadding = 12.dp
private val CardSpacing = 12.dp

@Composable
fun ArtistCard(
    artist: Artist,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val name = artist.displayName()

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(CardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ArtistArtwork(
                artist = artist,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                requestSizePx = ARTWORK_SIZE_PX,
                contentDescription = stringResource(R.string.artist_art, name),
            )

            Spacer(Modifier.height(CardSpacing))

            Text(
                text = name,
                style = MaterialTheme.typography.titleMediumEmphasized,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val PreviewArtist =
    Artist(
        name = "Test Artist",
        albums =
            listOf(
                ArtistAlbum(
                    key = "album:1",
                    title = "Test Album",
                    songs =
                        listOf(
                            ArtistSong(
                                id = 1L,
                                song =
                                    Song(
                                        title = "Test Song",
                                        artist = "Test Artist",
                                        sourceUrl = "http://example.com",
                                        album = "Test Album",
                                        albumId = 1L,
                                    ),
                            ),
                        ),
                ),
            ),
        ownSongUrls = listOf("http://example.com"),
    )

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
@PreviewScreenSizes
private fun Preview() {
    OpenBardTheme {
        ArtistCard(artist = PreviewArtist)
    }
}
