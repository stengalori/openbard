package ch.openbard.app.player

import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController

internal class QueueShuffler {
    fun enable(controller: MediaController): List<String> {
        val count = controller.mediaItemCount
        if (count == 0) return emptyList()

        val currentIndex = controller.currentMediaItemIndex.coerceIn(0, count - 1)
        val currentItems = List(count) { index -> controller.getMediaItemAt(index) }
        val originalQueueIds = currentItems.map { item -> item.mediaId }
        val shuffledOthers =
            currentItems
                .filterIndexed { index, _ -> index != currentIndex }
                .shuffled()
        val beforeCurrent = shuffledOthers.take(currentIndex)
        val afterCurrent = shuffledOthers.drop(currentIndex)

        replaceRange(controller, 0, currentIndex, beforeCurrent)
        replaceRange(controller, currentIndex + 1, count, afterCurrent)
        return originalQueueIds
    }

    fun disable(
        controller: MediaController,
        originalQueueIds: List<String>,
    ): List<String>? {
        val count = controller.mediaItemCount
        val currentItems = List(count) { index -> controller.getMediaItemAt(index) }
        val itemsById = currentItems.associateBy { item -> item.mediaId }
        val originalItems =
            originalQueueIds
                .takeIf { ids -> ids.size == count }
                ?.mapNotNull(itemsById::get)
                ?.takeIf { items -> items.size == count }
        val currentIndex = controller.currentMediaItemIndex
        val targetIndex =
            originalItems?.indexOfFirst { item ->
                item.mediaId == currentItems.getOrNull(currentIndex)?.mediaId
            } ?: -1

        if (originalItems != null && targetIndex >= 0) {
            if (currentIndex != targetIndex) {
                controller.moveMediaItem(currentIndex, targetIndex)
            }
            replaceRange(controller, 0, targetIndex, originalItems.subList(0, targetIndex))
            replaceRange(
                controller,
                targetIndex + 1,
                count,
                originalItems.subList(targetIndex + 1, count),
            )
            return null
        }
        return currentItems.map { item -> item.mediaId }
    }

    private fun replaceRange(
        controller: MediaController,
        fromIndex: Int,
        toIndex: Int,
        mediaItems: List<MediaItem>,
    ) {
        if (fromIndex == toIndex) return
        controller.replaceMediaItems(fromIndex, toIndex, mediaItems)
    }
}
