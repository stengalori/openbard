package ch.openbard.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.media3.common.Player

val LocalMediaPlayer = staticCompositionLocalOf<Player?> { null }

val LocalShuffleEnabled = staticCompositionLocalOf { false }
