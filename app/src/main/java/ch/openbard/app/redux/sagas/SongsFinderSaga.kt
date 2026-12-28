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
    sealed interface SongsFinderAction : Action {
        data object Query : SongsFinderAction
    }

    private val contentObserver =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                super.onChange(selfChange)
                dispatch(SongsFinderAction.Query)
            }
        }

    init {
        MediaStoreQuery.registerObserver(context, contentObserver)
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
                val newSongs = mediaStoreQuery.query(context)
                val validUrls = mediaStoreQuery.queryUrls(context)
                if (newSongs == null || validUrls == null) return
                dispatch(
                    SongsReducer.SongsAction.UpdateSongs(
                        songs = newSongs,
                        validUrls = validUrls,
                    ),
                )
                dispatch(
                    SongsReducer.SongsAction.UpdateLastScan(System.currentTimeMillis()),
                )
            }
        }
    }
}
