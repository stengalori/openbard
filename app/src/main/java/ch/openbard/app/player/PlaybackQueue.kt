package ch.openbard.app.player

import androidx.media3.common.C
import androidx.media3.common.Player

@Suppress("ReturnCount")
internal fun Player.activeQueueOrder(): List<Int> {
    val timeline = currentTimeline
    val count = timeline.windowCount
    if (count == 0) return emptyList()
    if (!shuffleModeEnabled) return List(count) { index -> index }

    val order = ArrayList<Int>(count)
    val seen = BooleanArray(count)
    var index =
        timeline
            .getFirstWindowIndex(true)
            .takeIf { it != C.INDEX_UNSET && it in 0 until count }
    while (index != null && order.size < count && !seen[index]) {
        order += index
        seen[index] = true
        index =
            timeline
                .getNextWindowIndex(index, Player.REPEAT_MODE_ALL, true)
                .takeIf { it != C.INDEX_UNSET && it in 0 until count }
    }
    return order
}

internal fun List<Int>.moveEntry(
    fromIndex: Int,
    toIndex: Int,
): List<Int>? =
    when {
        fromIndex == toIndex -> this
        fromIndex !in indices || toIndex !in indices -> null
        else -> toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
    }
