package ch.openbard.app.player

import androidx.media3.common.C
import androidx.media3.common.Player

internal fun Player.activeQueueOrder(): List<Int> {
    val timeline = currentTimeline
    val count = timeline.windowCount
    if (count == 0) return emptyList()

    val shuffle = shuffleModeEnabled
    val order = ArrayList<Int>(count)
    val seen = mutableSetOf<Int>()
    var index =
        timeline
            .getFirstWindowIndex(shuffle)
            .takeIf { it != C.INDEX_UNSET && it in 0 until count }
    while (index != null && order.size < count && seen.add(index)) {
        order += index
        index =
            timeline
                .getNextWindowIndex(index, Player.REPEAT_MODE_ALL, shuffle)
                .takeIf { it != C.INDEX_UNSET && it in 0 until count }
    }
    return order
}

internal fun isValidQueueOrder(
    order: List<Int>,
    size: Int,
): Boolean = order.size == size && order.all { it in 0 until size } && order.distinct().size == size
