package ch.openbard.app.player

import androidx.media3.session.MediaController

internal class QueueEditor {
    fun move(
        controller: MediaController,
        fromIndex: Int,
        toIndex: Int,
    ) {
        val count = controller.mediaItemCount
        val canMove =
            fromIndex in 0 until count &&
                toIndex in 0 until count &&
                fromIndex != controller.currentMediaItemIndex &&
                fromIndex != toIndex
        if (canMove) {
            controller.moveMediaItems(fromIndex, fromIndex + 1, toIndex)
        }
    }

    fun play(
        controller: MediaController,
        playlistIndex: Int,
    ) {
        if (playlistIndex !in 0 until controller.mediaItemCount) return

        controller.seekToDefaultPosition(playlistIndex)
        controller.play()
    }

    fun remove(
        controller: MediaController,
        playlistIndex: Int,
    ) {
        val count = controller.mediaItemCount
        val canRemove =
            playlistIndex in 0 until count && playlistIndex != controller.currentMediaItemIndex
        if (canRemove) {
            controller.removeMediaItems(playlistIndex, playlistIndex + 1)
        }
    }

    fun currentMediaId(
        controller: MediaController,
        index: Int,
    ): String? {
        if (index !in 0 until controller.mediaItemCount) return null
        return controller.getMediaItemAt(index).mediaId
    }
}
