package ch.openbard.app.ui.composables

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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

private const val AMPLITUDE_PLAYING = 1f
private const val AMPLITUDE_IDLE = 0f
private const val PROGRESS_TICK_COUNT = 200
private const val NO_OFFSET = 0f
private const val DISMISS_DURATION_MS = 180

private val CompactWidth = 240.dp
private val MaxContentWidth = 720.dp
private val ArtworkSize = 48.dp

/** How far the card has to travel down before letting go dismisses it. */
private val DismissThreshold = 60.dp

/** How far the card slides while it animates out. Comfortably past the bottom edge. */
private val DismissDistance = 240.dp

private val SNAP_BACK_SPEC: FiniteAnimationSpec<Float> =
    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

private val DISMISS_SPEC: FiniteAnimationSpec<Float> =
    tween(durationMillis = DISMISS_DURATION_MS)

@OptIn(UnstableApi::class)
@Composable
fun MiniPlayer(
    song: Song,
    onPlayPause: () -> Unit = {},
    onClick: () -> Unit = {},
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val player = LocalMediaPlayer.current
    val playPauseState = rememberPlayPauseButtonState(player)
    val isPlaying = player != null && !playPauseState.showPlay
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dismissLabel = stringResource(R.string.dismiss_player)
    var dragOffset by remember { mutableFloatStateOf(NO_OFFSET) }

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    val threshold = DismissThreshold.toPx()
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragOffset >= threshold) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch {
                                    animateOffset(
                                        from = dragOffset,
                                        to = DismissDistance.toPx(),
                                        spec = DISMISS_SPEC,
                                        onUpdate = { dragOffset = it },
                                    )
                                    onDismiss()
                                }
                            } else {
                                scope.launch {
                                    animateOffset(
                                        from = dragOffset,
                                        to = NO_OFFSET,
                                        spec = SNAP_BACK_SPEC,
                                        onUpdate = { dragOffset = it },
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                animateOffset(
                                    from = dragOffset,
                                    to = NO_OFFSET,
                                    spec = SNAP_BACK_SPEC,
                                    onUpdate = { dragOffset = it },
                                )
                            }
                        },
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            dragOffset = (dragOffset + amount).coerceAtLeast(NO_OFFSET)
                        },
                    )
                }.semantics {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(dismissLabel) {
                                onDismiss()
                                true
                            },
                        )
                }.graphicsLayer {
                    translationY = dragOffset
                    // Fades out across the full travel, so the card is gone by the time it leaves.
                    alpha = (1f - dragOffset / DismissDistance.toPx()).coerceIn(0f, 1f)
                },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        ProgressIndicator(
            player = LocalMediaPlayer.current,
            totalTickCount = PROGRESS_TICK_COUNT,
        ) {
            BoxWithConstraints {
                val isNarrow = maxWidth < CompactWidth
                AnimatedContent(
                    targetState = isNarrow,
                    transitionSpec = {
                        fadeIn(effectsSpec).togetherWith(fadeOut(effectsSpec))
                    },
                    label = "MiniPlayerLayout",
                ) { narrow ->
                    if (narrow) {
                        CompactMiniPlayer(
                            song = song,
                            isPlaying = isPlaying,
                            onPlayPause = onPlayPause,
                            onClick = onClick,
                            onDismiss = onDismiss,
                        )
                    } else {
                        WideMiniPlayer(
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
        }
    }
}

@Composable
private fun WideMiniPlayer(
    song: Song,
    isPlaying: Boolean,
    fraction: Float,
    onPlayPause: () -> Unit,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val restingWavelength = WavyProgressIndicatorDefaults.LinearDeterminateWavelength

    Column(
        modifier =
            Modifier
                .widthIn(max = MaxContentWidth)
                .fillMaxWidth()
                .miniPlayerClick(onClick = onClick, onDismiss = onDismiss),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArt(
                modifier = Modifier.size(ArtworkSize),
                uri = song.artworkUrl,
                shape = MaterialTheme.shapes.small,
                contentDescription = stringResource(R.string.album_art, song.title),
            )

            Spacer(Modifier.width(12.dp))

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

            Spacer(Modifier.width(8.dp))

            PlayPauseButton(isPlaying = isPlaying, onPlayPause = onPlayPause)
        }

        // Recreate on play/pause so the indicator starts at the right amplitude.
        // Material drops new amplitude targets while a previous animation is running.
        key(isPlaying) {
            LinearWavyProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth(),
                amplitude = { if (isPlaying) AMPLITUDE_PLAYING else AMPLITUDE_IDLE },
                wavelength = restingWavelength,
                // Zero wave speed is what actually stops the wave; Material's wave-offset
                // animation is gated on speed only, never on amplitude.
                waveSpeed = if (isPlaying) restingWavelength else 0.dp,
            )
        }
    }
}

@Composable
private fun CompactMiniPlayer(
    song: Song,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier.miniPlayerClick(onClick = onClick, onDismiss = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        AlbumArt(
            modifier = Modifier.fillMaxSize(),
            uri = song.artworkUrl,
            shape = MaterialTheme.shapes.large,
            contentDescription = stringResource(R.string.album_art, song.title),
        )
        PlayPauseButton(isPlaying = isPlaying, onPlayPause = onPlayPause)
    }
}

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }

    IconButton(
        onClick = onPlayPause,
        shapes =
            IconButtonShapes(
                shape = IconButtonDefaults.smallRoundShape,
                pressedShape = IconButtonDefaults.smallSquareShape,
            ),
        modifier =
            Modifier
                .size(
                    IconButtonDefaults.extraSmallContainerSize(
                        IconButtonDefaults.IconButtonWidthOption.Uniform,
                    ),
                ).pressScale(interactionSource),
        colors = IconButtonDefaults.filledTonalIconButtonColors(),
        interactionSource = interactionSource,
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
): Modifier =
    this
        .focusGroup()
        .clip(MaterialTheme.shapes.large)
        .combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(focusRingShape = MaterialTheme.shapes.large),
            onClickLabel = stringResource(R.string.open_player),
            onLongClickLabel = stringResource(R.string.dismiss_player),
            role = Role.Button,
            onLongClick = onDismiss,
            onClick = onClick,
        )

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

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        Column {
            MiniPlayer(
                song =
                    Song(
                        title = "Test Song",
                        artist = "Test Artist",
                        sourceUrl = "http://example.com",
                        duration = 180000,
                    ),
            )
            MiniPlayer(
                song =
                    Song(
                        title = "Test Song",
                        artist = "Test Artist",
                        sourceUrl = "http://example.com",
                        duration = 180000,
                    ),
            )
        }
    }
}

@Composable
@Preview(name = "Compact", widthDp = 192, heightDp = 96)
private fun CompactPreview() {
    OpenBardTheme {
        MiniPlayer(
            song =
                Song(
                    title = "Test Song",
                    artist = "Test Artist",
                    sourceUrl = "http://example.com",
                    duration = 180000,
                ),
        )
    }
}
