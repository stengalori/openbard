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
import ch.openbard.app.player.PlaybackPreferences
import ch.openbard.app.player.PlaybackService
import ch.openbard.app.player.QueueEditor
import ch.openbard.app.player.QueueLoader
import ch.openbard.app.redux.AppState
import ch.smoca.redux.Action
import ch.smoca.redux.sagas.Saga
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Suppress("TooManyFunctions")
class PlayerSaga(
    context: Context,
    private val playbackPreferences: PlaybackPreferences,
) : Saga<AppState>(),
    Player.Listener {
    sealed class PlayerAction : Action {
        data class PlaySongs(
            val songIds: List<Long>,
            val startSongId: Long,
        ) : PlayerAction()

        data class PlayAllSongs(
            val songIds: List<Long>,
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

        data class MoveQueueItem(
            val fromIndex: Int,
            val toIndex: Int,
        ) : PlayerAction()

        data class SetShuffleOrder(
            val order: List<Int>,
        ) : PlayerAction()

        data class RemoveQueueItem(
            val playlistIndex: Int,
        ) : PlayerAction()

        data class PlayQueueItem(
            val playlistIndex: Int,
        ) : PlayerAction()

        data object Stop : PlayerAction()

        data object Release : PlayerAction()
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val queueEditor = QueueEditor()
    private val queueLoader = QueueLoader(queueEditor)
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
                        mediaController.shuffleModeEnabled = playbackPreferences.shuffleEnabled
                        mediaController.repeatMode = playbackPreferences.repeatMode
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
        val queueCommand = action.toQueueCommand(queueEditor)
        if (queueCommand != null) {
            withController(queueCommand)
            return
        }

        when (action) {
            is PlayerAction.PlaySongs ->
                withController { controller ->
                    queueLoader.playSongs(
                        controller = controller,
                        songIds = action.songIds,
                        startSongId = action.startSongId,
                        songs = newState.songs,
                    )
                }
            is PlayerAction.PlayAllSongs ->
                withController { controller ->
                    queueLoader.playAllSongs(
                        controller = controller,
                        songIds = action.songIds,
                        songs = newState.songs,
                    )
                }
            PlayerAction.TogglePlayPause ->
                withController { controller ->
                    if (controller.isPlaying) controller.pause() else controller.play()
                }

            is PlayerAction.SeekTo -> withController { it.seekTo(action.whereTo) }
            PlayerAction.SeekToNext -> withController { it.seekToNextMediaItem() }
            PlayerAction.SeekToPrevious -> withController { it.seekToPreviousMediaItem() }
            is PlayerAction.SetShuffleMode -> {
                playbackPreferences.shuffleEnabled = action.enabled
                withController { it.shuffleModeEnabled = action.enabled }
            }

            PlayerAction.CycleRepeatMode ->
                withController { controller ->
                    val nextMode = nextRepeatMode(controller.repeatMode)
                    playbackPreferences.repeatMode = nextMode
                    controller.repeatMode = nextMode
                }

            PlayerAction.Stop -> stop()
            PlayerAction.Release -> release()
            else -> Unit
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

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        playbackPreferences.shuffleEnabled = shuffleModeEnabled
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        playbackPreferences.repeatMode = repeatMode
    }

    override fun onPlayerError(error: PlaybackException) {
        Log.e(TAG, "Playback error", error)
    }

    companion object {
        private const val TAG = "PlayerSaga"
    }
}
