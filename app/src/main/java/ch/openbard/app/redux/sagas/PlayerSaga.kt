package ch.openbard.app.redux.sagas

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import ch.openbard.app.player.PlaybackService
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.Song
import ch.openbard.app.redux.toMediaItem
import ch.smoca.redux.Action
import ch.smoca.redux.sagas.Saga
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.Exception

@Suppress("TooManyFunctions")
class PlayerSaga(
    context: Context,
) : Saga<AppState>(),
    Player.Listener {
    /**
     * Transport commands. Playback *state* is never published back into the store - the UI reads it
     * from [player].
     */
    sealed class PlayerAction : Action {
        data class PlaySong(
            val songId: Long,
        ) : PlayerAction()

        data object TogglePlayPause : PlayerAction()

        data class SeekTo(
            val whereTo: Long,
        ) : PlayerAction()

        data object SeekToNext : PlayerAction()

        data object SeekToPrevious : PlayerAction()

        data class SetShuffleMode(
            val enabled: Boolean,
        ) : PlayerAction()

        data object CycleRepeatMode : PlayerAction()

        data object Stop : PlayerAction()

        data object Release : PlayerAction()
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var controller: MediaController

    private val mutablePlayer = MutableStateFlow<Player?>(null)

    /**
     * The session backing playback, exposed so composables can read the media clock directly
     * instead of mirroring playback state through the Redux state.
     */
    val player: StateFlow<Player?> = mutablePlayer.asStateFlow()

    init {
        val playbackService = Intent(context, PlaybackService::class.java)
        val playbackComponent = ComponentName(context, PlaybackService::class.java)
        context.startService(playbackService)

        val sessionToken = SessionToken(context, playbackComponent)
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener(
            {
                controller = controllerFuture.get()
                controller.addListener(this)
                mutablePlayer.value = controller
            },
            MoreExecutors.directExecutor(),
        )
    }

    override suspend fun onAction(
        action: Action,
        oldState: AppState,
        newState: AppState,
    ) {
        when (action) {
            is PlayerAction.PlaySong -> playSong(action.songId, newState.songs)
            PlayerAction.TogglePlayPause ->
                executeSafely {
                    if (controller.isPlaying) controller.pause() else controller.play()
                }

            is PlayerAction.SeekTo -> executeSafely { controller.seekTo(action.whereTo) }
            PlayerAction.SeekToNext -> executeSafely { controller.seekToNextMediaItem() }
            PlayerAction.SeekToPrevious -> executeSafely { controller.seekToPreviousMediaItem() }
            is PlayerAction.SetShuffleMode ->
                executeSafely { controller.shuffleModeEnabled = action.enabled }

            PlayerAction.CycleRepeatMode ->
                executeSafely { controller.repeatMode = nextRepeatMode(controller.repeatMode) }

            PlayerAction.Stop -> stop()
            PlayerAction.Release -> release()
            else -> Unit
        }
    }

    /**
     * Loads the library as the queue, starting at [songId].
     *
     * The intent travels in the action instead of being read back out of the store, so the reducer
     * no longer has to keep a "currently playing" pointer around for the saga's benefit.
     */
    private fun playSong(
        songId: Long,
        songs: Map<Long, Song>,
    ) {
        val entries = songs.entries.toList()
        val startIndex = entries.indexOfFirst { it.key == songId }
        if (startIndex < 0) return

        executeSafely {
            controller.setMediaItems(entries.map { it.toMediaItem() }, startIndex, 0)
            controller.setAudioAttributes(
                AudioAttributes
                    .Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                false,
            )
            controller.playbackParameters = PlaybackParameters(1.0f, 1.0f)
            controller.prepare()
            controller.play()
        }
    }

    /** OFF -> ONE -> ALL -> OFF, matching media3's `RepeatButtonState` default sequence. */
    private fun nextRepeatMode(current: Int): Int =
        when (current) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }

    @Suppress("TooGenericExceptionCaught")
    private fun executeSafely(block: () -> Unit) {
        try {
            mainHandler.post {
                block()
            }
        } catch (e: Exception) {
            Log.e("${javaClass.simpleName}", "${e.message}")
        }
    }

    private fun stop() {
        executeSafely {
            controller.stop()
            controller.clearMediaItems()
        }
    }

    private fun release() {
        stop()
        mainHandler.post {
            controller.removeListener(this)
            controller.release()
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        Log.e("${javaClass.simpleName}", "${error.message}")
        mainHandler.post {
            controller.release()
        }
    }
}
