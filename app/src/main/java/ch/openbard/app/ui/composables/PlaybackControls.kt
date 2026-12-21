package ch.openbard.app.ui.composables

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import ch.openbard.app.R
import ch.openbard.app.ui.LocalMediaPlayer
import ch.openbard.app.ui.theme.OpenBardTheme

private const val ICON_SCALE_FROM = 0.7f
private const val ICON_SCALE_TO = 0.7f

private val PlayPauseIconSize = ButtonDefaults.LargeIconSize

@OptIn(UnstableApi::class)
@Composable
fun PlaybackControls(
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    playPauseFocusRequester: FocusRequester? = null,
) {
    val player = LocalMediaPlayer.current
    val playPauseState = rememberPlayPauseButtonState(player)
    val playing = player != null && !playPauseState.showPlay

    PlaybackControlsContent(
        playing = playing,
        onPlayPause = onPlayPause,
        onNext = onNext,
        onPrevious = onPrevious,
        playPauseFocusRequester = playPauseFocusRequester,
    )
}

@Composable
private fun PlaybackControlsContent(
    playing: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    playPauseFocusRequester: FocusRequester?,
) {
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val haptics = LocalHapticFeedback.current

    // Hoisted so each button can animate on its own press state.
    val previousSource = remember { MutableInteractionSource() }
    val playPauseSource = remember { MutableInteractionSource() }
    val nextSource = remember { MutableInteractionSource() }

    val sideSize =
        IconButtonDefaults.largeContainerSize(IconButtonDefaults.IconButtonWidthOption.Uniform)
    val playPauseSize =
        IconButtonDefaults.largeContainerSize(IconButtonDefaults.IconButtonWidthOption.Uniform)

    val sideShapes =
        IconButtonShapes(
            shape = IconButtonDefaults.largeRoundShape,
            pressedShape = IconButtonDefaults.largeSelectedRoundShape,
        )
    val playPauseShapes =
        IconButtonDefaults.shapes(
            shape = IconButtonDefaults.largeSquareShape,
            pressedShape = IconButtonDefaults.largeSelectedSquareShape,
        )

    FlowRow(
        modifier =
            Modifier
                .fillMaxWidth()
                .focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onPrevious()
            },
            shapes = sideShapes,
            modifier =
                Modifier
                    .size(sideSize)
                    .pressScale(previousSource),
            interactionSource = previousSource,
        ) {
            Icon(
                painterResource(R.drawable.ic_previous),
                contentDescription = stringResource(R.string.previous),
            )
        }

        FilledIconButton(
            onClick = onPlayPause,
            shapes = playPauseShapes,
            interactionSource = playPauseSource,
            modifier =
                Modifier
                    .size(playPauseSize)
                    .focusRequesterIfNotNull(playPauseFocusRequester)
                    .pressScale(playPauseSource),
        ) {
            AnimatedContent(
                targetState = playing,
                transitionSpec = {
                    val enter =
                        fadeIn(effectsSpec) +
                            scaleIn(initialScale = ICON_SCALE_FROM, animationSpec = spatialSpec)
                    val exit =
                        fadeOut(effectsSpec) +
                            scaleOut(targetScale = ICON_SCALE_TO, animationSpec = spatialSpec)
                    enter togetherWith exit
                },
                label = "PlayPauseIcon",
            ) { isPlaying ->
                Icon(
                    painter =
                        painterResource(
                            if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                        ),
                    contentDescription =
                        stringResource(
                            if (isPlaying) R.string.pause else R.string.play,
                        ),
                    modifier = Modifier.size(PlayPauseIconSize),
                )
            }
        }

        FilledTonalIconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onNext()
            },
            shapes = sideShapes,
            modifier =
                Modifier
                    .size(sideSize)
                    .pressScale(nextSource),
            interactionSource = nextSource,
        ) {
            Icon(
                painterResource(R.drawable.ic_next),
                contentDescription = stringResource(R.string.next),
            )
        }
    }
}

private fun Modifier.focusRequesterIfNotNull(requester: FocusRequester?): Modifier =
    if (requester != null) focusRequester(requester) else this

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        Column {
            PlaybackControlsContent(
                playing = false,
                onPlayPause = {},
                onNext = {},
                onPrevious = {},
                playPauseFocusRequester = null,
            )
            Spacer(Modifier.height(16.dp))
            PlaybackControlsContent(
                playing = true,
                onPlayPause = {},
                onNext = {},
                onPrevious = {},
                playPauseFocusRequester = null,
            )
        }
    }
}
