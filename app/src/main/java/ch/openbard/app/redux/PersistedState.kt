package ch.openbard.app.redux

import ch.openbard.app.model.ListenStats
import ch.openbard.app.model.Song
import kotlinx.serialization.Serializable

const val STATE_SCHEMA_VERSION = 1

@Serializable
data class PersistedState(
    val schemaVersion: Int = STATE_SCHEMA_VERSION,
    val songs: Map<String, Song> = emptyMap(),
    val favourites: Set<String> = emptySet(),
    val lastScannedAt: Long = 0,
    val stats: ListenStats = ListenStats(),
)

fun AppState.toPersisted(): PersistedState =
    PersistedState(
        songs = songs,
        favourites = favourites,
        lastScannedAt = lastScannedAt,
        stats = stats,
    )

fun PersistedState.toAppState(): AppState =
    AppState(
        songs = songs,
        favourites = favourites,
        lastScannedAt = lastScannedAt,
        stats = stats,
    )
