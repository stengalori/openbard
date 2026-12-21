package ch.openbard.app.ui.composables

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import ch.openbard.app.ui.adaptive.isLeanbackEnabled
import ch.openbard.app.ui.adaptive.toWindowSizeClass
import ch.openbard.app.ui.theme.OpenBardTheme

private val GridPadding = 8.dp
private val GridSpacing = 8.dp
private val CompactGridMinSize = 220.dp
private val ExpandedGridMinSize = 260.dp

@Composable
fun SongList(
    modifier: Modifier = Modifier,
    songs: Map<Long, Song>,
    onItemClick: (Long) -> Unit = {},
) {
    val entries = songs.entries.toList()
    val isLeanback = isLeanbackEnabled()
    val firstItemRequester = remember { FocusRequester() }
    var requestedInitialFocus by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isLeanback, entries.isNotEmpty()) {
        if (isLeanback && entries.isNotEmpty() && !requestedInitialFocus) {
            // Wait for the lazy grid to compose its first item before requesting focus.
            withFrameNanos { }
            requestedInitialFocus = true
            runCatching { firstItemRequester.requestFocus() }
        }
    }

    BoxWithConstraints(modifier) {
        val sizeClass = DpSize(maxWidth, maxHeight).toWindowSizeClass()
        val isCompact = sizeClass.isCompactWidth

        LazyVerticalGrid(
            columns =
                GridCells.Adaptive(
                    minSize = if (isCompact) CompactGridMinSize else ExpandedGridMinSize,
                ),
            modifier =
                Modifier
                    .fillMaxSize()
                    .focusGroup()
                    .focusRestorer(fallback = firstItemRequester),
            contentPadding = PaddingValues(GridPadding),
            verticalArrangement = Arrangement.spacedBy(GridSpacing),
            horizontalArrangement = Arrangement.spacedBy(GridSpacing),
        ) {
            itemsIndexed(entries, key = { _, entry -> entry.key }) { index, (id, song) ->
                val itemModifier =
                    if (index == 0) {
                        Modifier.focusRequester(firstItemRequester)
                    } else {
                        Modifier
                    }

                if (isCompact) {
                    SongListItem(
                        song = song,
                        modifier = itemModifier.animateItem(),
                        onClick = { onItemClick(id) },
                    )
                } else {
                    SongGridCard(
                        song = song,
                        modifier = itemModifier.animateItem(),
                        onClick = { onItemClick(id) },
                    )
                }
            }
        }
    }
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
@PreviewScreenSizes
private fun Preview() {
    OpenBardTheme {
        SongList(
            songs =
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
                ),
        )
    }
}
