package ch.openbard.app.redux.reducers

import ch.openbard.app.redux.AppState
import ch.smoca.redux.Action
import ch.smoca.redux.Reducer

class FavouritesReducer : Reducer<AppState> {
    sealed class FavouritesAction : Action {
        data class AddToFavourites(
            val songId: Long,
        ) : FavouritesAction()

        data class RemoveFromFavourites(
            val songId: Long,
        ) : FavouritesAction()
    }

    override fun reduce(
        action: Action,
        state: AppState,
    ): AppState =
        when (action) {
            is FavouritesAction.AddToFavourites ->
                if (action.songId in state.favourites) {
                    state
                } else {
                    state.copy(favourites = state.favourites + action.songId)
                }

            is FavouritesAction.RemoveFromFavourites ->
                if (action.songId in state.favourites) {
                    state.copy(favourites = state.favourites - action.songId)
                } else {
                    state
                }

            else -> state
        }
}
