package ch.openbard.app.player

import androidx.media3.session.MediaController
import ch.openbard.app.redux.Song
import ch.openbard.app.redux.toMediaItem

internal class QueueLoader(
    private val queueEditor: QueueEditor,
) {
    fun playSongs(
        controller: MediaController,
        songIds: List<Long>,
        startSongId: Long,
        songs: Map<Long, Song>,
    ) {
        val queue = resolveQueue(songIds, songs)
        val startIndex = queue.indexOfFirst { (id, _) -> id == startSongId }
        if (startIndex < 0) return

        val shuffleOrder =
            if (controller.shuffleModeEnabled) {
                shuffleOrderStartingWith(queue.size, startIndex)
            } else {
                null
            }
        replaceQueue(controller, queue, startIndex, shuffleOrder)
    }

    fun playAllSongs(
        controller: MediaController,
        songIds: List<Long>,
        songs: Map<Long, Song>,
    ) {
        val queue = resolveQueue(songIds, songs)
        if (queue.isEmpty()) return

        if (controller.shuffleModeEnabled) {
            val shuffleOrder = queue.indices.shuffled()
            replaceQueue(
                controller = controller,
                queue = queue,
                startIndex = shuffleOrder.first(),
                shuffleOrder = shuffleOrder.toIntArray(),
            )
        } else {
            replaceQueue(controller, queue, startIndex = 0, shuffleOrder = null)
        }
    }

    private fun resolveQueue(
        songIds: List<Long>,
        songs: Map<Long, Song>,
    ): List<Pair<Long, Song>> = songIds.mapNotNull { id -> songs[id]?.let { song -> id to song } }

    private fun shuffleOrderStartingWith(
        size: Int,
        startIndex: Int,
    ): IntArray {
        val remaining = (0 until size).filter { it != startIndex }.shuffled()
        return (listOf(startIndex) + remaining).toIntArray()
    }

    private fun replaceQueue(
        controller: MediaController,
        queue: List<Pair<Long, Song>>,
        startIndex: Int,
        shuffleOrder: IntArray?,
    ) {
        controller.setMediaItems(
            queue.map { (id, song) -> song.toMediaItem(id) },
            startIndex,
            0,
        )
        if (shuffleOrder != null) {
            queueEditor.setShuffleOrder(controller, shuffleOrder.toList())
        }
        controller.prepare()
        controller.play()
    }
}
