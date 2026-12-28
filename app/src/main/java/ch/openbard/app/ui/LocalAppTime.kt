package ch.openbard.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import ch.openbard.app.time.AppTime

val LocalAppTime = staticCompositionLocalOf { AppTime() }
