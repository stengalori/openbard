package ch.openbard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.artists.Artist
import ch.openbard.app.ui.artists.ArtistAlbum
import ch.openbard.app.ui.artists.displayArtist
import ch.openbard.app.ui.artists.displayName
import ch.openbard.app.ui.artists.displayTitle
import ch.openbard.app.ui.artists.toArtists
import ch.openbard.app.ui.composables.AlbumArt
import ch.openbard.app.ui.composables.ArtistArtwork
import ch.openbard.app.ui.composables.ArtistSongRow
import ch.openbard.app.ui.theme.ArtworkTheme
import ch.openbard.app.ui.theme.OpenBardTheme

private const val HEADER_ARTWORK_REQUEST_SIZE_PX = 512
private const val ALBUM_ART_REQUEST_SIZE_PX = 128
private const val THIRD_PREVIEW_SONG_ID = 3L
private const val GUEST_PREVIEW_SONG_ID = 4L
private val ScreenPadding = 16.dp
private val ContentSpacing = 8.dp
private val HeaderArtworkSize = 160.dp
private val HeaderSpacing = 12.dp
private val HeaderMetaSpacing = 4.dp
private val AlbumHeaderTopPadding = 12.dp
private val AlbumHeaderSpacing = 12.dp
private val AlbumArtSize = 64.dp
private val AlbumMetaSpacing = 2.dp
private val BackButtonPadding = 4.dp

@Composable
fun ArtistDetail(
    artist: Artist,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onPlayAlbum: (songUrls: List<String>, startSongUrl: String) -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
) {
    val artwork = artist.artwork?.song
    ArtworkTheme(
        uri = artwork?.sourceUrl,
        albumId = artwork?.albumId ?: 0L,
    ) {
        ArtistDetailContent(
            artist = artist,
            onBack = onBack,
            onPlayAll = onPlayAll,
            onPlayAlbum = onPlayAlbum,
            modifier = modifier,
            showBackButton = showBackButton,
        )
    }
}

@Composable
private fun ArtistDetailContent(
    artist: Artist,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onPlayAlbum: (songUrls: List<String>, startSongUrl: String) -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (showBackButton) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(BackButtonPadding),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.back),
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(ContentSpacing),
        ) {
            item(key = "artist_header") {
                ArtistHeader(artist, onPlayAll)
            }

            artist.albums.forEach { album ->
                item(key = "album:${album.key}") {
                    AlbumHeader(album)
                }
                items(album.songs, key = { song -> "song:${song.song.sourceUrl}" }) { song ->
                    ArtistSongRow(
                        song = song,
                        supportingArtist =
                            if (song.song.sourceUrl in artist.ownSongUrls) {
                                null
                            } else {
                                song.song.displayArtist()
                            },
                        onClick = { onPlayAlbum(album.songUrls, song.song.sourceUrl) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistHeader(
    artist: Artist,
    onPlayAll: () -> Unit,
) {
    val name = artist.displayName()
    val songCount = artist.ownSongUrls.size

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ArtistArtwork(
            artist = artist,
            modifier = Modifier.size(HeaderArtworkSize),
            requestSizePx = HEADER_ARTWORK_REQUEST_SIZE_PX,
            contentDescription = stringResource(R.string.artist_art, name),
        )

        Spacer(Modifier.height(HeaderSpacing))

        Text(
            text = name,
            style = MaterialTheme.typography.headlineMediumEmphasized,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(HeaderMetaSpacing))

        Text(
            text = pluralStringResource(R.plurals.artist_song_count, songCount, songCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(HeaderSpacing))

        FilledIconButton(
            modifier =
                Modifier
                    .align(Alignment.End)
                    .padding(end = ContentSpacing)
                    .size(
                        IconButtonDefaults.largeContainerSize(
                            widthOption = IconButtonDefaults.IconButtonWidthOption.Uniform,
                        ),
                    ),
            shapes =
                IconButtonShapes(
                    shape = IconButtonDefaults.largeRoundShape,
                    pressedShape = IconButtonDefaults.largeSelectedRoundShape,
                ),
            onClick = onPlayAll,
        ) {
            Icon(
                modifier =
                    Modifier.size(
                        IconButtonDefaults.smallContainerSize(
                            widthOption = IconButtonDefaults.IconButtonWidthOption.Uniform,
                        ),
                    ),
                painter = painterResource(R.drawable.ic_play),
                contentDescription = stringResource(R.string.play_all),
            )
        }
    }
}

@Composable
private fun AlbumHeader(album: ArtistAlbum) {
    val title = album.displayTitle()
    val songCount = album.songs.size
    val artwork = album.artwork.song

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = AlbumHeaderTopPadding),
        horizontalArrangement = Arrangement.spacedBy(AlbumHeaderSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(
            modifier = Modifier.size(AlbumArtSize),
            uri = artwork.sourceUrl,
            albumId = artwork.albumId,
            requestSizePx = ALBUM_ART_REQUEST_SIZE_PX,
            shape = MaterialTheme.shapes.medium,
            contentDescription = stringResource(R.string.album_art, title),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AlbumMetaSpacing),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLargeEmphasized,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = pluralStringResource(R.plurals.song_count, songCount, songCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val PreviewSongs =
    mapOf(
        1L to
            Song(
                title = "First Song",
                artist = "Test Artist",
                sourceUrl = "http://example.com",
                album = "First Album",
                albumId = 1L,
                trackNumber = 1,
                duration = 180000,
            ),
        2L to
            Song(
                title = "Second Song",
                artist = "Test Artist",
                sourceUrl = "http://example.com",
                album = "First Album",
                albumId = 1L,
                trackNumber = 2,
                duration = 210000,
            ),
        THIRD_PREVIEW_SONG_ID to
            Song(
                title = "Another Song",
                artist = "Test Artist",
                sourceUrl = "http://example.com",
                album = "Second Album",
                albumId = 2L,
                trackNumber = 1,
                duration = 240000,
            ),
        GUEST_PREVIEW_SONG_ID to
            Song(
                title = "Guest Song",
                artist = "Guest Artist",
                sourceUrl = "http://example.com",
                album = "First Album",
                albumId = 1L,
                trackNumber = 3,
                duration = 200000,
            ),
    )

@Composable
@Preview
@PreviewLightDark
private fun Preview() {
    OpenBardTheme {
        ArtistDetail(
            artist = PreviewSongs.toArtists().first { it.name == "Test Artist" },
            onBack = {},
            onPlayAll = {},
            onPlayAlbum = { _, _ -> },
        )
    }
}
