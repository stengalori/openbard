package ch.openbard.app

import android.app.Application
import android.util.Log
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.middlewares.LoggerMiddleware
import ch.openbard.app.redux.observers.StatePersistenceObserver
import ch.openbard.app.redux.reducers.FavouritesReducer
import ch.openbard.app.redux.reducers.NavigationReducer
import ch.openbard.app.redux.reducers.PermissionsReducer
import ch.openbard.app.redux.reducers.SongsReducer
import ch.openbard.app.redux.sagas.PlayerSaga
import ch.openbard.app.redux.sagas.SongsFinderSaga
import ch.smoca.redux.Store
import ch.smoca.redux.stateobservers.StateObserverMiddleware
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File

class MainApplication : Application() {
    lateinit var store: Store<AppState>
    lateinit var playerSaga: PlayerSaga

    override fun onCreate() {
        super.onCreate()
        playerSaga = PlayerSaga(this)
        store =
            Store(
                initialState = loadState(),
                reducers =
                    listOf(
                        NavigationReducer(),
                        SongsReducer(),
                        PermissionsReducer(),
                        FavouritesReducer(),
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
        return if (file.exists()) {
            file.bufferedReader().use {
                try {
                    Json.decodeFromString<AppState>(it.readText())
                } catch (e: SerializationException) {
                    Log.e("Redux", "Could not serialize state file: ${e.message}")
                    file.delete()
                    AppState()
                } catch (e: IllegalArgumentException) {
                    Log.e("Redux", "Could not serialize state file: ${e.message}")
                    file.delete()
                    AppState()
                }
            }
        } else {
            AppState()
        }
    }
}
