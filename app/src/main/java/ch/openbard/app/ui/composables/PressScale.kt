package ch.openbard.app.ui.composables

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

private const val PRESSED_SCALE = 0.88f
private const val RESTING_SCALE = 1f
private const val PRESS_IN_DURATION_MS = 45

private val PRESS_IN_SPEC: FiniteAnimationSpec<Float> =
    tween(durationMillis = PRESS_IN_DURATION_MS, easing = FastOutSlowInEasing)

private val RELEASE_SPEC: FiniteAnimationSpec<Float> =
    spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

/**
 * Scales the element down while it is pressed.
 *
 * The press interaction is consumed with an [Animatable] driven straight off the interaction
 * stream rather than through `collectIsPressedAsState()` plus `animateFloatAsState()`. That
 * pairing looks equivalent but is not: a quick tap emits `Press` and `Release` close together,
 * both land in the same snapshot, and the animatable never starts at all - so only a long press
 * ever animated. Collecting the interactions in order means the shrink always runs to completion,
 * so even an instant tap produces a visible dip.
 *
 * Release deliberately uses a non-bouncy spring: the expressive spring overshoots past its start
 * value, which made the button visibly swell beyond its slot when a long press ended.
 *
 * The transform is draw-time only, so the layout box never changes and neighbours do not shift.
 */
@Composable
internal fun Modifier.pressScale(interactionSource: MutableInteractionSource): Modifier {
    val scale = remember { Animatable(RESTING_SCALE) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> scale.animateTo(PRESSED_SCALE, PRESS_IN_SPEC)
                is PressInteraction.Release,
                is PressInteraction.Cancel,
                -> scale.animateTo(RESTING_SCALE, RELEASE_SPEC)

                else -> Unit
            }
        }
    }

    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
