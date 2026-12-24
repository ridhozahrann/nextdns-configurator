package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.data.model.DeviceDnsVerificationState
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.ActionButton
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens

@Composable
internal fun HomeStatusSection(
    device: DeviceDnsVerificationState,
    profile: ProfileHealthStatus,
    profileIssue: String?,
    profileError: String?,
    onOpenDeviceDetails: () -> Unit,
    onOpenProfileDetails: () -> Unit,
    onCheckConnection: () -> Unit,
    onRetryProfile: () -> Unit,
) {
    val strings = LocalStrings.current
    val semantic = NextDnsThemeTokens.semantic
    val colors = MaterialTheme.colorScheme
    val action = resolveHomePrimaryAction(device, profile)

    val deviceStatus = when (device) {
        DeviceDnsVerificationState.Checking -> strings.deviceStatusChecking
        DeviceDnsVerificationState.VerifiedActiveProfile -> strings.deviceStatusVerified
        DeviceDnsVerificationState.ReversedHostname -> strings.deviceStatusReversedHostname
        is DeviceDnsVerificationState.DifferentProfile -> {
            device.detectedProfileLabel?.takeIf { it.isNotBlank() }?.let {
                "${strings.deviceStatusDifferentProfile} ($it)"
            } ?: strings.deviceStatusDifferentProfile
        }
        DeviceDnsVerificationState.PrivateDnsOff -> strings.deviceStatusPrivateDnsOff
        DeviceDnsVerificationState.NotUsingNextDns -> strings.deviceStatusNotUsingNextDns
        DeviceDnsVerificationState.CheckFailed -> strings.deviceStatusCheckFailed
        DeviceDnsVerificationState.Unverified -> strings.deviceStatusUnverified
    }
    val deviceVerified = device == DeviceDnsVerificationState.VerifiedActiveProfile
    val (deviceIcon, deviceColor) = when {
        deviceVerified -> Icons.Rounded.CheckCircle to semantic.success
        device.requiresSetup() -> Icons.Rounded.WarningAmber to semantic.warning
        else -> Icons.Rounded.Info to colors.onSurfaceVariant
    }

    val profileStatus = when (profile) {
        ProfileHealthStatus.LOADING -> strings.profileHealthLoading
        ProfileHealthStatus.UNAVAILABLE -> strings.profileHealthUnavailable
        ProfileHealthStatus.NEEDS_ATTENTION -> profileIssue ?: strings.healthScoreNeedsAttentionLabel
        ProfileHealthStatus.NO_CRITICAL_ISSUES -> strings.profileHealthNoCriticalIssues
    }
    val (profileIcon, profileColor) = when (profile) {
        ProfileHealthStatus.NO_CRITICAL_ISSUES -> Icons.Rounded.CheckCircle to semantic.success
        ProfileHealthStatus.NEEDS_ATTENTION -> Icons.Rounded.WarningAmber to semantic.warning
        else -> Icons.Rounded.Info to colors.onSurfaceVariant
    }

    val statusBorder = when {
        device.requiresSetup() || profile == ProfileHealthStatus.NEEDS_ATTENTION ->
            BorderStroke(1.dp, semantic.warning.copy(alpha = 0.5f))
        deviceVerified && profile == ProfileHealthStatus.NO_CRITICAL_ISSUES ->
            BorderStroke(1.dp, semantic.success.copy(alpha = 0.38f))
        else ->
            BorderStroke(0.75.dp, colors.outlineVariant.copy(alpha = 0.35f))
    }

    TonalGroup(border = statusBorder) {
        StatusRow(
            title = strings.devicePrivateDnsTitle,
            status = deviceStatus,
            icon = deviceIcon,
            color = deviceColor,
            isChecking = device == DeviceDnsVerificationState.Checking,
            onClickLabel = strings.viewDeviceDnsAction,
            onClick = if (deviceVerified) onOpenDeviceDetails else null,
        )
        GroupDivider()
        StatusRow(
            title = strings.profileHealthTitle,
            status = profileStatus,
            detail = profileError?.takeIf { profile == ProfileHealthStatus.UNAVAILABLE },
            icon = profileIcon,
            color = profileColor,
            isChecking = profile == ProfileHealthStatus.LOADING,
            onClickLabel = strings.viewProfileCheckAction,
            onClick = when (profile) {
                ProfileHealthStatus.NO_CRITICAL_ISSUES -> onOpenProfileDetails
                ProfileHealthStatus.NEEDS_ATTENTION -> onOpenProfileDetails.takeUnless {
                    action == HomePrimaryAction.REVIEW_PROFILE
                }
                else -> null
            },
        )

        if (action != null) {
            val (label, onClick) = when (action) {
                HomePrimaryAction.SET_UP_PRIVATE_DNS -> strings.setUpPrivateDnsAction to onOpenDeviceDetails
                HomePrimaryAction.CHECK_CONNECTION -> strings.checkDnsConnectionAction to onCheckConnection
                HomePrimaryAction.RETRY_PROFILE -> strings.retryProfileCheckAction to onRetryProfile
                HomePrimaryAction.REVIEW_PROFILE -> strings.reviewProfileIssuesAction to onOpenProfileDetails
            }
            ActionButton(
                text = label,
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                leadingIcon = when (action) {
                    HomePrimaryAction.SET_UP_PRIVATE_DNS -> Icons.Rounded.Settings
                    HomePrimaryAction.CHECK_CONNECTION, HomePrimaryAction.RETRY_PROFILE -> Icons.Rounded.Refresh
                    HomePrimaryAction.REVIEW_PROFILE -> Icons.Rounded.Info
                },
            )
        }
    }
}

@Composable
private fun StatusRow(
    title: String,
    status: String,
    icon: ImageVector,
    color: Color,
    isChecking: Boolean,
    onClickLabel: String,
    onClick: (() -> Unit)?,
    detail: String? = null,
) {
    val interaction = if (onClick != null) Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick) else Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(interaction)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            if (isChecking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = color,
                )
            } else {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (onClick != null) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}
