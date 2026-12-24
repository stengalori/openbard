package ch.openbard.app.ui.screens

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.adaptive.isCompactWidth
import ch.openbard.app.ui.adaptive.toWindowSizeClass
import ch.openbard.app.ui.artists.Artist
import ch.openbard.app.ui.artists.toArtists
import ch.openbard.app.ui.composables.ArtistCard
import ch.openbard.app.ui.composables.EmptyStateShape
import ch.openbard.app.ui.composables.ExpressiveEmptyState
import ch.openbard.app.ui.theme.OpenBardTheme

private const val COMPACT_COLUMN_COUNT = 2
private val GridPadding = 8.dp
private val GridSpacing = 8.dp
private val ExpandedArtistMinSize = 220.dp

@Composable
fun Artists(
    uiState: LibraryUiState,
    artists: List<Artist>,
    onArtistClick: (String) -> Unit = {},
    onRequestPermission: () -> Unit = {},
) {
    LibraryContent(
        uiState = uiState,
        onRequestPermission = onRequestPermission,
    ) { _ ->
        ArtistGrid(
            artists = artists,
            onArtistClick = onArtistClick,
            modifier = Modifier.fillMaxSize(),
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

    BoxWithConstraints(modifier) {
        val sizeClass = DpSize(maxWidth, maxHeight).toWindowSizeClass()
        val columns =
            if (sizeClass.isCompactWidth) {
                GridCells.Fixed(COMPACT_COLUMN_COUNT)
            } else {
                GridCells.Adaptive(minSize = ExpandedArtistMinSize)
            }

        LazyVerticalGrid(
            columns = columns,
            modifier =
                Modifier
                    .fillMaxSize()
                    .focusGroup()
                    .focusRestorer(fallback = firstItemRequester),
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
                    modifier = itemModifier.animateItem(),
                    onClick = { onArtistClick(artist.key) },
                )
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
        Artists(
            uiState = LibraryUiState.Ready(PreviewSongs),
            artists = PreviewSongs.toArtists(),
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
