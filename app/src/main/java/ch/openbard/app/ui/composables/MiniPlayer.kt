package ch.openbard.app.ui.composables

import androidx.annotation.OptIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.indicators.ProgressIndicator
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import ch.openbard.app.R
import ch.openbard.app.redux.Song
import ch.openbard.app.ui.LocalMediaPlayer
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlinx.coroutines.launch
import kotlin.math.min

private const val PROGRESS_TICK_COUNT = 200
private const val ARTWORK_SIZE_PX = 128
private const val NO_OFFSET = 0f
private const val DISMISS_DURATION_MS = 180
private const val DISMISS_HEIGHT_FRACTION = 0.35f

private val ArtworkSize = 48.dp
private val PlayerPadding = 16.dp
private val ContentPaddingHorizontal = 12.dp
private val ContentPaddingVertical = 8.dp
private val Spacing = 12.dp
private val ActionSpacing = 8.dp
private val ProgressHeight = 3.dp
private val DismissThreshold = 60.dp
private val FlingVelocityThreshold = 600.dp

private val SNAP_BACK_SPEC: FiniteAnimationSpec<Float> =
    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

private val DISMISS_SPEC: FiniteAnimationSpec<Float> =
    tween(durationMillis = DISMISS_DURATION_MS)

@OptIn(UnstableApi::class)
@Composable
fun MiniPlayer(
    song: Song,
    modifier: Modifier = Modifier,
    onPlayPause: () -> Unit = {},
    onClick: () -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    val player = LocalMediaPlayer.current
    val playPauseState = rememberPlayPauseButtonState(player)
    val isPlaying = player != null && !playPauseState.showPlay
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismissLabel = stringResource(R.string.dismiss_player)
    val bottomInsets =
        WindowInsets.safeDrawing
            .only(WindowInsetsSides.Bottom)
            .exclude(WindowInsets.ime)
    var dragOffset by remember { mutableFloatStateOf(NO_OFFSET) }
    var cardHeight by remember { mutableIntStateOf(0) }
    var thresholdHapticFired by remember { mutableStateOf(false) }

    val dismissThresholdPx =
        with(density) {
            val maxThreshold = DismissThreshold.toPx()
            if (cardHeight > 0) {
                min(maxThreshold, cardHeight * DISMISS_HEIGHT_FRACTION)
            } else {
                maxThreshold
            }
        }
    val flingVelocityPx = with(density) { FlingVelocityThreshold.toPx() }
    val dismissDistance = cardHeight.toFloat().coerceAtLeast(1f)

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(bottomInsets)
                .padding(PlayerPadding)
                .onSizeChanged { cardHeight = it.height }
                .draggable(
                    state =
                        rememberDraggableState { delta ->
                            dragOffset = (dragOffset + delta).coerceAtLeast(NO_OFFSET)
                            if (!thresholdHapticFired && dragOffset >= dismissThresholdPx) {
                                thresholdHapticFired = true
                                haptics.performHapticFeedback(
                                    HapticFeedbackType.GestureThresholdActivate,
                                )
                            }
                        },
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity ->
                        thresholdHapticFired = false
                        val shouldDismiss =
                            dragOffset >= dismissThresholdPx || velocity >= flingVelocityPx
                        scope.launch {
                            if (shouldDismiss) {
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                animateOffset(
                                    from = dragOffset,
                                    to = dismissDistance,
                                    spec = DISMISS_SPEC,
                                    onUpdate = { dragOffset = it },
                                )
                                onDismiss()
                            } else {
                                animateOffset(
                                    from = dragOffset,
                                    to = NO_OFFSET,
                                    spec = SNAP_BACK_SPEC,
                                    onUpdate = { dragOffset = it },
                                )
                            }
                        }
                    },
                ).semantics {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(dismissLabel) {
                                onDismiss()
                                true
                            },
                        )
                }.graphicsLayer {
                    translationY = dragOffset
                    alpha = (1f - dragOffset / dismissDistance).coerceIn(0f, 1f)
                },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        ProgressIndicator(
            player = LocalMediaPlayer.current,
            totalTickCount = PROGRESS_TICK_COUNT,
        ) {
            MiniPlayerContent(
                song = song,
                isPlaying = isPlaying,
                fraction = currentPositionProgress,
                onPlayPause = onPlayPause,
                onClick = onClick,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun MiniPlayerContent(
    song: Song,
    isPlaying: Boolean,
    fraction: Float,
    onPlayPause: () -> Unit,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .miniPlayerClick(onClick = onClick, onDismiss = onDismiss),
    ) {
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(ProgressHeight),
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.Transparent,
        )

        Row(
            modifier =
                Modifier.padding(
                    horizontal = ContentPaddingHorizontal,
                    vertical = ContentPaddingVertical,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArt(
                modifier = Modifier.size(ArtworkSize),
                uri = song.sourceUrl,
                albumId = song.albumId,
                requestSizePx = ARTWORK_SIZE_PX,
                shape = MaterialTheme.shapes.small,
                contentDescription = stringResource(R.string.album_art, song.title),
            )

            Spacer(Modifier.width(Spacing))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(ActionSpacing))

            PlayPauseButton(isPlaying = isPlaying, onPlayPause = onPlayPause)
        }
    }
}

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current

    IconButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            onPlayPause()
        },
        shapes =
            IconButtonShapes(
                shape = IconButtonDefaults.smallRoundShape,
                pressedShape = IconButtonDefaults.smallSquareShape,
            ),
        modifier =
            Modifier.size(
                IconButtonDefaults.smallContainerSize(
                    IconButtonDefaults.IconButtonWidthOption.Uniform,
                ),
            ),
        colors = IconButtonDefaults.filledTonalIconButtonColors(),
    ) {
        Icon(
            painter =
                painterResource(
                    if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                ),
            contentDescription =
                stringResource(
                    if (isPlaying) R.string.pause else R.string.play,
                ),
        )
    }
}

@Composable
private fun Modifier.miniPlayerClick(
    onClick: () -> Unit,
    onDismiss: () -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    return this
        .focusGroup()
        .clip(MaterialTheme.shapes.large)
        .combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(focusRingShape = MaterialTheme.shapes.large),
            onClickLabel = stringResource(R.string.open_player),
            onLongClickLabel = stringResource(R.string.dismiss_player),
            role = Role.Button,
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onDismiss()
            },
            onClick = onClick,
        )
}

private suspend fun animateOffset(
    from: Float,
    to: Float,
    spec: FiniteAnimationSpec<Float>,
    onUpdate: (Float) -> Unit,
) {
    Animatable(initialValue = from).animateTo(targetValue = to, animationSpec = spec) {
        onUpdate(value)
    }
}

private val PreviewSong =
    Song(
        title = "Test Song",
        artist = "Test Artist",
        sourceUrl = "http://example.com",
        duration = 180000,
    )

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        MiniPlayer(song = PreviewSong)
    }
}
