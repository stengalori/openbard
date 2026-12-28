package ch.openbard.app.persistence

import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.PersistedState
import ch.openbard.app.redux.toPersisted
import ch.smoca.redux.Action
import ch.smoca.redux.Middleware
import ch.smoca.redux.Store
import java.util.concurrent.Executors

class PersistenceMiddleware(
    private val stateStore: StateStore,
) : Middleware<AppState> {
    private val executor = Executors.newSingleThreadExecutor()
    private var lastSaved: PersistedState? = null

    override fun process(
        action: Action,
        store: Store<AppState>,
        next: (Action) -> Unit,
    ) {
        next(action)
        if (action !is PersistTrigger) return
        val state = store.getState().toPersisted()
        executor.execute {
            if (state == lastSaved) return@execute
            if (stateStore.save(state)) {
                lastSaved = state
            }
        }
    }
}
