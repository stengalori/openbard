package ch.openbard.app.player

import android.content.Intent
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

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
                .setCallback(PlaybackSessionCallback(player))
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

    private class PlaybackSessionCallback(
        private val player: ExoPlayer,
    ) : MediaSession.Callback {
        override fun onConnectAsync(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): ListenableFuture<MediaSession.ConnectionResult> {
            val sessionCommands =
                if (controller.isTrusted) {
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(SET_SHUFFLE_ORDER_COMMAND)
                } else {
                    MediaSession.ConnectionResult.DEFAULT_UNTRUSTED_SESSION_COMMANDS.buildUpon()
                }
            return Futures.immediateFuture(
                MediaSession.ConnectionResult
                    .AcceptedResultBuilder(session, controller)
                    .setAvailableSessionCommands(sessionCommands.build())
                    .build(),
            )
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            val result =
                if (customCommand.customAction != SET_SHUFFLE_ORDER_ACTION) {
                    SessionResult(SessionError.ERROR_NOT_SUPPORTED)
                } else {
                    val order = args.getIntArray(EXTRA_SHUFFLE_ORDER)
                    if (order == null || !isValidShuffleOrder(order, player.mediaItemCount)) {
                        SessionResult(SessionError.ERROR_INVALID_STATE)
                    } else {
                        player.setShuffleOrder(ShuffleOrder.DefaultShuffleOrder(order, 0L))
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }
                }
            return Futures.immediateFuture(result)
        }

        private fun isValidShuffleOrder(
            order: IntArray,
            size: Int,
        ): Boolean =
            order.size == size &&
                order.all { it in 0 until size } &&
                order.distinct().size == size
    }

    companion object {
        const val EXTRA_SHUFFLE_ORDER = "shuffle_order"

        private const val SET_SHUFFLE_ORDER_ACTION = "ch.openbard.app.SET_SHUFFLE_ORDER"

        val SET_SHUFFLE_ORDER_COMMAND =
            SessionCommand(SET_SHUFFLE_ORDER_ACTION, Bundle.EMPTY)
    }
}
