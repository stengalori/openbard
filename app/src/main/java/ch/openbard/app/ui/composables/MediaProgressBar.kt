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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.media3.ui.compose.state.rememberProgressStateWithTickInterval
import ch.openbard.app.R
import ch.openbard.app.extensions.toHhMmSs
import ch.openbard.app.ui.LocalMediaPlayer
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlin.math.abs
import kotlin.time.DurationUnit
import kotlin.time.toDuration

private const val PROGRESS_TICK_COUNT = 200
private const val CLOCK_TICK_INTERVAL_MS = 1_000L
private const val NO_PENDING_SEEK = -1L

private const val AMPLITUDE_PLAYING = 1f
private const val AMPLITUDE_IDLE = 0f
private const val BUFFERED_ALPHA = 0.24f

private val ScrubHeight = 40.dp
private val BufferedHeight = 2.dp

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
    val clock = rememberProgressStateWithTickInterval(player, CLOCK_TICK_INTERVAL_MS)
    var isScrubbing by remember(player) { mutableStateOf(false) }
    var scrubFraction by remember(player) { mutableFloatStateOf(AMPLITUDE_IDLE) }
    var pendingSeekMs by remember(player) { mutableLongStateOf(NO_PENDING_SEEK) }

    LaunchedEffect(pendingSeekMs, clock.currentPositionMs) {
        if (isPendingSeekSettled(pendingSeekMs, clock.currentPositionMs)) {
            pendingSeekMs = NO_PENDING_SEEK
        }
    }

    ProgressIndicator(
        player = player,
        totalTickCount = PROGRESS_TICK_COUNT,
    ) {
        val totalMs = clock.durationMs.coerceAtLeast(0L)
        val pendingFraction = pendingSeekFraction(pendingSeekMs, totalMs)
        val shownFraction =
            resolveShownFraction(
                isScrubbing = isScrubbing,
                scrubFraction = scrubFraction,
                pendingFraction = pendingFraction,
                currentPositionProgress = currentPositionProgress,
            )
        val elapsedMs =
            resolveElapsedMs(
                isScrubbing = isScrubbing,
                scrubFraction = scrubFraction,
                pendingSeekMs = pendingSeekMs,
                totalMs = totalMs,
                currentPositionMs = clock.currentPositionMs,
            )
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
                                pendingSeekMs = NO_PENDING_SEEK
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onScrub = { fraction ->
                                if (scrubFraction != fraction) {
                                    haptics.performHapticFeedback(
                                        hapticFeedbackType =
                                            HapticFeedbackType.SegmentFrequentTick,
                                    )
                                }
                                scrubFraction = fraction
                            },
                            onScrubEnd = { fraction ->
                                val seekMs = (fraction * totalMs).toLong()
                                isScrubbing = false
                                pendingSeekMs = seekMs
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                onSeek(seekMs)
                            },
                        ).semantics {
                            contentDescription = description
                            setProgress { target ->
                                val seekMs = (target.coerceIn(0f, 1f) * totalMs).toLong()
                                pendingSeekMs = seekMs
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                onSeek(seekMs)
                                true
                            }
                        },
                contentAlignment = Alignment.CenterStart,
            ) {
                BufferedTrack(fraction = bufferedPositionProgress)
                key(isPlaying) {
                    LinearWavyProgressIndicator(
                        progress = { shownFraction },
                        modifier = Modifier.fillMaxWidth(),
                        amplitude = { if (isPlaying) AMPLITUDE_PLAYING else AMPLITUDE_IDLE },
                        wavelength = restingWavelength,
                        waveSpeed = if (isPlaying) restingWavelength else 0.dp,
                    )
                }
            }

            ProgressLabels(
                elapsedMs = elapsedMs.coerceIn(0L, totalMs),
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

private fun isPendingSeekSettled(
    pendingSeekMs: Long,
    currentPositionMs: Long,
): Boolean =
    pendingSeekMs != NO_PENDING_SEEK &&
        abs(pendingSeekMs - currentPositionMs) <= CLOCK_TICK_INTERVAL_MS

private fun pendingSeekFraction(
    pendingSeekMs: Long,
    totalMs: Long,
): Float? =
    if (pendingSeekMs != NO_PENDING_SEEK && totalMs > 0L) {
        (pendingSeekMs.toFloat() / totalMs).coerceIn(0f, 1f)
    } else {
        null
    }

private fun resolveShownFraction(
    isScrubbing: Boolean,
    scrubFraction: Float,
    pendingFraction: Float?,
    currentPositionProgress: Float,
): Float =
    when {
        isScrubbing -> scrubFraction
        pendingFraction != null -> pendingFraction
        else -> currentPositionProgress
    }

private fun resolveElapsedMs(
    isScrubbing: Boolean,
    scrubFraction: Float,
    pendingSeekMs: Long,
    totalMs: Long,
    currentPositionMs: Long,
): Long =
    when {
        isScrubbing -> (scrubFraction * totalMs).toLong()
        pendingSeekMs != NO_PENDING_SEEK -> pendingSeekMs
        else -> currentPositionMs
    }

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        Column {
            MediaProgressBar()
        }
    }
}
