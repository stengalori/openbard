package ch.openbard.app.player

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import ch.openbard.app.widget.WidgetCommand
import ch.openbard.app.widget.WidgetUpdater
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private val widgetListener =
        object : Player.Listener {
            override fun onEvents(
                player: Player,
                events: Player.Events,
            ) {
                publishWidget(player)
            }
        }

    override fun onCreate() {
        super.onCreate()
        val audioAttributes =
            AudioAttributes
                .Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
        val exoPlayer =
            ExoPlayer
                .Builder(this)
                .setAudioAttributes(audioAttributes, true)
                .build()
        exoPlayer.setWakeMode(C.WAKE_MODE_LOCAL)
        exoPlayer.addListener(widgetListener)
        player = exoPlayer

        mediaSession =
            MediaSession
                .Builder(this, exoPlayer)
                .setCallback(PlaybackSessionCallback(exoPlayer))
                .build()
        publishWidget(exoPlayer)
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        if (intent?.action == ACTION_WIDGET_COMMAND) {
            performWidgetCommand(intent.getStringExtra(EXTRA_WIDGET_COMMAND))
            return START_NOT_STICKY
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun performWidgetCommand(action: String?) {
        val command = WidgetCommand.entries.firstOrNull { it.action == action } ?: return
        val activePlayer = player?.takeIf { it.currentMediaItem != null } ?: return
        when (command) {
            WidgetCommand.Previous -> {
                activePlayer.seekToPreviousMediaItem()
            }

            WidgetCommand.Toggle -> {
                if (activePlayer.isPlaying) {
                    activePlayer.pause()
                } else {
                    activePlayer.play()
                }
            }

            WidgetCommand.Next -> {
                activePlayer.seekToNextMediaItem()
            }
        }
        publishWidget(activePlayer)
    }

    private fun publishWidget(activePlayer: Player) {
        WidgetUpdater.updateAll(
            applicationContext,
            WidgetUpdater.snapshotOf(applicationContext, activePlayer),
        )
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val activePlayer = mediaSession?.player
        val idle = activePlayer == null || !activePlayer.playWhenReady
        if (idle || activePlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        player?.removeListener(widgetListener)
        player = null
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
                        .add(REORDER_SHUFFLE_ORDER_COMMAND)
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
                if (customCommand.customAction != REORDER_SHUFFLE_ORDER_ACTION) {
                    SessionResult(SessionError.ERROR_NOT_SUPPORTED)
                } else {
                    reorderShuffleOrder(args)
                }
            return Futures.immediateFuture(result)
        }

        private fun reorderShuffleOrder(args: Bundle): SessionResult {
            val fromIndex = args.getInt(EXTRA_FROM_INDEX, -1)
            val toIndex = args.getInt(EXTRA_TO_INDEX, -1)
            val reordered =
                player.activeQueueOrder().moveEntry(fromIndex, toIndex)
                    ?: return SessionResult(SessionError.ERROR_INVALID_STATE)

            if (reordered != player.activeQueueOrder()) {
                player.shuffleOrder = ShuffleOrder.DefaultShuffleOrder(reordered.toIntArray(), 0L)
            }
            return SessionResult(SessionResult.RESULT_SUCCESS)
        }
    }

    companion object {
        const val ACTION_WIDGET_COMMAND = "ch.openbard.app.widget.COMMAND"
        const val EXTRA_WIDGET_COMMAND = "widget_command"
        const val EXTRA_FROM_INDEX = "from_index"
        const val EXTRA_TO_INDEX = "to_index"

        val COMPONENT_NAME: ComponentName =
            ComponentName("ch.openbard.app", PlaybackService::class.java.name)

        private const val REORDER_SHUFFLE_ORDER_ACTION = "ch.openbard.app.REORDER_SHUFFLE_ORDER"

        val REORDER_SHUFFLE_ORDER_COMMAND =
            SessionCommand(REORDER_SHUFFLE_ORDER_ACTION, Bundle.EMPTY)
    }
}
