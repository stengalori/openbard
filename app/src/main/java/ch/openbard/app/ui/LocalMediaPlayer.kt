package ch.openbard.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.media3.common.Player

/**
 * The playback session backing the UI, provided by the host activity.
 *
 * Playback position is intentionally *not* mirrored through the Redux state: composables read the
 * media clock straight from this player. It is `null` until the [androidx.media3.session.MediaController]
 * finishes connecting, which keeps every composable and preview renderable in isolation.
 */
val LocalMediaPlayer = staticCompositionLocalOf<Player?> { null }
