package ch.openbard.app.ui.composables

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ThumbWidth = 4.dp
private val ActiveThumbWidth = 8.dp
private val TrackPadding = 8.dp
private val ThumbMinHeight = 48.dp
private const val IDLE_DELAY_MILLIS = 1_200L
private const val FADE_DURATION_MILLIS = 200
private const val IDLE_ALPHA = 0f
private const val ACTIVE_ALPHA = 1f

@Composable
internal fun DraggableGridScrollbar(
    state: LazyGridState,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }
    var isScrolling by remember { mutableStateOf(false) }
    var dragJob by remember { mutableStateOf<Job?>(null) }
    var dragAnchorPx by remember { mutableStateOf(0f) }

    val totalItems by remember { derivedStateOf { state.layoutInfo.totalItemsCount } }
    val visibleItemCount by remember { derivedStateOf { state.layoutInfo.visibleItemsInfo.size } }
    val progress by remember { derivedStateOf { state.scrollProgress() } }

    LaunchedEffect(state.isScrollInProgress) {
        if (state.isScrollInProgress) {
            isScrolling = true
        } else {
            delay(IDLE_DELAY_MILLIS)
            isScrolling = false
        }
    }

    val alpha by
        animateFloatAsState(
            targetValue = if (isDragging || isScrolling) ACTIVE_ALPHA else IDLE_ALPHA,
            animationSpec = tween(durationMillis = FADE_DURATION_MILLIS),
            label = "ScrollbarAlpha",
        )
    val thumbWidth by
        animateDpAsState(
            targetValue = if (isDragging) ActiveThumbWidth else ThumbWidth,
            animationSpec = tween(durationMillis = FADE_DURATION_MILLIS),
            label = "ScrollbarWidth",
        )
    val scrollbarDescription = stringResource(R.string.scroll_indicator)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val trackHeightPx = constraints.maxHeight.toFloat()
        val minThumbPx = with(density) { ThumbMinHeight.toPx() }
        val thumbHeightPx =
            if (totalItems > 0) {
                (trackHeightPx * visibleItemCount / totalItems)
                    .coerceAtLeast(minThumbPx)
                    .coerceAtMost(trackHeightPx)
            } else {
                0f
            }
        val trackRangePx = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
        val scrollableItems = (totalItems - visibleItemCount).coerceAtLeast(0)

        if (scrollableItems > 0) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(end = TrackPadding)
                        .width(ActiveThumbWidth)
                        .alpha(alpha)
                        .semantics {
                            contentDescription = scrollbarDescription
                            progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                        }.pointerInput(totalItems, visibleItemCount, trackRangePx) {
                            detectDragGestures(
                                onDragStart = {
                                    dragJob?.cancel()
                                    dragAnchorPx = progress * trackRangePx
                                    isDragging = true
                                },
                                onDragEnd = {
                                    isDragging = false
                                    dragJob = null
                                },
                                onDragCancel = {
                                    isDragging = false
                                    dragJob = null
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val targetOffset =
                                        (dragAnchorPx + dragAmount.y)
                                            .coerceIn(0f, trackRangePx)
                                    val index =
                                        (targetOffset / trackRangePx * scrollableItems)
                                            .roundToInt()
                                            .coerceIn(0, scrollableItems)
                                    dragJob?.cancel()
                                    dragJob =
                                        coroutineScope.launch {
                                            state.scrollToItem(index)
                                        }
                                },
                            )
                        },
                contentAlignment = Alignment.TopEnd,
            ) {
                Box(
                    modifier =
                        Modifier
                            .offset { IntOffset(0, (progress * trackRangePx).roundToInt()) }
                            .width(thumbWidth)
                            .height(with(density) { thumbHeightPx.toDp() })
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = RoundedCornerShape(ThumbWidth),
                            ),
                )
            }
        }
    }
}

private fun LazyGridState.scrollProgress(): Float {
    val info = layoutInfo
    val first = info.visibleItemsInfo.firstOrNull()
    val progress =
        if (first == null) {
            0f
        } else {
            val itemHeight = first.size.height
            val pixelFraction =
                if (itemHeight > 0) {
                    (-first.offset.y.toFloat() / itemHeight).coerceIn(0f, 1f)
                } else {
                    0f
                }
            val scrollableItems =
                (info.totalItemsCount - info.visibleItemsInfo.size).coerceAtLeast(1)
            ((first.index + pixelFraction) / scrollableItems).coerceIn(0f, 1f)
        }
    return progress
}
