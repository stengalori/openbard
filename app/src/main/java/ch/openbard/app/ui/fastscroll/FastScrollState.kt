package ch.openbard.app.ui.fastscroll

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import kotlin.math.roundToInt

@Stable
class FastScrollState internal constructor(
    private val snapshotProvider: () -> FastScrollSnapshot,
    private val fractionProvider: () -> Float,
    private val targetProvider: (Float) -> FastScrollTarget,
    private val requestScroll: (FastScrollTarget) -> Unit,
) {
    internal val snapshot: FastScrollSnapshot
        get() = snapshotProvider()

    internal fun scrollFraction(): Float = fractionProvider()

    internal fun targetForFraction(fraction: Float): FastScrollTarget = targetProvider(fraction)

    internal fun requestScrollTo(target: FastScrollTarget) {
        requestScroll(target)
    }
}

@Composable
fun rememberFastScrollState(lazyListState: LazyListState): FastScrollState =
    remember(lazyListState) {
        FastScrollState(
            snapshotProvider = { lazyListState.toSnapshot() },
            fractionProvider = {
                listScrollFraction(lazyListState.toSnapshot(), lazyListState.itemExtent())
            },
            targetProvider = { fraction ->
                listScrollTarget(fraction, lazyListState.toSnapshot(), lazyListState.itemExtent())
            },
            requestScroll = { target ->
                lazyListState.requestScrollToItem(target.index, target.scrollOffset)
            },
        )
    }

@Composable
fun rememberFastScrollState(lazyGridState: LazyGridState): FastScrollState =
    remember(lazyGridState) {
        FastScrollState(
            snapshotProvider = { lazyGridState.toSnapshot() },
            fractionProvider = {
                gridScrollFraction(lazyGridState.toSnapshot(), lazyGridState.gridMetrics())
            },
            targetProvider = { fraction ->
                gridScrollTarget(fraction, lazyGridState.toSnapshot(), lazyGridState.gridMetrics())
            },
            requestScroll = { target ->
                lazyGridState.requestScrollToItem(target.index, target.scrollOffset)
            },
        )
    }

private fun LazyListState.toSnapshot(): FastScrollSnapshot {
    val layoutInfo = layoutInfo
    return FastScrollSnapshot(
        itemCount = layoutInfo.totalItemsCount,
        visibleItemCount = layoutInfo.visibleItemsInfo.size,
        firstVisibleItemIndex = firstVisibleItemIndex,
        firstVisibleItemScrollOffset = firstVisibleItemScrollOffset,
    )
}

private fun LazyListState.itemExtent(): Int {
    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) return 1
    var totalHeight = 0
    for (visibleItem in visibleItems) {
        totalHeight += visibleItem.size
    }
    return (totalHeight / visibleItems.size).coerceAtLeast(1)
}

private fun LazyGridState.toSnapshot(): FastScrollSnapshot {
    val layoutInfo = layoutInfo
    return FastScrollSnapshot(
        itemCount = layoutInfo.totalItemsCount,
        visibleItemCount = layoutInfo.visibleItemsInfo.size,
        firstVisibleItemIndex = firstVisibleItemIndex,
        firstVisibleItemScrollOffset = firstVisibleItemScrollOffset,
    )
}

private fun LazyGridState.gridMetrics(): GridScrollMetrics {
    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) {
        return GridScrollMetrics(columnCount = 1, visibleRowCount = 1, rowHeight = 1)
    }
    val rows = visibleItems.groupBy { item -> item.offset.y }
    val firstRow = rows.minByOrNull { entry -> entry.key }?.value
    val columnCount = firstRow?.size?.coerceAtLeast(1) ?: 1
    val rowHeight =
        rows.values
            .map { row -> row.maxOf { item -> item.size.height } }
            .average()
            .roundToInt()
            .coerceAtLeast(1)
    return GridScrollMetrics(
        columnCount = columnCount,
        visibleRowCount = rows.size.coerceAtLeast(1),
        rowHeight = rowHeight,
    )
}
