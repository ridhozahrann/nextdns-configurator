package id.ridhozahrann.nextdns.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.buildPrivateDnsHostname
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.DeviceDnsVerificationState
import id.ridhozahrann.nextdns.data.model.resolveDeviceDnsVerificationState
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingWizardSheet(
    state: AppUiState,
    onDeviceNameChange: (String) -> Unit,
    onCopyHostname: (String) -> Unit,
    onCheckDnsConnection: () -> Unit,
    onComplete: () -> Unit,
    onSelectReference: (GuideReferenceRepo?) -> Unit = {},
    onSelectTier: (YokoffingTier) -> Unit = {},
    onCompleteAndReview: () -> Unit = onComplete,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val semantic = NextDnsThemeTokens.semantic
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()
    LaunchedEffect(stepIndex) { scrollState.scrollTo(0) }

    val activeProfile = state.activeProfile
    val hostname = remember(activeProfile?.id, state.privateDnsDeviceName) {
        activeProfile?.let { buildPrivateDnsHostname(it.id, state.privateDnsDeviceName) }.orEmpty()
    }
    val verificationState = remember(
        activeProfile,
        state.dnsConnectionTest,
        state.androidPrivateDns,
        state.isTestingDnsConnection,
        state.dnsConnectionError,
        state.profiles,
    ) {
        resolveDeviceDnsVerificationState(
            activeProfile = activeProfile,
            dnsTest = state.dnsConnectionTest,
            androidDns = state.androidPrivateDns,
            isTesting = state.isTestingDnsConnection,
            error = state.dnsConnectionError,
            allProfiles = state.profiles,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onComplete,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = NextDnsThemeTokens.screenHorizontal)
                .padding(bottom = NextDnsThemeTokens.sheetBottom),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.onboardingTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = String.format(Locale.ROOT, strings.onboardingStepFormat, stepIndex + 1),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                TextButton(onClick = onComplete) {
                    Text(strings.onboardingSkip)
                }
            }

            LinearProgressIndicator(
                progress = { (stepIndex + 1) / 4f },
                modifier = Modifier.fillMaxWidth(),
            )

            when (stepIndex) {
                0 -> {
                    Text(
                        text = strings.chooseProtectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = strings.chooseProtectionBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ProtectionReferences(
                        selectedReference = state.selectedGuideRepo.takeUnless { state.isCustomProtection },
                        onSelectReference = { repo ->
                            if (repo != null && (state.isCustomProtection || repo != state.selectedGuideRepo)) {
                                onSelectTier(YokoffingTier.SET_AND_FORGET)
                            }
                            onSelectReference(repo)
                        },
                    )
                    if (!state.isCustomProtection) {
                        Text(strings.onboardingModeTitle, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold)
                        TonalGroup {
                            Column(modifier = Modifier.selectableGroup()) {
                                YokoffingTier.entries.forEachIndexed { index, tier ->
                                    if (index > 0) GroupDivider()
                                    val repo = state.selectedGuideRepo
                                    val description = when (tier) {
                                        YokoffingTier.SET_AND_FORGET -> strings.presetEverydayImpact
                                        YokoffingTier.RECOMMENDED -> if (repo == GuideReferenceRepo.KHANH) strings.presetHomeImpact
                                            else strings.presetBalancedImpact
                                        YokoffingTier.STRICT -> if (repo == GuideReferenceRepo.KHANH) strings.presetOfficeImpact
                                            else strings.presetStrictImpact
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().selectable(
                                            selected = tier == state.selectedYokoffingTier,
                                            role = Role.RadioButton,
                                            onClick = { onSelectTier(tier) },
                                        ).padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        RadioButton(selected = tier == state.selectedYokoffingTier, onClick = null)
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(tier.localizedLabel(strings.isEnglish, repo),
                                                style = MaterialTheme.typography.titleSmall)
                                            Text(description, style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    TonalGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = semantic.success,
                                )
                                Text(
                                    text = strings.onboardingStep1Title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = strings.onboardingStep1Body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (activeProfile != null) {
                                Text(
                                    text = "${activeProfile.name} (${activeProfile.id})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            OutlinedTextField(
                                value = state.privateDnsDeviceName,
                                onValueChange = onDeviceNameChange,
                                label = { Text(strings.deviceNameLabel) },
                                placeholder = { Text(strings.deviceNamePlaceholder) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (hostname.isNotBlank()) {
                                Text(
                                    text = hostname,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                2 -> {
                    TonalGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Dns,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = strings.onboardingStep2Title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = strings.onboardingStep2Body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = strings.onboardingStep2Instructions,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (hostname.isNotBlank()) {
                                Text(
                                    text = hostname,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                FilledTonalButton(
                                    onClick = { onCopyHostname(hostname) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.copy)
                                }
                            }
                            OutlinedButton(
                                onClick = { openNetworkSettings(context) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.openPhoneDnsSettings)
                            }
                        }
                    }
                }

                else -> {
                    val (statusLabel, statusTint) = when (verificationState) {
                        DeviceDnsVerificationState.Checking -> strings.deviceStatusChecking to MaterialTheme.colorScheme.primary
                        DeviceDnsVerificationState.VerifiedActiveProfile -> strings.deviceStatusVerified to semantic.success
                        is DeviceDnsVerificationState.DifferentProfile -> {
                            val label = verificationState.detectedProfileLabel?.let {
                                "${strings.deviceStatusDifferentProfile}: $it"
                            } ?: strings.deviceStatusDifferentProfile
                            label to semantic.warning
                        }
                        DeviceDnsVerificationState.ReversedHostname -> strings.deviceStatusReversedHostname to semantic.warning
                        DeviceDnsVerificationState.PrivateDnsOff -> strings.deviceStatusPrivateDnsOff to semantic.warning
                        DeviceDnsVerificationState.NotUsingNextDns -> strings.deviceStatusNotUsingNextDns to MaterialTheme.colorScheme.error
                        DeviceDnsVerificationState.CheckFailed -> strings.deviceStatusCheckFailed to MaterialTheme.colorScheme.error
                        DeviceDnsVerificationState.Unverified -> strings.deviceStatusUnverified to MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    TonalGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = strings.onboardingStep3Title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = strings.onboardingStep3Body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                when (verificationState) {
                                    DeviceDnsVerificationState.Checking -> CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    DeviceDnsVerificationState.VerifiedActiveProfile -> Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = semantic.success,
                                    )
                                    else -> Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = statusTint,
                                    )
                                }
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = statusTint,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            FilledTonalButton(
                                onClick = onCheckDnsConnection,
                                enabled = !state.isTestingDnsConnection,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.checkAction)
                            }
                            if (verificationState != DeviceDnsVerificationState.VerifiedActiveProfile) {
                                OutlinedButton(
                                    onClick = { openNetworkSettings(context) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(strings.openPhoneDnsSettings)
                                }
                                Text(strings.onboardingOtherDeviceHint, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (stepIndex > 0) {
                    ActionButton(
                        text = strings.onboardingBack,
                        onClick = { stepIndex-- },
                        modifier = Modifier.weight(1f),
                        style = ActionButtonStyle.OUTLINED,
                    )
                }
                ActionButton(
                    text = when {
                        stepIndex < 3 -> strings.onboardingNext
                        state.isCustomProtection -> strings.onboardingFinish
                        else -> strings.onboardingReviewPreset
                    },
                    onClick = {
                        if (stepIndex < 3) {
                            stepIndex++
                        } else if (state.isCustomProtection) {
                            onComplete()
                        } else {
                            onCompleteAndReview()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            if (stepIndex == 3 && !state.isCustomProtection) {
                TextButton(onClick = onComplete, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.onboardingFinishLater)
                }
            }
        }
    }
}
