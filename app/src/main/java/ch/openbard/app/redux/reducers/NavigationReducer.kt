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

        data object PopBackStack : NavigationAction()
    }

    override fun reduce(
        action: Action,
        state: AppState,
    ): AppState {
        val backStack = state.navigation.backStack

        return when (action) {
            is NavigationAction.SelectDestination -> {
                val destinationStack =
                    when (action.destination) {
                        BackStackEntry.Home -> listOf(BackStackEntry.Home)
                        BackStackEntry.Settings ->
                            listOf(BackStackEntry.Home, BackStackEntry.Settings)
                    }
                if (backStack == destinationStack) {
                    state
                } else {
                    state.copy(
                        navigation = state.navigation.copy(backStack = destinationStack),
                    )
                }
            }

            NavigationAction.PopBackStack ->
                if (backStack.size <= 1) {
                    state
                } else {
                    state.copy(
                        navigation = state.navigation.copy(backStack = backStack.dropLast(1)),
                    )
                }

            else -> state
        }
    }
}
