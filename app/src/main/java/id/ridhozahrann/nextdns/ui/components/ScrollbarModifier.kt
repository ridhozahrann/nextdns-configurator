package id.ridhozahrann.nextdns.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a smooth, Material 3 vertical scrollbar overlay for a [LazyListState].
 *
 * Uses average visible item height estimation with clamped minimum thumb height so the
 * scrollbar thumb never jumps erratically when list items have varying heights (such as
 * expandable cards or FlowRow chip sections).
 */
fun Modifier.verticalLazyScrollbar(
    state: LazyListState,
    width: Dp = 4.dp,
    minThumbHeight: Dp = 36.dp,
    endPadding: Dp = 3.dp,
    verticalPadding: Dp = 6.dp,
    color: Color? = null,
): Modifier = composed {
    val thumbColor = color ?: MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val isScrolling = state.isScrollInProgress
    val alpha by animateFloatAsState(
        targetValue = if (isScrolling) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isScrolling) 120 else 450,
            delayMillis = if (isScrolling) 0 else 250,
        ),
        label = "lazy_scrollbar_alpha",
    )

    drawWithContent {
        drawContent()

        if (alpha <= 0.01f) return@drawWithContent
        val layoutInfo = state.layoutInfo
        val totalItems = layoutInfo.totalItemsCount
        val visibleItems = layoutInfo.visibleItemsInfo
        if (totalItems <= 0 || visibleItems.isEmpty()) return@drawWithContent

        val canScroll = state.canScrollForward || state.canScrollBackward
        if (!canScroll) return@drawWithContent

        val viewportHeight = size.height
        val padPx = verticalPadding.toPx()
        val trackHeight = (viewportHeight - padPx * 2f).coerceAtLeast(1f)

        // Estimate fractional visible span smoothly based on item indices + first item offset
        val firstVisible = visibleItems.first()
        val firstItemSize = firstVisible.size.coerceAtLeast(1)
        val firstFraction = (-firstVisible.offset.toFloat() / firstItemSize.toFloat()).coerceIn(0f, 1f)
        val exactFirstIndex = (firstVisible.index.toFloat() + firstFraction).coerceIn(0f, totalItems.toFloat())

        val lastVisible = visibleItems.last()
        val lastItemSize = lastVisible.size.coerceAtLeast(1)
        val lastVisiblePart = ((layoutInfo.viewportEndOffset - lastVisible.offset).toFloat() / lastItemSize.toFloat())
            .coerceIn(0f, 1f)
        val visibleCountFraction = ((lastVisible.index - firstVisible.index).toFloat() - firstFraction + lastVisiblePart)
            .coerceIn(0.5f, totalItems.toFloat())

        val thumbRatio = (visibleCountFraction / totalItems.toFloat()).coerceIn(0.05f, 1f)
        val thumbHeight = (trackHeight * thumbRatio).coerceIn(minThumbHeight.toPx(), trackHeight)

        val scrollableItems = (totalItems.toFloat() - visibleCountFraction).coerceAtLeast(0.001f)
        val scrollProgress = (exactFirstIndex / scrollableItems).coerceIn(0f, 1f)
        val thumbTop = padPx + (trackHeight - thumbHeight) * scrollProgress

        val barWidth = width.toPx()
        val radius = barWidth / 2f
        drawRoundRect(
            color = thumbColor.copy(alpha = thumbColor.alpha * alpha),
            topLeft = Offset(x = size.width - barWidth - endPadding.toPx(), y = thumbTop),
            size = Size(width = barWidth, height = thumbHeight),
            cornerRadius = CornerRadius(radius, radius),
        )
    }
}
