package id.ridhozahrann.nextdns

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.ridhozahrann.nextdns.core.backup.ProfileConfigDiffSummary
import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotSummary
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.guide.YokoffingToggleItem
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.AnalyticsRange
import id.ridhozahrann.nextdns.data.model.DeviceDnsVerificationState
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.LiveLogRefreshInterval
import id.ridhozahrann.nextdns.data.model.LogReason
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.data.model.StatusSeriesBucket
import id.ridhozahrann.nextdns.ui.components.OnboardingWizardSheet
import id.ridhozahrann.nextdns.ui.components.ActionButton
import id.ridhozahrann.nextdns.ui.components.ProfileCompareSheet
import id.ridhozahrann.nextdns.ui.components.ProfileSwitcherSheet
import id.ridhozahrann.nextdns.ui.components.RollbackSnapshotsSheet
import id.ridhozahrann.nextdns.ui.components.SyncStatusBanner
import id.ridhozahrann.nextdns.ui.components.WhyBlockedSheet
import id.ridhozahrann.nextdns.ui.screens.AppLockScreen
import id.ridhozahrann.nextdns.ui.screens.AnalyticsTimelineChart
import id.ridhozahrann.nextdns.ui.screens.CustomProtectionSheet
import id.ridhozahrann.nextdns.ui.screens.AuthScreen
import id.ridhozahrann.nextdns.ui.screens.HomeScreen
import id.ridhozahrann.nextdns.ui.screens.HomeStatusSection
import id.ridhozahrann.nextdns.ui.screens.ListsScreen
import id.ridhozahrann.nextdns.ui.screens.LogsScreen
import id.ridhozahrann.nextdns.ui.screens.ProfileHealthStatus
import id.ridhozahrann.nextdns.ui.screens.SettingsScreen
import id.ridhozahrann.nextdns.ui.screens.TroubleshooterSheet
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.state.SyncStatus
import id.ridhozahrann.nextdns.ui.theme.NextDnsTheme
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class CriticalFlowsComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun primaryActionButtonSupportsLargeTextAndPreventsRepeatedLoadingActions() {
        var loading by mutableStateOf(false)
        var clicks = 0
        val label = "Review selected protection settings"
        composeRule.setContent {
            CompactDarkHost {
                ActionButton(
                    text = if (loading) AppStrings.En.savingChanges else label,
                    onClick = {
                        clicks++
                        loading = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    loading = loading,
                )
            }
        }

        composeRule.onNodeWithText(label)
            .assertHeightIsAtLeast(48.dp)
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        composeRule.onNodeWithText(AppStrings.En.savingChanges)
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(1, clicks) }
    }

    @Test
    fun profileSwitcherHighlightsActiveProfileAndFindsAnotherProfile() {
        val strings = AppStrings.En
        val profiles = (1..6).map { NextDnsProfile(id = "abc00$it", name = "Profile $it") }
        var selected: NextDnsProfile? = null
        composeRule.setContent {
            CompactDarkHost {
                ProfileSwitcherSheet(
                    profiles = profiles,
                    activeProfile = profiles.last(),
                    onSelectProfile = { selected = it },
                    onCopyHostname = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithText(strings.activeProfileLabel).assertIsDisplayed()
        composeRule.onNodeWithText(profiles.last().name).assertIsSelected()

        composeRule.onNode(hasSetTextAction() and hasText(strings.searchProfilesLabel))
            .performTextInput("abc002")
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(profiles[1].name))
        composeRule.onNodeWithText(profiles[1].name).performClick()
        composeRule.runOnIdle { assertEquals(profiles[1], selected) }
    }

    @Test
    fun syncFeedbackShowsSavingSuccessAndFailureWithLargeText() {
        val strings = AppStrings.En
        var status by mutableStateOf<SyncStatus>(SyncStatus.Saving)
        composeRule.setContent {
            CompactDarkHost { SyncStatusBanner(syncStatus = status) }
        }
        composeRule.onNodeWithText(strings.savingChanges).assertIsDisplayed()
        composeRule.runOnIdle { status = SyncStatus.Saved(strings.savedDefault) }
        composeRule.onNodeWithText(strings.savedDefault).assertIsDisplayed()
        composeRule.runOnIdle { status = SyncStatus.Error(strings.saveFailedUnchanged) }
        composeRule.onNodeWithText(strings.saveFailedUnchanged).assertIsDisplayed()
    }

    @Composable
    private fun TestScreenHost(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalStrings provides AppStrings.En) {
            NextDnsTheme(themeMode = AppThemeMode.LIGHT) {
                content()
            }
        }
    }

    @Composable
    private fun CompactDarkHost(content: @Composable () -> Unit) {
        val density = LocalDensity.current.density
        CompositionLocalProvider(
            LocalStrings provides AppStrings.En,
            LocalDensity provides Density(density, fontScale = 1.3f),
        ) {
            NextDnsTheme(themeMode = AppThemeMode.DARK) {
                Box(Modifier.width(320.dp).fillMaxHeight()) { content() }
            }
        }
    }

    @Test
    fun compactDarkHomeKeepsQuerySummaryReadable() {
        val strings = AppStrings.En
        composeRule.setContent {
            CompactDarkHost {
                HomeScreen(
                    state = AppUiState(
                        activeProfile = NextDnsProfile(id = "abc123", name = "Personal"),
                        hasLoadedProfileData = true,
                        analytics = AnalyticsStatusSummary(totalQueries = 500, blockedQueries = 100),
                    ),
                    onRefresh = {},
                    onSelectTier = {},
                    onApplyFullGuide = { _, _, _, _, _ -> },
                    onSyncGuide = {},
                    onToggleSectionBoolean = { _, _, _, _ -> },
                    onApplyBlocklistTier = {},
                    onUpdateLogLocation = {},
                    onApplyTldPack = { _, _ -> },
                    onToggleTld = { _, _ -> },
                    onApplyDomainPack = { _, _ -> },
                    onOpenTroubleshooter = {},
                    onAllowDomainQuick = {},
                    onResetToSetAndForget = {},
                )
            }
        }

        val list = composeRule.onNode(hasScrollToNodeAction())
        list.performScrollToNode(hasText("20%"))
        composeRule.onNodeWithText(strings.queriesLabel).assertIsDisplayed()
        composeRule.onNodeWithText(strings.blockedLabel).assertIsDisplayed()
        composeRule.onNodeWithText("20%").assertIsDisplayed()
    }

    @Test
    fun compactDarkLogsKeepBlockedDomainAndReasonActionVisible() {
        val entry = DnsLogEntry(
            timestamp = null,
            domain = "media-cdn.example.com",
            status = "blocked",
            reasonDetails = listOf(LogReason(id = "blocklist:oisd", name = "OISD")),
        )
        composeRule.setContent {
            CompactDarkHost {
                LogsScreen(
                    state = AppUiState(logs = listOf(entry)),
                    onSearchChange = {},
                    onSelectStatus = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onQuickAddDomain = { _, _ -> },
                    onCopyDomain = {},
                )
            }
        }

        val list = composeRule.onNode(hasScrollToNodeAction())
        list.performScrollToNode(hasText(AppStrings.En.whyBlockedAction))
        composeRule.onNodeWithText(entry.domain).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.whyBlockedAction).assertIsDisplayed().performClick()
        composeRule.onNodeWithText(AppStrings.En.whyBlockedMenuTitle).assertIsDisplayed()
    }

    @Test
    fun warningContainerTextHasContrastInBothThemes() {
        composeRule.setContent {
            for (mode in listOf(AppThemeMode.LIGHT, AppThemeMode.DARK)) {
                NextDnsTheme(themeMode = mode) {
                    val colors = NextDnsThemeTokens.semantic
                    val background = colors.warningContainer.luminance()
                    val foreground = colors.onWarningContainer.luminance()
                    val contrast = (maxOf(background, foreground) + 0.05f) /
                        (minOf(background, foreground) + 0.05f)
                    assertTrue("Warning contrast in $mode was $contrast", contrast >= 4.5f)
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun comparisonStatusColorsAreGreenAndYellowWithReadableText() {
        composeRule.setContent {
            for (mode in listOf(AppThemeMode.LIGHT, AppThemeMode.DARK)) {
                NextDnsTheme(themeMode = mode) {
                    val colors = NextDnsThemeTokens.semantic
                    val enabled = colors.successContainer
                    val disabled = colors.offContainer
                    assertTrue(enabled.green > enabled.red && enabled.green > enabled.blue)
                    assertTrue(disabled.red > disabled.blue && disabled.green > disabled.blue)
                    for ((background, foreground) in listOf(
                        enabled to colors.onSuccessContainer,
                        disabled to colors.onOffContainer,
                    )) {
                        val bg = background.luminance()
                        val fg = foreground.luminance()
                        val contrast = (maxOf(bg, fg) + 0.05f) / (minOf(bg, fg) + 0.05f)
                        assertTrue("Comparison contrast in $mode was $contrast", contrast >= 4.5f)
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun customComparisonShowsMatchingSettingsByDefaultAndCanFilterDifferences() {
        val strings = AppStrings.En
        val guides = GuideReferenceRepo.entries.associateWith { repo ->
            YokoffingGuideData(
                repo = repo,
                toggles = listOf(
                    YokoffingToggleItem(
                        id = "matching", section = "security", apiKey = "threatIntelligenceFeeds",
                        heading = "Matching setting", title = "Matching setting",
                        recommended = true, rationale = "Shared recommendation",
                    ),
                    YokoffingToggleItem(
                        id = "different", section = "security", apiKey = "dnsRebinding",
                        heading = "Different setting", title = "Different setting",
                        recommended = repo == GuideReferenceRepo.YOKOFFING, rationale = "Different recommendation",
                    ),
                ),
            )
        }
        composeRule.setContent {
            CompactDarkHost {
                CustomProtectionSheet(
                    state = AppUiState(security = SecurityConfig(
                        boolToggles = mapOf("threatIntelligenceFeeds" to true, "dnsRebinding" to true),
                    )),
                    loadComparisonGuides = { guides },
                    onSelectGuideRepo = {},
                    onOpenProfileSettings = {},
                    onDismiss = {},
                )
            }
        }

        val list = composeRule.onNodeWithTag("custom-protection-comparison")
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasText(strings.customCompareAll)).fetchSemanticsNodes().isNotEmpty()
        }
        list.performScrollToNode(hasText("Matching setting"))
        composeRule.onNodeWithText("Matching setting").assertIsDisplayed()
        val enabledInMatching = hasAnyAncestor(hasTestTag("custom-comparison-row:Matching setting")) and
            hasText(strings.customCompareOn)
        assertEquals(3, composeRule.onAllNodes(enabledInMatching).fetchSemanticsNodes().size)

        list.performScrollToNode(hasText(strings.customCompareDifferences))
        composeRule.onNodeWithText(strings.customCompareDifferences).performClick()
        list.performScrollToNode(hasText("Different setting"))
        val differentRow = hasAnyAncestor(hasTestTag("custom-comparison-row:Different setting"))
        composeRule.onNode(differentRow and hasText(strings.customCompareOff)).assertIsDisplayed()
        composeRule.onNodeWithText("Matching setting").assertDoesNotExist()
    }

    @Test
    fun queryActivityChartShowsExactIntervalCountsAndSupportsTapAndNavigation() {
        val strings = AppStrings.En
        val series = listOf(
            StatusSeriesBucket(index = 0, defaultCount = 50, blockedCount = 20, allowedCount = 3),
            StatusSeriesBucket(index = 1, defaultCount = 0, blockedCount = 0, allowedCount = 0),
            StatusSeriesBucket(index = 2, defaultCount = 215, blockedCount = 5, allowedCount = 4),
        )
        composeRule.setContent {
            CompactDarkHost {
                AnalyticsTimelineChart(series, AnalyticsRange.LAST_24H)
            }
        }
        fun intervalLabel(index: Int) = String.format(Locale.ROOT, strings.analyticsIntervalFormat, index, 3, "1h")
        composeRule.onNodeWithText(intervalLabel(3)).assertIsDisplayed()
        composeRule.onNodeWithText("224").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(strings.analyticsNextInterval).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(strings.analyticsPreviousInterval).performClick()
        composeRule.onNodeWithText(intervalLabel(2)).assertIsDisplayed()

        composeRule.onNodeWithTag("query-activity-chart").performTouchInput {
            click(Offset(width * 0.1f, height * 0.5f))
        }
        composeRule.onNodeWithText(intervalLabel(1)).assertIsDisplayed()
        composeRule.onNodeWithText("73").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(strings.analyticsPreviousInterval).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(strings.analyticsNextInterval).assertIsEnabled()
    }

    @Test
    fun authScreen_validatesShortApiKey_andSubmitsValidKey() {
        var submittedKey: String? = null
        composeRule.setContent {
            TestScreenHost {
                AuthScreen(
                    isLoading = false,
                    errorMessage = null,
                    onSubmitApiKey = { key, _ -> submittedKey = key },
                )
            }
        }

        val apiKeyField = hasSetTextAction() and hasText(AppStrings.En.apiKeyLabel)
        composeRule.onNode(apiKeyField).performTextInput("short")

        composeRule.onNodeWithText(
            String.format(Locale.ROOT, AppStrings.En.authApiKeyMinLengthFormat, 16)
        ).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.connectAccount).assertIsNotEnabled()
        assertNull(submittedKey)

        composeRule.onNode(apiKeyField).performTextReplacement("nextdns_valid_api_key_123456")
        composeRule.onNodeWithText(AppStrings.En.connectAccount).performClick()

        assertEquals("nextdns_valid_api_key_123456", submittedKey)
    }

    @Test
    fun homeScreen_reviewsPresetImpactBeforeApplying() {
        var applyConfirmed = false
        var cleanExistingRules = true
        composeRule.setContent {
            TestScreenHost {
                HomeScreen(
                    state = AppUiState(
                        activeProfile = NextDnsProfile(id = "abc123", name = "Personal"),
                        hasLoadedProfileData = true,
                        isLoadingConfig = false,
                        yokoffingGuide = YokoffingGuideData(
                            recommendedParentalCategories = mapOf(YokoffingTier.SET_AND_FORGET to listOf("social-networks")),
                        ),
                        privacy = PrivacyConfig(activeBlocklistIds = setOf("hagezi-multi-normal", "oisd")),
                        denylist = listOf(DomainRule(id = "custom.example", active = true)),
                        allowlist = listOf(DomainRule(id = "social.example", active = true)),
                    ),
                    onRefresh = {},
                    onSelectTier = {},
                    onApplyFullGuide = { _, _, _, cleanLists, _ ->
                        applyConfirmed = true
                        cleanExistingRules = cleanLists
                    },
                    onSyncGuide = {},
                    onToggleSectionBoolean = { _, _, _, _ -> },
                    onApplyBlocklistTier = {},
                    onUpdateLogLocation = {},
                    onApplyTldPack = { _, _ -> },
                    onToggleTld = { _, _ -> },
                    onApplyDomainPack = { _, _ -> },
                    onOpenTroubleshooter = {},
                    onAllowDomainQuick = {},
                    onResetToSetAndForget = {},
                )
            }
        }

        val modeRowMatcher = hasText(AppStrings.En.protectionModeLabel)
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(modeRowMatcher)
        composeRule.onNode(modeRowMatcher).performClick()

        val dailyLabel = YokoffingTier.SET_AND_FORGET.localizedLabel(isEnglish = true)
        val strictLabel = YokoffingTier.STRICT.localizedLabel(isEnglish = true)
        composeRule.onNodeWithText(dailyLabel).assertIsDisplayed()
        composeRule.onNodeWithText(strictLabel).assertDoesNotExist()
        composeRule.onNodeWithText(AppStrings.En.protectionMoreOptions).performScrollTo().performClick()
        composeRule.onNodeWithText(strictLabel).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.protectionAdvancedOptions).performScrollTo().performClick()
        composeRule.onNodeWithText(AppStrings.En.guideReferenceLabel, substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.protectionFewerOptions).performScrollTo().performClick()
        composeRule.onNodeWithText(dailyLabel).performScrollTo().performClick()
        composeRule.onNodeWithText(String.format(Locale.ROOT, AppStrings.En.presetReviewFormat, dailyLabel))
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText(AppStrings.En.presetAppAccessTitle).assertIsDisplayed()
        composeRule.onNodeWithText("social networks", substring = true, ignoreCase = true).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.applyDialogCleanListsTitle).assertDoesNotExist()
        composeRule.onNodeWithText(AppStrings.En.presetFilterImpact).assertDoesNotExist()
        composeRule.onNodeWithText(AppStrings.En.presetAdjustChanges).performScrollTo().performClick()
        composeRule.onNodeWithText(AppStrings.En.applyDialogCleanListsTitle).performScrollTo().performClick()
        composeRule.onNodeWithText(AppStrings.En.presetFilterImpact).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(String.format(Locale.ROOT, AppStrings.En.presetAllowlistCleanupFormat, 1))
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.cancel).performClick()
        assertFalse(applyConfirmed)
        composeRule.onNodeWithText(String.format(Locale.ROOT, AppStrings.En.presetReviewFormat, dailyLabel))
            .performScrollTo()
            .performClick()

        val confirmButtonMatcher = hasText(AppStrings.En.applyNow, substring = true) and androidx.compose.ui.test.hasClickAction()
        composeRule.onNode(confirmButtonMatcher).assertIsDisplayed().performClick()

        assertTrue(applyConfirmed)
        assertFalse(cleanExistingRules)
    }

    @Test
    fun homeStatus_showsDeviceAndProfileSeparately_andChangesThePrimaryAction() {
        val device = mutableStateOf<DeviceDnsVerificationState>(DeviceDnsVerificationState.PrivateDnsOff)
        var deviceDetailsOpened = false
        var profileDetailsOpened = false
        composeRule.setContent {
            TestScreenHost {
                HomeStatusSection(
                    device = device.value,
                    profile = ProfileHealthStatus.NEEDS_ATTENTION,
                    profileIssue = "No blocklists enabled",
                    profileError = null,
                    onOpenDeviceDetails = { deviceDetailsOpened = true },
                    onOpenProfileDetails = { profileDetailsOpened = true },
                    onCheckConnection = {},
                    onRetryProfile = {},
                )
            }
        }

        composeRule.onNodeWithText(AppStrings.En.devicePrivateDnsTitle).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.profileHealthTitle).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.deviceStatusPrivateDnsOff).assertIsDisplayed()
        composeRule.onNodeWithText("No blocklists enabled").assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.reviewProfileIssuesAction).assertDoesNotExist()
        composeRule.onNodeWithText(AppStrings.En.setUpPrivateDnsAction).performClick()
        assertTrue(deviceDetailsOpened)

        composeRule.runOnIdle { device.value = DeviceDnsVerificationState.VerifiedActiveProfile }
        composeRule.onNodeWithText(AppStrings.En.setUpPrivateDnsAction).assertDoesNotExist()
        composeRule.onNodeWithText(AppStrings.En.reviewProfileIssuesAction).performClick()
        assertTrue(profileDetailsOpened)
    }

    @Test
    fun rollbackSnapshotsSheet_previewsDiff_andConfirmsRestore() {
        var restoredId: String? = null
        composeRule.setContent {
            TestScreenHost {
                RollbackSnapshotsSheet(
                    snapshots = listOf(
                        ProfileSnapshotSummary(
                            id = "snap-1",
                            timestampMillis = 1_700_000_000_000L,
                            labelId = "Sebelum apply",
                            labelEn = "Before Apply",
                        ),
                    ),
                    canEdit = true,
                    isBusy = false,
                    onPreviewSnapshotDiff = { ProfileConfigDiffSummary(securityToggleChanges = 2) },
                    onRestoreSnapshot = { id, onDone ->
                        restoredId = id
                        onDone()
                    },
                    onDeleteSnapshot = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Before Apply").assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.rollbackRestoreAction).performClick()
        composeRule.onAllNodesWithText(AppStrings.En.rollbackRestoreAction).onLast().performClick()

        assertEquals("snap-1", restoredId)
    }

    @Test
    fun settingsScreen_pasteJsonDialog_validatesMalformedJson() {
        composeRule.setContent {
            TestScreenHost {
                SettingsScreen(
                    state = AppUiState(
                        activeProfile = NextDnsProfile(id = "abc123", name = "Personal"),
                        hasLoadedProfileData = true,
                        settings = SettingsConfig(boolToggles = mapOf("logs.enabled" to true)),
                    ),
                    onSetThemeMode = {},
                    onSetShowBeta = {},
                    onCopyHostname = {},
                    onToggleSectionBoolean = { _, _, _, _ -> },
                    onToggleBlocklist = { _, _, _ -> },
                    onToggleNative = { _, _, _ -> },
                    onToggleTld = { _, _ -> },
                    onToggleParentalCategory = { _, _, _ -> },
                    onToggleParentalService = { _, _, _ -> },
                    onUpdateRecreationSchedule = { _, _ -> },
                    onUpdateLogRetention = {},
                    onUpdateLogLocation = {},
                    onLogout = {},
                )
            }
        }

        composeRule.onNodeWithText(AppStrings.En.sectionBackupAndHistory).performClick()
        val restoreRowMatcher = hasText(AppStrings.En.restoreBackupRowTitle)
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(restoreRowMatcher)
        composeRule.onNode(restoreRowMatcher).performClick()
        composeRule.onNodeWithText(AppStrings.En.pasteJsonDialogTitle).performClick()

        composeRule.onNode(hasSetTextAction() and hasText(AppStrings.En.pasteJsonHint))
            .performTextInput("{bad")
        composeRule.onNodeWithText(AppStrings.En.reviewBackupAction).performClick()

        composeRule.onNodeWithText(AppStrings.En.importInvalidJsonError).assertIsDisplayed()
    }

    @Test
    fun logsScreen_liveModeToggle_showsIntervalChip_andSelectsInterval() {
        var selectedInterval: LiveLogRefreshInterval? = null
        composeRule.setContent {
            TestScreenHost {
                LogsScreen(
                    state = AppUiState(
                        activeProfile = NextDnsProfile(id = "abc123", name = "Personal"),
                        hasLoadedProfileData = true,
                        settings = SettingsConfig(boolToggles = mapOf("logs.enabled" to true)),
                        liveLogRefreshInterval = LiveLogRefreshInterval.SEC_10,
                    ),
                    onSearchChange = {},
                    onSelectStatus = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onQuickAddDomain = { _, _ -> },
                    onCopyDomain = {},
                    onSelectLiveLogInterval = { selectedInterval = it },
                )
            }
        }

        composeRule.onNodeWithText(AppStrings.En.liveLogToggle).performClick()
        val tenSecLabel = LiveLogRefreshInterval.SEC_10.localizedLabel(isEnglish = true)
        val thirtySecLabel = LiveLogRefreshInterval.SEC_30.localizedLabel(isEnglish = true)

        composeRule.onNodeWithText(tenSecLabel).assertIsDisplayed().performClick()
        composeRule.onNodeWithText(thirtySecLabel).performClick()

        assertEquals(LiveLogRefreshInterval.SEC_30, selectedInterval)
    }

    @Test
    fun logsScreen_failedLoadShowsRetryInsteadOfEmptyResults() {
        var retryCount = 0
        composeRule.setContent {
            TestScreenHost {
                LogsScreen(
                    state = AppUiState(
                        activeProfile = NextDnsProfile(id = "abc123", name = "Personal"),
                        logsLoadError = AppStrings.En.logsLoadError,
                    ),
                    onSearchChange = {},
                    onSelectStatus = {},
                    onRefresh = { retryCount++ },
                    onLoadMore = {},
                    onQuickAddDomain = { _, _ -> },
                    onCopyDomain = {},
                )
            }
        }

        composeRule.onNodeWithText(AppStrings.En.logsLoadError).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.noMatchingLogs).assertDoesNotExist()
        composeRule.onNodeWithText(AppStrings.En.retryAction).performClick()
        assertEquals(1, retryCount)
    }

    @Test
    fun appLockScreen_triggersUnlockCallback() {
        var unlocked = false
        composeRule.setContent {
            TestScreenHost {
                AppLockScreen(
                    errorMessage = "Authentication failed",
                    onUnlockClick = { unlocked = true },
                    onMoveToBackground = {},
                )
            }
        }

        composeRule.onNodeWithText(AppStrings.En.appLockScreenTitle).assertIsDisplayed()
        composeRule.onNodeWithText("Authentication failed").assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.appLockUnlockAction).performClick()

        assertTrue(unlocked)
    }

    @Test
    fun logsScreen_searchOpensBlockReasonAndAllowsTheRequestedDomain() {
        val query = mutableStateOf("")
        val entry = DnsLogEntry(
            timestamp = null,
            domain = "media.example.com",
            status = "blocked",
            reasonDetails = listOf(LogReason(id = "blocklist:oisd", name = "OISD")),
        )
        var addedRule: Pair<DomainListType, String>? = null
        composeRule.setContent {
            TestScreenHost {
                LogsScreen(
                    state = AppUiState(
                        logSearchQuery = query.value,
                        logs = if (query.value == entry.domain) listOf(entry) else emptyList(),
                    ),
                    onSearchChange = { query.value = it },
                    onSelectStatus = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onQuickAddDomain = { type, domain -> addedRule = type to domain },
                    onCopyDomain = {},
                )
            }
        }

        composeRule.onNodeWithText(AppStrings.En.searchLogsLabel).assertIsDisplayed()
        val searchField = composeRule.onNode(hasSetTextAction())
        searchField.performTextInput(entry.domain)
        composeRule.onNodeWithText(AppStrings.En.whyBlockedAction).assertIsDisplayed().performClick()
        composeRule.onNodeWithText(AppStrings.En.whyBlockedMenuTitle).assertIsDisplayed()
        composeRule.onAllNodesWithText("OISD").onLast().assertIsDisplayed()
        assertNull(addedRule)

        val allowRequest = String.format(Locale.ROOT, AppStrings.En.whyBlockedAllowExactFormat, entry.domain)
        composeRule.onNodeWithText(allowRequest).performScrollTo().performClick()
        assertEquals(DomainListType.ALLOWLIST to entry.domain, addedRule)
    }

    @Test
    fun logsScreen_emptySearchCanBroadenStatusWithoutClearingDomain() {
        val query = mutableStateOf("missing.example")
        val status = mutableStateOf(LogStatusFilter.BLOCKED)
        composeRule.setContent {
            TestScreenHost {
                LogsScreen(
                    state = AppUiState(logSearchQuery = query.value, logStatusFilter = status.value),
                    onSearchChange = { query.value = it },
                    onSelectStatus = { status.value = it },
                    onRefresh = {},
                    onLoadMore = {},
                    onQuickAddDomain = { _, _ -> },
                    onCopyDomain = {},
                )
            }
        }

        composeRule.onNodeWithText(String.format(Locale.ROOT, AppStrings.En.noLogsForDomainFormat, query.value))
            .assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.showAllLogStatuses).assertIsDisplayed().performClick()
        assertEquals(LogStatusFilter.ALL, status.value)
        assertEquals("missing.example", query.value)
    }

    @Test
    fun whyBlockedSheet_displaysExplanation_andOffersExactAndRootAllow() {
        var allowedDomain: String? = null
        val entry = DnsLogEntry(
            domain = "ads.metrics.example.com",
            status = "blocked",
            timestamp = "2026-12-10T10:00:00Z",
            reasonDetails = listOf(LogReason(id = "blocklist:oisd", name = "OISD")),
        )

        composeRule.setContent {
            TestScreenHost {
                WhyBlockedSheet(
                    entry = entry,
                    catalog = FeatureCatalog.EMPTY,
                    allowlist = emptyList(),
                    canEdit = true,
                    onAllowDomain = { allowedDomain = it },
                    onBlockDomain = {},
                    onCopyDomain = {},
                    onFilterByReason = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("ads.metrics.example.com").assertIsDisplayed()
        composeRule.onNodeWithText("OISD").assertIsDisplayed()
        val exactAction = String.format(Locale.ROOT, AppStrings.En.whyBlockedAllowExactFormat, entry.domain)
        val rootAction = String.format(Locale.ROOT, AppStrings.En.whyBlockedAllowRootFormat, "example.com")
        composeRule.onNodeWithText(exactAction).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(rootAction).assertDoesNotExist()
        composeRule.onNodeWithText(AppStrings.En.whyBlockedMoreActions).performScrollTo().performClick()
        composeRule.onNodeWithText(AppStrings.En.whyBlockedRootNote).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(rootAction).performScrollTo().performClick()

        assertEquals("example.com", allowedDomain)
    }

    @Test
    fun whyBlockedSheet_opensExistingPausedRootRuleForViewer() {
        var viewedRule: String? = null
        val entry = DnsLogEntry(domain = "media.example.com", status = "blocked", timestamp = null)
        composeRule.setContent {
            TestScreenHost {
                WhyBlockedSheet(
                    entry = entry,
                    catalog = FeatureCatalog.EMPTY,
                    allowlist = listOf(DomainRule("example.com", active = false)),
                    canEdit = false,
                    onAllowDomain = {},
                    onBlockDomain = {},
                    onCopyDomain = {},
                    onFilterByReason = {},
                    onDismiss = {},
                    onViewAllowlistRule = { viewedRule = it },
                )
            }
        }

        composeRule.onNodeWithText("example.com · ${AppStrings.En.pausedNotDeleted}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.viewInAllowlistAction).performScrollTo().performClick()
        assertEquals("example.com", viewedRule)
    }

    @Test
    fun troubleshooter_opensDomainLogsAndExistingAllowlistRule() {
        val strings = AppStrings.En
        val domain = "media.cdn.example.com"
        val parentDomain = "cdn.example.com"
        var openedLogs: Triple<String, String?, String?>? = null
        var viewedRule: String? = null
        composeRule.setContent {
            TestScreenHost {
                TroubleshooterSheet(
                    state = AppUiState(
                        activeProfile = NextDnsProfile("abc123", "Personal"),
                        privateDnsDeviceName = "Pixel",
                        recentBlockedLogs = listOf(DnsLogEntry(
                            domain, "blocked", null, deviceId = "pixel-id", deviceName = "Pixel",
                            reasonDetails = listOf(LogReason(id = "blocklist:oisd", name = "OISD")),
                        )),
                        allowlist = listOf(DomainRule(parentDomain, active = false)),
                    ),
                    strings = strings,
                    onAllowDomain = {},
                    onApplyDomainPack = { _, _ -> },
                    onToggleSinglePackDomain = { _, _, _ -> },
                    onCopyDomain = {},
                    onResetToSetAndForget = {},
                    onRefreshRecent = {},
                    onDismiss = {},
                    onOpenLogs = { query, deviceId, deviceName -> openedLogs = Triple(query, deviceId, deviceName) },
                    onViewAllowlistRule = { viewedRule = it },
                )
            }
        }

        val list = composeRule.onNodeWithTag("troubleshooter-list")
        list.performScrollToNode(hasText(domain))
        composeRule.onNodeWithText(domain).performClick()
        composeRule.waitForIdle()
        list.performScrollToNode(hasText("OISD"))
        composeRule.onNodeWithText("OISD").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(String.format(Locale.ROOT, strings.whyBlockedAllowExactFormat, domain))
            .assertDoesNotExist()
        composeRule.onNodeWithText(strings.searchInLogsAction).performScrollTo().performClick()
        assertEquals(Triple(domain, "pixel-id", "Pixel"), openedLogs)
        composeRule.onNodeWithText(strings.viewInAllowlistAction).performScrollTo().performClick()
        assertEquals(parentDomain, viewedRule)
    }

    @Test
    fun troubleshooter_failedRecentLoadShowsRetryAndAllowsFullUrlSearch() {
        val strings = AppStrings.En
        var retries = 0
        var openedQuery: String? = null
        composeRule.setContent {
            TestScreenHost {
                TroubleshooterSheet(
                    state = AppUiState(
                        activeProfile = NextDnsProfile("abc123", "Personal"),
                        recentBlockedLoadError = "Logs temporarily unavailable",
                    ),
                    strings = strings,
                    onAllowDomain = {},
                    onApplyDomainPack = { _, _ -> },
                    onToggleSinglePackDomain = { _, _, _ -> },
                    onCopyDomain = {},
                    onResetToSetAndForget = {},
                    onRefreshRecent = { retries++ },
                    onDismiss = {},
                    onOpenLogs = { query, _, _ -> openedQuery = query },
                )
            }
        }

        composeRule.onNodeWithText("Logs temporarily unavailable").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(strings.noRecentBlocked).assertDoesNotExist()
        composeRule.onNodeWithText(strings.retryAction).performScrollTo().performClick()
        assertEquals(1, retries)
        composeRule.onNode(hasSetTextAction()).performScrollTo()
            .performTextInput("https://media.example.com/path")
        composeRule.onNodeWithText(strings.openBlockedLogsAction).performScrollTo().performClick()
        assertEquals("media.example.com", openedQuery)
    }

    @Test
    fun onboardingWizardSheet_stepsThroughAndCompletes() {
        var completed = false
        var selectedReference by mutableStateOf<GuideReferenceRepo?>(GuideReferenceRepo.YOKOFFING)
        composeRule.setContent {
            TestScreenHost {
                OnboardingWizardSheet(
                    state = AppUiState(
                        activeProfile = NextDnsProfile(id = "abc123", name = "Personal"),
                        privateDnsDeviceName = "Pixel",
                        selectedGuideRepo = selectedReference ?: GuideReferenceRepo.YOKOFFING,
                        isCustomProtection = selectedReference == null,
                    ),
                    onDeviceNameChange = {},
                    onCopyHostname = {},
                    onCheckDnsConnection = {},
                    onComplete = { completed = true },
                    onSelectReference = { selectedReference = it },
                )
            }
        }

        composeRule.onNodeWithText(AppStrings.En.chooseProtectionTitle).assertIsDisplayed()
        composeRule.onNodeWithText(GuideReferenceRepo.YOKOFFING.displayName).assertIsDisplayed()
        composeRule.onNodeWithText(GuideReferenceRepo.KHANH.displayName).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(GuideReferenceRepo.KHANH, selectedReference) }
        composeRule.onNodeWithText(AppStrings.En.customProtectionTitle).performScrollTo().performClick()
        composeRule.runOnIdle { assertNull(selectedReference) }
        composeRule.onNodeWithText(AppStrings.En.onboardingNext).performScrollTo().performClick()

        composeRule.onNodeWithText(AppStrings.En.onboardingStep1Title).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.onboardingNext).performClick()

        composeRule.onNodeWithText(AppStrings.En.onboardingStep2Title).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.onboardingNext).performClick()

        composeRule.onNodeWithText(AppStrings.En.onboardingStep3Title).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.onboardingFinish).performClick()

        assertTrue(completed)
    }

    @Test
    fun onboardingOffersDevicePresetAndReviewsBeforeApplying() {
        val strings = AppStrings.En
        var reference by mutableStateOf(GuideReferenceRepo.YOKOFFING)
        var tier by mutableStateOf(YokoffingTier.SET_AND_FORGET)
        var reviewRequested = false
        var finished = false
        composeRule.setContent {
            TestScreenHost {
                OnboardingWizardSheet(
                    state = AppUiState(
                        activeProfile = NextDnsProfile("abc123", "Personal"),
                        selectedGuideRepo = reference,
                        selectedYokoffingTier = tier,
                    ),
                    onDeviceNameChange = {},
                    onCopyHostname = {},
                    onCheckDnsConnection = {},
                    onComplete = { finished = true },
                    onSelectReference = { if (it != null) reference = it },
                    onSelectTier = { tier = it },
                    onCompleteAndReview = { reviewRequested = true },
                )
            }
        }
        composeRule.onNodeWithText(GuideReferenceRepo.KHANH.displayName).performScrollTo().performClick()
        val office = YokoffingTier.STRICT.localizedLabel(true, GuideReferenceRepo.KHANH)
        composeRule.onNodeWithText(office).performScrollTo().performClick().assertIsSelected()
        repeat(3) {
            composeRule.onNodeWithText(strings.onboardingNext).performScrollTo().performClick()
        }
        composeRule.onNodeWithText(strings.onboardingOtherDeviceHint).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(strings.onboardingReviewPreset).performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals(GuideReferenceRepo.KHANH, reference)
            assertEquals(YokoffingTier.STRICT, tier)
            assertTrue(reviewRequested)
            assertFalse(finished)
        }
    }

    @Test
    fun selectedOnboardingPresetOpensPreviewWithoutApplying() {
        var applied = false
        var reviewRequested by mutableStateOf(true)
        composeRule.setContent {
            TestScreenHost {
                HomeScreen(
                    state = AppUiState(
                        activeProfile = NextDnsProfile("abc123", "Personal"),
                        hasLoadedProfileData = true,
                        selectedGuideRepo = GuideReferenceRepo.KHANH,
                        selectedYokoffingTier = YokoffingTier.STRICT,
                    ),
                    onRefresh = {},
                    onSelectTier = {},
                    onApplyFullGuide = { _, _, _, _, _ -> applied = true },
                    onSyncGuide = {},
                    onToggleSectionBoolean = { _, _, _, _ -> },
                    onApplyBlocklistTier = {},
                    onUpdateLogLocation = {},
                    onApplyTldPack = { _, _ -> },
                    onToggleTld = { _, _ -> },
                    onApplyDomainPack = { _, _ -> },
                    onOpenTroubleshooter = {},
                    onAllowDomainQuick = {},
                    onResetToSetAndForget = {},
                    reviewPresetRequested = reviewRequested,
                    onConsumePresetReview = { reviewRequested = false },
                )
            }
        }
        val office = YokoffingTier.STRICT.localizedLabel(true, GuideReferenceRepo.KHANH)
        composeRule.onNodeWithText(office).performScrollTo().assertIsSelected()
        composeRule.runOnIdle {
            assertFalse(reviewRequested)
            assertFalse(applied)
        }
    }

    @Test
    fun profileCompareSheet_displaysSectionDifferences() {
        val left = ProfileFullConfig(
            security = SecurityConfig(boolToggles = mapOf("threatIntelligenceFeeds" to true)),
            privacy = PrivacyConfig(activeBlocklistIds = setOf("oisd")),
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig.EMPTY,
            denylist = emptyList(),
            allowlist = emptyList(),
        )
        val right = ProfileFullConfig(
            security = SecurityConfig(boolToggles = mapOf("threatIntelligenceFeeds" to false)),
            privacy = PrivacyConfig(),
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig.EMPTY,
            denylist = emptyList(),
            allowlist = emptyList(),
        )

        composeRule.setContent {
            TestScreenHost {
                ProfileCompareSheet(
                    profiles = listOf(
                        NextDnsProfile(id = "p1", name = "Phone"),
                        NextDnsProfile(id = "p2", name = "Home"),
                    ),
                    activeProfile = NextDnsProfile(id = "p1", name = "Phone"),
                    leftProfileId = "p1",
                    rightProfileId = "p2",
                    leftConfig = left,
                    rightConfig = right,
                    isLoading = false,
                    errorMessage = null,
                    catalog = FeatureCatalog.EMPTY,
                    onSelectProfiles = { _, _ -> },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText(AppStrings.En.compareProfilesTitle).assertIsDisplayed()
        composeRule.onNodeWithText("threatIntelligenceFeeds").assertIsDisplayed()
        composeRule.onNodeWithText("oisd").assertIsDisplayed()
    }

    @Test
    fun listsScreen_showsRuleStatusAndCanResumeAPausedRule() {
        val denylist = mutableStateOf(
            listOf(
                DomainRule(id = "active-ads.example", active = true),
                DomainRule(id = "paused-tracker.example", active = false),
                DomainRule(id = "overridden.example", active = true),
            ),
        )
        var toggle: Triple<DomainListType, String, Boolean>? = null
        composeRule.setContent {
            TestScreenHost {
                ListsScreen(
                    state = AppUiState(
                        activeProfile = NextDnsProfile(id = "abc123", name = "Personal"),
                        activeListType = DomainListType.DENYLIST,
                        denylist = denylist.value,
                        allowlist = listOf(DomainRule(id = "overridden.example", active = true)),
                    ),
                    onSelectListType = {},
                    onSearchChange = {},
                    onRefresh = {},
                    onAddDomain = { _, _, _, _ -> },
                    onToggleDomain = { type, domain, active ->
                        toggle = Triple(type, domain, active)
                        denylist.value = denylist.value.map { if (it.id == domain) it.copy(active = active) else it }
                    },
                    onDeleteDomain = { _, _ -> },
                    onApplyDomainPack = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText(AppStrings.En.denylistPurpose).assertIsDisplayed()
        val rules = composeRule.onNode(hasScrollToNodeAction())
        rules.performScrollToNode(hasText(AppStrings.En.activeBlocked))
        composeRule.onNodeWithText(AppStrings.En.activeBlocked).assertIsDisplayed()
        rules.performScrollToNode(hasText(AppStrings.En.listConflictBadge))
        composeRule.onNodeWithText(AppStrings.En.listConflictBadge).assertIsDisplayed()
        rules.performScrollToNode(hasText(AppStrings.En.listFilterPaused))

        composeRule.onNodeWithText(AppStrings.En.listFilterPaused).performClick()
        composeRule.onNodeWithText("paused-tracker.example").assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.pausedNotDeleted).assertIsDisplayed()
        val pausedSwitchLabel = String.format(Locale.ROOT, AppStrings.En.domainRuleSwitchFormat, "paused-tracker.example")
        composeRule.onNodeWithContentDescription(pausedSwitchLabel).performClick()
        assertEquals(Triple(DomainListType.DENYLIST, "paused-tracker.example", true), toggle)
        composeRule.onNodeWithText(AppStrings.En.noDomainMatch).assertIsDisplayed()
    }

    @Test
    fun listsScreen_failedInitialLoadShowsRetryInsteadOfEmptyList() {
        var retries = 0
        val error = "List unavailable"
        composeRule.setContent {
            TestScreenHost {
                ListsScreen(
                    state = AppUiState(
                        activeProfile = NextDnsProfile(id = "abc123", name = "Personal"),
                        configError = error,
                    ),
                    onSelectListType = {},
                    onSearchChange = {},
                    onRefresh = { retries++ },
                    onAddDomain = { _, _, _, _ -> },
                    onToggleDomain = { _, _, _ -> },
                    onDeleteDomain = { _, _ -> },
                    onApplyDomainPack = { _, _ -> },
                )
            }
        }
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(error))
        composeRule.onNodeWithText(error).assertIsDisplayed()
        composeRule.onNodeWithText("${AppStrings.En.emptyListTitlePrefix} Denylist").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("${AppStrings.En.addToTitlePrefix} Denylist").assertDoesNotExist()
        composeRule.onNodeWithText(AppStrings.En.retryAction).performClick()
        assertEquals(1, retries)
    }

    @Test
    fun listsScreen_addDomainExplainsTheDestinationAndUsesTheSelectedList() {
        val type = mutableStateOf(DomainListType.DENYLIST)
        var added: Pair<DomainListType, String>? = null
        composeRule.setContent {
            TestScreenHost {
                ListsScreen(
                    state = AppUiState(
                        activeProfile = NextDnsProfile(id = "abc123", name = "Personal"),
                        activeListType = type.value,
                    ),
                    onSelectListType = { type.value = it },
                    onSearchChange = {},
                    onRefresh = {},
                    onAddDomain = { list, domain, _, onSuccess ->
                        added = list to domain
                        onSuccess()
                    },
                    onToggleDomain = { _, _, _ -> },
                    onDeleteDomain = { _, _ -> },
                    onApplyDomainPack = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithContentDescription("${AppStrings.En.addToTitlePrefix} Denylist").performClick()
        composeRule.onNodeWithText(AppStrings.En.addDenylistHint).assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.blockDomainAction).assertIsNotEnabled()
        composeRule.onNodeWithText(AppStrings.En.cancel).performClick()
        assertNull(added)

        composeRule.onNodeWithText("Allowlist").performClick()
        composeRule.onNodeWithText(AppStrings.En.allowlistPurpose).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("${AppStrings.En.addToTitlePrefix} Allowlist").performClick()
        composeRule.onNodeWithText(AppStrings.En.addAllowlistHint).assertIsDisplayed()
        val domainInput = hasSetTextAction() and hasText(AppStrings.En.domainFieldLabel)
        composeRule.onNode(domainInput).performTextInput("https://media.example.com/player")
        composeRule.onNodeWithText("${AppStrings.En.normalizedPreviewPrefix} media.example.com")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(AppStrings.En.allowDomainAction).performClick()
        assertEquals(DomainListType.ALLOWLIST to "media.example.com", added)
    }

    @Test
    fun settingsScreen_prioritizesProfileAndBackup_andFindsTechnicalSettingsInAdvanced() {
        val advancedMode = mutableStateOf(false)
        composeRule.setContent {
            TestScreenHost {
                SettingsScreen(
                    state = AppUiState(
                        activeProfile = NextDnsProfile(id = "abc123", name = "Personal"),
                        settings = SettingsConfig(boolToggles = mapOf("logs.enabled" to true)),
                        isAdvancedMode = advancedMode.value,
                    ),
                    onSetThemeMode = {},
                    onSetShowBeta = {},
                    onSetAdvancedMode = { advancedMode.value = it },
                    onCopyHostname = {},
                    onToggleSectionBoolean = { _, _, _, _ -> },
                    onToggleBlocklist = { _, _, _ -> },
                    onToggleNative = { _, _, _ -> },
                    onToggleTld = { _, _ -> },
                    onToggleParentalCategory = { _, _, _ -> },
                    onToggleParentalService = { _, _, _ -> },
                    onUpdateRecreationSchedule = { _, _ -> },
                    onUpdateLogRetention = {},
                    onUpdateLogLocation = {},
                    onLogout = {},
                )
            }
        }

        val strings = AppStrings.En
        composeRule.onNodeWithText(strings.sectionProfileControls).assertIsDisplayed()
        composeRule.onNodeWithText(strings.sectionBackupAndHistory).assertIsDisplayed()
        composeRule.onNodeWithText(strings.noSettingsMatchTitle).assertDoesNotExist()
        composeRule.onNodeWithText(strings.sectionProfileControls).performClick()
        composeRule.onNodeWithText(strings.profileLoggingTitle).assertIsDisplayed()
        composeRule.onNodeWithText(strings.controlRewrites).assertDoesNotExist()

        val searchBox = hasSetTextAction() and hasText(strings.searchSettingsLabel)
        composeRule.onNode(searchBox).performTextInput("DNS rewrites")
        composeRule.onNodeWithText(strings.sectionAdvancedSettings).assertIsDisplayed()
        composeRule.onNodeWithText(strings.sectionProfileControls).assertDoesNotExist()
        val settingsList = composeRule.onNode(hasScrollToNodeAction())
        settingsList.performScrollToNode(hasText(strings.controlRewrites))
        composeRule.onNodeWithText(strings.controlRewrites).assertIsNotEnabled()
        settingsList.performScrollToNode(hasText(strings.advancedModeTitle))
        composeRule.onNodeWithText(strings.advancedModeTitle).performClick()
        settingsList.performScrollToNode(hasText(strings.controlRewrites))
        composeRule.onNodeWithText(strings.controlRewrites).assertIsEnabled()

        settingsList.performScrollToNode(searchBox)
        composeRule.onNode(searchBox).performTextReplacement("zzzz_nomatch_xyz")
        composeRule.onNodeWithText(AppStrings.En.noSettingsMatchTitle).assertIsDisplayed()

        composeRule.onNodeWithText(AppStrings.En.clearSearchAction).performClick()
        val prefsMatcher = hasText(AppStrings.En.sectionPreferences)
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(prefsMatcher)
        composeRule.onNode(prefsMatcher).assertIsDisplayed()
    }
}
