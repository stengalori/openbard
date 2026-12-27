package ch.openbard.app.ui.screens

internal fun List<QueueEntry>.moveEntry(
    entryId: String,
    targetIndex: Int,
    currentEntryId: String?,
): List<QueueEntry>? {
    val fromIndex = indexOfFirst { it.id == entryId }
    val canMove =
        targetIndex in indices &&
            fromIndex >= 0 &&
            fromIndex != targetIndex &&
            entryId != currentEntryId
    return if (canMove) {
        toMutableList().apply { add(targetIndex, removeAt(fromIndex)) }
    } else {
        null
    }
}
