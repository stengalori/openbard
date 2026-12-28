package ch.openbard.app.model

import androidx.compose.runtime.Immutable
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class Song(
    val title: String,
    val artist: String,
    val sourceUrl: String,
    val album: String? = null,
    val albumId: Long = 0L,
    val duration: Long? = null,
    val year: Int? = null,
    val trackNumber: Int? = null,
)

fun Song.toMediaItem(): MediaItem =
    MediaItem
        .Builder()
        .setUri(sourceUrl)
        .setMediaId(sourceUrl)
        .setMediaMetadata(
            MediaMetadata
                .Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .build(),
        ).build()
