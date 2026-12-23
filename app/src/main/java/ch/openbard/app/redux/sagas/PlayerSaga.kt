package ch.openbard.app.redux.sagas

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.media3.common.PlaybackException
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

@Suppress("TooManyFunctions")
class PlayerSaga(
    context: Context,
) : Saga<AppState>(),
    Player.Listener {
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
    private var controller: MediaController? = null
    private val mutablePlayer = MutableStateFlow<Player?>(null)

    val player: StateFlow<Player?> = mutablePlayer.asStateFlow()

    init {
        val playbackService = Intent(context, PlaybackService::class.java)
        val playbackComponent = ComponentName(context, PlaybackService::class.java)
        context.startService(playbackService)

        val sessionToken = SessionToken(context, playbackComponent)
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener(
            {
                runCatching { controllerFuture.get() }
                    .onSuccess { mediaController ->
                        controller = mediaController
                        mediaController.addListener(this)
                        mutablePlayer.value = mediaController
                    }.onFailure { error ->
                        Log.e(TAG, "Could not connect to playback service", error)
                    }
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
                withController { controller ->
                    if (controller.isPlaying) controller.pause() else controller.play()
                }

            is PlayerAction.SeekTo -> withController { it.seekTo(action.whereTo) }
            PlayerAction.SeekToNext -> withController { it.seekToNextMediaItem() }
            PlayerAction.SeekToPrevious -> withController { it.seekToPreviousMediaItem() }
            is PlayerAction.SetShuffleMode ->
                withController { it.shuffleModeEnabled = action.enabled }

            PlayerAction.CycleRepeatMode ->
                withController { it.repeatMode = nextRepeatMode(it.repeatMode) }

            PlayerAction.Stop -> stop()
            PlayerAction.Release -> release()
            else -> Unit
        }
    }

    private fun playSong(
        songId: Long,
        songs: Map<Long, Song>,
    ) {
        val entries = songs.entries.toList()
        val startIndex = entries.indexOfFirst { it.key == songId }
        if (startIndex < 0) return

        withController { controller ->
            controller.setMediaItems(entries.map { it.toMediaItem() }, startIndex, 0)
            controller.prepare()
            controller.play()
        }
    }

    private fun nextRepeatMode(current: Int): Int =
        when (current) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }

    private fun withController(block: (MediaController) -> Unit) {
        val controller = controller ?: return
        mainHandler.post {
            try {
                block(controller)
            } catch (e: IllegalStateException) {
                Log.e(TAG, "Player command failed", e)
            }
        }
    }

    private fun stop() {
        withController { controller ->
            controller.stop()
            controller.clearMediaItems()
        }
    }

    private fun release() {
        stop()
        mainHandler.post {
            val activeController = controller ?: return@post
            activeController.removeListener(this)
            activeController.release()
            controller = null
            mutablePlayer.value = null
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        Log.e(TAG, "Playback error", error)
    }

    companion object {
        private const val TAG = "PlayerSaga"
    }
}
