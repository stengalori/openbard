package ch.openbard.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import ch.openbard.app.stats.StatsRepository

val LocalStatsRepository =
    staticCompositionLocalOf { StatsRepository.system() }
