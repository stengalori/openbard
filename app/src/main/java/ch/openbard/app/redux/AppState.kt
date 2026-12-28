package ch.openbard.app.redux

import androidx.compose.runtime.Immutable
import ch.openbard.app.model.ListenStats
import ch.openbard.app.model.Song
import ch.openbard.app.ui.navigation.BackStackEntry
import ch.smoca.redux.State
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Immutable
@Serializable
data class AppState(
    val songs: Map<String, Song> = emptyMap(),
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
data class Permissions(
    val canReadMediaAudio: Boolean = false,
    @Transient
    val hasRequestedReadMediaAudio: Boolean = false,
) {
    val canRequestReadMediaAudio: Boolean
        get() = !hasRequestedReadMediaAudio
}
