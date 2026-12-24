package ch.openbard.app.player

import android.os.Bundle
import androidx.media3.session.MediaController

internal class QueueEditor {
    fun move(
        controller: MediaController,
        fromIndex: Int,
        toIndex: Int,
    ) {
        val count = controller.mediaItemCount
        val canMove =
            !controller.shuffleModeEnabled &&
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

    fun setShuffleOrder(
        controller: MediaController,
        order: List<Int>,
    ) {
        if (isValidQueueOrder(order, controller.mediaItemCount)) {
            sendShuffleOrder(controller, order.toIntArray())
        }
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

    private fun sendShuffleOrder(
        controller: MediaController,
        order: IntArray,
    ) {
        if (!isValidQueueOrder(order.toList(), controller.mediaItemCount)) return

        val args =
            Bundle().apply {
                putIntArray(PlaybackService.EXTRA_SHUFFLE_ORDER, order)
            }
        controller.sendCustomCommand(PlaybackService.SET_SHUFFLE_ORDER_COMMAND, args)
    }
}
