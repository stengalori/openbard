package ch.openbard.app.ui

import androidx.compose.runtime.Composable
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.state.rememberCurrentMediaItemState
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.Song

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun rememberCurrentMediaItemId(): String? {
    val state = rememberCurrentMediaItemState(LocalMediaPlayer.current)
    return state.mediaItem?.mediaId
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun rememberCurrentSong(state: AppState): Song? {
    val sourceUrl = rememberCurrentMediaItemId() ?: return null
    return state.songs.values.firstOrNull { it.sourceUrl == sourceUrl }
}
