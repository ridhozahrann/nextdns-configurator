package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatCompactCount
import id.ridhozahrann.nextdns.data.model.AnalyticsRange
import id.ridhozahrann.nextdns.data.model.StatusSeriesBucket
import id.ridhozahrann.nextdns.ui.components.StatusDot
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
internal fun AnalyticsTimelineChart(
    series: List<StatusSeriesBucket>,
    range: AnalyticsRange,
    modifier: Modifier = Modifier,
) {
    if (series.isEmpty()) return
    val strings = LocalStrings.current
    var selectedIndex by remember(series, range) { mutableIntStateOf(series.lastIndex) }
    val selected = series[selectedIndex]
    val normalColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    val allowedColor = NextDnsThemeTokens.semantic.success
    val blockedColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val selectionColor = MaterialTheme.colorScheme.primary
    val axisMax = remember(series) {
        val max = series.maxOf { it.total }.coerceAtLeast(1L).toDouble()
        val magnitude = 10.0.pow(floor(log10(max)))
        val rounded = (ceil(max / magnitude) * magnitude).toLong().coerceAtLeast(2L)
        if (rounded % 2L == 0L || rounded == Long.MAX_VALUE) rounded else rounded + 1L
    }
    val chartDesc = remember(series, strings) {
        String.format(
            Locale.ROOT, strings.chartActivityA11yFormat, series.size,
            series.sumOf { it.total }, series.sumOf { it.blockedCount },
        )
    }
    val intervalLabel = String.format(
        Locale.ROOT, strings.analyticsIntervalFormat, selectedIndex + 1, series.size, range.seriesInterval,
    )
    val countFormat = remember(strings) { NumberFormat.getIntegerInstance(Locale.US) }
    val blockedPercent = if (selected.total == 0L) 0 else
        (selected.blockedCount.toDouble() / selected.total * 100.0).roundToInt()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.height(144.dp).widthIn(min = 28.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                listOf(axisMax, axisMax / 2, 0L).forEach { tick ->
                    Text(
                        formatCompactCount(tick, strings.isEnglish),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(144.dp)
                    .testTag("query-activity-chart")
                    .pointerInput(series, range) {
                        detectTapGestures { tap ->
                            if (size.width > 0) {
                                selectedIndex = (tap.x / size.width * series.size).toInt()
                                    .coerceIn(0, series.lastIndex)
                            }
                        }
                    }
                    .semantics {
                        contentDescription = chartDesc
                        stateDescription = intervalLabel
                    },
            ) {
                val plotHeight = (size.height - 1.dp.toPx()).coerceAtLeast(0f)
                val slot = size.width / series.size
                val barWidth = (slot * 0.68f).coerceAtMost(24.dp.toPx())
                if (barWidth <= 0f) return@Canvas
                for (line in 0..2) {
                    val y = plotHeight * line / 2f
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
                series.forEachIndexed { index, bucket ->
                    val center = slot * (index + 0.5f)
                    val x = center - barWidth / 2f
                    if (index == selectedIndex) {
                        drawRoundRect(
                            color = selectionColor.copy(alpha = 0.14f),
                            topLeft = Offset(index * slot, 0f),
                            size = Size(slot, plotHeight),
                            cornerRadius = CornerRadius(4.dp.toPx()),
                        )
                    }
                    if (bucket.total == 0L) {
                        drawRect(
                            color = gridColor,
                            topLeft = Offset(x, plotHeight - 1.dp.toPx()),
                            size = Size(barWidth, 1.dp.toPx()),
                        )
                    } else {
                        var bottom = plotHeight
                        for ((count, color) in listOf(
                            bucket.defaultCount to normalColor,
                            bucket.allowedCount to allowedColor,
                            bucket.blockedCount to blockedColor,
                        )) {
                            if (count <= 0L) continue
                            val height = (count.toDouble() / axisMax * plotHeight).toFloat().coerceAtMost(bottom)
                            bottom -= height
                            drawRect(color, topLeft = Offset(x, bottom), size = Size(barWidth, height))
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(strings.analyticsOldest, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(strings.analyticsLatest, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(intervalLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    FilledTonalIconButton(onClick = { selectedIndex-- }, enabled = selectedIndex > 0) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = strings.analyticsPreviousInterval)
                    }
                    FilledTonalIconButton(onClick = { selectedIndex++ }, enabled = selectedIndex < series.lastIndex) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = strings.analyticsNextInterval)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActivityMetric(strings.totalQueriesLabel, countFormat.format(selected.total), Modifier.weight(1f))
                    ActivityMetric(
                        "${strings.logStatusBlocked} · $blockedPercent%",
                        countFormat.format(selected.blockedCount),
                        Modifier.weight(1f),
                        blockedColor,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActivityMetric(strings.logStatusNormal, countFormat.format(selected.defaultCount), Modifier.weight(1f), normalColor)
                    ActivityMetric(strings.logStatusAllowed, countFormat.format(selected.allowedCount), Modifier.weight(1f), allowedColor)
                }
            }
        }
    }
}

@Composable
private fun ActivityMetric(label: String, value: String, modifier: Modifier, color: Color? = null) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (color != null) StatusDot(color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}
