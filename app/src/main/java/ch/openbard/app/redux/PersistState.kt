package ch.openbard.app.redux

import ch.openbard.app.persistence.PersistTrigger
import ch.smoca.redux.Action

data class PersistState(
    val reason: Reason = Reason.AppPause,
) : Action,
    PersistTrigger {
    enum class Reason {
        AppPause,
        FavouriteChanged,
        LibraryChanged,
        StatsChanged,
    }
}
