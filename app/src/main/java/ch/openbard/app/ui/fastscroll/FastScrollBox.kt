package ch.openbard.app.ui.fastscroll

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntSize
import ch.openbard.app.ui.theme.OpenBardTheme

@Composable
fun FastScrollBox(
    state: FastScrollState,
    itemLabel: (index: Int) -> String?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier =
            modifier.onSizeChanged { size ->
                viewportSize = size
            },
    ) {
        content()
        FastScrollOverlay(
            state = state,
            itemLabel = itemLabel,
            viewportSize = viewportSize,
            modifier = Modifier.matchParentSize(),
        )
    }
}

private const val PREVIEW_ITEM_COUNT = 50
private val PreviewItems = List(PREVIEW_ITEM_COUNT) { index -> "Item ${index + 1}" }

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun FastScrollBoxPreview() {
    OpenBardTheme {
        val listState = rememberLazyListState()
        FastScrollBox(
            state = rememberFastScrollState(listState),
            itemLabel = { index -> PreviewItems.getOrNull(index) },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(PreviewItems) { item ->
                    Text(text = item)
                }
            }
        }
    }
}
