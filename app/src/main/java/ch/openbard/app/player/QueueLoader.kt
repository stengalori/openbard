package ch.openbard.app.player

import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import ch.openbard.app.model.Song
import ch.openbard.app.model.toMediaItem

internal data class PreparedQueue(
    val mediaItems: List<MediaItem>,
    val startIndex: Int = 0,
)

internal class QueueLoader {
    fun preparePlaySongs(
        songUrls: List<String>,
        startSongUrl: String,
        songs: Map<String, Song>,
    ): PreparedQueue? {
        val queue = resolveQueue(songUrls, songs)
        val startIndex = queue.indexOfFirst { song -> song.sourceUrl == startSongUrl }
        if (startIndex < 0) return null
        return PreparedQueue(
            mediaItems = queue.toMediaItems(),
            startIndex = startIndex,
        )
    }

    fun preparePlayAll(
        songUrls: List<String>,
        songs: Map<String, Song>,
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

    internal fun resolveQueue(
        songUrls: List<String>,
        songs: Map<String, Song>,
    ): List<Song> = songUrls.mapNotNull { url -> songs[url] }

    private fun List<Song>.toMediaItems(): List<MediaItem> = map { song -> song.toMediaItem() }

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
