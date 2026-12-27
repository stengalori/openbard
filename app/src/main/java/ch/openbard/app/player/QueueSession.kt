package ch.openbard.app.player

import androidx.media3.session.MediaController
import ch.openbard.app.redux.Song

internal class QueueSession(
    private val queueEditor: QueueEditor,
) {
    private val queueLoader = QueueLoader()

    fun preparePlaySongs(
        songIds: List<Long>,
        startSongId: Long,
        songs: Map<Long, Song>,
    ): PreparedQueue? =
        queueLoader.preparePlaySongs(
            songIds = songIds,
            startSongId = startSongId,
            songs = songs,
        )

    fun preparePlayAll(
        songIds: List<Long>,
        songs: Map<Long, Song>,
    ): PreparedQueue? =
        queueLoader.preparePlayAll(
            songIds = songIds,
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
