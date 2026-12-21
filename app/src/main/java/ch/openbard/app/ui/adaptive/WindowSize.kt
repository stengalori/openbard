package ch.openbard.app.ui.adaptive

import androidx.compose.material3.adaptive.Posture
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.WindowSizeClass.Companion.HEIGHT_DP_EXPANDED_LOWER_BOUND
import androidx.window.core.layout.WindowSizeClass.Companion.HEIGHT_DP_MEDIUM_LOWER_BOUND
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import androidx.window.core.layout.computeWindowSizeClass

@Composable
fun currentWindowSizeClass(): WindowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass

@Composable
fun currentPosture(): Posture = currentWindowAdaptiveInfoV2().windowPosture

/**
 * Computes the [WindowSizeClass] of the layout container that measured [this] size.
 *
 * Panes rarely match the window they live in - the list pane of a landscape tablet is well under
 * the window's expanded width - so pane-level layouts must branch on their own size class rather
 * than on [currentWindowSizeClass].
 */
fun DpSize.toWindowSizeClass(): WindowSizeClass =
    WindowSizeClass.BREAKPOINTS_V2.computeWindowSizeClass(
        widthDp = width.value,
        heightDp = height.value,
    )

val WindowSizeClass.isCompactWidth: Boolean
    get() = !isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)

val WindowSizeClass.isMediumWidth: Boolean
    get() =
        isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND) &&
            !isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND)

val WindowSizeClass.isExpandedWidth: Boolean
    get() = isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND)

val WindowSizeClass.isCompactHeight: Boolean
    get() = !isHeightAtLeastBreakpoint(HEIGHT_DP_MEDIUM_LOWER_BOUND)

val WindowSizeClass.isExpandedHeight: Boolean
    get() = isHeightAtLeastBreakpoint(HEIGHT_DP_EXPANDED_LOWER_BOUND)
