package ch.openbard.app.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import ch.openbard.app.library.SearchDocument
import ch.openbard.app.library.SearchIndex
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.artists.Artist
import ch.openbard.app.ui.artists.toArtists
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
internal data class LibrarySearchIndex(
    val songs: SearchIndex<Long>,
    val artists: SearchIndex<String>,
)

internal fun buildSongSearchIndex(songs: Map<Long, Song>): SearchIndex<Long> =
    SearchIndex.of(
        songs.map { (id, song) ->
            SearchDocument(
                key = id,
                searchableFields = listOf(song.title, song.artist, song.album),
            )
        },
    )

internal fun buildArtistSearchIndex(
    artists: List<Artist>,
    unknownArtistLabel: String,
): SearchIndex<String> =
    SearchIndex.of(
        artists.map { artist ->
            SearchDocument(
                key = artist.key,
                searchableFields = listOf(artist.name ?: unknownArtistLabel),
            )
        },
    )

@Composable
internal fun rememberLibrarySearchIndex(
    songs: Map<Long, Song>,
    unknownArtistLabel: String,
): LibrarySearchIndex? {
    val cached by
        produceState<CachedLibrarySearchIndex?>(
            initialValue = null,
            songs,
            unknownArtistLabel,
        ) {
            val index =
                withContext(Dispatchers.Default) {
                    LibrarySearchIndex(
                        songs = buildSongSearchIndex(songs),
                        artists =
                            buildArtistSearchIndex(
                                artists = songs.toArtists(),
                                unknownArtistLabel = unknownArtistLabel,
                            ),
                    )
                }
            value =
                CachedLibrarySearchIndex(
                    songs = songs,
                    unknownArtistLabel = unknownArtistLabel,
                    index = index,
                )
        }

    return cached
        ?.takeIf { it.isBuiltFor(songs, unknownArtistLabel) }
        ?.index
}

private class CachedLibrarySearchIndex(
    val songs: Map<Long, Song>,
    val unknownArtistLabel: String,
    val index: LibrarySearchIndex,
) {
    fun isBuiltFor(
        songs: Map<Long, Song>,
        unknownArtistLabel: String,
    ): Boolean = this.songs == songs && this.unknownArtistLabel == unknownArtistLabel
}
