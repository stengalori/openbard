package ch.openbard.app.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import ch.openbard.app.extensions.toHhMmSs
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlin.math.roundToLong
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Composable
fun MusicSlider(
    modifier: Modifier = Modifier,
    progress: Long,
    duration: Long,
    onSeek: (whereTo: Long) -> Unit = {},
) {
    var localProgress by remember { mutableLongStateOf(progress) }
    var isSeeking by remember { mutableStateOf(false) }

    if (!isSeeking) {
        localProgress = progress
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Slider(
            state =
                rememberSliderState(
                    value = localProgress.toFloat(),
                    steps = 0,
                    trackRange = 0f..duration.toFloat(),
                ),
            onValueChange = {
                localProgress = it.roundToLong()
                isSeeking = true
            },
            onValueChangeFinished = {
                onSeek(localProgress)
                isSeeking = false
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = localProgress.toDuration(DurationUnit.MILLISECONDS).toHhMmSs(),
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = duration.toDuration(DurationUnit.MILLISECONDS).toHhMmSs(),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Preview
@PreviewDynamicColors
@Composable
private fun Preview() {
    OpenBardTheme {
        Column {
            MusicSlider(progress = 0L, duration = 1000000L)
            MusicSlider(progress = 300000L, duration = 1000000L)
        }
    }
}
