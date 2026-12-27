package ch.openbard.app.player

import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import ch.openbard.app.redux.Song
import ch.openbard.app.redux.toMediaItem

internal data class PreparedQueue(
    val mediaItems: List<MediaItem>,
    val startIndex: Int = 0,
)

internal class QueueLoader {
    fun preparePlaySongs(
        songIds: List<Long>,
        startSongId: Long,
        songs: Map<Long, Song>,
    ): PreparedQueue? {
        val queue = resolveQueue(songIds, songs)
        val startIndex = queue.indexOfFirst { (id, _) -> id == startSongId }
        if (startIndex < 0) return null
        return PreparedQueue(
            mediaItems = queue.toMediaItems(),
            startIndex = startIndex,
        )
    }

    fun preparePlayAll(
        songIds: List<Long>,
        songs: Map<Long, Song>,
    ): PreparedQueue? {
        val queue = resolveQueue(songIds, songs)
        if (queue.isEmpty()) return null
        return PreparedQueue(mediaItems = queue.toMediaItems())
    }

    fun playSongs(
        controller: MediaController,
        prepared: PreparedQueue,
    ) {
        replaceQueue(controller, prepared.mediaItems, prepared.startIndex)
    }

    fun playAllSongs(
        controller: MediaController,
        prepared: PreparedQueue,
    ) {
        val startIndex =
            if (controller.shuffleModeEnabled) {
                prepared.mediaItems.indices.random()
            } else {
                0
            }
        replaceQueue(controller, prepared.mediaItems, startIndex)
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

    private fun replaceQueue(
        controller: MediaController,
        mediaItems: List<MediaItem>,
        startIndex: Int,
    ) {
        controller.setMediaItems(mediaItems, startIndex, 0)
        controller.prepare()
        controller.play()
    }
}
