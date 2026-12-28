package ch.openbard.app

import android.app.Application
import ch.openbard.app.persistence.PersistenceMiddleware
import ch.openbard.app.persistence.StateStore
import ch.openbard.app.player.PlaybackPreferences
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.middlewares.LoggerMiddleware
import ch.openbard.app.redux.reducers.FavouritesReducer
import ch.openbard.app.redux.reducers.NavigationReducer
import ch.openbard.app.redux.reducers.PermissionsReducer
import ch.openbard.app.redux.reducers.SongsReducer
import ch.openbard.app.redux.reducers.StatsReducer
import ch.openbard.app.redux.sagas.PlayerSaga
import ch.openbard.app.redux.sagas.SongsFinderSaga
import ch.openbard.app.stats.StatsRepository
import ch.openbard.app.time.AppTime
import ch.smoca.redux.Store
import java.io.File

class MainApplication : Application() {
    internal lateinit var store: Store<AppState>
    internal lateinit var playerSaga: PlayerSaga
    internal lateinit var appTime: AppTime
    internal lateinit var statsRepository: StatsRepository

    override fun onCreate() {
        super.onCreate()
        appTime = AppTime()
        statsRepository = StatsRepository(appTime.zone)
        val stateStore = StateStore(File(filesDir, AppState.FILE_NAME))
        playerSaga = PlayerSaga(this, PlaybackPreferences(this))
        store =
            Store(
                initialState = stateStore.load(),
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
                        PersistenceMiddleware(stateStore),
                    ),
            )
    }
}
