package ch.openbard.app.ui.artists

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ch.openbard.app.R
import ch.openbard.app.redux.Song

private const val UNKNOWN_TAG = "<unknown>"

private val artistComparator =
    compareBy<Artist> { it.name == null }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name.orEmpty() }

private val albumComparator =
    compareBy<ArtistAlbum> { it.title == null }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() }
        .thenBy { it.key }

private val artistSongComparator =
    compareBy<ArtistSong> {
        it.song.trackNumber?.takeIf { track -> track > 0 } ?: Int.MAX_VALUE
    }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.song.title }
        .thenBy { it.song.sourceUrl }

data class Artist(
    val name: String?,
    val albums: List<ArtistAlbum>,
    val ownSongUrls: List<String>,
) {
    val key: String get() = name.orEmpty()

    val artwork: ArtistSong?
        get() = albums.firstOrNull()?.songs?.firstOrNull()
}

data class ArtistAlbum(
    val key: String,
    val title: String?,
    val songs: List<ArtistSong>,
) {
    val artwork: ArtistSong get() = songs.first()

    val songUrls: List<String> get() = songs.map { it.song.sourceUrl }
}

data class ArtistSong(
    val id: Long,
    val song: Song,
)

internal fun Map<Long, Song>.toArtists(): List<Artist> {
    val albums = toAlbums()

    return entries
        .groupBy { (_, song) -> song.artist.normalizedTag().orEmpty() }
        .map { (artistKey, songs) ->
            val ownSongUrls = songs.map { (_, song) -> song.sourceUrl }.toSet()
            val albumKeys = songs.map { (_, song) -> song.albumKey() }.distinct()
            val artistAlbums = albumKeys.mapNotNull(albums::get).sortedWith(albumComparator)
            Artist(
                name = artistKey.takeIf { it.isNotEmpty() },
                albums = artistAlbums,
                ownSongUrls =
                    artistAlbums.flatMap { album ->
                        album.songs
                            .filter { it.song.sourceUrl in ownSongUrls }
                            .map { it.song.sourceUrl }
                    },
            )
        }.sortedWith(artistComparator)
}

private fun Map<Long, Song>.toAlbums(): Map<String, ArtistAlbum> =
    entries
        .groupBy { (_, song) -> song.albumKey() }
        .mapValues { (albumKey, songs) -> songs.toAlbum(albumKey) }

private fun List<Map.Entry<Long, Song>>.toAlbum(albumKey: String): ArtistAlbum =
    ArtistAlbum(
        key = albumKey,
        title = firstNotNullOfOrNull { (_, song) -> song.album.normalizedTag() },
        songs =
            map { (id, song) -> ArtistSong(id, song) }
                .sortedWith(artistSongComparator),
    )

private fun Song.albumKey(): String =
    if (albumId != 0L) {
        "id:$albumId"
    } else {
        "artist:${artist.normalizedTag().orEmpty()}|title:${album.normalizedTag().orEmpty()}"
    }

private fun String?.normalizedTag(): String? =
    this
        ?.trim()
        ?.takeIf { it.isNotEmpty() && !it.equals(UNKNOWN_TAG, ignoreCase = true) }

@Composable
fun Artist.displayName(): String = name ?: stringResource(R.string.unknown_artist)

@Composable
fun ArtistAlbum.displayTitle(): String = title ?: stringResource(R.string.unknown_album)

@Composable
fun Song.displayArtist(): String = artist.normalizedTag() ?: stringResource(R.string.unknown_artist)
