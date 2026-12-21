package id.ridhozahrann.nextdns

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.core.storage.InMemoryApiKeyStore
import id.ridhozahrann.nextdns.core.storage.InMemoryPreferencesStore
import id.ridhozahrann.nextdns.data.api.NextDnsApiClient
import id.ridhozahrann.nextdns.data.api.NextDnsRepository
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.MultiRepoGuideRepository
import id.ridhozahrann.nextdns.data.guide.StaticYokoffingGuideRepository
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingToggleItem
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DnsConnectionTestResult
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.LogReason
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.data.model.LogsPage
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.ui.screens.AuthScreen
import id.ridhozahrann.nextdns.ui.screens.HomeShell
import id.ridhozahrann.nextdns.ui.state.AuthStage
import id.ridhozahrann.nextdns.ui.state.MainViewModel
import id.ridhozahrann.nextdns.ui.theme.NextDnsTheme
import okhttp3.OkHttpClient
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class ProfileJourneyTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun signInSearchBlockedQueryManageRulesAndRestoreBackup() {
        val strings = AppStrings.En
        val repository = JourneyRepository()
        val viewModel = composeRule.runOnIdle {
            MainViewModel(
                repository = repository,
                keyStore = InMemoryApiKeyStore(),
                prefsStore = InMemoryPreferencesStore(onboardingCompleted = false),
                catalog = FeatureCatalog.EMPTY,
                guideRepository = MultiRepoGuideRepository(
                    GuideReferenceRepo.entries.associateWith { repo ->
                        StaticYokoffingGuideRepository(
                            YokoffingGuideData(
                                repo = repo,
                                toggles = listOf(
                                    YokoffingToggleItem(
                                        id = "dns-rebinding",
                                        section = "security",
                                        apiKey = "dnsRebinding",
                                        heading = "DNS Rebinding",
                                        title = "DNS Rebinding comparison",
                                        recommended = repo == GuideReferenceRepo.YOKOFFING,
                                        rationale = "Compare local network protection.",
                                    ),
                                ),
                            ),
                        )
                    },
                ),
                debounceMillis = 0,
            )
        }
        try {
            composeRule.setContent {
                val state by viewModel.uiState.collectAsState()
                CompositionLocalProvider(LocalStrings provides strings) {
                    NextDnsTheme(themeMode = AppThemeMode.LIGHT) {
                        when (state.authStage) {
                            AuthStage.UNAUTHENTICATED -> AuthScreen(
                                isLoading = state.isAuthenticating,
                                errorMessage = state.authError,
                                onSubmitApiKey = viewModel::loginWithApiKey,
                            )
                            AuthStage.AUTHENTICATED -> HomeShell(state = state, viewModel = viewModel)
                            else -> Unit
                        }
                    }
                }
            }

            val keyField = hasSetTextAction() and hasText(strings.apiKeyLabel)
            composeRule.onNode(keyField).performTextInput("emulator_fixture_key_only")
            composeRule.onNodeWithText(strings.connectAccount).performScrollTo().performClick()
            composeRule.waitUntil(5_000) { viewModel.uiState.value.showOnboardingWizard }
            composeRule.onNodeWithText(strings.chooseProtectionTitle).performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText(strings.customProtectionTitle).performScrollTo().performClick()
            composeRule.runOnIdle { check(viewModel.uiState.value.isCustomProtection) }
            composeRule.onNodeWithText(strings.onboardingNext).performScrollTo().performClick()
            composeRule.onNodeWithText(strings.onboardingStep1Title).performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText(strings.onboardingNext).performScrollTo().performClick()
            composeRule.onNodeWithText(strings.onboardingNext).performScrollTo().performClick()
            composeRule.onNodeWithText(strings.checkAction).performScrollTo().performClick()
            composeRule.waitUntil(5_000) {
                val state = viewModel.uiState.value
                state.dnsConnectionTest != null && state.hasLoadedProfileData
            }
            composeRule.onNodeWithText(strings.onboardingFinish).performScrollTo().performClick()
            val homeList = composeRule.onNode(hasScrollToNodeAction())
            homeList.performScrollToNode(hasText(strings.deviceStatusVerified))
            composeRule.onNodeWithText(strings.deviceStatusVerified).assertIsDisplayed()
            homeList.performScrollToNode(hasText(strings.profileHealthNoCriticalIssues))
            composeRule.onNodeWithText(strings.profileHealthNoCriticalIssues).assertIsDisplayed()
            composeRule.runOnIdle { check(repository.logsRequests == 0) }

            homeList.performScrollToNode(hasText(strings.customProtectionTitle))
            composeRule.onNodeWithText(strings.customProtectionTitle).performClick()
            composeRule.onNodeWithText(strings.customCompareTitle).assertIsDisplayed()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodes(hasText("Yokoffing · Set & Forget", substring = true))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            val comparisonList = composeRule.onNodeWithTag("custom-protection-comparison")
            comparisonList.performScrollToNode(hasText("DNS Rebinding comparison"))
            composeRule.onNodeWithText("DNS Rebinding comparison").assertIsDisplayed()
            composeRule.onNode(
                hasAnyAncestor(hasTestTag("custom-comparison-row:DNS Rebinding comparison")) and
                    hasText(strings.customCompareOff),
            ).assertIsDisplayed()
            comparisonList.performScrollToNode(hasText(strings.customCompareEdit))
            composeRule.onNodeWithText(strings.customCompareEdit).performClick()
            composeRule.onNodeWithText(strings.sectionProfileControls).assertIsDisplayed()

            composeRule.onNodeWithText(strings.navHome).performClick()
            homeList.performScrollToNode(hasText(strings.troubleshooterTitle))
            composeRule.onNodeWithText(strings.troubleshooterTitle).performClick()
            composeRule.onNodeWithText(strings.troubleshooterSheetTitle).assertIsDisplayed()
            composeRule.waitUntil(5_000) { viewModel.uiState.value.recentBlockedLogs.isNotEmpty() }
            composeRule.onNode(hasSetTextAction()).performTextInput(repository.blockedDomain)
            composeRule.onNodeWithTag("troubleshooter-list").performScrollToNode(hasText(strings.openBlockedLogsAction))
            composeRule.onNodeWithText(strings.openBlockedLogsAction).performClick()
            composeRule.waitUntil(5_000) {
                val state = viewModel.uiState.value
                !state.isLoadingLogs && state.logs.any { it.domain == repository.blockedDomain } &&
                    state.logStatusFilter == LogStatusFilter.BLOCKED &&
                    state.logSearchQuery == repository.blockedDomain &&
                    state.logDeviceFilterId == repository.deviceId
            }
            composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(strings.whyBlockedAction))
            composeRule.onNodeWithText(strings.navHome).performClick()
            composeRule.onNodeWithText(strings.navLogs).performClick()
            composeRule.onNodeWithText(strings.whyBlockedAction).assertIsDisplayed()
            composeRule.onNodeWithText(strings.whyBlockedAction).performClick()
            composeRule.onNodeWithText(strings.whyBlockedReasonsTitle).performScrollTo().assertIsDisplayed()
            val allowLabel = String.format(Locale.ROOT, strings.whyBlockedAllowExactFormat, repository.blockedDomain)
            composeRule.onNodeWithText(allowLabel).performScrollTo().performClick()
            composeRule.waitUntil(5_000) { viewModel.uiState.value.allowlist.any { it.id == repository.blockedDomain } }

            composeRule.onNodeWithText(strings.whyBlockedAction).performClick()
            composeRule.onNodeWithText(strings.viewInAllowlistAction).performScrollTo().performClick()
            composeRule.runOnIdle {
                check(viewModel.uiState.value.activeListType == DomainListType.ALLOWLIST)
                check(viewModel.uiState.value.listSearchQuery == repository.blockedDomain)
            }
            val ruleSwitch = String.format(Locale.ROOT, strings.domainRuleSwitchFormat, repository.blockedDomain)
            composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(repository.blockedDomain))
            composeRule.onNodeWithContentDescription(ruleSwitch).performClick()
            composeRule.waitUntil(5_000) { viewModel.uiState.value.allowlist.any { !it.active } }
            composeRule.onNodeWithText(strings.pausedNotDeleted).assertIsDisplayed()
            composeRule.onNodeWithContentDescription(ruleSwitch).performClick()
            composeRule.waitUntil(5_000) { viewModel.uiState.value.allowlist.singleOrNull()?.active == true }
            val backup = composeRule.runOnIdle { checkNotNull(viewModel.exportActiveProfileBackupJson()) }

            composeRule.onNodeWithText("Denylist").performClick()
            composeRule.onNodeWithText(strings.undo).assertIsDisplayed()
            composeRule.onNodeWithContentDescription("${strings.addToTitlePrefix} Denylist").performClick()
            composeRule.onNode(hasSetTextAction() and hasText(strings.domainFieldLabel))
                .performTextInput("extra.example.com")
            composeRule.onNodeWithText(strings.blockDomainAction).performClick()
            composeRule.waitUntil(5_000) { viewModel.uiState.value.denylist.any { it.id == "extra.example.com" } }

            composeRule.onNodeWithText(strings.navSettings).performClick()
            composeRule.onNodeWithText(strings.sectionProfileControls).assertIsDisplayed()
            composeRule.onNodeWithText(strings.sectionBackupAndHistory).performClick()
            composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(strings.restoreBackupRowTitle))
            composeRule.onNodeWithText(strings.navHome).performClick()
            composeRule.onNodeWithText(strings.navSettings).performClick()
            composeRule.onNodeWithText(strings.restoreBackupRowTitle).assertIsDisplayed()
            composeRule.onNodeWithText(strings.restoreBackupRowTitle).performClick()
            composeRule.onNodeWithText(strings.pasteJsonDialogTitle).performClick()
            composeRule.onNode(hasSetTextAction() and hasText(strings.pasteJsonHint)).performTextReplacement(backup)
            composeRule.onNodeWithText(strings.reviewBackupAction).performClick()
            composeRule.onNodeWithText(strings.importConfirmTitle).assertIsDisplayed()
            composeRule.runOnIdle { check(viewModel.uiState.value.denylist.any { it.id == "extra.example.com" }) }
            composeRule.onNodeWithText(strings.rollbackRestoreAction).performClick()
            composeRule.waitUntil(5_000) {
                val state = viewModel.uiState.value
                state.denylist.isEmpty() && state.profileSnapshots.isNotEmpty() &&
                    !state.isApplyingGuidePreset && state.allowlist.singleOrNull() == DomainRule(
                        repository.blockedDomain,
                        active = true,
                    )
            }
        } finally {
            composeRule.runOnIdle { viewModel.dispose() }
        }
    }

    private class JourneyRepository : NextDnsRepository by NextDnsApiClient(
        client = OkHttpClient.Builder()
            .addInterceptor { error("Unexpected network call in the emulator fixture") }
            .build(),
    ) {
        val blockedDomain = "media.example.com"
        val deviceId = "pixel-fixture"
        var logsRequests = 0
            private set
        private val profile = NextDnsProfile(id = "abc123", name = "Emulator profile")
        private var config = ProfileFullConfig(
            security = SecurityConfig(boolToggles = mapOf("threatIntelligenceFeeds" to true, "dnsRebinding" to true)),
            privacy = PrivacyConfig(activeBlocklistIds = setOf("oisd")),
            parentalControl = ParentalControlConfig(),
            settings = SettingsConfig(boolToggles = mapOf("logs.enabled" to true, "csam" to true)),
            denylist = emptyList(),
            allowlist = emptyList(),
        )

        override suspend fun getProfiles(apiKey: String) = listOf(profile)

        override suspend fun getProfileFull(apiKey: String, profileId: String, locale: String?) = config

        override suspend fun testDnsConnection() = DnsConnectionTestResult(status = "ok", profileId = profile.id, deviceName = "Pixel")

        override suspend fun getLogs(
            apiKey: String,
            profileId: String,
            status: String?,
            search: String?,
            device: String?,
            cursor: String?,
            limit: Int,
            locale: String?,
        ): LogsPage {
            logsRequests++
            val blocked = DnsLogEntry(
                timestamp = null,
                domain = blockedDomain,
                status = "blocked",
                deviceId = deviceId,
                deviceName = "Pixel",
                reasonDetails = listOf(LogReason(id = "blocklist:oisd", name = "OISD")),
            )
            val matches = (status == null || status == blocked.status) &&
                blockedDomain.contains(search.orEmpty()) && (device == null || device == deviceId)
            return LogsPage(if (matches) listOf(blocked) else emptyList(), nextCursor = null)
        }

        override suspend fun getAnalyticsSummary(
            apiKey: String, profileId: String, from: String?, device: String?, locale: String?,
        ) = AnalyticsStatusSummary(totalQueries = 1, blockedQueries = 1)

        override suspend fun getAnalyticsStatusSummary(
            apiKey: String, profileId: String, from: String?, device: String?, locale: String?,
        ) = getAnalyticsSummary(apiKey, profileId, from, device, locale)

        override suspend fun getDomainList(apiKey: String, profileId: String, type: DomainListType) = rules(type)

        override suspend fun addDomain(apiKey: String, profileId: String, type: DomainListType, domain: String) {
            writeRules(type, rules(type) + DomainRule(domain, active = true))
        }

        override suspend fun patchDomainActive(
            apiKey: String, profileId: String, type: DomainListType, domain: String, active: Boolean,
        ) {
            writeRules(type, rules(type).map { if (it.id == domain) it.copy(active = active) else it })
        }

        override suspend fun deleteDomain(apiKey: String, profileId: String, type: DomainListType, domain: String) {
            writeRules(type, rules(type).filterNot { it.id == domain })
        }

        private fun rules(type: DomainListType) = if (type == DomainListType.DENYLIST) config.denylist else config.allowlist

        private fun writeRules(type: DomainListType, rules: List<DomainRule>) {
            config = if (type == DomainListType.DENYLIST) config.copy(denylist = rules) else config.copy(allowlist = rules)
        }
    }
}
