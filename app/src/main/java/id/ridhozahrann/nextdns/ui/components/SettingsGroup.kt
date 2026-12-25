package id.ridhozahrann.nextdns.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
fun TonalGroup(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    border: BorderStroke? = BorderStroke(
        width = NextDnsThemeTokens.hairlineBorder,
        color = MaterialTheme.colorScheme.outlineVariant.copy(
            alpha = if (NextDnsThemeTokens.isAmoled) 0.55f else 0.45f,
        ),
    ),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NextDnsThemeTokens.cardRadius),
        color = containerColor,
        border = border,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

fun groupedItemShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(NextDnsThemeTokens.cardRadius)
    index == 0 -> RoundedCornerShape(
        topStart = NextDnsThemeTokens.cardRadius,
        topEnd = NextDnsThemeTokens.cardRadius,
        bottomStart = NextDnsThemeTokens.innerRadius,
        bottomEnd = NextDnsThemeTokens.innerRadius,
    )
    index == count - 1 -> RoundedCornerShape(
        topStart = NextDnsThemeTokens.innerRadius,
        topEnd = NextDnsThemeTokens.innerRadius,
        bottomStart = NextDnsThemeTokens.cardRadius,
        bottomEnd = NextDnsThemeTokens.cardRadius,
    )
    else -> RoundedCornerShape(NextDnsThemeTokens.innerRadius)
}

@Composable
fun GroupedListRow(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = if (index < count - 1) NextDnsThemeTokens.rowGap else 0.dp),
        shape = groupedItemShape(index, count),
        color = containerColor,
        border = BorderStroke(
            width = NextDnsThemeTokens.hairlineBorder,
            color = MaterialTheme.colorScheme.outlineVariant.copy(
                alpha = if (NextDnsThemeTokens.isAmoled) 0.48f else 0.35f,
            ),
        ),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun GroupDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 16.dp),
        thickness = NextDnsThemeTokens.hairlineBorder,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
fun StatusDot(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color),
    )
}
