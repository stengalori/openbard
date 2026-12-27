package ch.openbard.app.ui.composables

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.artists.Artist
import ch.openbard.app.ui.artists.ArtistAlbum
import ch.openbard.app.ui.artists.ArtistSong
import ch.openbard.app.ui.theme.OpenBardTheme

private const val DEFAULT_ARTIST_ARTWORK_SIZE_PX = 384

@Composable
fun ArtistArtwork(
    artist: Artist,
    modifier: Modifier = Modifier,
    requestSizePx: Int = DEFAULT_ARTIST_ARTWORK_SIZE_PX,
    contentDescription: String? = null,
) {
    val artwork = artist.artwork?.song
    AlbumArt(
        modifier = modifier,
        uri = artwork?.sourceUrl,
        albumId = artwork?.albumId ?: 0L,
        requestSizePx = requestSizePx,
        shape = CircleShape,
        contentDescription = contentDescription,
    )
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
private fun Preview() {
    OpenBardTheme {
        ArtistArtwork(
            artist = PreviewArtist,
            modifier = Modifier.aspectRatio(1f),
        )
    }
}
