package id.ridhozahrann.nextdns.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

internal enum class ActionButtonStyle { PRIMARY, TONAL, OUTLINED }

@Composable
internal fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    style: ActionButtonStyle = ActionButtonStyle.PRIMARY,
) {
    val layout = modifier.heightIn(min = 48.dp)
    val shape = RoundedCornerShape(16.dp)
    val padding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    val content: @Composable RowScope.() -> Unit = {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                strokeWidth = 2.dp,
                color = LocalContentColor.current,
            )
        } else if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        }
        if (loading || leadingIcon != null) {
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }

    when (style) {
        ActionButtonStyle.PRIMARY -> Button(
            onClick = onClick, modifier = layout, enabled = enabled && !loading,
            shape = shape, contentPadding = padding, content = content,
        )
        ActionButtonStyle.TONAL -> FilledTonalButton(
            onClick = onClick, modifier = layout, enabled = enabled && !loading,
            shape = shape, contentPadding = padding, content = content,
        )
        ActionButtonStyle.OUTLINED -> OutlinedButton(
            onClick = onClick, modifier = layout, enabled = enabled && !loading,
            shape = shape, contentPadding = padding, content = content,
        )
    }
}
