package ch.openbard.app.redux.sagas

import androidx.media3.session.MediaController
import ch.openbard.app.player.QueueEditor
import ch.smoca.redux.Action

internal fun Action.toQueueCommand(queueEditor: QueueEditor): ((MediaController) -> Unit)? =
    when (this) {
        is PlayerSaga.PlayerAction.MoveQueueItem -> { controller ->
            queueEditor.move(controller, fromIndex, toIndex)
        }
        is PlayerSaga.PlayerAction.SetShuffleOrder -> { controller ->
            queueEditor.setShuffleOrder(controller, order)
        }
        is PlayerSaga.PlayerAction.RemoveQueueItem -> { controller ->
            queueEditor.remove(controller, playlistIndex)
        }
        is PlayerSaga.PlayerAction.PlayQueueItem -> { controller ->
            queueEditor.play(controller, playlistIndex)
        }
        else -> null
    }
