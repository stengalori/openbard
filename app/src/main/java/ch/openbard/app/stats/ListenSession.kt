package ch.openbard.app.stats

import androidx.media3.common.MediaItem
import androidx.media3.common.Player

internal class ListenSession {
    private var currentItem: MediaItem? = null
    private var pending: MediaItem? = null

    fun onMediaItemTransition(mediaItem: MediaItem?) {
        currentItem = mediaItem
    }

    fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        currentItem = newPosition.mediaItem
        pending =
            if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                oldPosition.mediaItem ?: currentItem
            } else {
                null
            }
    }

    fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_ENDED && pending == null) {
            pending = currentItem
        }
    }

    fun consume(): MediaItem? = pending.also { pending = null }
}
