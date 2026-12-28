package ch.openbard.app.redux.reducers

import ch.openbard.app.model.Song
import ch.openbard.app.persistence.PersistTrigger
import ch.openbard.app.redux.AppState
import ch.smoca.redux.Action
import ch.smoca.redux.Reducer

class SongsReducer : Reducer<AppState> {
    sealed interface SongsAction : Action {
        data class UpdateSongs(
            val songs: Map<String, Song>,
            val validUrls: Set<String>,
        ) : SongsAction

        data class UpdateLastScan(
            val lastScannedAt: Long,
        ) : SongsAction,
            PersistTrigger
    }

    override fun reduce(
        action: Action,
        state: AppState,
    ): AppState =
        when (action) {
            is SongsAction.UpdateLastScan -> {
                state.copy(lastScannedAt = action.lastScannedAt)
            }

            is SongsAction.UpdateSongs -> {
                state.copy(
                    songs =
                        (state.songs + action.songs).filterKeys { it in action.validUrls },
                )
            }

            else -> {
                state
            }
        }
}
