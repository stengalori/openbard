package ch.openbard.app

import android.app.Application
import android.util.Log
import ch.openbard.app.player.PlaybackPreferences
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.middlewares.LoggerMiddleware
import ch.openbard.app.redux.observers.StatePersistenceObserver
import ch.openbard.app.redux.reducers.FavouritesReducer
import ch.openbard.app.redux.reducers.NavigationReducer
import ch.openbard.app.redux.reducers.PermissionsReducer
import ch.openbard.app.redux.reducers.SongsReducer
import ch.openbard.app.redux.reducers.StatsReducer
import ch.openbard.app.redux.sagas.PlayerSaga
import ch.openbard.app.redux.sagas.SongsFinderSaga
import ch.smoca.redux.Store
import ch.smoca.redux.stateobservers.StateObserverMiddleware
import java.io.File

class MainApplication : Application() {
    internal lateinit var store: Store<AppState>
    internal lateinit var playerSaga: PlayerSaga

    override fun onCreate() {
        super.onCreate()
        playerSaga = PlayerSaga(this, PlaybackPreferences(this))
        store =
            Store(
                initialState = loadState(),
                reducers =
                    listOf(
                        NavigationReducer(),
                        SongsReducer(),
                        PermissionsReducer(),
                        FavouritesReducer(),
                        StatsReducer(),
                    ),
                sagas =
                    listOf(
                        SongsFinderSaga(this),
                        playerSaga,
                    ),
                middlewares =
                    listOf(
                        LoggerMiddleware(),
                        StateObserverMiddleware(
                            listOf(
                                StatePersistenceObserver(File(filesDir, AppState.FILE_NAME)),
                            ),
                        ),
                    ),
            )
    }

    private fun loadState(): AppState {
        val file = File(filesDir, AppState.FILE_NAME)
        if (!file.exists()) return AppState()

        return try {
            file.bufferedReader().use {
                StatePersistenceObserver.json.decodeFromString<AppState>(it.readText())
            }
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Could not decode state file", e)
            file.delete()
            AppState()
        }
    }

    companion object {
        private const val TAG = "Redux"
    }
}
