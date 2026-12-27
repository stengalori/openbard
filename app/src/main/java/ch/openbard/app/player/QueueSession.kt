package ch.openbard.app.player

import androidx.media3.session.MediaController
import ch.openbard.app.redux.Song

internal class QueueSession(
    private val queueEditor: QueueEditor,
) {
    private val queueLoader = QueueLoader()
    private val queueShuffler = QueueShuffler()
    private var originalQueueIds: List<String>? = null

    fun preparePlaySongs(
        songIds: List<Long>,
        startSongId: Long,
        songs: Map<Long, Song>,
        shuffleEnabled: Boolean,
    ): PreparedQueue? =
        queueLoader.preparePlaySongs(
            songIds = songIds,
            startSongId = startSongId,
            songs = songs,
            shuffleEnabled = shuffleEnabled,
        )

    fun preparePlayAll(
        songIds: List<Long>,
        songs: Map<Long, Song>,
        shuffleEnabled: Boolean,
    ): PreparedQueue? =
        queueLoader.preparePlayAll(
            songIds = songIds,
            songs = songs,
            shuffleEnabled = shuffleEnabled,
        )

    fun play(
        controller: MediaController,
        prepared: PreparedQueue,
    ) {
        controller.shuffleModeEnabled = false
        originalQueueIds = prepared.originalQueueIds
        queueLoader.play(controller, prepared)
    }

    fun reorder(
        controller: MediaController,
        fromIndex: Int,
        toIndex: Int,
        shuffleEnabled: Boolean,
    ) {
        val count = controller.mediaItemCount
        val canReorder =
            fromIndex in 0 until count &&
                toIndex in 0 until count &&
                fromIndex != controller.currentMediaItemIndex &&
                fromIndex != toIndex
        if (!canReorder) return

        queueEditor.move(controller, fromIndex, toIndex)
        if (!shuffleEnabled) {
            originalQueueIds =
                originalQueueIds?.toMutableList()?.apply {
                    add(toIndex, removeAt(fromIndex))
                }
        }
    }

    fun remove(
        controller: MediaController,
        playlistIndex: Int,
    ) {
        val removedId = queueEditor.currentMediaId(controller, playlistIndex) ?: return
        queueEditor.remove(controller, playlistIndex)
        originalQueueIds = originalQueueIds?.filterNot { id -> id == removedId }
    }

    fun setShuffleMode(
        controller: MediaController,
        enabled: Boolean,
    ) {
        originalQueueIds =
            if (enabled) {
                queueShuffler.enable(controller)
            } else {
                queueShuffler.disable(controller, originalQueueIds.orEmpty())
            }
    }

    fun clear() {
        originalQueueIds = null
    }
}
