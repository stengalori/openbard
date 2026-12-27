package ch.openbard.app.player

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val audioAttributes =
            AudioAttributes
                .Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
        val player =
            ExoPlayer
                .Builder(this)
                .setAudioAttributes(audioAttributes, true)
                .build()
        player.setWakeMode(C.WAKE_MODE_LOCAL)

        mediaSession =
            MediaSession
                .Builder(this, player)
                .build()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.let { session ->
            session.release()
            session.player.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    override fun onGetSession(controller: MediaSession.ControllerInfo): MediaSession? = mediaSession
}
