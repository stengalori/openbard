package ch.openbard.app.ui.screens

import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.Song

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    data object PermissionRequired : LibraryUiState

    data object Empty : LibraryUiState

    data class Ready(
        val songs: Map<Long, Song>,
    ) : LibraryUiState
}

internal fun AppState.toLibraryUiState(): LibraryUiState =
    when {
        songs.isNotEmpty() -> LibraryUiState.Ready(songs)
        !permissions.canReadMediaAudio -> LibraryUiState.PermissionRequired
        lastScannedAt == 0L -> LibraryUiState.Loading
        else -> LibraryUiState.Empty
    }
