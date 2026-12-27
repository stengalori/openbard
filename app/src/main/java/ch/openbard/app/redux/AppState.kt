package ch.openbard.app.redux

import androidx.compose.runtime.Immutable
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import ch.openbard.app.ui.navigation.BackStackEntry
import ch.smoca.redux.State
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Immutable
@Serializable
data class AppState(
    val songs: Map<Long, Song> = emptyMap(),
    val favourites: Set<String> = emptySet(),
    val lastScannedAt: Long = 0,
    val stats: ListenStats = ListenStats(),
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

@Immutable
@Serializable
data class ListenStats(
    val listens: List<ListenRecord> = emptyList(),
)

@Immutable
@Serializable
data class ListenRecord(
    @SerialName("source_url")
    val sourceUrl: String = "",
    val title: String,
    val artist: String,
    val album: String? = null,
    @SerialName("album_id")
    val albumId: Long = 0L,
    @SerialName("duration_ms")
    val durationMs: Long,
    @SerialName("listened_at")
    val listenedAt: Long,
)

@Immutable
data class Permissions(
    val canReadMediaAudio: Boolean = false,
)
