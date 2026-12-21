package ch.openbard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.redux.AppState
import ch.openbard.app.redux.Song
import ch.openbard.app.redux.reducers.FavouritesReducer
import ch.openbard.app.redux.sagas.PlayerSaga
import ch.openbard.app.ui.adaptive.currentPosture
import ch.openbard.app.ui.adaptive.isCompactHeight
import ch.openbard.app.ui.adaptive.isCompactWidth
import ch.openbard.app.ui.adaptive.isExpandedWidth
import ch.openbard.app.ui.adaptive.isLeanbackEnabled
import ch.openbard.app.ui.adaptive.toWindowSizeClass
import ch.openbard.app.ui.composables.AlbumArt
import ch.openbard.app.ui.composables.MediaProgressBar
import ch.openbard.app.ui.composables.PlaybackControls
import ch.openbard.app.ui.composables.QueueControls
import ch.openbard.app.ui.composables.SongInfo
import ch.openbard.app.ui.rememberCurrentMediaItemId
import ch.openbard.app.ui.theme.OpenBardTheme
import ch.smoca.redux.Action

private val WideLayoutMaxWidth = 1000.dp
private val WideArtMaxSize = 480.dp
private val ControlsMinWidth = 350.dp
private val ControlsMaxWidth = 500.dp
private val StackedArtMaxSize = 480.dp
private val ScreenPadding = 16.dp
private val WidePadding = 24.dp
private val ContentSpacing = 16.dp
private val CompactSpacing = 12.dp

@Composable
fun MusicPlayer(
    state: AppState,
    dispatch: (Action) -> Unit = {},
    modifier: Modifier = Modifier,
    autoFocusPlayPause: Boolean = false,
) {
    val songId = rememberCurrentMediaItemId()
    val song = songId?.let { state.songs[it] }
    val isFavourite = songId != null && songId in state.favourites

    if (songId == null || song == null) {
        NothingPlaying(modifier)
        return
    }

    val callbacks =
        PlayerCallbacks(
            onPlayPause = { dispatch(PlayerSaga.PlayerAction.TogglePlayPause) },
            onSeek = { dispatch(PlayerSaga.PlayerAction.SeekTo(it)) },
            onNext = { dispatch(PlayerSaga.PlayerAction.SeekToNext) },
            onPrevious = { dispatch(PlayerSaga.PlayerAction.SeekToPrevious) },
            onShuffle = { dispatch(PlayerSaga.PlayerAction.SetShuffleMode(it)) },
            onCycleRepeat = { dispatch(PlayerSaga.PlayerAction.CycleRepeatMode) },
            onFavourite = { isFavouriteNow ->
                if (isFavouriteNow) {
                    dispatch(FavouritesReducer.FavouritesAction.AddToFavourites(songId))
                } else {
                    dispatch(FavouritesReducer.FavouritesAction.RemoveFromFavourites(songId))
                }
            },
        )

    val isLeanback = isLeanbackEnabled()
    val playPauseRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocusPlayPause, isLeanback) {
        if (autoFocusPlayPause && isLeanback) {
            playPauseRequester.requestFocus()
        }
    }

    val isTabletop = currentPosture().isTabletop

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.surface,
                        ),
                    ),
                ).focusGroup()
                .focusRestorer(fallback = playPauseRequester),
    ) {
        val sizeClass = DpSize(maxWidth, maxHeight).toWindowSizeClass()
        val isWide = sizeClass.isExpandedWidth && !isTabletop
        val isCompact = sizeClass.isCompactWidth || sizeClass.isCompactHeight

        if (isWide) {
            MusicPlayerWide(song, isFavourite, callbacks, playPauseRequester)
        } else {
            MusicPlayerStacked(
                song = song,
                isFavourite = isFavourite,
                callbacks = callbacks,
                playPauseFocusRequester = playPauseRequester,
                spacing = if (isCompact) CompactSpacing else ContentSpacing,
                contentPadding = if (isCompact) CompactSpacing else ScreenPadding,
            )
        }
    }
}

@Composable
private fun MusicPlayerWide(
    song: Song,
    isFavourite: Boolean,
    callbacks: PlayerCallbacks,
    playPauseFocusRequester: FocusRequester,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier =
                Modifier
                    .widthIn(max = WideLayoutMaxWidth)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(WidePadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                AlbumArt(
                    modifier =
                        Modifier
                            .widthIn(max = WideArtMaxSize)
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    uri = song.artworkUrl,
                    contentDescription = stringResource(R.string.album_art, song.title),
                )
            }

            Spacer(Modifier.width(WidePadding))

            Column(
                modifier =
                    Modifier
                        .widthIn(min = ControlsMinWidth, max = ControlsMaxWidth)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(ContentSpacing),
            ) {
                PlayerContent(song, isFavourite, callbacks, playPauseFocusRequester)
            }
        }
    }
}

@Composable
private fun MusicPlayerStacked(
    song: Song,
    isFavourite: Boolean,
    callbacks: PlayerCallbacks,
    playPauseFocusRequester: FocusRequester,
    spacing: Dp,
    contentPadding: Dp,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        AlbumArt(
            modifier =
                Modifier
                    .widthIn(max = StackedArtMaxSize)
                    .fillMaxWidth()
                    .aspectRatio(1f),
            uri = song.artworkUrl,
            contentDescription = stringResource(R.string.album_art, song.title),
        )

        PlayerContent(song, isFavourite, callbacks, playPauseFocusRequester)
    }
}

@Composable
private fun PlayerContent(
    song: Song,
    isFavourite: Boolean,
    callbacks: PlayerCallbacks,
    playPauseFocusRequester: FocusRequester,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentSpacing),
    ) {
        SongInfo(song.title, song.artist)

        MediaProgressBar(
            modifier = Modifier.fillMaxWidth(),
            onSeek = callbacks.onSeek,
        )

        PlaybackControls(
            onPlayPause = callbacks.onPlayPause,
            onNext = callbacks.onNext,
            onPrevious = callbacks.onPrevious,
            playPauseFocusRequester = playPauseFocusRequester,
        )

        QueueControls(
            isFavourite = isFavourite,
            onShuffle = callbacks.onShuffle,
            onCycleRepeat = callbacks.onCycleRepeat,
            onFavourite = callbacks.onFavourite,
        )
    }
}

@Composable
private fun NothingPlaying(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularWavyProgressIndicator()
    }
}

private data class PlayerCallbacks(
    val onPlayPause: () -> Unit,
    val onSeek: (Long) -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onShuffle: (Boolean) -> Unit,
    val onCycleRepeat: () -> Unit,
    val onFavourite: (Boolean) -> Unit,
)

private val PreviewSong =
    Song(
        title = "Test Song",
        artist = "Test Artist",
        sourceUrl = "http://example.com",
    )

private val PreviewCallbacks =
    PlayerCallbacks(
        onPlayPause = {},
        onSeek = {},
        onNext = {},
        onPrevious = {},
        onShuffle = {},
        onCycleRepeat = {},
        onFavourite = {},
    )

/**
 * The top-level screen needs a live `MediaController`, so in previews it renders its empty state.
 * The two layout previews below render the real content with a sample song instead.
 */
@Composable
@Preview(showSystemUi = true)
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
@Preview(name = "Compact", widthDp = 192, heightDp = 220)
private fun Preview() {
    OpenBardTheme {
        MusicPlayer(AppState())
    }
}

@Composable
@Preview(name = "Wide")
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
private fun WidePreview() {
    OpenBardTheme {
        MusicPlayerWide(
            song = PreviewSong,
            isFavourite = true,
            callbacks = PreviewCallbacks,
            playPauseFocusRequester = remember { FocusRequester() },
        )
    }
}

@Composable
@Preview(name = "Stacked")
@Preview(name = "Compact", widthDp = 192, heightDp = 220)
private fun StackedPreview() {
    OpenBardTheme {
        MusicPlayerStacked(
            song = PreviewSong,
            isFavourite = true,
            callbacks = PreviewCallbacks,
            playPauseFocusRequester = remember { FocusRequester() },
            spacing = CompactSpacing,
            contentPadding = CompactSpacing,
        )
    }
}
