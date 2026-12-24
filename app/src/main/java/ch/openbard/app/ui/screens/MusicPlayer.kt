package ch.openbard.app.ui.screens

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.painterResource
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
import ch.openbard.app.ui.adaptive.toWindowSizeClass
import ch.openbard.app.ui.composables.AlbumArt
import ch.openbard.app.ui.composables.BlurredArtworkBackdrop
import ch.openbard.app.ui.composables.EmptyStateShape
import ch.openbard.app.ui.composables.ExpressiveEmptyState
import ch.openbard.app.ui.composables.MediaProgressBar
import ch.openbard.app.ui.composables.PlaybackControls
import ch.openbard.app.ui.composables.QueueControls
import ch.openbard.app.ui.composables.SongInfo
import ch.openbard.app.ui.rememberCurrentMediaItemId
import ch.openbard.app.ui.theme.OpenBardTheme
import ch.smoca.redux.Action

private val WideLayoutMaxWidth = 1100.dp
private val WideArtMaxSize = 520.dp
private val ControlsMinWidth = 380.dp
private val ControlsMaxWidth = 520.dp
private val ScreenPadding = 16.dp
private val WidePadding = 32.dp
private val ContentSpacing = 16.dp
private val CompactSpacing = 12.dp
private val WideContentSpacing = 24.dp
private val StickyControlsPadding = 16.dp
private const val WIDE_TOP_WEIGHT = 1f
private const val PLAYER_ARTWORK_SIZE_PX = 512
private val MaxControlsCardWidth = 560.dp
private val CardPadding = 20.dp
private val CardSpacing = 20.dp
private val CardElevation = 2.dp
private val QueueButtonIconSpacing = 8.dp
private val QueueButtonHorizontalPadding = 20.dp
private val QueueButtonVerticalPadding = 12.dp

@Composable
fun MusicPlayer(
    state: AppState,
    dispatch: (Action) -> Unit = {},
    onOpenQueue: () -> Unit = {},
    modifier: Modifier = Modifier,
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
            onOpenQueue = onOpenQueue,
            onFavourite = { isFavouriteNow ->
                if (isFavouriteNow) {
                    dispatch(FavouritesReducer.FavouritesAction.AddToFavourites(songId))
                } else {
                    dispatch(FavouritesReducer.FavouritesAction.RemoveFromFavourites(songId))
                }
            },
        )

    val playPauseRequester = remember { FocusRequester() }
    val isTabletop = currentPosture().isTabletop

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .focusGroup()
                .focusRestorer(fallback = playPauseRequester),
    ) {
        BlurredArtworkBackdrop(
            uri = song.sourceUrl,
            albumId = song.albumId,
            modifier = Modifier.matchParentSize(),
        )

        BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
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
                    uri = song.sourceUrl,
                    albumId = song.albumId,
                    requestSizePx = PLAYER_ARTWORK_SIZE_PX,
                    contentDescription = stringResource(R.string.album_art, song.title),
                )
            }

            Spacer(Modifier.width(WidePadding))

            Column(
                modifier =
                    Modifier
                        .widthIn(min = ControlsMinWidth, max = ControlsMaxWidth)
                        .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier =
                        Modifier
                            .weight(WIDE_TOP_WEIGHT)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement =
                        Arrangement.spacedBy(
                            WideContentSpacing,
                            Alignment.CenterVertically,
                        ),
                ) {
                    SongInfo(
                        title = song.title,
                        artist = song.artist,
                        titleStyle = MaterialTheme.typography.headlineLargeEmphasized,
                        artistStyle = MaterialTheme.typography.titleMedium,
                    )
                }

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = StickyControlsPadding),
                    verticalArrangement = Arrangement.spacedBy(CompactSpacing),
                ) {
                    PlayerControlsCard(
                        isFavourite = isFavourite,
                        callbacks = callbacks,
                        playPauseFocusRequester = playPauseFocusRequester,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    QueueActionButton(
                        onClick = callbacks.onOpenQueue,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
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
                    .widthIn(max = WideArtMaxSize)
                    .fillMaxWidth()
                    .aspectRatio(1f),
            uri = song.sourceUrl,
            albumId = song.albumId,
            requestSizePx = PLAYER_ARTWORK_SIZE_PX,
            contentDescription = stringResource(R.string.album_art, song.title),
        )

        SongInfo(song.title, song.artist)

        PlayerControlsCard(
            isFavourite = isFavourite,
            callbacks = callbacks,
            playPauseFocusRequester = playPauseFocusRequester,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = MaxControlsCardWidth),
        )

        QueueActionButton(
            onClick = callbacks.onOpenQueue,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = MaxControlsCardWidth),
        )
    }
}

@Composable
private fun QueueActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        contentPadding =
            PaddingValues(
                horizontal = QueueButtonHorizontalPadding,
                vertical = QueueButtonVerticalPadding,
            ),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_queue_music),
            contentDescription = null,
        )
        Spacer(Modifier.width(QueueButtonIconSpacing))
        Text(
            text = stringResource(R.string.queue),
            style = MaterialTheme.typography.titleSmallEmphasized,
        )
    }
}

@Composable
private fun PlayerControlsCard(
    isFavourite: Boolean,
    callbacks: PlayerCallbacks,
    playPauseFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = CardElevation),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(CardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CardSpacing),
        ) {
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
}

@Composable
private fun NothingPlaying(modifier: Modifier = Modifier) {
    ExpressiveEmptyState(
        title = stringResource(R.string.play_a_song),
        supporting = stringResource(R.string.play_a_song_supporting),
        iconRes = R.drawable.ic_play,
        shape = EmptyStateShape.Cookie,
        modifier = modifier.fillMaxSize(),
    )
}

private data class PlayerCallbacks(
    val onPlayPause: () -> Unit,
    val onSeek: (Long) -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onShuffle: (Boolean) -> Unit,
    val onCycleRepeat: () -> Unit,
    val onOpenQueue: () -> Unit,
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
        onOpenQueue = {},
        onFavourite = {},
    )

@Composable
@Preview(showSystemUi = true)
@PreviewScreenSizes
@PreviewLightDark
@PreviewDynamicColors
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
