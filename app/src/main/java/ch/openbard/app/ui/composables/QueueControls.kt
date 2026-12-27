package ch.openbard.app.ui.composables

import androidx.annotation.OptIn
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.state.rememberRepeatButtonState
import androidx.media3.ui.compose.state.rememberShuffleButtonState
import ch.openbard.app.R
import ch.openbard.app.ui.LocalMediaPlayer
import ch.openbard.app.ui.theme.OpenBardTheme

private const val PREVIEW_SPACING = 16
private const val ITEM_WEIGHT = 1f

@OptIn(UnstableApi::class)
@Composable
fun QueueControls(
    modifier: Modifier = Modifier,
    isFavourite: Boolean,
    onShuffle: (Boolean) -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onFavourite: (Boolean) -> Unit = {},
) {
    val player = LocalMediaPlayer.current
    val haptics = LocalHapticFeedback.current
    val shuffleState = rememberShuffleButtonState(player)
    val repeatState = rememberRepeatButtonState(player)
    val repeatMode = repeatState.repeatModeState
    val isRepeatOne = repeatMode == Player.REPEAT_MODE_ONE
    val isRepeatOn = repeatMode != Player.REPEAT_MODE_OFF
    val shuffleLabel = stringResource(R.string.shuffle)
    val repeatLabel =
        stringResource(
            when (repeatMode) {
                Player.REPEAT_MODE_ONE -> R.string.loop_one
                Player.REPEAT_MODE_ALL -> R.string.loop_all
                else -> R.string.loop
            },
        )
    val favouriteLabel =
        stringResource(if (isFavourite) R.string.saved else R.string.favourite)

    ButtonGroup(
        modifier =
            modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec())
                .focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
    ) {
        toggleableItem(
            checked = shuffleState.shuffleOn,
            onCheckedChange = { checked ->
                haptics.performHapticFeedback(
                    if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                )
                onShuffle(checked)
            },
            label = shuffleLabel,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_shuffle),
                    contentDescription = null,
                )
            },
            weight = ITEM_WEIGHT,
        )

        toggleableItem(
            checked = isRepeatOn,
            onCheckedChange = {
                haptics.performHapticFeedback(
                    if (repeatMode == Player.REPEAT_MODE_ALL) {
                        HapticFeedbackType.ToggleOff
                    } else {
                        HapticFeedbackType.ToggleOn
                    },
                )
                onCycleRepeat()
            },
            label = repeatLabel,
            icon = {
                Icon(
                    painter =
                        painterResource(
                            if (isRepeatOne) R.drawable.ic_repeat_one else R.drawable.ic_repeat,
                        ),
                    contentDescription = null,
                )
            },
            weight = ITEM_WEIGHT,
        )

        toggleableItem(
            checked = isFavourite,
            onCheckedChange = { checked ->
                haptics.performHapticFeedback(
                    if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                )
                onFavourite(checked)
            },
            label = favouriteLabel,
            icon = {
                Icon(
                    painter =
                        painterResource(
                            if (isFavourite) {
                                R.drawable.ic_favourite_fill
                            } else {
                                R.drawable.ic_favourite
                            },
                        ),
                    contentDescription = null,
                )
            },
            weight = ITEM_WEIGHT,
        )
    }
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        Column {
            QueueControls(isFavourite = false)
            Spacer(modifier = Modifier.height(PREVIEW_SPACING.dp))
            QueueControls(isFavourite = true)
        }
    }
}
