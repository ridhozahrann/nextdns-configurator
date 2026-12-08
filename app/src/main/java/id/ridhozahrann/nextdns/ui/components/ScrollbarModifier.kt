package id.ridhozahrann.nextdns.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

/**
 * Draws a responsive Material 3 fading vertical scrollbar on a [LazyColumn] using cached
 * per-index item heights so the thumb never jumps or disappears mid-scroll across heterogeneous cards.
 * Optionally enables right-edge drag fast-scrolling for long lists.
 */
fun Modifier.verticalLazyScrollbar(
    state: LazyListState,
    width: Dp = 4.5.dp,
    minThumbHeight: Dp = 36.dp,
    endPadding: Dp = 3.dp,
    verticalPadding: Dp = 8.dp,
    color: Color? = null,
    draggable: Boolean = false,
): Modifier = composed {
    val thumbColor = color ?: MaterialTheme.colorScheme.onSurfaceVariant
    val coroutineScope = rememberCoroutineScope()
    val measuredHeights = remember(state) { mutableMapOf<Int, Int>() }
    var isDragging by remember(state) { mutableStateOf(false) }
    var thumbTopPx by remember(state) { mutableFloatStateOf(0f) }
    var thumbBottomPx by remember(state) { mutableFloatStateOf(0f) }

    val isActive by remember(state) {
        derivedStateOf { state.isScrollInProgress || isDragging }
    }
    val alphaAnim = remember(state) { Animatable(0f) }
    LaunchedEffect(isActive, isDragging) {
        when {
            isDragging -> {
                alphaAnim.animateTo(
                    targetValue = 0.72f,
                    animationSpec = tween(durationMillis = 80, easing = LinearEasing),
                )
            }
            isActive -> {
                alphaAnim.animateTo(
                    targetValue = 0.48f,
                    animationSpec = tween(durationMillis = 90, easing = LinearEasing),
                )
            }
            alphaAnim.value > 0.01f -> {
                if (alphaAnim.value > 0.48f) {
                    alphaAnim.animateTo(
                        targetValue = 0.48f,
                        animationSpec = tween(durationMillis = 100, easing = LinearEasing),
                    )
                }
                delay(3000L)
                alphaAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 180, easing = LinearEasing),
                )
            }
        }
    }
    val animatedWidth by animateDpAsState(
        targetValue = if (isDragging) width + 1.5.dp else width,
        animationSpec = tween(durationMillis = 100, easing = LinearEasing),
        label = "lazyScrollbarWidth",
    )

    fun updateMetricsAndEstimate(): ScrollbarEstimate? {
        val layoutInfo = state.layoutInfo
        val totalItems = layoutInfo.totalItemsCount
        val visibleItems = layoutInfo.visibleItemsInfo
        if (totalItems <= 0 || visibleItems.isEmpty()) return null

        visibleItems.forEach { info ->
            if (info.size > 0) {
                measuredHeights[info.index] = info.size
            }
        }
        if (measuredHeights.size > totalItems) {
            measuredHeights.keys.removeAll { it >= totalItems }
        }

        val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).toFloat()
        if (viewportHeight <= 0f) return null
        if (!state.canScrollForward && !state.canScrollBackward) return null

        var sumMeasured = 0L
        var countMeasured = 0
        measuredHeights.forEach { (idx, h) ->
            if (idx in 0 until totalItems && h > 0) {
                sumMeasured += h
                countMeasured++
            }
        }
        val fallbackAvg = if (countMeasured > 0) sumMeasured.toFloat() / countMeasured else 120f

        val itemSpacing = if (visibleItems.size >= 2) {
            max(0, visibleItems[1].offset - (visibleItems[0].offset + visibleItems[0].size)).toFloat()
        } else {
            0f
        }

        var estimatedTotalHeight = (layoutInfo.beforeContentPadding + layoutInfo.afterContentPadding).toFloat()
        for (i in 0 until totalItems) {
            estimatedTotalHeight += (measuredHeights[i]?.toFloat() ?: fallbackAvg)
            if (i < totalItems - 1) estimatedTotalHeight += itemSpacing
        }
        estimatedTotalHeight = max(estimatedTotalHeight, viewportHeight + 1f)

        val firstVisible = visibleItems.first()
        var offsetBeforeFirst = layoutInfo.beforeContentPadding.toFloat()
        for (i in 0 until firstVisible.index) {
            offsetBeforeFirst += (measuredHeights[i]?.toFloat() ?: fallbackAvg) + itemSpacing
        }
        val rawScrollOffset = (offsetBeforeFirst - firstVisible.offset).coerceAtLeast(0f)
        val maxScrollOffset = max(1f, estimatedTotalHeight - viewportHeight)
        val scrollFraction = when {
            !state.canScrollBackward -> 0f
            !state.canScrollForward -> 1f
            else -> (rawScrollOffset / maxScrollOffset).coerceIn(0f, 1f)
        }

        return ScrollbarEstimate(
            totalItems = totalItems,
            viewportHeight = viewportHeight,
            estimatedTotalHeight = estimatedTotalHeight,
            maxScrollOffset = maxScrollOffset,
            scrollFraction = scrollFraction,
            fallbackAvg = fallbackAvg,
            itemSpacing = itemSpacing,
            beforePadding = layoutInfo.beforeContentPadding.toFloat(),
        )
    }

    val dragModifier = if (draggable) {
        Modifier.pointerInput(state) {
            val hitStripPx = 20.dp.toPx()
            val thumbSlopY = 28.dp.toPx()
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial,
                )
                val canScroll = state.canScrollForward || state.canScrollBackward
                if (!canScroll || alphaAnim.value <= 0.05f || down.position.x < (size.width - hitStripPx)) {
                    return@awaitEachGesture
                }
                if (thumbBottomPx > thumbTopPx &&
                    (down.position.y < thumbTopPx - thumbSlopY || down.position.y > thumbBottomPx + thumbSlopY)
                ) {
                    return@awaitEachGesture
                }
                var scrollJob: Job? = null
                try {
                    fun scrollToPointerY(y: Float) {
                        val est = updateMetricsAndEstimate() ?: return
                        val vPadPx = verticalPadding.toPx()
                        val trackHeight = (size.height - vPadPx * 2f).coerceAtLeast(1f)
                        val fraction = ((y - vPadPx) / trackHeight).coerceIn(0f, 1f)
                        val targetPixel = fraction * est.maxScrollOffset

                        var cursor = est.beforePadding
                        var targetIndex = est.totalItems - 1
                        var targetOffset = 0
                        for (i in 0 until est.totalItems) {
                            val itemH = (measuredHeights[i]?.toFloat() ?: est.fallbackAvg)
                            val itemEnd = cursor + itemH + if (i < est.totalItems - 1) est.itemSpacing else 0f
                            if (targetPixel <= itemEnd || i == est.totalItems - 1) {
                                targetIndex = i
                                targetOffset = (targetPixel - cursor).toInt().coerceIn(0, itemH.toInt().coerceAtLeast(0))
                                break
                            }
                            cursor = itemEnd
                        }
                        scrollJob?.cancel()
                        scrollJob = coroutineScope.launch {
                            state.scrollToItem(targetIndex, targetOffset)
                        }
                    }

                    // Only engage scrollbar drag after vertical movement exceeds touchSlop so taps
                    // on right-aligned buttons (menus, delete icons, switches) and horizontal back
                    // gestures pass through untouched.
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break

                        if (!isDragging) {
                            val dx = abs(change.position.x - down.position.x)
                            val dy = abs(change.position.y - down.position.y)
                            if (dx > touchSlop && dx > dy) {
                                break
                            }
                            if (dy >= touchSlop && dy >= dx) {
                                isDragging = true
                                change.consume()
                                scrollToPointerY(change.position.y)
                            }
                        } else {
                            change.consume()
                            scrollToPointerY(change.position.y)
                        }
                    }
                } finally {
                    isDragging = false
                }
            }
        }
    } else {
        Modifier
    }

    then(dragModifier).drawWithContent {
        drawContent()
        val currentAlpha = alphaAnim.value
        if (currentAlpha <= 0.01f) return@drawWithContent

        val est = updateMetricsAndEstimate() ?: return@drawWithContent
        val vPadPx = verticalPadding.toPx()
        val trackHeight = (size.height - vPadPx * 2f).coerceAtLeast(1f)
        val rawThumbHeight = (est.viewportHeight / est.estimatedTotalHeight) * trackHeight
        val thumbHeight = rawThumbHeight.coerceIn(minThumbHeight.toPx().coerceAtMost(trackHeight), trackHeight)
        val thumbTop = vPadPx + est.scrollFraction * (trackHeight - thumbHeight)
        thumbTopPx = thumbTop
        thumbBottomPx = thumbTop + thumbHeight

        val widthPx = animatedWidth.toPx()
        val x = size.width - widthPx - endPadding.toPx()

        drawRoundRect(
            color = thumbColor.copy(alpha = currentAlpha),
            topLeft = Offset(x = x, y = thumbTop),
            size = Size(width = widthPx, height = thumbHeight),
            cornerRadius = CornerRadius(widthPx / 2f, widthPx / 2f),
        )
    }
}

private data class ScrollbarEstimate(
    val totalItems: Int,
    val viewportHeight: Float,
    val estimatedTotalHeight: Float,
    val maxScrollOffset: Float,
    val scrollFraction: Float,
    val fallbackAvg: Float,
    val itemSpacing: Float,
    val beforePadding: Float,
)
