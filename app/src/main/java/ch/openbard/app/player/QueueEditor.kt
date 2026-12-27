package ch.openbard.app.player

import android.os.Bundle
import androidx.media3.session.MediaController

internal class QueueEditor {
    fun reorder(
        controller: MediaController,
        fromIndex: Int,
        toIndex: Int,
    ) {
        if (controller.shuffleModeEnabled) {
            sendShuffleMove(controller, fromIndex, toIndex)
        } else {
            move(controller, fromIndex, toIndex)
        }
    }

    private fun sendShuffleMove(
        controller: MediaController,
        fromIndex: Int,
        toIndex: Int,
    ) {
        val args =
            Bundle().apply {
                putInt(PlaybackService.EXTRA_FROM_INDEX, fromIndex)
                putInt(PlaybackService.EXTRA_TO_INDEX, toIndex)
            }
        controller.sendCustomCommand(PlaybackService.REORDER_SHUFFLE_ORDER_COMMAND, args)
    }

    private fun move(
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
}
