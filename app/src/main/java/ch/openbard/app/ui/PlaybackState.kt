package ch.openbard.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player

/**
 * The media id of the item [LocalMediaPlayer] is currently on, as observable Compose state.
 *
 * This replaces the old `AppState.Player.currentlyPlayingSongId`. The player is the single source
 * of truth for "what is playing", so auto-advance, track changes and queue clears all propagate to
 * the UI without anyone mirroring them into the store.
 */
@Composable
fun rememberCurrentMediaItemId(): Long? {
    val player = LocalMediaPlayer.current
    var mediaId by remember(player) { mutableStateOf(player?.currentMediaItem?.mediaId) }

    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onMediaItemTransition(
                    mediaItem: MediaItem?,
                    reason: Int,
                ) {
                    mediaId = mediaItem?.mediaId
                }
            }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }

    return mediaId?.toLongOrNull()
}
