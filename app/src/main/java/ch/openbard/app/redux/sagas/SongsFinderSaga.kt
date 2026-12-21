package ch.openbard.app.redux.sagas

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import ch.openbard.app.player.MediaStoreQuery
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.reducers.SongsReducer
import ch.smoca.redux.Action
import ch.smoca.redux.sagas.Saga

class SongsFinderSaga(
    private val context: Context,
) : Saga<AppState>() {
    sealed class SongsFinderAction : Action {
        object Query : SongsFinderAction()
    }

    private val contentObserver =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                super.onChange(selfChange)
                dispatch(SongsFinderAction.Query)
            }
        }

    override suspend fun onAction(
        action: Action,
        oldState: AppState,
        newState: AppState,
    ) {
        if (action !is SongsFinderAction) return

        when (action) {
            SongsFinderAction.Query -> {
                val mediaStoreQuery = MediaStoreQuery(newState.lastScannedAt)
                mediaStoreQuery.registerObserver(context, contentObserver)
                val newSongs = mediaStoreQuery.query(context)
                val validIds = mediaStoreQuery.queryIds(context)
                dispatch(SongsReducer.SongsAction.UpdateLastScan(System.currentTimeMillis()))
                dispatch(
                    SongsReducer.SongsAction.UpdateSongs(
                        songs = newSongs,
                        validIds = validIds,
                    ),
                )
            }
        }
    }
}
