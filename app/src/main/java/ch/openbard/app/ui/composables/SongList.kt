package ch.openbard.app.ui.composables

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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.adaptive.isCompactWidth
import ch.openbard.app.ui.adaptive.toWindowSizeClass
import ch.openbard.app.ui.fastscroll.FastScrollBox
import ch.openbard.app.ui.fastscroll.fastScrollInitial
import ch.openbard.app.ui.fastscroll.rememberFastScrollState
import ch.openbard.app.ui.theme.OpenBardTheme

private val GridPadding = 8.dp
private val GridSpacing = 8.dp
private val CompactGridMinSize = 220.dp
private val ExpandedGridMinSize = 260.dp

@Composable
fun SongList(
    modifier: Modifier = Modifier,
    songs: Map<Long, Song>,
    onItemClick: (Song) -> Unit = {},
) {
    val entries = remember(songs) { songs.entries.toList() }
    val firstItemRequester = remember { FocusRequester() }

    BoxWithConstraints(modifier) {
        val sizeClass = DpSize(maxWidth, maxHeight).toWindowSizeClass()
        val isCompact = sizeClass.isCompactWidth

        val gridState = rememberLazyGridState()
        FastScrollBox(
            state = rememberFastScrollState(gridState),
            itemLabel = { index ->
                entries
                    .getOrNull(index)
                    ?.value
                    ?.title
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
                columns =
                    GridCells.Adaptive(
                        minSize = if (isCompact) CompactGridMinSize else ExpandedGridMinSize,
                    ),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(GridPadding),
                verticalArrangement = Arrangement.spacedBy(GridSpacing),
                horizontalArrangement = Arrangement.spacedBy(GridSpacing),
            ) {
                itemsIndexed(entries, key = { _, entry -> entry.key }) { index, (_, song) ->
                    val itemModifier =
                        if (index == 0) {
                            Modifier.focusRequester(firstItemRequester)
                        } else {
                            Modifier
                        }

                    if (isCompact) {
                        SongListItem(
                            song = song,
                            modifier = itemModifier,
                            onClick = { onItemClick(song) },
                        )
                    } else {
                        SongGridCard(
                            song = song,
                            modifier = itemModifier,
                            onClick = { onItemClick(song) },
                        )
                    }
                }
            }
        }
    }
}

private val PreviewSongs =
    mapOf(
        1L to
            Song(
                title = "Test Song 1",
                artist = "Test Artist 1",
                sourceUrl = "http://example.com",
            ),
        2L to
            Song(
                title = "Test Song 2",
                artist = "Test Artist 2",
                sourceUrl = "http://example.com",
            ),
    )

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
@PreviewScreenSizes
private fun Preview() {
    OpenBardTheme {
        SongList(songs = PreviewSongs)
    }
}
