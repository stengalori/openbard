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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonGroupMenuState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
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

private const val TOGGLE_SCALE_FROM = 0.8f
private const val TOGGLE_SCALE_TO = 0.8f

/**
 * Shuffle, repeat and favourite toggles.
 *
 * Shuffle and repeat read straight from the player, so they can never drift out of sync, and
 * repeat cycles `OFF -> ONE -> ALL -> OFF`. Only the favourite flag is passed in, because that
 * is the app's own durable data rather than something the player knows about.
 */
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
    val shuffleState = rememberShuffleButtonState(player)
    val repeatState = rememberRepeatButtonState(player)
    val repeatMode = repeatState.repeatModeState
    val isRepeatOne = repeatMode == Player.REPEAT_MODE_ONE
    val isRepeatOn = repeatMode != Player.REPEAT_MODE_OFF

    val items =
        listOf(
            QueueItem(
                label = stringResource(R.string.shuffle),
                checked = shuffleState.shuffleOn,
                uncheckedIcon = painterResource(R.drawable.ic_shuffle),
                checkedIcon = painterResource(R.drawable.ic_shuffle),
                onCheckedChange = onShuffle,
            ),
            QueueItem(
                label = stringResource(if (isRepeatOne) R.string.repeat_one else R.string.repeat),
                checked = isRepeatOn,
                uncheckedIcon = painterResource(R.drawable.ic_repeat),
                checkedIcon =
                    painterResource(
                        if (isRepeatOne) R.drawable.ic_repeat_one else R.drawable.ic_repeat,
                    ),
                onCheckedChange = { onCycleRepeat() },
            ),
            QueueItem(
                label = stringResource(R.string.favourite),
                checked = isFavourite,
                uncheckedIcon = painterResource(R.drawable.ic_favourite),
                checkedIcon = painterResource(R.drawable.ic_favourite_fill),
                onCheckedChange = onFavourite,
            ),
        )

    val interactionSources = remember { List(items.size) { MutableInteractionSource() } }
    val contentPadding = ButtonDefaults.ButtonWithIconContentPadding
    val layoutDirection = LocalLayoutDirection.current

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        modifier =
            modifier
                .fillMaxWidth()
                .focusGroup(),
        expandedRatio = 0.2f,
        horizontalArrangement =
            Arrangement.spacedBy(
                ButtonGroupDefaults.ConnectedSpaceBetween,
                Alignment.CenterHorizontally,
            ),
    ) {
        items.forEachIndexed { index, item ->
            customItem(
                buttonGroupContent = {
                    QueueToggleButton(
                        checked = item.checked,
                        uncheckedIcon = item.uncheckedIcon,
                        checkedIcon = item.checkedIcon,
                        label = item.label,
                        shapes = connectedShapes(index, items.lastIndex),
                        contentPadding = contentPadding,
                        interactionSource = interactionSources[index],
                        onCheckedChange = item.onCheckedChange,
                        modifier =
                            Modifier.animateWidth(
                                interactionSource = interactionSources[index],
                                compressionLimit =
                                    contentPadding.calculateEndPadding(layoutDirection),
                            ),
                    )
                },
                menuContent = { menuState ->
                    QueueToggleMenuItem(
                        checked = item.checked,
                        icon = if (item.checked) item.checkedIcon else item.uncheckedIcon,
                        label = item.label,
                        menuState = menuState,
                        onCheckedChange = item.onCheckedChange,
                    )
                },
            )
        }
    }
}

private data class QueueItem(
    val label: String,
    val checked: Boolean,
    val uncheckedIcon: Painter,
    val checkedIcon: Painter,
    val onCheckedChange: (Boolean) -> Unit,
)

@Composable
private fun QueueToggleButton(
    checked: Boolean,
    uncheckedIcon: Painter,
    checkedIcon: Painter,
    label: String,
    shapes: ToggleButtonShapes,
    contentPadding: PaddingValues,
    interactionSource: MutableInteractionSource,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val haptics = LocalHapticFeedback.current

    ToggleButton(
        checked = checked,
        onCheckedChange = { isChecked ->
            haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
            onCheckedChange(isChecked)
        },
        modifier = modifier.semantics { role = Role.Checkbox },
        shapes = shapes,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
    ) {
        AnimatedContent(
            targetState = checked,
            contentKey = { if (it) checkedIcon else uncheckedIcon },
            transitionSpec = {
                val enter =
                    fadeIn(effectsSpec) +
                        scaleIn(initialScale = TOGGLE_SCALE_FROM, animationSpec = spatialSpec)
                val exit =
                    fadeOut(effectsSpec) +
                        scaleOut(targetScale = TOGGLE_SCALE_TO, animationSpec = spatialSpec)
                enter togetherWith exit
            },
            label = "QueueToggleIcon",
        ) { isChecked ->
            Icon(
                painter = if (isChecked) checkedIcon else uncheckedIcon,
                contentDescription = label,
            )
        }
    }
}

@Composable
private fun QueueToggleMenuItem(
    checked: Boolean,
    icon: Painter,
    label: String,
    menuState: ButtonGroupMenuState,
    onCheckedChange: (Boolean) -> Unit,
) {
    DropdownMenuItem(
        leadingIcon = { Icon(painter = icon, contentDescription = null) },
        text = { Text(label) },
        onClick = {
            onCheckedChange(!checked)
            menuState.dismiss()
        },
    )
}

@Composable
private fun connectedShapes(
    index: Int,
    lastIndex: Int,
): ToggleButtonShapes =
    when (index) {
        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    }

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun Preview() {
    OpenBardTheme {
        Column {
            QueueControls(isFavourite = false)
            Spacer(modifier = Modifier.height(16.dp))
            QueueControls(isFavourite = true)
        }
    }
}
