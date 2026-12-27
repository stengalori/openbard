package ch.openbard.app.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import ch.openbard.app.R
import ch.openbard.app.library.SearchIndex
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.composables.LibrarySearchLayout
import ch.openbard.app.ui.composables.SearchNoResults
import ch.openbard.app.ui.composables.SongList
import ch.openbard.app.ui.composables.rememberLibrarySearchState
import ch.openbard.app.ui.search.buildSongSearchIndex
import ch.openbard.app.ui.songs.sortedByTitle
import ch.openbard.app.ui.theme.OpenBardTheme

@Composable
fun Songs(
    uiState: LibraryUiState,
    songSearchIndex: SearchIndex<Long>? = null,
    onPlaySong: (String, List<String>) -> Unit = { _, _ -> },
    onRequestPermission: () -> Unit = {},
) {
    LibraryContent(
        uiState = uiState,
        onRequestPermission = onRequestPermission,
    ) { songs ->
        val sortedSongs = remember(songs) { songs.sortedByTitle() }
        val searchState = rememberLibrarySearchState()
        val query = searchState.query
        val visibleSongs =
            remember(sortedSongs, songSearchIndex, query) {
                if (songSearchIndex == null || query.isBlank()) {
                    sortedSongs
                } else {
                    buildMap {
                        songSearchIndex.search(query).forEach { songId ->
                            songs[songId]?.let { song -> put(songId, song) }
                        }
                    }
                }
            }
        val showNoResults =
            songSearchIndex != null && query.isNotBlank() && visibleSongs.isEmpty()
        val noResultsSupporting =
            stringResource(R.string.search_no_results_songs_supporting)
        val queueSongUrls = visibleSongs.values.map { it.sourceUrl }

        LibrarySearchLayout(
            searchState = searchState,
            placeholder = stringResource(R.string.search_songs_placeholder),
            modifier = Modifier.fillMaxSize(),
            content = {
                if (showNoResults) {
                    SearchNoResults(
                        supporting = noResultsSupporting,
                        onClear = searchState::clear,
                    )
                } else {
                    SongList(
                        modifier = Modifier.fillMaxSize(),
                        songs = visibleSongs,
                        onItemClick = { song -> onPlaySong(song.sourceUrl, queueSongUrls) },
                    )
                }
            },
        )
    }
}

private val PreviewSongs =
    mapOf(
        1L to
            Song(
                title = "Test Song",
                artist = "Test Artist",
                sourceUrl = "http://example.com",
            ),
    )

@Composable
@Preview
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        Songs(
            uiState = LibraryUiState.Ready(PreviewSongs),
            songSearchIndex = buildSongSearchIndex(PreviewSongs),
        )
    }
}

@Composable
@Preview(name = "Empty")
@PreviewLightDark
@PreviewDynamicColors
private fun EmptyPreview() {
    OpenBardTheme {
        Songs(uiState = LibraryUiState.Empty)
    }
}

@Composable
@Preview(name = "Loading")
private fun LoadingPreview() {
    OpenBardTheme {
        Songs(uiState = LibraryUiState.Loading)
    }
}

@Composable
@Preview(name = "Permission")
@PreviewLightDark
@PreviewDynamicColors
private fun PermissionPreview() {
    OpenBardTheme {
        Songs(uiState = LibraryUiState.PermissionRequired)
    }
}
