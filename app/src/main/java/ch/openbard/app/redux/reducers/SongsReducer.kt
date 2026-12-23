package ch.openbard.app.redux.reducers

import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.Song
import ch.smoca.redux.Action
import ch.smoca.redux.Reducer

class SongsReducer : Reducer<AppState> {
    sealed class SongsAction : Action {
        data class UpdateSongs(
            val songs: Map<Long, Song>,
            val validIds: Set<Long>,
        ) : SongsAction()

        data class UpdateLastScan(
            val lastScannedAt: Long,
        ) : SongsAction()
    }

    override fun reduce(
        action: Action,
        state: AppState,
    ): AppState =
        when (action) {
            is SongsAction.UpdateLastScan -> state.copy(lastScannedAt = action.lastScannedAt)
            is SongsAction.UpdateSongs ->
                state.copy(
                    songs =
                        (state.songs + action.songs).filterKeys { it in action.validIds },
                )

            else -> state
        }
}
