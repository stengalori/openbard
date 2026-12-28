package ch.openbard.app.player

import androidx.media3.session.MediaController
import ch.openbard.app.model.Song

internal class QueueSession(
    private val queueEditor: QueueEditor,
) {
    private val queueLoader = QueueLoader()

    fun preparePlaySongs(
        songUrls: List<String>,
        startSongUrl: String,
        songs: Map<String, Song>,
    ): PreparedQueue? =
        queueLoader.preparePlaySongs(
            songUrls = songUrls,
            startSongUrl = startSongUrl,
            songs = songs,
        )

    fun preparePlayAll(
        songUrls: List<String>,
        songs: Map<String, Song>,
    ): PreparedQueue? =
        queueLoader.preparePlayAll(
            songUrls = songUrls,
            songs = songs,
        )

    fun playSongs(
        controller: MediaController,
        prepared: PreparedQueue,
    ) {
        queueLoader.playSongs(controller, prepared)
    }

    fun playAllSongs(
        controller: MediaController,
        prepared: PreparedQueue,
    ) {
        queueLoader.playAllSongs(controller, prepared)
    }

    fun reorder(
        controller: MediaController,
        fromIndex: Int,
        toIndex: Int,
    ) {
        queueEditor.reorder(controller, fromIndex, toIndex)
    }

    fun remove(
        controller: MediaController,
        playlistIndex: Int,
    ) {
        queueEditor.remove(controller, playlistIndex)
    }
}
