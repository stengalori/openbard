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
        songUrls: List<String>,
        startSongUrl: String,
        songs: Map<Long, Song>,
    ): PreparedQueue? {
        val queue = resolveQueue(songUrls, songs)
        val startIndex = queue.indexOfFirst { (url, _) -> url == startSongUrl }
        if (startIndex < 0) return null
        return PreparedQueue(
            mediaItems = queue.toMediaItems(),
            startIndex = startIndex,
        )
    }

    fun preparePlayAll(
        songUrls: List<String>,
        songs: Map<Long, Song>,
    ): PreparedQueue? {
        val queue = resolveQueue(songUrls, songs)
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
        songUrls: List<String>,
        songs: Map<Long, Song>,
    ): List<Pair<String, Song>> {
        val bySourceUrl = songs.values.associateBy { it.sourceUrl }
        return songUrls.mapNotNull { url -> bySourceUrl[url]?.let { song -> url to song } }
    }

    private fun List<Pair<String, Song>>.toMediaItems(): List<MediaItem> {
        val mediaItems = ArrayList<MediaItem>(size)
        for ((_, song) in this) {
            mediaItems += song.toMediaItem()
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
