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
import kotlin.math.max

/**
 * Draws a calm Material 3 fading vertical scrollbar on a [LazyColumn] using real item offsets
 * and viewport geometry so thumb size and position never jump erratically across variable-height items.
 */
fun Modifier.verticalLazyScrollbar(
    state: LazyListState,
    width: Dp = 3.5.dp,
    minThumbHeight: Dp = 32.dp,
    endPadding: Dp = 3.dp,
    verticalPadding: Dp = 8.dp,
    color: Color? = null,
): Modifier = composed {
    val thumbColor = color ?: MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val isScrolling = state.isScrollInProgress
    val alpha by animateFloatAsState(
        targetValue = if (isScrolling) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isScrolling) 120 else 500,
            delayMillis = if (isScrolling) 0 else 450,
        ),
        label = "lazyScrollbarAlpha",
    )

    drawWithContent {
        drawContent()
        if (alpha <= 0.01f) return@drawWithContent

        val layoutInfo = state.layoutInfo
        val totalItems = layoutInfo.totalItemsCount
        val visibleItems = layoutInfo.visibleItemsInfo
        if (totalItems <= 0 || visibleItems.isEmpty()) return@drawWithContent

        val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).toFloat()
        if (viewportHeight <= 0f) return@drawWithContent

        // Estimate average item height across currently laid-out items to keep thumb smooth.
        val visibleTotalHeight = visibleItems.sumOf { it.size }.toFloat()
        val avgItemHeight = max(1f, visibleTotalHeight / visibleItems.size)
        val estimatedContentHeight = avgItemHeight * totalItems
        if (estimatedContentHeight <= viewportHeight + 4f) return@drawWithContent

        val firstVisible = visibleItems.first()
        val rawScrollOffset = firstVisible.index * avgItemHeight - firstVisible.offset
        val maxScrollOffset = max(1f, estimatedContentHeight - viewportHeight)
        val scrollFraction = (rawScrollOffset / maxScrollOffset).coerceIn(0f, 1f)

        val vPadPx = verticalPadding.toPx()
        val trackHeight = (size.height - vPadPx * 2f).coerceAtLeast(1f)
        val rawThumbHeight = (viewportHeight / estimatedContentHeight) * trackHeight
        val thumbHeight = rawThumbHeight.coerceIn(minThumbHeight.toPx().coerceAtMost(trackHeight), trackHeight)
        val thumbTop = vPadPx + scrollFraction * (trackHeight - thumbHeight)

        val widthPx = width.toPx()
        val x = size.width - widthPx - endPadding.toPx()

        drawRoundRect(
            color = thumbColor.copy(alpha = thumbColor.alpha * alpha),
            topLeft = Offset(x = x, y = thumbTop),
            size = Size(width = widthPx, height = thumbHeight),
            cornerRadius = CornerRadius(widthPx / 2f, widthPx / 2f),
        )
    }
}
