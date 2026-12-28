package ch.openbard.app.ui.screens

import ch.openbard.app.model.Song
import ch.openbard.app.redux.AppState

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    data class PermissionRequired(
        val canRequestPermission: Boolean,
    ) : LibraryUiState

    data object Empty : LibraryUiState

    data class Ready(
        val songs: Map<String, Song>,
    ) : LibraryUiState
}

internal fun AppState.toLibraryUiState(): LibraryUiState =
    when {
        songs.isNotEmpty() -> {
            LibraryUiState.Ready(songs)
        }

        !permissions.canReadMediaAudio -> {
            LibraryUiState.PermissionRequired(
                canRequestPermission = permissions.canRequestReadMediaAudio,
            )
        }

        lastScannedAt == 0L -> {
            LibraryUiState.Loading
        }

        else -> {
            LibraryUiState.Empty
        }
    }
