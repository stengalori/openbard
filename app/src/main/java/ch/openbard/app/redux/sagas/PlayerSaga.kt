package ch.openbard.app.redux.sagas

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import ch.openbard.app.player.PlaybackPreferences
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
        when (action) {
            is PlayerAction.PlaySongs ->
                playSongs(action.songIds, action.startSongId, newState.songs)
            is PlayerAction.PlayAllSongs -> playAllSongs(action.songIds, newState.songs)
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

    private fun playSongs(
        songIds: List<Long>,
        startSongId: Long,
        songs: Map<Long, Song>,
    ) {
        val queue = resolveQueue(songIds, songs)
        val startIndex = queue.indexOfFirst { (id, _) -> id == startSongId }
        if (startIndex < 0) return

        withController { controller ->
            val shuffleOrder =
                if (controller.shuffleModeEnabled) {
                    shuffleOrderStartingWith(queue.size, startIndex)
                } else {
                    null
                }
            replaceQueue(controller, queue, startIndex, shuffleOrder)
        }
    }

    private fun playAllSongs(
        songIds: List<Long>,
        songs: Map<Long, Song>,
    ) {
        val queue = resolveQueue(songIds, songs)
        if (queue.isEmpty()) return

        withController { controller ->
            if (controller.shuffleModeEnabled) {
                val shuffleOrder = queue.indices.shuffled()
                replaceQueue(
                    controller = controller,
                    queue = queue,
                    startIndex = shuffleOrder.first(),
                    shuffleOrder = shuffleOrder.toIntArray(),
                )
            } else {
                replaceQueue(controller, queue, startIndex = 0, shuffleOrder = null)
            }
        }
    }

    private fun resolveQueue(
        songIds: List<Long>,
        songs: Map<Long, Song>,
    ): List<Pair<Long, Song>> = songIds.mapNotNull { id -> songs[id]?.let { song -> id to song } }

    private fun shuffleOrderStartingWith(
        size: Int,
        startIndex: Int,
    ): IntArray {
        val remaining = (0 until size).filter { it != startIndex }.shuffled()
        return (listOf(startIndex) + remaining).toIntArray()
    }

    private fun replaceQueue(
        controller: MediaController,
        queue: List<Pair<Long, Song>>,
        startIndex: Int,
        shuffleOrder: IntArray?,
    ) {
        controller.setMediaItems(
            queue.map { (id, song) -> song.toMediaItem(id) },
            startIndex,
            0,
        )
        if (shuffleOrder != null) {
            val args =
                Bundle().apply {
                    putIntArray(PlaybackService.EXTRA_SHUFFLE_ORDER, shuffleOrder)
                }
            controller.sendCustomCommand(PlaybackService.SET_SHUFFLE_ORDER_COMMAND, args)
        }
        controller.prepare()
        controller.play()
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
