package ch.openbard.app.ui.composables

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.indicators.ProgressIndicator
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import ch.openbard.app.R
import ch.openbard.app.extensions.toHhMmSs
import ch.openbard.app.ui.LocalMediaPlayer
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlin.time.DurationUnit
import kotlin.time.toDuration

/**
 * Number of discrete progress values used by the media clock. Chosen so the wave snaps a few pixels
 * at a time instead of requesting a new frame for every millisecond of playback.
 */
private const val PROGRESS_TICK_COUNT = 200

private const val AMPLITUDE_PLAYING = 1f
private const val AMPLITUDE_IDLE = 0f
private const val BUFFERED_ALPHA = 0.24f

private val ScrubHeight = 40.dp
private val BufferedHeight = 2.dp

/**
 * Scrubbable playback progress, driven by the media clock instead of mirrored app state.
 *
 * The visuals are a Material 3 expressive wavy indicator; the scrub gesture and the time labels are
 * layered on top. Previews and every other consumer stay renderable because [LocalMediaPlayer]
 * resolves to `null` outside the activity, in which case the bar simply shows no progress.
 */
@OptIn(UnstableApi::class)
@Composable
fun MediaProgressBar(
    modifier: Modifier = Modifier,
    onSeek: (Long) -> Unit = {},
) {
    val description = stringResource(R.string.seek)
    val haptics = LocalHapticFeedback.current
    val player = LocalMediaPlayer.current
    val playPauseState = rememberPlayPauseButtonState(player)
    val isPlaying = player != null && !playPauseState.showPlay
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(AMPLITUDE_IDLE) }

    ProgressIndicator(
        player = LocalMediaPlayer.current,
        totalTickCount = PROGRESS_TICK_COUNT,
    ) {
        val totalMs = durationMs.coerceAtLeast(0L)
        val shownFraction = if (isScrubbing) scrubFraction else currentPositionProgress
        val restingWavelength = WavyProgressIndicatorDefaults.LinearDeterminateWavelength

        Column(modifier = modifier.fillMaxWidth()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(ScrubHeight)
                        .scrubGesture(
                            totalMs = totalMs,
                            onScrubStart = {
                                isScrubbing = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onScrub = { scrubFraction = it },
                            onScrubEnd = { fraction ->
                                isScrubbing = false
                                onSeek(progressToPosition(fraction))
                            },
                        ).semantics {
                            contentDescription = description
                            setProgress { target ->
                                onSeek(progressToPosition(target.coerceIn(0f, 1f)))
                                true
                            }
                        },
                contentAlignment = Alignment.CenterStart,
            ) {
                BufferedTrack(fraction = bufferedPositionProgress)
                // Recreate on play/pause so the indicator starts at the right amplitude.
                // Material animates amplitude internally and drops a new target while a
                // previous animation is still running; only a progress tick re-drives it,
                // so a paused player stayed stuck in the wrong wave state.
                key(isPlaying) {
                    LinearWavyProgressIndicator(
                        progress = { shownFraction },
                        modifier = Modifier.fillMaxWidth(),
                        amplitude = { if (isPlaying) AMPLITUDE_PLAYING else AMPLITUDE_IDLE },
                        wavelength = restingWavelength,
                        // Zero wave speed is what actually stops the wave: Material starts its
                        // wave-offset animation purely on `waveSpeed > 0` and never gates it
                        // on amplitude, so a paused player would otherwise redraw forever.
                        waveSpeed = if (isPlaying) restingWavelength else 0.dp,
                    )
                }
            }

            ProgressLabels(
                elapsedMs = progressToPosition(shownFraction),
                totalMs = totalMs,
                isScrubbing = isScrubbing,
            )
        }
    }
}

@Composable
private fun BufferedTrack(fraction: Float) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth(fraction)
                .height(BufferedHeight)
                .background(
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = BUFFERED_ALPHA),
                    shape = CircleShape,
                ),
    )
}

@Composable
private fun ProgressLabels(
    elapsedMs: Long,
    totalMs: Long,
    isScrubbing: Boolean,
) {
    val remainingMs = (totalMs - elapsedMs).coerceAtLeast(0L)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = elapsedMs.toDuration(DurationUnit.MILLISECONDS).toHhMmSs(),
            style = MaterialTheme.typography.labelLarge,
            color =
                if (isScrubbing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
        )
        Text(
            text =
                if (isScrubbing) {
                    "-" + remainingMs.toDuration(DurationUnit.MILLISECONDS).toHhMmSs()
                } else {
                    totalMs.toDuration(DurationUnit.MILLISECONDS).toHhMmSs()
                },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun Modifier.scrubGesture(
    totalMs: Long,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
): Modifier =
    pointerInput(totalMs) {
        if (totalMs <= 0L) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var fraction = fractionAt(down.position.x, size.width)
            onScrubStart()
            onScrub(fraction)
            var event: PointerEvent
            do {
                event = awaitPointerEvent()
                val change = event.changes.firstOrNull()
                if (change != null) {
                    fraction = fractionAt(change.position.x, size.width)
                    onScrub(fraction)
                    change.consume()
                }
            } while (event.changes.any { it.pressed })
            onScrubEnd(fraction)
        }
    }

private fun fractionAt(
    x: Float,
    width: Int,
): Float = if (width > 0) (x / width).coerceIn(0f, 1f) else 0f

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        Column {
            MediaProgressBar()
            MediaProgressBar()
        }
    }
}
