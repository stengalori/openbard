package ch.openbard.app.ui.screens

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.library.SearchIndex
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.adaptive.isCompactWidth
import ch.openbard.app.ui.adaptive.toWindowSizeClass
import ch.openbard.app.ui.artists.Artist
import ch.openbard.app.ui.artists.toArtists
import ch.openbard.app.ui.composables.ArtistCard
import ch.openbard.app.ui.composables.EmptyStateShape
import ch.openbard.app.ui.composables.ExpressiveEmptyState
import ch.openbard.app.ui.composables.LibrarySearchLayout
import ch.openbard.app.ui.composables.SearchNoResults
import ch.openbard.app.ui.composables.rememberLibrarySearchState
import ch.openbard.app.ui.fastscroll.FastScrollBox
import ch.openbard.app.ui.fastscroll.fastScrollInitial
import ch.openbard.app.ui.fastscroll.rememberFastScrollState
import ch.openbard.app.ui.search.buildArtistSearchIndex
import ch.openbard.app.ui.theme.OpenBardTheme

private const val COMPACT_COLUMN_COUNT = 2
private val GridPadding = 8.dp
private val GridSpacing = 8.dp
private val ExpandedArtistMinSize = 220.dp

@Composable
fun Artists(
    uiState: LibraryUiState,
    artists: List<Artist>,
    artistSearchIndex: SearchIndex<String>? = null,
    onArtistClick: (String) -> Unit = {},
    onRequestPermission: () -> Unit = {},
) {
    LibraryContent(
        uiState = uiState,
        onRequestPermission = onRequestPermission,
    ) { _ ->
        val searchState = rememberLibrarySearchState()
        val query = searchState.query
        val artistsByKey = remember(artists) { artists.associateBy { artist -> artist.key } }
        val filteredArtists =
            remember(artists, artistsByKey, artistSearchIndex, query) {
                if (artistSearchIndex == null || query.isBlank()) {
                    artists
                } else {
                    artistSearchIndex
                        .search(query)
                        .mapNotNull(artistsByKey::get)
                }
            }
        val showNoResults =
            artistSearchIndex != null && query.isNotBlank() && filteredArtists.isEmpty()
        val noResultsSupporting =
            stringResource(R.string.search_no_results_artists_supporting)

        LibrarySearchLayout(
            searchState = searchState,
            placeholder = stringResource(R.string.search_artists_placeholder),
            modifier = Modifier.fillMaxSize(),
            content = {
                if (showNoResults) {
                    SearchNoResults(
                        supporting = noResultsSupporting,
                        onClear = searchState::clear,
                    )
                } else {
                    ArtistGrid(
                        artists = filteredArtists,
                        onArtistClick = onArtistClick,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            },
        )
    }
}

@Composable
private fun ArtistGrid(
    artists: List<Artist>,
    onArtistClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstItemRequester = remember { FocusRequester() }
    val unknownArtistLabel = stringResource(R.string.unknown_artist)

    BoxWithConstraints(modifier) {
        val sizeClass = DpSize(maxWidth, maxHeight).toWindowSizeClass()
        val columns =
            if (sizeClass.isCompactWidth) {
                GridCells.Fixed(COMPACT_COLUMN_COUNT)
            } else {
                GridCells.Adaptive(minSize = ExpandedArtistMinSize)
            }

        val gridState = rememberLazyGridState()
        FastScrollBox(
            state = rememberFastScrollState(gridState),
            itemLabel = { index ->
                artists
                    .getOrNull(index)
                    ?.let { artist -> artist.name ?: unknownArtistLabel }
                    ?.let(::fastScrollInitial)
            },
            modifier =
                Modifier
                    .fillMaxSize()
                    .focusGroup()
                    .focusRestorer(fallback = firstItemRequester),
        ) {
            LazyVerticalGrid(
                state = gridState,
                columns = columns,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(GridPadding),
                verticalArrangement = Arrangement.spacedBy(GridSpacing),
                horizontalArrangement = Arrangement.spacedBy(GridSpacing),
            ) {
                itemsIndexed(artists, key = { _, artist -> artist.key }) { index, artist ->
                    val itemModifier =
                        if (index == 0) {
                            Modifier.focusRequester(firstItemRequester)
                        } else {
                            Modifier
                        }

                    ArtistCard(
                        artist = artist,
                        modifier = itemModifier,
                        onClick = { onArtistClick(artist.key) },
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistsPlaceholder(modifier: Modifier = Modifier) {
    ExpressiveEmptyState(
        title = stringResource(R.string.select_artist_title),
        supporting = stringResource(R.string.select_artist_supporting),
        iconRes = R.drawable.ic_artists,
        shape = EmptyStateShape.Sunny,
        modifier = modifier.fillMaxSize(),
    )
}

private val PreviewSongs =
    mapOf(
        1L to
            Song(
                title = "Test Song 1",
                artist = "Test Artist 1",
                sourceUrl = "http://example.com",
                album = "Test Album 1",
                albumId = 1L,
            ),
        2L to
            Song(
                title = "Test Song 2",
                artist = "Test Artist 2",
                sourceUrl = "http://example.com",
                album = "Test Album 2",
                albumId = 2L,
            ),
    )

@Composable
@Preview
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        val artists = PreviewSongs.toArtists()
        Artists(
            uiState = LibraryUiState.Ready(PreviewSongs),
            artists = artists,
            artistSearchIndex =
                buildArtistSearchIndex(
                    artists = artists,
                    unknownArtistLabel = stringResource(R.string.unknown_artist),
                ),
        )
    }
}

@Composable
@Preview(name = "Placeholder")
@PreviewLightDark
@PreviewDynamicColors
private fun PlaceholderPreview() {
    OpenBardTheme {
        ArtistsPlaceholder()
    }
}
