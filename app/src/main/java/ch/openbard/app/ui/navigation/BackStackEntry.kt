package ch.openbard.app.ui.navigation

import androidx.navigation3.runtime.NavKey

sealed class BackStackEntry : NavKey {
    data object Home : BackStackEntry()

    data object Songs : BackStackEntry()

    data object Artists : BackStackEntry()

    data class ArtistDetail(
        val artist: String,
    ) : BackStackEntry()

    data object Settings : BackStackEntry()

    data object Stats : BackStackEntry()
}

val BackStackEntry.isTopLevel: Boolean
    get() = this !is BackStackEntry.ArtistDetail && this != BackStackEntry.Stats
