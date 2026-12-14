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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

/**
 * Draws a responsive Material 3 fading vertical scrollbar on a [LazyColumn] using key-aware
 * cached item heights and median fallback estimation so the thumb tracks smoothly across
 * heterogeneous cards without jumping or stalling.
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
    val heightCache = remember(state) { ScrollbarHeightCache() }
    val thumbBounds = remember(state) { ThumbBounds() }
    var isDragging by remember(state) { mutableStateOf(false) }

    val isActive by remember(state) {
        derivedStateOf { state.isScrollInProgress || isDragging }
    }
    val alphaAnim = remember(state) { Animatable(0f) }
    LaunchedEffect(isActive, isDragging) {
        when {
            isDragging -> {
                alphaAnim.animateTo(
                    targetValue = 0.76f,
                    animationSpec = tween(durationMillis = 80, easing = LinearEasing),
                )
            }
            isActive -> {
                alphaAnim.animateTo(
                    targetValue = 0.50f,
                    animationSpec = tween(durationMillis = 90, easing = LinearEasing),
                )
            }
            alphaAnim.value > 0.01f -> {
                if (alphaAnim.value > 0.50f) {
                    alphaAnim.animateTo(
                        targetValue = 0.50f,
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

    fun computeEstimate(): ScrollbarEstimate? {
        val layoutInfo = state.layoutInfo
        val totalItems = layoutInfo.totalItemsCount
        val visibleItems = layoutInfo.visibleItemsInfo
        if (totalItems <= 0 || visibleItems.isEmpty()) return null

        heightCache.recordVisible(visibleItems, totalItems)

        val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).toFloat()
        if (viewportHeight <= 0f) return null
        if (!state.canScrollForward && !state.canScrollBackward) return null

        val fallbackMedian = heightCache.medianHeight(totalItems)
        val itemSpacing = layoutInfo.mainAxisItemSpacing.toFloat().coerceAtLeast(0f)
        val beforePad = layoutInfo.beforeContentPadding.toFloat()
        val afterPad = layoutInfo.afterContentPadding.toFloat()

        var estimatedTotalHeight = beforePad + afterPad
        for (i in 0 until totalItems) {
            estimatedTotalHeight += heightCache.heightForIndex(i, fallbackMedian)
            if (i < totalItems - 1) estimatedTotalHeight += itemSpacing
        }
        estimatedTotalHeight = max(estimatedTotalHeight, viewportHeight + 1f)

        val firstVisible = visibleItems.first()
        var offsetBeforeFirst = 0f
        for (i in 0 until firstVisible.index) {
            offsetBeforeFirst += heightCache.heightForIndex(i, fallbackMedian) + itemSpacing
        }
        val scrolledInFirst = (layoutInfo.viewportStartOffset + layoutInfo.beforeContentPadding - firstVisible.offset).toFloat()
        val rawScrollOffset = (offsetBeforeFirst + scrolledInFirst).coerceAtLeast(0f)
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
            fallbackHeight = fallbackMedian,
            itemSpacing = itemSpacing,
            beforePadding = beforePad,
        )
    }

    val dragModifier = if (draggable) {
        Modifier.pointerInput(state) {
            val hitStripPx = 28.dp.toPx()
            val thumbSlopY = 36.dp.toPx()
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial,
                )
                val canScroll = state.canScrollForward || state.canScrollBackward
                if (!canScroll || alphaAnim.value <= 0.02f || down.position.x < (size.width - hitStripPx)) {
                    return@awaitEachGesture
                }
                if (thumbBounds.bottom > thumbBounds.top &&
                    (down.position.y < thumbBounds.top - thumbSlopY || down.position.y > thumbBounds.bottom + thumbSlopY)
                ) {
                    return@awaitEachGesture
                }

                val vPadPx = verticalPadding.toPx()
                val trackHeight = (size.height - vPadPx * 2f).coerceAtLeast(1f)
                val grabOffsetInThumb = if (thumbBounds.height > 0f &&
                    down.position.y in thumbBounds.top..thumbBounds.bottom
                ) {
                    down.position.y - thumbBounds.top
                } else {
                    thumbBounds.height / 2f
                }

                var dragChannel: Channel<Float>? = null
                var dragWorker: kotlinx.coroutines.Job? = null
                var frozenSnapshot: DragSnapshot? = null

                fun startDragWorkerIfNeeded() {
                    if (dragWorker != null) return
                    val est = computeEstimate() ?: return
                    val heights = FloatArray(est.totalItems) { idx ->
                        heightCache.heightForIndex(idx, est.fallbackHeight)
                    }
                    val snapshot = DragSnapshot(
                        totalItems = est.totalItems,
                        maxScrollOffset = est.maxScrollOffset,
                        itemSpacing = est.itemSpacing,
                        beforePadding = est.beforePadding,
                        thumbHeight = thumbBounds.height.coerceIn(0f, trackHeight),
                        itemHeights = heights,
                    )
                    frozenSnapshot = snapshot

                    val channel = Channel<Float>(Channel.CONFLATED)
                    dragChannel = channel
                    dragWorker = coroutineScope.launch {
                        for (pointerY in channel) {
                            val snap = frozenSnapshot ?: continue
                            val thumbTravel = (trackHeight - snap.thumbHeight).coerceAtLeast(1f)
                            val newThumbTop = (pointerY - vPadPx - grabOffsetInThumb).coerceIn(0f, thumbTravel)
                            val fraction = (newThumbTop / thumbTravel).coerceIn(0f, 1f)

                            if (fraction <= 0.005f) {
                                state.scrollToItem(0, 0)
                                continue
                            }
                            if (fraction >= 0.995f) {
                                val lastIdx = (snap.totalItems - 1).coerceAtLeast(0)
                                val lastH = snap.itemHeights.getOrElse(lastIdx) { 0f }.toInt().coerceAtLeast(0)
                                state.scrollToItem(lastIdx, lastH)
                                continue
                            }

                            val targetPixel = fraction * snap.maxScrollOffset
                            var cursor = 0f
                            var targetIndex = (snap.totalItems - 1).coerceAtLeast(0)
                            var targetOffset = 0
                            for (i in 0 until snap.totalItems) {
                                val itemH = snap.itemHeights[i]
                                val itemEnd = cursor + itemH + if (i < snap.totalItems - 1) snap.itemSpacing else 0f
                                if (targetPixel <= itemEnd || i == snap.totalItems - 1) {
                                    targetIndex = i
                                    targetOffset = (targetPixel - cursor).toInt().coerceIn(0, itemH.toInt().coerceAtLeast(0))
                                    break
                                }
                                cursor = itemEnd
                            }
                            state.scrollToItem(targetIndex, targetOffset)
                        }
                    }
                }

                try {
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break

                        if (!isDragging) {
                            val dx = abs(change.position.x - down.position.x)
                            val dy = abs(change.position.y - down.position.y)
                            if (dx > touchSlop * 1.5f && dx > dy * 1.25f) {
                                break
                            }
                            if (dy >= touchSlop && dy >= dx) {
                                isDragging = true
                                startDragWorkerIfNeeded()
                                change.consume()
                                dragChannel?.trySend(change.position.y)
                            }
                        } else {
                            change.consume()
                            dragChannel?.trySend(change.position.y)
                        }
                    }
                } finally {
                    dragChannel?.close()
                    dragWorker?.cancel()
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

        val est = computeEstimate() ?: return@drawWithContent
        val vPadPx = verticalPadding.toPx()
        val trackHeight = (size.height - vPadPx * 2f).coerceAtLeast(1f)
        val rawThumbHeight = (est.viewportHeight / est.estimatedTotalHeight) * trackHeight
        val thumbHeight = rawThumbHeight.coerceIn(minThumbHeight.toPx().coerceAtMost(trackHeight), trackHeight)
        val thumbTop = vPadPx + est.scrollFraction * (trackHeight - thumbHeight)
        thumbBounds.top = thumbTop
        thumbBounds.bottom = thumbTop + thumbHeight
        thumbBounds.height = thumbHeight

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

private class ThumbBounds {
    var top: Float = 0f
    var bottom: Float = 0f
    var height: Float = 0f
}

private class ScrollbarHeightCache {
    private val heightsByKey = HashMap<Any, Int>()
    private val keyByIndex = HashMap<Int, Any>()
    private var lastTotalCount: Int = -1

    fun recordVisible(
        visibleItems: List<androidx.compose.foundation.lazy.LazyListItemInfo>,
        totalItems: Int,
    ) {
        if (lastTotalCount != totalItems) {
            keyByIndex.keys.removeAll { it >= totalItems }
            lastTotalCount = totalItems
        }
        visibleItems.forEach { info ->
            if (info.size > 0) {
                keyByIndex[info.index] = info.key
                heightsByKey[info.key] = info.size
            }
        }
        if (heightsByKey.size > (totalItems * 2).coerceAtLeast(128)) {
            val activeKeys = keyByIndex.values.toHashSet()
            heightsByKey.keys.retainAll(activeKeys)
        }
    }

    fun heightForIndex(index: Int, fallback: Float): Float {
        val key = keyByIndex[index] ?: return fallback
        return heightsByKey[key]?.toFloat() ?: fallback
    }

    fun medianHeight(totalItems: Int): Float {
        val sample = ArrayList<Int>(keyByIndex.size.coerceAtMost(64))
        for ((idx, key) in keyByIndex) {
            if (idx in 0 until totalItems) {
                val h = heightsByKey[key]
                if (h != null && h > 0) {
                    sample.add(h)
                }
            }
        }
        if (sample.isEmpty()) return 120f
        sample.sort()
        val mid = sample.size / 2
        return if (sample.size % 2 == 1) {
            sample[mid].toFloat()
        } else {
            (sample[mid - 1] + sample[mid]) / 2f
        }
    }
}

private data class DragSnapshot(
    val totalItems: Int,
    val maxScrollOffset: Float,
    val itemSpacing: Float,
    val beforePadding: Float,
    val thumbHeight: Float,
    val itemHeights: FloatArray,
)

private data class ScrollbarEstimate(
    val totalItems: Int,
    val viewportHeight: Float,
    val estimatedTotalHeight: Float,
    val maxScrollOffset: Float,
    val scrollFraction: Float,
    val fallbackHeight: Float,
    val itemSpacing: Float,
    val beforePadding: Float,
)
