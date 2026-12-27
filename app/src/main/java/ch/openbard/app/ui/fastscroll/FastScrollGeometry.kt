package ch.openbard.app.ui.fastscroll

import kotlin.math.roundToInt

internal data class FastScrollSnapshot(
    val itemCount: Int,
    val visibleItemCount: Int,
    val firstVisibleItemIndex: Int,
    val firstVisibleItemScrollOffset: Int,
) {
    val maxFirstVisibleIndex: Int
        get() = (itemCount - visibleItemCount).coerceAtLeast(0)

    val canScroll: Boolean
        get() = maxFirstVisibleIndex > 0

    val clampedFirstVisibleIndex: Int
        get() = firstVisibleItemIndex.coerceIn(0, maxFirstVisibleIndex)

    val activityKey: Long
        get() =
            (firstVisibleItemIndex.toLong() shl Int.SIZE_BITS) or
                firstVisibleItemScrollOffset.toLong()
}

internal data class FastScrollMetrics(
    val viewportHeight: Int,
    val thumbHeight: Int,
) {
    val thumbTravel: Int
        get() = (viewportHeight - thumbHeight).coerceAtLeast(0)
}

internal data class FastScrollTarget(
    val index: Int,
    val scrollOffset: Int,
)

internal data class GridScrollMetrics(
    val columnCount: Int,
    val visibleRowCount: Int,
    val rowHeight: Int,
)

internal fun listScrollFraction(
    snapshot: FastScrollSnapshot,
    itemHeight: Int,
): Float {
    val maxIndex = snapshot.maxFirstVisibleIndex
    if (maxIndex == 0 || itemHeight <= 0) return 0f
    val position =
        snapshot.firstVisibleItemIndex +
            snapshot.firstVisibleItemScrollOffset.toFloat() / itemHeight
    return (position / maxIndex).coerceIn(0f, 1f)
}

internal fun listScrollTarget(
    fraction: Float,
    snapshot: FastScrollSnapshot,
    itemHeight: Int,
): FastScrollTarget {
    val maxIndex = snapshot.maxFirstVisibleIndex
    if (maxIndex == 0) return FastScrollTarget(0, 0)
    val position = fraction.coerceIn(0f, 1f) * maxIndex
    val index = position.toInt().coerceIn(0, snapshot.itemCount - 1)
    val offset =
        ((position - index) * itemHeight.coerceAtLeast(1))
            .roundToInt()
            .coerceAtLeast(0)
    return FastScrollTarget(index, offset)
}

internal fun gridScrollFraction(
    snapshot: FastScrollSnapshot,
    metrics: GridScrollMetrics,
): Float {
    val totalRows = totalRowCount(snapshot.itemCount, metrics.columnCount)
    val maxRows = (totalRows - metrics.visibleRowCount).coerceAtLeast(0)
    if (maxRows == 0 || metrics.rowHeight <= 0) return 0f
    val firstRow = (snapshot.firstVisibleItemIndex / metrics.columnCount).coerceAtMost(totalRows)
    val position =
        firstRow + snapshot.firstVisibleItemScrollOffset.toFloat() / metrics.rowHeight
    return (position / maxRows).coerceIn(0f, 1f)
}

internal fun gridScrollTarget(
    fraction: Float,
    snapshot: FastScrollSnapshot,
    metrics: GridScrollMetrics,
): FastScrollTarget {
    val totalRows = totalRowCount(snapshot.itemCount, metrics.columnCount)
    val maxRows = (totalRows - metrics.visibleRowCount).coerceAtLeast(0)
    if (maxRows == 0) return FastScrollTarget(0, 0)
    val rowPosition = fraction.coerceIn(0f, 1f) * maxRows
    val row = rowPosition.toInt().coerceIn(0, totalRows - 1)
    val offset =
        ((rowPosition - row) * metrics.rowHeight.coerceAtLeast(1))
            .roundToInt()
            .coerceAtLeast(0)
    val index = (row * metrics.columnCount).coerceIn(0, snapshot.itemCount - 1)
    return FastScrollTarget(index, offset)
}

private fun totalRowCount(
    itemCount: Int,
    columnCount: Int,
): Int {
    if (itemCount <= 0) return 0
    val columns = columnCount.coerceAtLeast(1)
    return (itemCount + columns - 1) / columns
}

internal fun thumbOffsetForFraction(
    fraction: Float,
    metrics: FastScrollMetrics,
): Int = (fraction.coerceIn(0f, 1f) * metrics.thumbTravel).roundToInt()

internal fun fractionForThumbOffset(
    thumbOffset: Int,
    metrics: FastScrollMetrics,
): Float {
    if (metrics.thumbTravel == 0) return 0f
    return (thumbOffset.toFloat() / metrics.thumbTravel).coerceIn(0f, 1f)
}

internal fun isThumbHit(
    pointerY: Float,
    thumbOffset: Int,
    thumbHeight: Int,
): Boolean = pointerY >= thumbOffset && pointerY <= (thumbOffset + thumbHeight).toFloat()

internal fun thumbOffsetForPointer(
    pointerY: Float,
    grabOffset: Float,
    metrics: FastScrollMetrics,
): Int =
    (pointerY - grabOffset)
        .roundToInt()
        .coerceIn(0, metrics.thumbTravel)
