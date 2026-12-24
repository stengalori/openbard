package ch.openbard.app.ui

import androidx.compose.runtime.Composable
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.state.rememberCurrentMediaItemState

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun rememberCurrentMediaItemId(): Long? {
    val state = rememberCurrentMediaItemState(LocalMediaPlayer.current)
    return state.mediaItem?.mediaId?.toLongOrNull()
}
