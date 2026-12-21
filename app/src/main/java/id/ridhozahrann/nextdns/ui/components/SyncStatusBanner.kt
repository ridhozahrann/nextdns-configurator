package id.ridhozahrann.nextdns.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.ui.state.SyncStatus
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens

@Composable
fun SyncStatusBanner(syncStatus: SyncStatus) {
    val strings = LocalStrings.current
    val semantic = NextDnsThemeTokens.semantic

    AnimatedVisibility(
        visible = syncStatus !is SyncStatus.Idle,
        enter = expandVertically(),
        exit = shrinkVertically(),
    ) {
        val (containerColor, contentColor, text) = when (syncStatus) {
            is SyncStatus.Saving -> Triple(
                MaterialTheme.colorScheme.secondaryContainer,
                MaterialTheme.colorScheme.onSecondaryContainer,
                strings.savingChanges,
            )
            is SyncStatus.Saved -> Triple(
                semantic.successContainer,
                semantic.onSuccessContainer,
                syncStatus.label,
            )
            is SyncStatus.Error -> Triple(
                MaterialTheme.colorScheme.errorContainer,
                MaterialTheme.colorScheme.onErrorContainer,
                syncStatus.message,
            )
            SyncStatus.Idle -> Triple(
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.onSurface,
                "",
            )
        }

        Surface(
            color = containerColor,
            contentColor = contentColor,
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (syncStatus) {
                    is SyncStatus.Saving -> CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = contentColor,
                    )
                    is SyncStatus.Saved -> Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    is SyncStatus.Error -> Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    SyncStatus.Idle -> Unit
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
