package ch.openbard.app.redux

import androidx.compose.runtime.Immutable
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import ch.openbard.app.ui.navigation.BackStackEntry
import ch.smoca.redux.State
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * Durable application state.
 *
 * Transient playback state deliberately does **not** live here. The `MediaController` exposed
 * through `LocalMediaPlayer` is the single source of truth for what is playing, its transport
 * state and its progress. Mirroring any of that into Redux only produced two answers to one
 * question.
 */
@Immutable
@Serializable
data class AppState(
    val songs: Map<Long, Song> = emptyMap(),
    val favourites: Set<Long> = emptySet(),
    val lastScannedAt: Long = 0,
    @Transient
    val navigation: AppNavigation = AppNavigation(),
    @Transient
    val permissions: Permissions = Permissions(),
) : State {
    companion object {
        const val FILE_NAME = "state.json"
    }
}

data class AppNavigation(
    val backStack: List<BackStackEntry> = listOf(BackStackEntry.Home),
) {
    val currentBackStackEntry get() = backStack.lastOrNull()
}

@Immutable
@Serializable
data class Song(
    val title: String,
    val artist: String,
    val sourceUrl: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val duration: Long? = null,
    val albumArtist: String? = null,
    val composer: String? = null,
    val genre: String? = null,
    val year: Int? = null,
    val trackNumber: Int? = null,
    val totalTracks: Int? = null,
)

fun Map.Entry<Long, Song>.toMediaItem(): MediaItem =
    MediaItem
        .Builder()
        .setUri(value.sourceUrl)
        .setMediaId(key.toString())
        .setMediaMetadata(
            MediaMetadata
                .Builder()
                .setTitle(value.title)
                .setArtist(value.artist)
                .setAlbumTitle(value.album)
                .setArtworkUri(value.artworkUrl?.toUri())
                .build(),
        ).build()

@Immutable
data class Permissions(
    val canReadMediaAudio: Boolean = false,
)
