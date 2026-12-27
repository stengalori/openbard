package ch.openbard.app.ui.fastscroll

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.openbard.app.R
import ch.openbard.app.ui.theme.OpenBardTheme
import kotlinx.coroutines.delay

private const val AUTO_HIDE_DELAY_MILLIS = 500
private const val PROGRESS_MIN = 0f
private const val PROGRESS_MAX = 1f
private const val POPUP_EXIT_SCALE = 0.8f
private const val POPUP_MAX_LINES = 3
private const val POPUP_CENTER_ORIGIN = 0.5f
private const val POPUP_START_ORIGIN = 0f
private const val POPUP_END_ORIGIN = 1f

private val ThumbWidth = 4.dp
private val ThumbHeight = 56.dp
private val ScrollLaneWidth = 32.dp
private val ThumbCornerRadius = 8.dp
private val PopupSize = 96.dp
private val PopupGap = 12.dp
private val PopupPadding = 8.dp
private val PopupTonalElevation = 2.dp
private val PopupShadowElevation = 6.dp
private val PopupMinFontSize = 10.sp
private val PopupMaxFontSize = 32.sp

@Stable
private class FastScrollOverlayState {
    var isVisible by mutableStateOf(false)
        private set

    var isDragging by mutableStateOf(false)
        private set

    var targetIndex by mutableStateOf<Int?>(null)
        private set

    var dragThumbOffset by mutableStateOf<Int?>(null)
        private set

    var activity by mutableIntStateOf(0)
        private set

    fun onScrolled() {
        if (!isDragging) {
            isVisible = true
            activity++
        }
    }

    fun beginDrag(
        index: Int,
        thumbOffset: Int,
    ) {
        isDragging = true
        isVisible = true
        targetIndex = index
        dragThumbOffset = thumbOffset
    }

    fun dragTo(
        index: Int,
        thumbOffset: Int,
    ) {
        targetIndex = index
        dragThumbOffset = thumbOffset
    }

    fun endDrag() {
        if (!isDragging) return
        isDragging = false
        targetIndex = null
        dragThumbOffset = null
        activity++
    }

    fun hide() {
        if (!isDragging) {
            isVisible = false
        }
    }
}

@Composable
internal fun FastScrollOverlay(
    state: FastScrollState,
    itemLabel: (index: Int) -> String?,
    viewportSize: IntSize,
    modifier: Modifier = Modifier,
) {
    val overlay = remember(state) { FastScrollOverlayState() }
    val canScroll by remember(state) { derivedStateOf { state.snapshot.canScroll } }
    val scrollBarLabel = stringResource(R.string.scroll_indicator)
    val scrollForwardLabel = stringResource(R.string.scroll_forward)
    val scrollBackwardLabel = stringResource(R.string.scroll_backward)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val metrics =
        remember(viewportSize.height, density) {
            FastScrollMetrics(
                viewportHeight = viewportSize.height,
                thumbHeight = with(density) { ThumbHeight.roundToPx() },
            )
        }
    val scrollThumbOffset =
        remember(state, metrics) {
            derivedStateOf {
                thumbOffsetForFraction(state.scrollFraction(), metrics)
            }
        }
    val thumbOffsetProvider: () -> Int = {
        overlay.dragThumbOffset ?: scrollThumbOffset.value
    }
    val thumbHeightPx = with(density) { ThumbHeight.roundToPx() }
    val thumbWidthPx = with(density) { ThumbWidth.roundToPx() }
    val popupSizePx = with(density) { PopupSize.roundToPx() }
    val popupGapPx = with(density) { PopupGap.roundToPx() }
    val visible = overlay.isVisible && canScroll
    val presentation = rememberThumbPresentation(visible, isRtl, thumbWidthPx)

    ObserveFastScrollActivity(state, canScroll, overlay)

    val targetIndex = overlay.targetIndex
    val popupLabel =
        targetIndex?.let { index ->
            val itemCount = state.snapshot.itemCount
            if (itemCount == 0) null else itemLabel(index.coerceIn(0, itemCount - 1))
        }

    LaunchedEffect(popupLabel) {
        if (popupLabel != null && overlay.isDragging) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val scrollForward: () -> Boolean = {
        val current = state.snapshot
        val target =
            (current.clampedFirstVisibleIndex + current.visibleItemCount.coerceAtLeast(1))
                .coerceIn(0, current.maxFirstVisibleIndex)
        state.requestScrollTo(FastScrollTarget(target, 0))
        true
    }
    val scrollBackward: () -> Boolean = {
        val current = state.snapshot
        val target =
            (current.clampedFirstVisibleIndex - current.visibleItemCount.coerceAtLeast(1))
                .coerceIn(0, current.maxFirstVisibleIndex)
        state.requestScrollTo(FastScrollTarget(target, 0))
        true
    }

    Box(modifier = modifier) {
        if (canScroll) {
            FastScrollLane(
                state = state,
                overlay = overlay,
                metrics = metrics,
                scrollThumbOffset = scrollThumbOffset,
                translationX = presentation.translationX,
                thumbAlpha = presentation.alpha,
                labels =
                    ThumbSemanticsLabels(
                        scrollBar = scrollBarLabel,
                        target = popupLabel,
                        currentLabel = { itemLabel(state.snapshot.clampedFirstVisibleIndex) },
                        scrollForward = scrollForwardLabel,
                        scrollBackward = scrollBackwardLabel,
                    ),
                scrollForward = scrollForward,
                scrollBackward = scrollBackward,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .fillMaxHeight()
                        .width(ScrollLaneWidth),
            )
        }

        FastScrollPopupHost(
            visible = overlay.isDragging && popupLabel != null,
            label = popupLabel.orEmpty(),
            isRtl = isRtl,
            viewportSize = viewportSize,
            thumbOffsetProvider = thumbOffsetProvider,
            thumbWidthPx = thumbWidthPx,
            thumbHeightPx = thumbHeightPx,
            popupSizePx = popupSizePx,
            popupGapPx = popupGapPx,
        )
    }
}

private data class ThumbPresentation(
    val translationX: Float,
    val alpha: Float,
)

private data class ThumbSemanticsLabels(
    val scrollBar: String,
    val target: String?,
    val currentLabel: () -> String?,
    val scrollForward: String,
    val scrollBackward: String,
)

@Composable
private fun rememberThumbPresentation(
    visible: Boolean,
    isRtl: Boolean,
    thumbWidthPx: Int,
): ThumbPresentation {
    val translationX by
        animateFloatAsState(
            targetValue =
                when {
                    visible -> 0f
                    isRtl -> -thumbWidthPx.toFloat()
                    else -> thumbWidthPx.toFloat()
                },
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "FastScrollThumbTranslation",
        )
    val alpha by
        animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "FastScrollThumbAlpha",
        )
    return ThumbPresentation(translationX, alpha)
}

@Composable
private fun ObserveFastScrollActivity(
    state: FastScrollState,
    canScroll: Boolean,
    overlay: FastScrollOverlayState,
) {
    LaunchedEffect(state) {
        var previousActivity: Long? = null
        snapshotFlow {
            state.snapshot.activityKey to state.snapshot.canScroll
        }.collect { (activity, scrollable) ->
            if (!scrollable) {
                overlay.hide()
            } else {
                if (previousActivity != null && previousActivity != activity) {
                    overlay.onScrolled()
                }
                previousActivity = activity
            }
        }
    }

    LaunchedEffect(canScroll) {
        if (!canScroll) {
            overlay.hide()
        }
    }

    LaunchedEffect(overlay.isVisible, overlay.isDragging, overlay.activity) {
        if (overlay.isVisible && !overlay.isDragging) {
            delay(AUTO_HIDE_DELAY_MILLIS.toLong())
            overlay.hide()
        }
    }
}

@Composable
private fun FastScrollLane(
    state: FastScrollState,
    overlay: FastScrollOverlayState,
    metrics: FastScrollMetrics,
    scrollThumbOffset: State<Int>,
    translationX: Float,
    thumbAlpha: Float,
    labels: ThumbSemanticsLabels,
    scrollForward: () -> Boolean,
    scrollBackward: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .laneSemantics(state, labels, scrollForward, scrollBackward)
                .laneDragInput(state, overlay, metrics),
    ) {
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer {
                        val offset = overlay.dragThumbOffset ?: scrollThumbOffset.value
                        translationY = offset.toFloat()
                        this.translationX = translationX
                        alpha = thumbAlpha
                    }.size(ThumbWidth, ThumbHeight)
                    .clip(RoundedCornerShape(ThumbCornerRadius))
                    .background(MaterialTheme.colorScheme.secondary),
        )
    }
}

private fun Modifier.laneSemantics(
    state: FastScrollState,
    labels: ThumbSemanticsLabels,
    scrollForward: () -> Boolean,
    scrollBackward: () -> Boolean,
): Modifier =
    semantics {
        contentDescription = labels.scrollBar
        stateDescription = labels.target ?: labels.currentLabel().orEmpty()
        progressBarRangeInfo =
            ProgressBarRangeInfo(
                current = state.scrollFraction(),
                range = PROGRESS_MIN..PROGRESS_MAX,
            )
        customActions =
            listOf(
                CustomAccessibilityAction(labels.scrollForward) { scrollForward() },
                CustomAccessibilityAction(labels.scrollBackward) { scrollBackward() },
            )
    }

private fun Modifier.laneDragInput(
    state: FastScrollState,
    overlay: FastScrollOverlayState,
    metrics: FastScrollMetrics,
): Modifier =
    pointerInput(state, overlay, metrics) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            val startSnapshot = state.snapshot
            val currentThumbOffset =
                thumbOffsetForFraction(state.scrollFraction(), metrics)
            val grabbedThumb = isThumbHit(down.position.y, currentThumbOffset, metrics.thumbHeight)
            val grabOffset =
                if (grabbedThumb) {
                    down.position.y - currentThumbOffset
                } else {
                    metrics.thumbHeight / 2f
                }
            val initialThumbOffset =
                thumbOffsetForPointer(down.position.y, grabOffset, metrics)
            var lastTarget =
                state.targetForFraction(
                    fractionForThumbOffset(initialThumbOffset, metrics),
                )
            overlay.beginDrag(lastTarget.index, initialThumbOffset)
            if (!grabbedThumb || lastTarget.index != startSnapshot.clampedFirstVisibleIndex) {
                state.requestScrollTo(lastTarget)
            }
            try {
                drag(down.id) { change ->
                    change.consume()
                    val thumbOffset =
                        thumbOffsetForPointer(change.position.y, grabOffset, metrics)
                    val target =
                        state.targetForFraction(
                            fractionForThumbOffset(thumbOffset, metrics),
                        )
                    overlay.dragTo(target.index, thumbOffset)
                    if (target != lastTarget) {
                        lastTarget = target
                        state.requestScrollTo(target)
                    }
                }
            } finally {
                overlay.endDrag()
            }
        }
    }

@Composable
private fun FastScrollPopupHost(
    visible: Boolean,
    label: String,
    isRtl: Boolean,
    viewportSize: IntSize,
    thumbOffsetProvider: () -> Int,
    thumbWidthPx: Int,
    thumbHeightPx: Int,
    popupSizePx: Int,
    popupGapPx: Int,
) {
    val popupX =
        if (isRtl) {
            thumbWidthPx + popupGapPx
        } else {
            (viewportSize.width - thumbWidthPx - popupGapPx - popupSizePx).coerceAtLeast(0)
        }
    val popupOrigin =
        if (isRtl) {
            TransformOrigin(POPUP_START_ORIGIN, POPUP_CENTER_ORIGIN)
        } else {
            TransformOrigin(POPUP_END_ORIGIN, POPUP_CENTER_ORIGIN)
        }

    AnimatedVisibility(
        visible = visible,
        modifier =
            Modifier.offset {
                val popupY =
                    (thumbOffsetProvider() + thumbHeightPx / 2 - popupSizePx / 2).coerceIn(
                        0,
                        (viewportSize.height - popupSizePx).coerceAtLeast(0),
                    )
                IntOffset(popupX, popupY)
            },
        enter =
            fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleIn(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    initialScale = POPUP_EXIT_SCALE,
                    transformOrigin = popupOrigin,
                ),
        exit =
            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    targetScale = POPUP_EXIT_SCALE,
                    transformOrigin = popupOrigin,
                ),
    ) {
        FastScrollPopup(label = label)
    }
}

@Composable
private fun FastScrollPopup(label: String) {
    Surface(
        modifier = Modifier.size(PopupSize),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = PopupTonalElevation,
        shadowElevation = PopupShadowElevation,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(PopupPadding),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = label,
                style =
                    MaterialTheme.typography.titleMedium.copy(
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                maxLines = POPUP_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = PopupMinFontSize,
                        maxFontSize = PopupMaxFontSize,
                        stepSize = 1.sp,
                    ),
            )
        }
    }
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun FastScrollPopupPreview() {
    OpenBardTheme {
        FastScrollPopup(label = "A")
    }
}
