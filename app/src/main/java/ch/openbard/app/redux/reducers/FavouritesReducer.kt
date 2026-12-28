package ch.openbard.app.redux.reducers

import ch.openbard.app.persistence.PersistTrigger
import ch.openbard.app.redux.AppState
import ch.smoca.redux.Action
import ch.smoca.redux.Reducer

class FavouritesReducer : Reducer<AppState> {
    sealed interface FavouritesAction : Action {
        data class AddToFavourites(
            val songUrl: String,
        ) : FavouritesAction,
            PersistTrigger

        data class RemoveFromFavourites(
            val songUrl: String,
        ) : FavouritesAction,
            PersistTrigger
    }

    override fun reduce(
        action: Action,
        state: AppState,
    ): AppState =
        when (action) {
            is FavouritesAction.AddToFavourites -> {
                if (action.songUrl in state.favourites) {
                    state
                } else {
                    state.copy(favourites = state.favourites + action.songUrl)
                }
            }

            is FavouritesAction.RemoveFromFavourites -> {
                if (action.songUrl in state.favourites) {
                    state.copy(favourites = state.favourites - action.songUrl)
                } else {
                    state
                }
            }

            else -> {
                state
            }
        }
}
