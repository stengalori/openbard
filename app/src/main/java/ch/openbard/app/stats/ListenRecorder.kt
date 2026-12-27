package ch.openbard.app.stats

import androidx.media3.common.MediaItem
import ch.openbard.app.redux.ListenRecord
import ch.openbard.app.redux.Song

@Suppress("ReturnCount")
internal fun completedListenRecord(
    mediaItem: MediaItem?,
    songs: Map<Long, Song>,
): ListenRecord? {
    val sourceUrl = mediaItem?.mediaId ?: return null
    val song = songs.values.firstOrNull { it.sourceUrl == sourceUrl } ?: return null
    val durationMs = song.duration ?: return null
    if (durationMs <= 0L) return null
    return ListenRecord(
        sourceUrl = song.sourceUrl,
        title = song.title,
        artist = song.artist,
        album = song.album,
        albumId = song.albumId,
        durationMs = durationMs,
        listenedAt = System.currentTimeMillis(),
    )
}
