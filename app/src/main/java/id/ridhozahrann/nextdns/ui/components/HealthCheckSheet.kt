package id.ridhozahrann.nextdns.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.buildPrivateDnsHostname
import id.ridhozahrann.nextdns.core.util.formatRelativeSyncTime
import id.ridhozahrann.nextdns.data.model.DeviceDnsVerificationState
import id.ridhozahrann.nextdns.data.model.HealthFixAction
import id.ridhozahrann.nextdns.data.model.HealthSeverity
import id.ridhozahrann.nextdns.data.model.ProfileHealthReport
import id.ridhozahrann.nextdns.data.model.resolveDeviceDnsVerificationState
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.util.Locale

internal enum class HealthCheckSection {
    DEVICE,
    PROFILE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HealthCheckSheet(
    section: HealthCheckSection,
    state: AppUiState,
    report: ProfileHealthReport,
    onRetestConnection: () -> Unit,
    onApplyFix: (HealthFixAction) -> Unit,
    onCopyHostname: (String) -> Unit,
    onResetToSetAndForget: () -> Unit,
    onDismiss: () -> Unit,
    activeGuideLabel: String? = null,
    onOpenProtectionMode: (() -> Unit)? = null,
) {
    val semantic = NextDnsThemeTokens.semantic
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val canEdit = state.activeProfile?.canEditSettings != false
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        sheetState.expand()
    }

    val activeProfile = state.activeProfile
    val activeProfileId = activeProfile?.id
    val privateDnsHostname = activeProfileId?.let {
        buildPrivateDnsHostname(it, state.privateDnsDeviceName)
    } ?: "xxxxxx.dns.nextdns.io"

    val (scoreColor, scoreLabel) = when {
        report.warningCount == 0 && report.score >= 90 -> semantic.success to strings.healthScoreGoodLabel
        report.warningCount == 0 -> MaterialTheme.colorScheme.primary to strings.healthScoreFairLabel
        else -> semantic.warning to strings.healthScoreNeedsAttentionLabel
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .verticalLazyScrollbar(listState),
            contentPadding = PaddingValues(
                start = NextDnsThemeTokens.screenHorizontal,
                end = NextDnsThemeTokens.screenHorizontal,
                bottom = NextDnsThemeTokens.sheetBottom,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = when (section) {
                                HealthCheckSection.DEVICE -> strings.devicePrivateDnsTitle
                                HealthCheckSection.PROFILE -> strings.profileHealthTitle
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (section == HealthCheckSection.PROFILE) {
                            val activeGuideLabelValue = activeGuideLabel
                                ?: "${state.selectedGuideRepo.displayName} · ${state.selectedYokoffingTier.localizedLabel(isEnglish, state.selectedGuideRepo)}"
                            val pillText = if (state.isCustomProtection) {
                                "${strings.protectionModeLabel} · $activeGuideLabelValue"
                            } else {
                                "${strings.guideReferenceLabel}: $activeGuideLabelValue"
                            }
                            if (onOpenProtectionMode != null) {
                                Surface(
                                    onClick = onOpenProtectionMode,
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = pillText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = pillText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (section == HealthCheckSection.PROFILE) Surface(
                        modifier = Modifier.padding(start = 12.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = scoreColor.copy(alpha = 0.14f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "${report.score}",
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = scoreColor,
                            )
                            Text(
                                text = scoreLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = scoreColor,
                            )
                        }
                    }
                }
            }

            if (section == HealthCheckSection.DEVICE) item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SectionHeader(
                        title = strings.healthConnectionHeader,
                        subtitle = state.dnsConnectionCheckedAtMillis?.let {
                            "${strings.checkedTimePrefix} ${formatRelativeSyncTime(it, isEnglish = isEnglish)}"
                        },
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onRetestConnection,
                        enabled = !state.isTestingDnsConnection,
                    ) {
                        if (state.isTestingDnsConnection) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.refresh,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                TonalGroup {
                    val conn = state.dnsConnectionTest
                    val androidDns = state.androidPrivateDns
                    val deviceStatus = resolveDeviceDnsVerificationState(
                        activeProfile = activeProfile,
                        dnsTest = conn,
                        androidDns = androidDns,
                        isTesting = state.isTestingDnsConnection,
                        error = state.dnsConnectionError,
                        allProfiles = state.profiles,
                    )
                    val androidMismatch = androidDns != null &&
                        androidDns.isDifferentNextDnsProfile(activeProfileId) &&
                        !activeProfileId.isNullOrBlank()
                    val androidReversed = androidDns != null &&
                        androidDns.isLikelyReversedFormat(activeProfileId)
                    when {
                        deviceStatus == DeviceDnsVerificationState.Checking -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                                Text(
                                    text = strings.healthConnectionChecking,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        deviceStatus == DeviceDnsVerificationState.CheckFailed -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    StatusDot(color = semantic.warning)
                                    Text(
                                        text = state.dnsConnectionError ?: strings.deviceStatusCheckFailed,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onRetestConnection,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(strings.reload)
                                }
                            }
                        }

                        deviceStatus == DeviceDnsVerificationState.VerifiedActiveProfile -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = strings.healthConnectionMatched,
                                    tint = semantic.success,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = strings.healthConnectionMatched,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    val details = listOfNotNull(
                                        conn?.protocol,
                                        conn?.server,
                                        conn?.deviceName,
                                    ).joinToString(" · ")
                                    if (details.isNotBlank()) {
                                        Text(
                                            text = details,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val otherMatchedProfile = if (conn != null && conn.isUsingNextDns) {
                                    state.profiles.firstOrNull { it.id != activeProfileId && conn.matchesProfile(it) }
                                } else {
                                    null
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = strings.healthConnectionNotUsing,
                                        tint = semantic.warning,
                                    )
                                    val extractedProfileId = androidDns?.extractedProfileId
                                    val headline = when {
                                        deviceStatus == DeviceDnsVerificationState.PrivateDnsOff -> strings.deviceStatusPrivateDnsOff
                                        androidReversed && !activeProfileId.isNullOrBlank() -> {
                                            String.format(
                                                Locale.ROOT,
                                                strings.androidPrivateDnsReversedFormat,
                                                activeProfileId,
                                            )
                                        }
                                        androidMismatch && !extractedProfileId.isNullOrBlank() && !activeProfileId.isNullOrBlank() -> {
                                            String.format(
                                                Locale.ROOT,
                                                strings.androidPrivateDnsMismatchFormat,
                                                extractedProfileId,
                                                activeProfileId,
                                            )
                                        }
                                        otherMatchedProfile != null -> {
                                            "${strings.healthConnectionDifferentProfilePrefix} ${otherMatchedProfile.name} (${otherMatchedProfile.id})"
                                        }
                                        conn != null && conn.isUsingNextDns && conn.isFingerprintToken -> {
                                            strings.healthConnectionDifferentProfileGeneric
                                        }
                                        conn != null && conn.isUsingNextDns && !conn.profileId.isNullOrBlank() -> {
                                            "${strings.healthConnectionDifferentProfilePrefix} ${conn.profileId}"
                                        }
                                        else -> strings.healthConnectionNotUsing
                                    }
                                    Text(
                                        text = headline,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(
                                    text = strings.healthConnectionNotUsingHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = privateDnsHostname,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { onCopyHostname(privateDnsHostname) },
                                            enabled = activeProfileId != null,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = strings.copy,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = { openNetworkSettings(context) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.openPhoneDnsSettings)
                                }
                            }
                        }
                    }

                    if (androidDns != null && androidDns.isSupported && deviceStatus != DeviceDnsVerificationState.VerifiedActiveProfile) {
                        GroupDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = strings.androidPrivateDnsActiveLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val normalizedHostname = androidDns.normalizedHostname
                            Text(
                                text = when {
                                    normalizedHostname != null -> normalizedHostname
                                    androidDns.isOpportunisticMode -> strings.androidPrivateDnsAutoMode
                                    androidDns.isOff -> strings.androidPrivateDnsOffMode
                                    else -> strings.androidPrivateDnsAutoOrOff
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = if (normalizedHostname != null) FontFamily.Monospace else FontFamily.Default,
                                fontWeight = FontWeight.Medium,
                                color = when {
                                    androidDns.matchesProfile(activeProfileId) -> semantic.success
                                    androidMismatch || androidReversed -> semantic.warning
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                            )
                            if (androidDns.extractedDeviceLabel != null) {
                                Text(
                                    text = strings.androidPrivateDnsDeviceLabelNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (section == HealthCheckSection.PROFILE) item {
                SectionHeader(title = strings.healthAuditHeader)
                Spacer(modifier = Modifier.height(6.dp))
                TonalGroup {
                    report.items.forEachIndexed { idx, item ->
                        val (icon, tint) = when (item.severity) {
                            HealthSeverity.GOOD -> Icons.Rounded.CheckCircle to semantic.success
                            HealthSeverity.INFO -> Icons.Rounded.Info to MaterialTheme.colorScheme.primary
                            HealthSeverity.WARNING -> Icons.Rounded.WarningAmber to semantic.warning
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = item.localizedTitle(isEnglish),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (item.scoreDelta < 0) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = tint.copy(alpha = 0.14f),
                                        ) {
                                            Text(
                                                text = "${item.scoreDelta} ${strings.scorePointsSuffix}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = tint,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = item.localizedMessage(isEnglish),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val fixAction = item.fixAction
                                val fixLabel = item.localizedFixLabel(isEnglish)
                                if (fixAction != null && !fixLabel.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    FilledTonalButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onApplyFix(fixAction)
                                        },
                                        enabled = canEdit,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = fixLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                            }
                        }
                        if (idx < report.items.lastIndex) {
                            GroupDivider()
                        }
                    }
                }
            }

            if (section == HealthCheckSection.PROFILE && report.warningCount > 0 && !state.isCustomProtection) item {
                FilledTonalButton(
                    onClick = onResetToSetAndForget,
                    enabled = canEdit && !state.isApplyingGuidePreset,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("${strings.resetToSetAndForgetTitle} (${state.selectedGuideRepo.displayName})")
                }
            }
        }
    }
}
