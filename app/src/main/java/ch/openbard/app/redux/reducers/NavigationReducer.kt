package ch.openbard.app.redux.reducers

import ch.openbard.app.redux.AppState
import ch.openbard.app.ui.navigation.BackStackEntry
import ch.smoca.redux.Action
import ch.smoca.redux.Reducer

class NavigationReducer : Reducer<AppState> {
    sealed class NavigationAction : Action {
        data class SelectDestination(
            val destination: BackStackEntry,
        ) : NavigationAction()

        data class OpenArtist(
            val artist: String,
        ) : NavigationAction()

        data object PopBackStack : NavigationAction()
    }

    override fun reduce(
        action: Action,
        state: AppState,
    ): AppState =
        when (action) {
            is NavigationAction.SelectDestination -> selectDestination(state, action.destination)
            is NavigationAction.OpenArtist -> openArtist(state, action.artist)
            NavigationAction.PopBackStack -> popBackStack(state)
            else -> state
        }

    private fun selectDestination(
        state: AppState,
        destination: BackStackEntry,
    ): AppState {
        val destinationStack =
            when (destination) {
                BackStackEntry.Home -> {
                    listOf(BackStackEntry.Home)
                }

                BackStackEntry.Songs -> {
                    listOf(BackStackEntry.Home, BackStackEntry.Songs)
                }

                BackStackEntry.Artists -> {
                    listOf(BackStackEntry.Home, BackStackEntry.Artists)
                }

                BackStackEntry.Settings -> {
                    listOf(BackStackEntry.Home, BackStackEntry.Settings)
                }

                BackStackEntry.Stats -> {
                    listOf(BackStackEntry.Home, BackStackEntry.Stats)
                }

                is BackStackEntry.ArtistDetail -> {
                    listOf(BackStackEntry.Home, BackStackEntry.Artists, destination)
                }
            }
        return state.withBackStack(destinationStack)
    }

    private fun openArtist(
        state: AppState,
        artist: String,
    ): AppState {
        val detail = BackStackEntry.ArtistDetail(artist)
        val backStack = state.navigation.backStack
        val destinationStack =
            if (backStack.lastOrNull() is BackStackEntry.ArtistDetail) {
                backStack.dropLast(1) + detail
            } else {
                listOf(BackStackEntry.Home, BackStackEntry.Artists, detail)
            }
        return state.withBackStack(destinationStack)
    }

    private fun popBackStack(state: AppState): AppState {
        val backStack = state.navigation.backStack
        return if (backStack.size <= 1) {
            state
        } else {
            state.withBackStack(backStack.dropLast(1))
        }
    }

    private fun AppState.withBackStack(backStack: List<BackStackEntry>): AppState =
        if (navigation.backStack == backStack) {
            this
        } else {
            copy(navigation = navigation.copy(backStack = backStack))
        }
}
