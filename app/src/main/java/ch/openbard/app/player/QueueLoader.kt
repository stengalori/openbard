package ch.openbard.app.player

import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import ch.openbard.app.redux.Song
import ch.openbard.app.redux.toMediaItem

internal data class PreparedQueue(
    val mediaItems: List<MediaItem>,
    val startIndex: Int,
    val originalQueueIds: List<String>,
)

internal class QueueLoader {
    fun preparePlaySongs(
        songIds: List<Long>,
        startSongId: Long,
        songs: Map<Long, Song>,
        shuffleEnabled: Boolean,
    ): PreparedQueue? {
        val queue = resolveQueue(songIds, songs)
        val startIndex = queue.indexOfFirst { (id, _) -> id == startSongId }
        if (startIndex < 0) return null

        val originalQueueIds = queue.map { (id, _) -> id.toString() }
        return if (shuffleEnabled) {
            val selected = queue[startIndex]
            val remaining = queue.filterIndexed { index, _ -> index != startIndex }.shuffled()
            PreparedQueue(
                mediaItems = (listOf(selected) + remaining).toMediaItems(),
                startIndex = 0,
                originalQueueIds = originalQueueIds,
            )
        } else {
            PreparedQueue(
                mediaItems = queue.toMediaItems(),
                startIndex = startIndex,
                originalQueueIds = originalQueueIds,
            )
        }
    }

    fun preparePlayAll(
        songIds: List<Long>,
        songs: Map<Long, Song>,
        shuffleEnabled: Boolean,
    ): PreparedQueue? {
        val queue = resolveQueue(songIds, songs)
        if (queue.isEmpty()) return null

        val originalQueueIds = queue.map { (id, _) -> id.toString() }
        val activeQueue = if (shuffleEnabled) queue.shuffled() else queue
        return PreparedQueue(
            mediaItems = activeQueue.toMediaItems(),
            startIndex = 0,
            originalQueueIds = originalQueueIds,
        )
    }

    fun play(
        controller: MediaController,
        prepared: PreparedQueue,
    ) {
        controller.setMediaItems(prepared.mediaItems, prepared.startIndex, 0)
        controller.prepare()
        controller.play()
    }

    private fun resolveQueue(
        songIds: List<Long>,
        songs: Map<Long, Song>,
    ): List<Pair<Long, Song>> = songIds.mapNotNull { id -> songs[id]?.let { song -> id to song } }

    private fun List<Pair<Long, Song>>.toMediaItems(): List<MediaItem> {
        val mediaItems = ArrayList<MediaItem>(size)
        for ((id, song) in this) {
            mediaItems += song.toMediaItem(id)
        }
        return mediaItems
    }
}
