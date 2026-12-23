package id.ridhozahrann.nextdns.core.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
interface AppStrings {
    val isEnglish: Boolean
    // Navigation
    val navHome: String
    val navLogs: String
    val navLists: String
    val navSettings: String
    // Sync banner & common actions
    val savingChanges: String
    val savedDefault: String
    val saveFailedUnchanged: String
    val undo: String
    val lastChangeTitle: String
    val lastChangeUndoHint: String
    val cancel: String
    val save: String
    val delete: String
    val apply: String
    val update: String
    val refresh: String
    val reload: String
    val copy: String
    val close: String
    val allow: String
    val block: String
    val enable: String
    val disable: String
    val yesEnable: String
    val yesDisable: String
    val change: String
    val loadingSession: String
    // Auth
    val appTitle: String
    val authSubtitle: String
    val authCardTitle: String
    val authCardHint: String
    val authApiKeyMinLengthFormat: String // %d minimum characters
    val apiKeyLabel: String
    val pasteApiKeyDesc: String
    val apiKeyPlaceholder: String
    val showKeyDesc: String
    val hideKeyDesc: String
    val connecting: String
    val connectAccount: String
    val keystoreNote: String
    val sessionCheckFailedTitle: String
    val sessionCheckFailedBody: String
    // Top bar & Profile Sheet
    val defaultProfileName: String
    val switchProfileDesc: String
    val selectProfileTitle: String
    val selectProfileSubtitle: String
    val activeProfileLabel: String
    val searchProfilesLabel: String
    val noMatchingProfiles: String
    val openPhoneDnsSettings: String
    val copiedPrefix: String
    // Home Screen & Troubleshooter
    val statusProtected: String
    val statusCustom: String
    val devicePrivateDnsTitle: String
    val profileHealthTitle: String
    val profileHealthLoading: String
    val profileHealthUnavailable: String
    val profileHealthNoCriticalIssues: String
    val setUpPrivateDnsAction: String
    val checkDnsConnectionAction: String
    val retryProfileCheckAction: String
    val reviewProfileIssuesAction: String
    val viewProfileCheckAction: String
    val viewDeviceDnsAction: String
    val protectionModeLabel: String
    val customModeFormat: String
    val recommendedBadge: String
    val protectionMoreOptions: String
    val protectionFewerOptions: String
    val protectionAdvancedOptions: String
    val presetEverydayImpact: String
    val presetBalancedImpact: String
    val presetStrictImpact: String
    val presetHomeImpact: String
    val presetOfficeImpact: String
    val presetReviewFormat: String
    val presetGuidePickerSubtitle: String
    val presetYokoffingGuideDescription: String
    val presetKhanhGuideDescription: String
    val chooseProtectionTitle: String
    val chooseProtectionBody: String
    val customProtectionTitle: String
    val customProtectionDescription: String
    val customCompareTitle: String
    val customCompareBody: String
    val customCompareAll: String
    val customCompareDifferences: String
    val customCompareNoDifferences: String
    val customCompareUnavailable: String
    val customCompareNotSpecified: String
    val customCompareOn: String
    val customCompareOff: String
    val customCompareEdit: String
    val customCompareLoading: String
    val presetAppAccessTitle: String
    val presetParentalBlocksFormat: String
    val presetFilterImpact: String
    val presetNewBlocklistsFormat: String
    val presetTldAccessFormat: String
    val presetAllowlistCleanupFormat: String
    val presetMoreImpactFormat: String
    val presetTrackingLinksDisabledImpact: String
    val presetRecoveryHint: String
    val presetAdjustChanges: String
    val presetHideAdjustments: String
    val currentModeFormat: String
    val changeAction: String
    val previewNotAppliedHint: String
    val allowAnywayAction: String
    val allowDomainWarningTitle: String
    val sharedDomainDialogTitle: String
    val sharedDomainDialogSubtitle: String
    val showAllDevicesAction: String
    val noBlockedForDeviceFormat: String
    val queriesLabel: String
    val blockedLabel: String
    val dailyAppsSafe: String
    val dailyAppsCheckWarningPrefix: String
    val homeQueryRangeDesc: String
    val protectionLevelHeader: String
    val protectionLevelSubtitle: String
    val profileAlreadyMatches: String
    val applyingPreset: String
    val reviewGuideDetails: String
    val guideSyncedCaptionPrefix: String
    val troubleshooterTitle: String
    val troubleshooterSubtitle: String
    val troubleshooterOpenAction: String
    val troubleshooterSheetTitle: String
    val troubleshooterSheetSubtitle: String
    val recentBlockedHeader: String
    val noRecentBlocked: String
    val commonAppFixesHeader: String
    val resetToSetAndForgetTitle: String
    val resetToSetAndForgetSubtitle: String
    val resetAction: String
    val customizeHomeAction: String
    val customizeHomeTitle: String
    val customizeHomeSubtitle: String
    val customizeHomeStatusPinned: String
    val customizeHomeQuerySummaryDesc: String
    val customizeHomeProtectionModeDesc: String
    val customizeHomeTroubleshooterDesc: String
    val customizeHomeProtectionHiddenHint: String
    // Guide Details Sheet
    val guideDetailsTitle: String
    val guideDetailsFilterAll: String
    val guideDetailsFilterDiff: String
    val guideDetailsFilterLists: String
    val matchedStatus: String
    val differsStatus: String
    val manualOnWebStatus: String
    val optionalTag: String
    val newFromGitHubTag: String
    val suggestionPrefix: String
    val webOnlyNote: String
    val openGitHubRepo: String
    val blocklistsHeader: String
    val blocklistMissingPrefix: String
    val blocklistExtraPrefix: String
    val logLocationHeader: String
    val tldPackTitlePrefix: String
    val tldPackSubtitleSuffix: String
    val tldPackStrictSubtitleSuffix: String
    val parentalExtraHintPrefix: String
    val guideExtrasNotMatchedTitle: String
    val guideExtrasNotMatchedSubtitle: String
    val guideExtrasCleanAction: String
    val blockAll: String
    val unblockAll: String
    val nativeTrackingTitle: String
    val nativeTrackingSubtitle: String
    val applyDialogTitle: String
    val applyDialogTldTitleSuffix: String
    val applyDialogTldSubtitle: String
    val applyDialogAllowTitle: String
    val applyDialogAllowSubtitle: String
    val applyNow: String
    // Logs Screen
    val searchLogsPlaceholder: String
    val searchLogsLabel: String
    val noLogsForDomainFormat: String
    val noLogsForDomainHint: String
    val showAllLogStatuses: String
    val clearLogDeviceFilter: String
    val clearLogReasonFilter: String
    val clearSearchDesc: String
    val querySummaryTitle: String
    val totalQueriesLabel: String
    val blockedCountLabel: String
    val allowedNormalLabel: String
    val topBlockedTitle: String
    val noMatchingLogs: String
    val noMatchingLogsHint: String
    val logsLoadError: String
    val showingLastLoadedLogs: String
    val loadMore: String
    val loadingMore: String
    val loadingState: String
    val logStatusBlocked: String
    val logStatusAllowed: String
    val logStatusNormal: String
    val reasonPrefix: String
    val allowInAllowlist: String
    val blockInDenylist: String
    val quickActionsDesc: String
    // Lists Screen
    val denylistLabel: String
    val allowlistLabel: String
    val searchDomainPlaceholderPrefix: String
    val emptyListTitlePrefix: String
    val noDomainMatch: String
    val denylistPurpose: String
    val allowlistPurpose: String
    val listNoMatchingRulesHint: String
    val activeBlocked: String
    val activeAllowed: String
    val pausedNotDeleted: String
    val deleteDomainDesc: String
    val addToTitlePrefix: String
    val allowDomainAction: String
    val blockDomainAction: String
    val addMultipleDomainsAction: String
    val addDenylistHint: String
    val addAllowlistHint: String
    val domainFieldLabel: String
    val domainFieldPlaceholder: String
    val domainInputRequired: String
    val domainRuleSwitchFormat: String
    val addAction: String
    val quickPacksHeader: String
    val quickPacksSubtitle: String
    val troubleshootingPacksHeader: String
    val troubleshootingPacksSubtitle: String
    val viewDomains: String
    val hideDomains: String
    val essentialBadge: String
    val cautionBadge: String
    // Settings Screen
    val sectionPreferences: String
    val sectionAdvancedSettings: String
    val advancedSettingsSummary: String
    val advancedSecuritySummary: String
    val advancedPrivacySummary: String
    val advancedParentalSummary: String
    val advancedLogSettingsTitle: String
    val advancedLogSettingsSummary: String
    val advancedModeRequired: String
    val backupAndRestoreSummary: String
    val settingsActiveProfileFormat: String
    val profileLoggingTitle: String
    val profileLoggingSummary: String
    val appearanceLabel: String
    val showBetaTitle: String
    val showBetaSubtitle: String
    val advancedModeTitle: String
    val advancedModeSubtitle: String
    val sectionDeviceDns: String
    val deviceDnsHint: String
    val androidDnsSettings: String
    val sectionProfileControls: String
    val sectionProfileControlsSubtitle: String
    val controlSecurity: String
    val controlPrivacy: String
    val controlParental: String
    val controlNextDnsSettings: String
    val sectionAccount: String
    val manageApiKeyTitle: String
    val manageApiKeySubtitle: String
    val replaceOrRemove: String
    val logoutDialogTitle: String
    val logoutDialogMessage: String
    val logoutConfirm: String
    val defaultAccountLabel: String
    val accountLabelPrefix: String
    val accountLabelField: String
    val accountLabelOptionalField: String
    val accountLabelPlaceholder: String
    val accountLabelEmptyError: String
    val addAccountAction: String
    val addAccountChipLabel: String
    val addAccountTitle: String
    val addAccountSubtitle: String
    val renameAccountAction: String
    val renameAccountTitle: String
    val removeAccountAction: String
    val removeAccountTitle: String
    val removeAccountMessage: String
    val removeLastAccountMessage: String
    val removeAllAccountsAction: String
    val removeAllAccountsTitle: String
    val removeAllAccountsMessage: String
    val activeAccountBadge: String
    val accountsHeader: String
    val accountsEncryptedNote: String
    // App Security / Biometric Lock
    val sectionAppLock: String
    val appLockSectionSubtitle: String
    val appLockToggleTitle: String
    val appLockToggleSubtitle: String
    val appLockNotEnrolledHint: String
    val appLockUnavailableHint: String
    val openSecuritySettingsAction: String
    val appLockTimeoutTitle: String
    val appLockTimeoutSubtitle: String
    val hideAppPreviewTitle: String
    val hideAppPreviewSubtitle: String
    val appLockScreenTitle: String
    val appLockScreenSubtitle: String
    val appLockUnlockAction: String
    val appLockPromptTitle: String
    val appLockPromptSubtitle: String
    val appLockEnablePromptTitle: String
    val appLockDisablePromptTitle: String
    val appLockFallbackButton: String
    val appLockEnabledToast: String
    val appLockDisabledToast: String
    val appLockCancelledHint: String
    // Profile Controls Editor
    val experimentalSectionTitle: String
    val experimentalSectionSubtitle: String
    val newBadge: String
    val betaNote: String
    val categoriesHeader: String
    val servicesHeader: String
    val searchServicesPlaceholder: String
    val recreationHeader: String
    val recreationSubtitle: String
    val recreationDialogTitlePrefix: String
    val recreationStartPrefix: String
    val recreationEndPrefix: String
    val recreationSameTimeError: String
    val logRetentionTitle: String
    val logLocationTitle: String
    val blocklistsSubtitle: String
    val nativeTrackingEditorTitle: String
    val confirmDialogFallback: String
    val confirmEnablePrefix: String
    val confirmDisablePrefix: String
    val confirmBlockCategoryPrefix: String
    val confirmBlockServicePrefix: String
    val blockCategoryConfirm: String
    val blockServiceConfirm: String
    val customTldsHeader: String
    // Profile CRUD
    val newProfileAction: String
    val renameProfileAction: String
    val deleteProfileAction: String
    val createProfileTitle: String
    val renameProfileTitle: String
    val profileNameLabel: String
    val profileNamePlaceholder: String
    val profileNameEmptyError: String
    val deleteProfileTitle: String
    val deleteProfileMessagePrefix: String
    val deleteProfileMessageSuffix: String
    val cannotDeleteLastProfile: String
    val createAction: String
    // Private DNS Device Name Helper
    val deviceNameLabel: String
    val deviceNamePlaceholder: String
    val deviceNameHelper: String
    val dotHostnameLabel: String
    val dohUrlLabel: String
    // Detailed Analytics
    val analyticsDetailsShow: String
    val analyticsDetailsHide: String
    val analyticsTimelineTitle: String
    val analyticsIntervalFormat: String
    val analyticsPreviousInterval: String
    val analyticsNextInterval: String
    val analyticsOldest: String
    val analyticsLatest: String
    val analyticsMonthlyQuotaLabel: String
    val analyticsEncryptedLabel: String
    val analyticsDnssecLabel: String
    val analyticsProtocolsTitle: String
    val analyticsReasonsTitle: String
    val analyticsReasonsHint: String
    val analyticsDevicesTitle: String
    val analyticsDevicesHint: String
    val analyticsGafamTitle: String
    val analyticsNoData: String
    // Reason & Device Log Filters
    val filterReasonPrefix: String
    val filterDevicePrefix: String
    val filterByDeviceAction: String
    val topDomainsByReasonTitlePrefix: String
    val noTopDomainsForReason: String
    val clearFiltersAction: String
    // Domain Packs & Blocklist Details
    val packTradeoffBadge: String
    val packDomainsIncludedHeader: String
    val packConfirmWarningAction: String
    val packActiveInList: String
    val blocklistScopeLabel: String
    val blocklistSampleDomainsLabel: String
    val blocklistOpenSource: String
    val blocklistTapToInspectHint: String
    // Health & Live DNS Connection Check + Calm UX helpers
    val healthCheckEntryTitle: String
    val healthScoreGoodLabel: String
    val healthScoreFairLabel: String
    val healthScoreNeedsAttentionLabel: String
    val healthConnectionHeader: String
    val healthConnectionChecking: String
    val healthConnectionMatched: String
    val healthConnectionDifferentProfilePrefix: String
    val healthConnectionNotUsing: String
    val healthConnectionNotUsingHint: String
    val healthAuditHeader: String
    val listsExplainerDenylist: String
    val listsExplainerAllowlist: String
    val listConflictBadge: String
    val noLogsForReasonHint: String
    val openNextDnsAccount: String
    // Official API Spec Additions (Roles, Log Management, Extra Statuses)
    val roleEditor: String
    val roleViewer: String
    val readOnlyProfileBanner: String
    val leaveProfileAction: String
    val leaveProfileTitle: String
    val leaveProfileMessagePrefix: String
    val leaveProfileMessageSuffix: String
    val leaveAction: String
    val logLocationChangeTitle: String
    val logLocationChangeMessage: String
    val clearLogsTitle: String
    val clearLogsSubtitle: String
    val clearLogsAction: String
    val clearLogsDialogTitle: String
    val clearLogsDialogMessage: String
    val clearLogsConfirm: String
    val logStatusError: String
    val logStatusRewritten: String
    val logStatusRelayed: String
    // Multi-repo reference guide selector
    val guideReferenceLabel: String
    val referenceGuidePrefix: String
    val applyDialogCleanListsTitle: String
    val applyDialogCleanListsNote: String
    val applyDialogCleanGuideExtrasTitle: String
    val logRetentionHeader: String
    val parentalCategoriesHeader: String
    // Audit fixes & UX clarity
    val viewerReadOnlyActionBlocked: String
    val readOnlyShortBadge: String
    val applyDialogSummaryHeader: String
    val regionalBlocklistNoteHeader: String
    val regionalAbpindoTitle: String
    val regionalAbpindoSubtitle: String
    val undoFailedMessage: String
    // v1.7.0 i18n completeness, diff preview, guide fallback, backup/restore & rollback
    val noneLabel: String
    val ownerOnlyRenameProfile: String
    val cleanExtraItemsFormat: String // uses %d
    val warningNrdLabel: String
    val warningDisguisedTrackersLabel: String
    val warningBlockPageLabel: String
    val warningBlockBypassLabel: String
    val summarySecurityPrefix: String
    val summaryPrivacyBlocklistsPrefix: String
    val summaryParentalPrefix: String
    val summarySettingsLogsPrefix: String
    val summaryTldsPrefix: String
    val summaryAllowlistPrefix: String
    val summaryListCleanupPrefix: String
    val summaryGuideExtrasPrefix: String
    val applyDialogPreviewToggle: String
    val applyDialogNoChangesSelected: String
    val applyDialogRemovesPrefix: String
    val applyDialogRemovesSuffixPrefix: String
    val applyDialogDisablesPrefix: String
    val applyDialogDisablesSuffixPrefix: String
    val applyDialogNativeTrackerUnit: String
    val applyDialogParentalServiceUnit: String
    val applyDialogExtraAllowUnit: String
    val guideFallbackNoticePrefix: String
    val guideRetrySyncAction: String
    val regionalYokoffingNote: String
    val viewerAskOwnerHint: String
    val sectionBackupAndHistory: String
    val exportBackupTitle: String
    val exportBackupSubtitle: String
    val importBackupTitle: String
    val importBackupSubtitle: String
    val restoreBackupRowTitle: String
    val reviewBackupAction: String
    val restoreBackupRowSubtitle: String
    val deviceEndpointsRowTitle: String
    val rollbackHistoryTitle: String
    val rollbackHistorySubtitleEmpty: String
    val rollbackHistorySubtitleCountFormat: String // uses %d
    val rollbackSheetTitle: String
    val rollbackSheetSubtitle: String
    val rollbackRestoreAction: String
    val rollbackConfirmTitle: String
    val rollbackConfirmMessagePrefix: String
    val importConfirmTitle: String
    val importConfirmMessage: String
    val importInvalidJsonError: String
    val backupExportedSuccess: String
    val backupExportFailed: String
    val pasteJsonFallbackAction: String
    val pasteJsonDialogTitle: String
    val pasteJsonSubtitle: String
    val pasteJsonHint: String
    val guideNotesExpandHint: String
    val guideNotesCollapseHint: String
    val clearSearchAction: String
    val scorePointsSuffix: String
    val backupImportReadFailed: String
    val backupImportTooLarge: String
    val importSourceProfilePrefix: String
    val importExportedAtPrefix: String
    val importSelectSectionsLabel: String
    val importSelectAtLeastOneSection: String
    val rollbackDiffHeader: String
    val rollbackDiffNoChanges: String
    val androidPrivateDnsActiveLabel: String
    val androidPrivateDnsAutoOrOff: String
    val androidPrivateDnsMismatchFormat: String // %s = android profile id, %s = active profile id
    val androidPrivateDnsDeviceLabelNote: String
    val noProfilesTitle: String
    val noProfilesSubtitle: String
    val createFirstProfileAction: String
    val switchApiKeyAction: String
    val authApiKeyTooShort: String
    val authKeystoreCorrupted: String
    val authKeystoreTransientError: String
    val retryAction: String
    val logsCapReachedNotice: String
    val wildcardStrippedHintFormat: String // %s = normalized domain
    val normalizedPreviewPrefix: String
    val androidPrivateDnsAutoMode: String
    val androidPrivateDnsOffMode: String
    val androidPrivateDnsReversedFormat: String // %s = expected profile id
    val healthConnectionDifferentProfileGeneric: String
    val noServiceMatch: String
    val addTldLabel: String
    val addTldPlaceholder: String
    val addTldAction: String
    val emptyTldsHint: String
    val recreationTimezoneLabel: String
    val recreationPresetWeekdays: String
    val recreationPresetWeekend: String
    val recreationClearAll: String
    val recreationCopyWeekdays: String
    val recreationMidnightLabel: String
    val liveLogToggle: String
    val logsDisabledTitle: String
    val logsDisabledSubtitle: String
    val enableLogsAction: String
    val reasonFilterLoadedHintFormat: String // %d = loaded log entries count
    val deviceQuotaNote: String
    val analyticsLoadError: String
    val homeAnalyticsLoadWarning: String
    val logDetailProtocol: String
    val logDetailEncrypted: String
    val logDetailPlain: String
    val logDetailType: String
    val logDetailMatched: String
    val logDetailTracker: String
    val logDetailRoot: String
    val logDetailIp: String
    val importDiffPreviewTitle: String
    val importNoChangesHint: String
    val sectionAboutAndUpdates: String
    val appVersionLabel: String
    val checkForUpdatesTitle: String
    val checkForUpdatesSubtitle: String
    val checkingUpdates: String
    val appUpToDateMessage: String
    val updateAvailableTitleFormat: String // %s = version
    val downloadUpdateAction: String
    val updateSha256Label: String
    val regionalSelectorAuto: String
    val regionalSelectorGlobal: String
    val regionalSelectorButtonPrefix: String
    val regionalGlobalEnoughNote: String
    val regionalYokoffingCountryFormat: String // %s = country/region name
    val regionalPrivacyAutoLocaleFormat: String // %s = country code
    val regionalPrivacyAutoTimezoneFormat: String // %s = timezone id
    val regionalPrivacyAutoGlobal: String
    val regionalPrivacyManual: String
    val regionalSectionTitle: String
    val regionalSectionSubtitle: String
    val regionalOtherActiveHeader: String
    // UI polish, Bulk Add, Troubleshooter, DNS Rewrites & Auto-Update badge
    val checkAction: String
    val blockRateLabel: String
    val searchInLogsAction: String
    val openBlockedLogsAction: String
    val viewInAllowlistAction: String
    val troubleshooterLogsAllDevicesHint: String
    val bulkAddHint: String
    val bulkDomainsDetectedFormat: String // %d
    val typeDomainToConfirmFormat: String // %s domain to type
    val typeToConfirmLabel: String
    val blockAnywayAction: String
    val domainNotAllowedAction: String
    val addSafeOnlyAction: String
    val addAllAction: String
    val bulkSafetySummaryFormat: String // %1$d safe, %2$d need confirmation, %3$d will be skipped
    val bulkUnderstandRisksLabel: String
    val troubleshooterSearchPlaceholder: String
    val troubleshooterAllDevices: String
    val troubleshooterNoMatch: String
    val troubleshooterRecentLoadError: String
    val tapToExpandOrCopyHint: String
    val controlRewrites: String
    val rewritesSummaryFormat: String // %d
    val rewritesSubtitle: String
    val addRewriteTitle: String
    val rewriteDomainLabel: String
    val rewriteDomainPlaceholder: String
    val rewriteTargetLabel: String
    val rewriteTargetPlaceholder: String
    val emptyRewritesHint: String
    val deleteRewriteDesc: String
    val updateBadgeDesc: String
    // Sprint 1: Trust & clarity
    val navigateBack: String
    val thisDeviceLabel: String
    val deviceStatusVerified: String
    val deviceStatusChecking: String
    val deviceStatusDifferentProfile: String
    val deviceStatusReversedHostname: String
    val deviceStatusPrivateDnsOff: String
    val deviceStatusNotUsingNextDns: String
    val deviceStatusCheckFailed: String
    val deviceStatusUnverified: String
    val guideDetailsSearchPlaceholder: String
    val profileControlsSearchPlaceholder: String
    val tileStatusActive: String
    val tileStatusNotActive: String
    val checkedTimePrefix: String
    val lastUpdatedTimeFormat: String // %s = clock time
    val staleRefreshBannerPrefix: String
    val showingDataFromFormat: String // %s = clock time
    val chartActivityA11yFormat: String // %d buckets, %d total, %d blocked
    val aboutRepoTitle: String
    val aboutRepoSubtitle: String
    val aboutWikiTitle: String
    val aboutWikiSubtitle: String
    val aboutChangelogTitle: String
    val aboutChangelogSubtitle: String
    val aboutLicenseTitle: String
    val aboutLicenseSubtitle: String
    val aboutPrivacyNote: String
    val aboutAffiliationDisclaimer: String
    val glossaryTitle: String
    val glossarySubtitle: String
    val glossaryBody: String
    // Why blocked inspector
    val whyBlockedAction: String
    val whyBlockedMenuTitle: String
    val queryDetailsMenuTitle: String
    val whyBlockedNoReasonHint: String
    val whyBlockedReasonsTitle: String
    val logQueryReasonsTitle: String
    val whyBlockedActionsTitle: String
    val whyBlockedAllowExactHint: String
    val whyBlockedMoreActions: String
    val whyBlockedFewerActions: String
    val logQueryTechnicalDetails: String
    val copyLogDomain: String
    val whyBlockedAllowExactFormat: String // %s = exact domain
    val whyBlockedAllowRootFormat: String // %s = root domain
    val whyBlockedRootNote: String
    val whyBlockedAlreadyAllowed: String
    val whyBlockedFilterByReason: String
    val whyBlockedCategoryBlocklist: String
    val whyBlockedCategorySecurity: String
    val whyBlockedCategoryNative: String
    val whyBlockedCategoryParental: String
    val whyBlockedCategoryDenylist: String
    val whyBlockedCategoryRule: String
    // Onboarding setup wizard
    val onboardingTitle: String
    val onboardingStepFormat: String // %d = current step (1..4)
    val onboardingSkip: String
    val onboardingNext: String
    val onboardingBack: String
    val onboardingFinish: String
    val onboardingModeTitle: String
    val onboardingReviewPreset: String
    val onboardingFinishLater: String
    val onboardingOtherDeviceHint: String
    val onboardingStep1Title: String
    val onboardingStep1Body: String
    val onboardingStep2Title: String
    val onboardingStep2Body: String
    val onboardingStep2Instructions: String
    val onboardingStep3Title: String
    val onboardingStep3Body: String
    val onboardingReplayTitle: String
    val onboardingReplaySubtitle: String
    // Cross-profile comparison
    val compareProfilesAction: String
    val compareProfilesTitle: String
    val compareProfilesSubtitle: String
    val compareLeftProfileLabel: String
    val compareRightProfileLabel: String
    val compareSwapProfilesDesc: String
    val compareIdenticalTitle: String
    val compareIdenticalSubtitle: String
    val compareDiffCountFormat: String // %d = count
    val compareLoadingMessage: String
    val compareNeedTwoProfiles: String
    val compareAllFilter: String
    val compareOnlyInFormat: String // %s = profile name
    val compareSectionSecurity: String
    val compareSectionPrivacy: String
    val compareSectionParental: String
    val compareSectionSettings: String
    val compareSectionDenylist: String
    val compareSectionAllowlist: String
    val compareSectionRewrites: String
    // Lists filter & sort
    val listFilterAll: String
    val listFilterActive: String
    val listFilterPaused: String
    val listFilterConflict: String
    val listSortDefault: String
    val listSortAsc: String
    val listSortDesc: String
    val listSortLabel: String
    // Profile comparison sync
    val compareSyncActionFormat: String // %s source -> %s target
    val compareSyncDialogTitle: String
    val compareSyncDialogMessageFormat: String // %d diffs, %s source, %s target, %s target snapshot
    val compareSyncConfirmAction: String
    // Settings quick search
    val searchSettingsPlaceholder: String
    val searchSettingsLabel: String
    val noSettingsMatchTitle: String
    val noSettingsMatchHint: String

    companion object {
        val En: AppStrings = object : AppStrings {
            override val isEnglish = true
            override val navHome = "Home"
            override val navLogs = "Logs"
            override val navLists = "Lists"
            override val navSettings = "Settings"
            override val savingChanges = "Saving to NextDNS..."
            override val savedDefault = "Saved"
            override val saveFailedUnchanged = "Failed to save — settings unchanged"
            override val undo = "Undo"
            override val lastChangeTitle = "Last change"
            override val lastChangeUndoHint = "Tap to undo"
            override val cancel = "Cancel"
            override val save = "Save"
            override val delete = "Delete"
            override val apply = "Apply"
            override val update = "Sync"
            override val refresh = "Refresh"
            override val reload = "Reload"
            override val copy = "Copy"
            override val close = "Close"
            override val allow = "Allow"
            override val block = "Block"
            override val enable = "Enable"
            override val disable = "Disable"
            override val yesEnable = "Enable"
            override val yesDisable = "Disable"
            override val change = "Change"
            override val loadingSession = "Loading NextDNS session..."
            override val appTitle = "NextDNS Configurator"
            override val authSubtitle = "Manage your NextDNS profile, see blocked domains, and set up Android Private DNS."
            override val authCardTitle = "Connect your NextDNS account"
            override val authCardHint = "Open my.nextdns.io/account in a browser, scroll to the API section, and copy your key."
            override val authApiKeyMinLengthFormat = "API key must be at least %d characters"
            override val apiKeyLabel = "API Key"
            override val pasteApiKeyDesc = "Paste API key from clipboard"
            override val apiKeyPlaceholder = "e.g. a8f4e42e896ff37f..."
            override val showKeyDesc = "Show key"
            override val hideKeyDesc = "Hide key"
            override val connecting = "Verifying..."
            override val connectAccount = "Connect Account"
            override val keystoreNote = "Your API key is encrypted with Android Keystore (AES-256-GCM) and stays only on this device."
            override val sessionCheckFailedTitle = "Couldn't load your session"
            override val sessionCheckFailedBody = "Your saved API key is still on this device. Check your internet connection and try again."
            override val defaultProfileName = "NextDNS Profile"
            override val switchProfileDesc = "Switch profile"
            override val selectProfileTitle = "Select NextDNS Profile"
            override val selectProfileSubtitle = "Changes apply directly to the selected cloud profile."
            override val activeProfileLabel = "Active profile"
            override val searchProfilesLabel = "Search profiles"
            override val noMatchingProfiles = "No matching profiles"
            override val openPhoneDnsSettings = "Open Android Network Settings"
            override val copiedPrefix = "Copied"
            override val statusProtected = "Matches preset"
            override val statusCustom = "Custom setup"
            override val devicePrivateDnsTitle = "Private DNS on this device"
            override val profileHealthTitle = "NextDNS profile health"
            override val profileHealthLoading = "Checking profile settings…"
            override val profileHealthUnavailable = "Could not refresh profile settings"
            override val profileHealthNoCriticalIssues = "No critical issues found"
            override val setUpPrivateDnsAction = "Set up Private DNS"
            override val checkDnsConnectionAction = "Check DNS connection"
            override val retryProfileCheckAction = "Retry profile check"
            override val reviewProfileIssuesAction = "Review profile issues"
            override val viewProfileCheckAction = "View profile check"
            override val viewDeviceDnsAction = "View device DNS details"
            override val protectionModeLabel = "Protection mode"
            override val customModeFormat = "Modified setup · closest to %s"
            override val recommendedBadge = "Recommended"
            override val protectionMoreOptions = "More options"
            override val protectionFewerOptions = "Fewer options"
            override val protectionAdvancedOptions = "Advanced"
            override val presetEverydayImpact = "Designed for everyday use with fewer accidental blocks."
            override val presetBalancedImpact = "Blocks more trackers. Some app features may need an exception."
            override val presetStrictImpact = "Uses stronger filters. App features and some websites may need exceptions."
            override val presetHomeImpact = "For shared home devices. Includes parental blocking for gambling sites."
            override val presetOfficeImpact = "For work networks. Blocks additional categories of sites."
            override val presetReviewFormat = "Review changes for %s"
            override val presetGuidePickerSubtitle = "The reference guide provides the settings used in each preset."
            override val presetYokoffingGuideDescription = "Modes for different levels of filtering: Set & Forget, Balanced, and Strict."
            override val presetKhanhGuideDescription = "Modes for different devices and networks: Phone & Laptop, Home & PC, and Office."
            override val chooseProtectionTitle = "Choose protection"
            override val chooseProtectionBody = "Choose how you want to manage protection. You'll review any changes before applying them."
            override val customProtectionTitle = "Custom"
            override val customProtectionDescription = "Use your own settings and compare them with both guides."
            override val customCompareTitle = "Compare your setup"
            override val customCompareBody = "Custom shows your current profile. Yokoffing and khanh0209q show their everyday preset targets."
            override val customCompareAll = "All settings"
            override val customCompareDifferences = "Differences"
            override val customCompareNoDifferences = "No differences in the compared settings."
            override val customCompareUnavailable = "Unavailable"
            override val customCompareNotSpecified = "Not specified"
            override val customCompareOn = "Enabled"
            override val customCompareOff = "Disabled"
            override val customCompareEdit = "Open Settings"
            override val customCompareLoading = "Loading reference guides…"
            override val presetAppAccessTitle = "App and site access"
            override val presetParentalBlocksFormat = "Turns on parental controls for %s."
            override val presetFilterImpact = "Filtering changes may affect messaging, social media, banking, or sign-in. If an app stops loading, check its blocked requests in Logs."
            override val presetNewBlocklistsFormat = "Adds these blocklists: %s. They may catch legitimate app or sign-in domains."
            override val presetTldAccessFormat = "Blocks %d additional domain extensions, which may affect entire websites."
            override val presetAllowlistCleanupFormat = "Removes %d existing Allowlist exceptions. Apps you previously allowed could be blocked again."
            override val presetMoreImpactFormat = "%d more filtering changes in the full preview."
            override val presetTrackingLinksDisabledImpact = "Email, shopping, and referral links may stop working when tracking-link exceptions are disabled."
            override val presetRecoveryHint = "After applying, use Undo or restore the previous configuration from Change history & rollback."
            override val presetAdjustChanges = "Adjust changes"
            override val presetHideAdjustments = "Hide adjustments"
            override val currentModeFormat = "Current: %s"
            override val changeAction = "Change"
            override val previewNotAppliedHint = "Preview only · not applied yet"
            override val allowAnywayAction = "Allow anyway"
            override val allowDomainWarningTitle = "Allow shared ad domain?"
            override val sharedDomainDialogTitle = "Allow shared domain?"
            override val sharedDomainDialogSubtitle = "This domain will be added to your active profile's Allowlist."
            override val showAllDevicesAction = "Show all devices"
            override val noBlockedForDeviceFormat = "No recently blocked domains for %s."
            override val queriesLabel = "Queries"
            override val blockedLabel = "Blocked"
            override val dailyAppsSafe = "No rules known to break common daily apps"
            override val dailyAppsCheckWarningPrefix = "May affect apps"
            override val homeQueryRangeDesc = "Query range"
            override val protectionLevelHeader = "Protection level"
            override val protectionLevelSubtitle = "Referenced from yokoffing/NextDNS-Config"
            override val profileAlreadyMatches = "Profile matches this preset"
            override val applyingPreset = "Applying preset..."
            override val reviewGuideDetails = "Review settings & packs"
            override val guideSyncedCaptionPrefix = "Yokoffing Guide"
            override val troubleshooterTitle = "Something not loading?"
            override val troubleshooterSubtitle = "Find recently blocked domains and review them in Logs."
            override val troubleshooterOpenAction = "Check"
            override val troubleshooterSheetTitle = "Instant Troubleshooter"
            override val troubleshooterSheetSubtitle = "Inspect recently blocked domains, review their rules, or open the full Logs."
            override val recentBlockedHeader = "Recently blocked"
            override val noRecentBlocked = "No recently blocked domains found."
            override val commonAppFixesHeader = "Common app allowlists"
            override val resetToSetAndForgetTitle = "Reset to Safe Baseline"
            override val resetToSetAndForgetSubtitle = "Restore the safest baseline tier of the selected reference guide."
            override val resetAction = "Reset"
            override val customizeHomeAction = "Customize Home"
            override val customizeHomeTitle = "Customize Home"
            override val customizeHomeSubtitle = "Choose which cards appear on Home. Connection and profile health status stay pinned at the top."
            override val customizeHomeStatusPinned = "Always shown so connection issues are never missed"
            override val customizeHomeQuerySummaryDesc = "Total queries, blocked count, and block rate"
            override val customizeHomeProtectionModeDesc = "Active preset and quick access to protection settings"
            override val customizeHomeTroubleshooterDesc = "Quick entry to inspect recently blocked domains"
            override val customizeHomeProtectionHiddenHint = "You can still open Protection mode from the Profile health sheet."
            override val guideDetailsTitle = "Reference Guide Details"
            override val guideDetailsFilterAll = "All"
            override val guideDetailsFilterDiff = "Not matched"
            override val guideDetailsFilterLists = "Lists & TLDs"
            override val matchedStatus = "Matched"
            override val differsStatus = "Not matched"
            override val manualOnWebStatus = "Web only"
            override val optionalTag = "Optional"
            override val newFromGitHubTag = "New on GitHub"
            override val suggestionPrefix = "Guide"
            override val webOnlyNote = "Not exposed in NextDNS public REST API yet. Adjust in the NextDNS web dashboard."
            override val openGitHubRepo = "Open GitHub"
            override val blocklistsHeader = "Blocklists"
            override val blocklistMissingPrefix = "Missing"
            override val blocklistExtraPrefix = "Not in preset"
            override val logLocationHeader = "Log storage location"
            override val tldPackTitlePrefix = "High-risk TLDs"
            override val tldPackSubtitleSuffix = "Optional — skip for set-and-forget."
            override val tldPackStrictSubtitleSuffix = "Included in Strict (PRO++) preset."
            override val parentalExtraHintPrefix = "Disable for this preset"
            override val guideExtrasNotMatchedTitle = "Extra active protections"
            override val guideExtrasNotMatchedSubtitle = "This guide recommends clearing these to avoid overlap or breakage."
            override val guideExtrasCleanAction = "Clean up"
            override val blockAll = "Block all"
            override val unblockAll = "Unblock all"
            override val nativeTrackingTitle = "Native tracking protection"
            override val nativeTrackingSubtitle = "Only select device brands you use. Optional with HaGeZi."
            override val applyDialogTitle = "Apply preset"
            override val applyDialogTldTitleSuffix = "high-risk TLDs"
            override val applyDialogTldSubtitle = "Optional; skip for minimal maintenance."
            override val applyDialogAllowTitle = "Allow nextdns.io"
            override val applyDialogAllowSubtitle = "Prevents third-party blocklists from blocking NextDNS itself."
            override val applyNow = "Apply preset"
            override val searchLogsPlaceholder = "example.com"
            override val searchLogsLabel = "Search by domain"
            override val noLogsForDomainFormat = "No results for %s"
            override val noLogsForDomainHint = "Try the domain without the rest of the URL, or check your filters."
            override val showAllLogStatuses = "Show all statuses"
            override val clearLogDeviceFilter = "Clear device filter"
            override val clearLogReasonFilter = "Clear reason filter"
            override val clearSearchDesc = "Clear"
            override val querySummaryTitle = "Query summary"
            override val totalQueriesLabel = "Total"
            override val blockedCountLabel = "Blocked"
            override val allowedNormalLabel = "Allowed"
            override val topBlockedTitle = "Top blocked domains"
            override val noMatchingLogs = "No matching logs"
            override val noMatchingLogsHint = "Make sure query logging is enabled in Settings or adjust filters."
            override val logsLoadError = "Could not load query logs."
            override val showingLastLoadedLogs = "Showing the last loaded results."
            override val loadMore = "Load more"
            override val loadingMore = "Loading..."
            override val loadingState = "Loading..."
            override val logStatusBlocked = "Blocked"
            override val logStatusAllowed = "Allowed"
            override val logStatusNormal = "Normal"
            override val reasonPrefix = "Reason"
            override val allowInAllowlist = "Allow domain"
            override val blockInDenylist = "Block domain"
            override val quickActionsDesc = "Domain actions"
            override val denylistLabel = "Denylist"
            override val allowlistLabel = "Allowlist"
            override val searchDomainPlaceholderPrefix = "Search in"
            override val emptyListTitlePrefix = "No domains in"
            override val noDomainMatch = "No matching domains"
            override val denylistPurpose = "Block requests to domains on this list."
            override val allowlistPurpose = "Make exceptions for trusted domains that filters would block."
            override val listNoMatchingRulesHint = "Try a different search or clear the filters."
            override val activeBlocked = "Active · blocks matching requests"
            override val activeAllowed = "Active · allows matching requests"
            override val pausedNotDeleted = "Paused · stays in this list"
            override val deleteDomainDesc = "Delete domain"
            override val addToTitlePrefix = "Add to"
            override val allowDomainAction = "Allow domain"
            override val blockDomainAction = "Block domain"
            override val addMultipleDomainsAction = "Add domains"
            override val addDenylistHint = "This blocks the domain and its subdomains. Enter a suffix like zip to block the entire top-level domain."
            override val addAllowlistHint = "This makes a filter exception for the domain and its subdomains."
            override val domainFieldLabel = "Domain name"
            override val domainFieldPlaceholder = "example.com"
            override val domainInputRequired = "Enter at least one domain."
            override val domainRuleSwitchFormat = "Rule for %s"
            override val addAction = "Add"
            override val quickPacksHeader = "Quick domain packs"
            override val quickPacksSubtitle = "Curated packs from the selected GitHub guide."
            override val troubleshootingPacksHeader = "App troubleshooting allowlists"
            override val troubleshootingPacksSubtitle = "Enable only if a specific app or device feature breaks."
            override val viewDomains = "Show"
            override val hideDomains = "Hide"
            override val essentialBadge = "Recommended"
            override val cautionBadge = "Strict"
            override val sectionPreferences = "Preferences"
            override val sectionAdvancedSettings = "Advanced"
            override val advancedSettingsSummary = "DNS rewrites, log storage, and experimental controls"
            override val advancedSecuritySummary = "Custom domain endings and additional security controls"
            override val advancedPrivacySummary = "Native tracking protection and additional filter controls"
            override val advancedParentalSummary = "Recreation schedules and additional parental controls"
            override val advancedLogSettingsTitle = "Log storage & DNS options"
            override val advancedLogSettingsSummary = "Log retention, storage region, log deletion, and other DNS options"
            override val advancedModeRequired = "Turn on Advanced mode to access these controls."
            override val backupAndRestoreSummary = "Export a backup, restore settings, or roll back changes"
            override val settingsActiveProfileFormat = "Active profile · %s"
            override val profileLoggingTitle = "Logging & profile options"
            override val profileLoggingSummary = "Manage query logging and the block page"
            override val appearanceLabel = "Appearance"
            override val showBetaTitle = "Show beta & experimental toggles"
            override val showBetaSubtitle = "Shows beta features and blocklists in Advanced."
            override val advancedModeTitle = "Advanced mode"
            override val advancedModeSubtitle = "Unlocks DNS rewrites, custom domain endings, log storage settings, and extra controls."
            override val sectionDeviceDns = "Device Private DNS"
            override val deviceDnsHint = "This app configures your NextDNS cloud profile. To route DNS on this phone, set Private DNS in Android network settings to:"
            override val androidDnsSettings = "Network settings"
            override val sectionProfileControls = "Profile settings"
            override val sectionProfileControlsSubtitle = "Security, privacy, parental controls, and query logging"
            override val controlSecurity = "Security"
            override val controlPrivacy = "Privacy & blocklists"
            override val controlParental = "Parental control"
            override val controlNextDnsSettings = "Logs, performance & Web3"
            override val sectionAccount = "Account"
            override val manageApiKeyTitle = "Manage X-Api-Key"
            override val manageApiKeySubtitle = "Encrypted in Android Keystore. Replace or remove anytime."
            override val replaceOrRemove = "Sign out"
            override val logoutDialogTitle = "Remove API key?"
            override val logoutDialogMessage = "X-Api-Key will be removed from this device's encrypted storage. You can sign back in anytime."
            override val logoutConfirm = "Remove & sign out"
            override val defaultAccountLabel = "Main account"
            override val accountLabelPrefix = "Account"
            override val accountLabelField = "Account label"
            override val accountLabelOptionalField = "Account label (optional)"
            override val accountLabelPlaceholder = "e.g. Phone, Laptop, Work"
            override val accountLabelEmptyError = "Enter an account label."
            override val addAccountAction = "Add account"
            override val addAccountChipLabel = "Add"
            override val addAccountTitle = "Add NextDNS account"
            override val addAccountSubtitle = "Save another X-Api-Key so you can switch accounts without signing out."
            override val renameAccountAction = "Rename account"
            override val renameAccountTitle = "Rename account"
            override val removeAccountAction = "Remove account"
            override val removeAccountTitle = "Remove account?"
            override val removeAccountMessage = "This API key will be removed from encrypted storage on this device. You can add it again anytime."
            override val removeLastAccountMessage = "This is your only saved account. Removing it will sign you out of the app."
            override val removeAllAccountsAction = "Sign out all accounts"
            override val removeAllAccountsTitle = "Sign out of all accounts?"
            override val removeAllAccountsMessage = "All saved X-Api-Keys will be removed from this device's encrypted storage."
            override val activeAccountBadge = "Active"
            override val accountsHeader = "Accounts"
            override val accountsEncryptedNote = "Encrypted in Android Keystore. Tap an account to switch instantly."
            override val sectionAppLock = "App security"
            override val appLockSectionSubtitle = "Protect profiles and saved API keys with your phone's system lock."
            override val appLockToggleTitle = "Fingerprint & screen lock"
            override val appLockToggleSubtitle = "Uses Android system fingerprint with PIN/Pattern fallback."
            override val appLockNotEnrolledHint = "Set up a fingerprint or screen lock in Android Settings first."
            override val appLockUnavailableHint = "This device does not support biometric or screen lock."
            override val openSecuritySettingsAction = "Open security settings"
            override val appLockTimeoutTitle = "Auto-lock delay"
            override val appLockTimeoutSubtitle = "Applies when switching away briefly. Always locks on cold start."
            override val hideAppPreviewTitle = "Hide in Recent Apps"
            override val hideAppPreviewSubtitle = "Blanks app switcher preview and blocks screenshots while lock is active."
            override val appLockScreenTitle = "App locked"
            override val appLockScreenSubtitle = "Authenticate with your phone's fingerprint or screen lock to continue."
            override val appLockUnlockAction = "Unlock"
            override val appLockPromptTitle = "Unlock NextDNS Configurator"
            override val appLockPromptSubtitle = "Confirm your identity to access your NextDNS profiles"
            override val appLockEnablePromptTitle = "Enable app lock"
            override val appLockDisablePromptTitle = "Disable app lock"
            override val appLockFallbackButton = "Use screen lock"
            override val appLockEnabledToast = "App lock enabled"
            override val appLockDisabledToast = "App lock disabled"
            override val appLockCancelledHint = "Authentication cancelled. Tap Unlock to try again."
            override val experimentalSectionTitle = "Newly detected API toggles"
            override val experimentalSectionSubtitle = "New boolean keys returned by the NextDNS API can be toggled right away."
            override val newBadge = "NEW"
            override val betaNote = "BETA: experimental NextDNS feature; may occasionally cause false positives."
            override val categoriesHeader = "Blocked categories"
            override val servicesHeader = "Blocked apps & services"
            override val searchServicesPlaceholder = "Search apps (e.g. TikTok, YouTube, Roblox)..."
            override val recreationHeader = "Recreation time"
            override val recreationSubtitle = "Allow blocked apps/categories during scheduled hours"
            override val recreationDialogTitlePrefix = "Recreation time —"
            override val recreationStartPrefix = "Start"
            override val recreationEndPrefix = "End"
            override val recreationSameTimeError = "Start and end time cannot be the same."
            override val logRetentionTitle = "Log retention"
            override val logLocationTitle = "Log storage location"
            override val blocklistsSubtitle = "Third-party ad & tracker blocklists"
            override val nativeTrackingEditorTitle = "Native tracking protection"
            override val confirmDialogFallback = "This change affects network filtering or protection."
            override val confirmEnablePrefix = "Enable"
            override val confirmDisablePrefix = "Disable"
            override val confirmBlockCategoryPrefix = "Block category"
            override val confirmBlockServicePrefix = "Block"
            override val blockCategoryConfirm = "Block category"
            override val blockServiceConfirm = "Block service"
            override val customTldsHeader = "Blocked TLDs"
            override val newProfileAction = "New profile"
            override val renameProfileAction = "Rename"
            override val deleteProfileAction = "Delete profile"
            override val createProfileTitle = "Create NextDNS profile"
            override val renameProfileTitle = "Rename profile"
            override val profileNameLabel = "Profile name"
            override val profileNamePlaceholder = "e.g. Home Wi-Fi, Phone"
            override val profileNameEmptyError = "Profile name cannot be empty."
            override val deleteProfileTitle = "Delete profile?"
            override val deleteProfileMessagePrefix = "Permanently delete profile"
            override val deleteProfileMessageSuffix = "All settings, blocklists, and logs for this profile will be permanently deleted."
            override val cannotDeleteLastProfile = "You must keep at least one profile in your account."
            override val createAction = "Create"
            override val deviceNameLabel = "Device name (optional)"
            override val deviceNamePlaceholder = "e.g. Pixel 9, Work Phone"
            override val deviceNameHelper = "Spaces become \"--\" in the DoT hostname so this phone appears by name in Logs & Analytics."
            override val dotHostnameLabel = "Private DNS (DoT)"
            override val dohUrlLabel = "DNS-over-HTTPS (DoH)"
            override val analyticsDetailsShow = "Details"
            override val analyticsDetailsHide = "Hide"
            override val analyticsTimelineTitle = "Query activity"
            override val analyticsIntervalFormat = "Interval %d of %d · %s"
            override val analyticsPreviousInterval = "Previous interval"
            override val analyticsNextInterval = "Next interval"
            override val analyticsOldest = "Oldest"
            override val analyticsLatest = "Latest"
            override val analyticsMonthlyQuotaLabel = "Free-tier monthly quota"
            override val analyticsEncryptedLabel = "Encrypted DNS"
            override val analyticsDnssecLabel = "DNSSEC Validated"
            override val analyticsProtocolsTitle = "DNS Protocols"
            override val analyticsReasonsTitle = "Top blocking reasons"
            override val analyticsReasonsHint = "Tap a reason to filter logs & blocked domains"
            override val analyticsDevicesTitle = "Active devices"
            override val analyticsDevicesHint = "Tap a device to filter logs"
            override val analyticsGafamTitle = "Major platforms (GAFAM)"
            override val analyticsNoData = "No analytics data for this range yet."
            override val filterReasonPrefix = "Reason"
            override val filterDevicePrefix = "Device"
            override val filterByDeviceAction = "Filter by this device"
            override val topDomainsByReasonTitlePrefix = "Top blocked by"
            override val noTopDomainsForReason = "No aggregated blocked domains found for this reason in this period."
            override val clearFiltersAction = "Clear filters"
            override val packTradeoffBadge = "Trade-off"
            override val packDomainsIncludedHeader = "Domains in this pack"
            override val packConfirmWarningAction = "Enable anyway"
            override val packActiveInList = "Active"
            override val blocklistScopeLabel = "Coverage"
            override val blocklistSampleDomainsLabel = "Example blocked domains"
            override val blocklistOpenSource = "View full upstream list"
            override val blocklistTapToInspectHint = "Tap any blocklist to inspect coverage, consequences & sample domains"
            override val healthCheckEntryTitle = "Configuration score"
            override val healthScoreGoodLabel = "Great & safe"
            override val healthScoreFairLabel = "Good, minor tips"
            override val healthScoreNeedsAttentionLabel = "Needs attention"
            override val healthConnectionHeader = "This phone's live DNS"
            override val healthConnectionChecking = "Checking live connection via test.nextdns.io..."
            override val healthConnectionMatched = "This device is using the selected profile"
            override val healthConnectionDifferentProfilePrefix = "Connected to NextDNS, but using another profile:"
            override val healthConnectionNotUsing = "This phone is not using NextDNS yet"
            override val healthConnectionNotUsingHint = "Changes here update your NextDNS cloud profile. Copy the Private DNS hostname below into Android Network Settings."
            override val healthAuditHeader = "Profile configuration audit"
            override val listsExplainerDenylist = "Denylist always blocks domains. Turning a switch off only pauses it safely."
            override val listsExplainerAllowlist = "Allowlist always allows domains (overrides blocklists). Turning off only pauses it safely."
            override val listConflictBadge = "Active · Allowlist takes priority"
            override val noLogsForReasonHint = "No entries on this page match this reason. Check Top Blocked Domains above or tap Load more."
            override val openNextDnsAccount = "Open my.nextdns.io/account"
            override val roleEditor = "Editor"
            override val roleViewer = "Viewer"
            override val readOnlyProfileBanner = "Shared profile (Viewer) — configuration changes are read-only."
            override val leaveProfileAction = "Leave profile"
            override val leaveProfileTitle = "Leave shared profile?"
            override val leaveProfileMessagePrefix = "Remove your access to"
            override val leaveProfileMessageSuffix = "The owner and other members will keep this profile."
            override val leaveAction = "Leave"
            override val logLocationChangeTitle = "Change log storage region?"
            override val logLocationChangeMessage = "Changing log storage location makes logs and analytics stored in the previous region unavailable in this profile."
            override val clearLogsTitle = "Clear query logs"
            override val clearLogsSubtitle = "Permanently deletes all logs and analytics for this profile."
            override val clearLogsAction = "Clear logs"
            override val clearLogsDialogTitle = "Clear all query logs?"
            override val clearLogsDialogMessage = "All existing query history and analytics derived from it will be permanently deleted. This cannot be undone."
            override val clearLogsConfirm = "Clear all logs"
            override val logStatusError = "Error"
            override val logStatusRewritten = "Rewritten"
            override val logStatusRelayed = "Relayed"
            override val guideReferenceLabel = "Reference guide"
            override val referenceGuidePrefix = "Referenced from"
            override val applyDialogCleanListsTitle = "Clean up Allowlist & Denylist outside this guide"
            override val applyDialogCleanListsNote = "Your custom Allowlist and Denylist entries are kept unless you turn on cleanup."
            override val applyDialogCleanGuideExtrasTitle = "Clear extras left by previous guide"
            override val logRetentionHeader = "Log retention"
            override val parentalCategoriesHeader = "Parental Control categories"
            override val viewerReadOnlyActionBlocked = "This shared profile is read-only (Viewer role)."
            override val readOnlyShortBadge = "Read-only"
            override val applyDialogSummaryHeader = "Planned changes"
            override val regionalBlocklistNoteHeader = "Regional blocklist note"
            override val regionalAbpindoTitle = "Add ABPindo (Indonesian filter)"
            override val regionalAbpindoSubtitle = "Optional regional supplement for Indonesian ads & pop-ups."
            override val undoFailedMessage = "Failed to undo — reloading current server state"
            override val noneLabel = "None"
            override val ownerOnlyRenameProfile = "Only the profile owner can rename a profile."
            override val cleanExtraItemsFormat = "Clean up %d extra items (lists/trackers)..."
            override val warningNrdLabel = "Newly Registered Domains"
            override val warningDisguisedTrackersLabel = "Disguised Third-Party Trackers"
            override val warningBlockPageLabel = "Block Page"
            override val warningBlockBypassLabel = "Block Bypass Methods"
            override val summarySecurityPrefix = "Security"
            override val summaryPrivacyBlocklistsPrefix = "Privacy & Blocklists"
            override val summaryParentalPrefix = "Parental"
            override val summarySettingsLogsPrefix = "Settings & Logs"
            override val summaryTldsPrefix = "TLDs"
            override val summaryAllowlistPrefix = "Allowlist"
            override val summaryListCleanupPrefix = "List Cleanup"
            override val summaryGuideExtrasPrefix = "Guide Extras"
            override val applyDialogPreviewToggle = "Preview item-by-item diff"
            override val applyDialogNoChangesSelected = "No changes selected"
            override val applyDialogRemovesPrefix = "Removes"
            override val applyDialogRemovesSuffixPrefix = "entries so lists match"
            override val applyDialogDisablesPrefix = "Disables"
            override val applyDialogDisablesSuffixPrefix = "so profile matches"
            override val applyDialogNativeTrackerUnit = "Native Tracking"
            override val applyDialogParentalServiceUnit = "Parental Services"
            override val applyDialogExtraAllowUnit = "extra Allowlist"
            override val guideFallbackNoticePrefix = "Using offline/cached snapshot:"
            override val guideRetrySyncAction = "Retry sync"
            override val regionalYokoffingNote = "For Indonesian websites/apps, Yokoffing notes you may optionally supplement with a regional blocklist such as ABPindo."
            override val viewerAskOwnerHint = "Ask the profile owner for Editor access to save changes."
            override val sectionBackupAndHistory = "Backup & restore"
            override val exportBackupTitle = "Export profile backup (.json)"
            override val exportBackupSubtitle = "Save all toggles, blocklists, parental rules, and Denylist/Allowlist to a JSON file."
            override val importBackupTitle = "Import backup file (.json)"
            override val importBackupSubtitle = "Apply a saved JSON backup onto the active profile (a rollback snapshot is saved first)."
            override val restoreBackupRowTitle = "Restore backup"
            override val reviewBackupAction = "Review backup"
            override val restoreBackupRowSubtitle = "Import a .json file or paste exported JSON text"
            override val deviceEndpointsRowTitle = "Device name & DoH URL"
            override val rollbackHistoryTitle = "Change history & rollback"
            override val rollbackHistorySubtitleEmpty = "Snapshots are saved automatically before applying a guide or restoring a backup."
            override val rollbackHistorySubtitleCountFormat = "%d saved snapshots — restore to a previous configuration"
            override val rollbackSheetTitle = "Configuration snapshots"
            override val rollbackSheetSubtitle = "Restore an earlier state of this profile (up to 5 recent snapshots kept locally)."
            override val rollbackRestoreAction = "Restore"
            override val rollbackConfirmTitle = "Restore this snapshot?"
            override val rollbackConfirmMessagePrefix = "Overwrite the active profile settings and lists with snapshot"
            override val importConfirmTitle = "Restore backup to active profile?"
            override val importConfirmMessage = "Current settings, blocklists, and lists on this profile will be updated to match the backup. A rollback snapshot is saved automatically."
            override val importInvalidJsonError = "Invalid or empty NextDNS backup JSON."
            override val backupExportedSuccess = "Profile backup saved successfully."
            override val backupExportFailed = "Failed to export profile backup."
            override val pasteJsonFallbackAction = "Paste JSON"
            override val pasteJsonDialogTitle = "Restore from JSON text"
            override val pasteJsonSubtitle = "Paste exported JSON text directly without choosing a file."
            override val pasteJsonHint = "Paste an exported NextDNS Configurator JSON backup here"
            override val guideNotesExpandHint = "Show notes"
            override val guideNotesCollapseHint = "Hide notes"
            override val clearSearchAction = "Clear search"
            override val scorePointsSuffix = "pts"
            override val backupImportReadFailed = "Failed to read the selected backup file."
            override val backupImportTooLarge = "Backup file is too large (max 2 MB)."
            override val importSourceProfilePrefix = "Source"
            override val importExportedAtPrefix = "Exported"
            override val importSelectSectionsLabel = "Sections to restore"
            override val importSelectAtLeastOneSection = "Select at least one section to restore."
            override val rollbackDiffHeader = "Changes compared to current profile"
            override val rollbackDiffNoChanges = "Current profile already matches this snapshot."
            override val androidPrivateDnsActiveLabel = "Android Private DNS"
            override val androidPrivateDnsAutoOrOff = "Automatic / Off (no custom hostname)"
            override val androidPrivateDnsMismatchFormat = "Android Private DNS is set to profile %s, not active profile %s."
            override val androidPrivateDnsDeviceLabelNote = "Device name is only a label for Logs & Analytics — it does not change your profile ID."
            override val noProfilesTitle = "No NextDNS profiles yet"
            override val noProfilesSubtitle = "Your API key is connected, but this account has no profiles remaining. Create a new profile, reload, or switch API keys."
            override val createFirstProfileAction = "Create new profile"
            override val switchApiKeyAction = "Sign out / Switch API Key"
            override val authApiKeyTooShort = "API key looks too short. Copy the full X-Api-Key from my.nextdns.io/account."
            override val authKeystoreCorrupted = "Saved session could not be decrypted and was reset. Please re-enter your API key."
            override val authKeystoreTransientError = "Could not access Android Keystore right now. Try again or re-enter your API key."
            override val retryAction = "Retry"
            override val logsCapReachedNotice = "Showing up to 2,000 log entries. Use search or filters to narrow results."
            override val wildcardStrippedHintFormat = "Wildcard \"*.\" is stripped automatically — NextDNS already matches all subdomains of %s."
            override val normalizedPreviewPrefix = "Will be saved as:"
            override val androidPrivateDnsAutoMode = "Automatic (opportunistic DoT, no custom hostname)"
            override val androidPrivateDnsOffMode = "Off"
            override val androidPrivateDnsReversedFormat = "Hostname format looks reversed. Put device name first, then profile ID (e.g. Phone-%s.dns.nextdns.io)."
            override val healthConnectionDifferentProfileGeneric = "Connected to NextDNS, but routing through a different NextDNS profile."
            override val noServiceMatch = "No matching apps or services found."
            override val addTldLabel = "Add TLD (e.g. zip, mov)"
            override val addTldPlaceholder = "zip"
            override val addTldAction = "Block TLD"
            override val emptyTldsHint = "No custom TLDs blocked yet."
            override val recreationTimezoneLabel = "Schedule timezone"
            override val recreationPresetWeekdays = "Weekdays 16:00–19:00"
            override val recreationPresetWeekend = "Weekend 09:00–21:00"
            override val recreationClearAll = "Clear schedule"
            override val recreationCopyWeekdays = "Copy to Mon–Fri"
            override val recreationMidnightLabel = "24:00 (midnight)"
            override val liveLogToggle = "Live"
            override val logsDisabledTitle = "DNS logging is disabled"
            override val logsDisabledSubtitle = "Enable query logs on this profile to inspect blocked domains and analytics."
            override val enableLogsAction = "Enable Logs"
            override val reasonFilterLoadedHintFormat = "Filtering across %d loaded log entries"
            override val deviceQuotaNote = "Filtered device only (not account total)"
            override val analyticsLoadError = "Could not load detailed analytics."
            override val homeAnalyticsLoadWarning = "Query summary could not be refreshed."
            override val logDetailProtocol = "Protocol"
            override val logDetailEncrypted = "Encrypted"
            override val logDetailPlain = "Plain"
            override val logDetailType = "Type"
            override val logDetailMatched = "Matched"
            override val logDetailTracker = "Tracker"
            override val logDetailRoot = "Root"
            override val logDetailIp = "IP"
            override val importDiffPreviewTitle = "Estimated changes for selected sections"
            override val importNoChangesHint = "Active profile already matches selected backup sections."
            override val sectionAboutAndUpdates = "About & Updates"
            override val appVersionLabel = "Installed version"
            override val checkForUpdatesTitle = "Check for app updates"
            override val checkForUpdatesSubtitle = "Check latest GitHub Release & view official SHA-256 for manual verification"
            override val checkingUpdates = "Checking GitHub Releases..."
            override val appUpToDateMessage = "You are on the latest release."
            override val updateAvailableTitleFormat = "Update available: %s"
            override val downloadUpdateAction = "Download APK / Open Release"
            override val updateSha256Label = "Official APK SHA-256 (for manual verification)"
            override val regionalSelectorAuto = "Auto (Device)"
            override val regionalSelectorGlobal = "Global (None)"
            override val regionalSelectorButtonPrefix = "Region"
            override val regionalGlobalEnoughNote = "HaGeZi + OISD already covers international sites well. Pick a region above if you browse local non-English sites."
            override val regionalYokoffingCountryFormat = "Optional regional supplement if local %s ads or pop-ups slip past HaGeZi + OISD."
            override val regionalPrivacyAutoLocaleFormat = "Local only — read from device region setting (%s). No GPS, location permission, or IP tracking."
            override val regionalPrivacyAutoTimezoneFormat = "Local only — read from device clock timezone (%s). No GPS, location permission, or IP tracking."
            override val regionalPrivacyAutoGlobal = "Local only — read from device region/timezone setting. No GPS, location permission, or IP tracking."
            override val regionalPrivacyManual = "Saved locally on your device — no GPS, location permission, or IP tracking."
            override val regionalSectionTitle = "Regional Ad Filters"
            override val regionalSectionSubtitle = "Optional local lists (no GPS or IP tracking)"
            override val regionalOtherActiveHeader = "Other active regional lists"
            override val checkAction = "Check"
            override val blockRateLabel = "Blocked rate"
            override val searchInLogsAction = "Search in Logs"
            override val openBlockedLogsAction = "Open blocked Logs"
            override val viewInAllowlistAction = "View in Allowlist"
            override val troubleshooterLogsAllDevicesHint = "Logs will show all devices for this search."
            override val bulkAddHint = "For multiple domains, enter one per line."
            override val bulkDomainsDetectedFormat = "%d domains ready to add"
            override val typeDomainToConfirmFormat = "Type %s to confirm"
            override val typeToConfirmLabel = "Confirmation"
            override val blockAnywayAction = "Block anyway"
            override val domainNotAllowedAction = "Not allowed"
            override val addSafeOnlyAction = "Add safe only"
            override val addAllAction = "Add all"
            override val bulkSafetySummaryFormat = "%1\$d safe · %2\$d need confirmation · %3\$d will be skipped"
            override val bulkUnderstandRisksLabel = "I understand these may break daily apps on all devices using this profile"
            override val troubleshooterSearchPlaceholder = "Search for a domain"
            override val troubleshooterAllDevices = "All devices"
            override val troubleshooterNoMatch = "No matching recent blocks. Search the full Logs to look further back."
            override val troubleshooterRecentLoadError = "Could not load recent blocked domains."
            override val tapToExpandOrCopyHint = "Tap a domain to review its blocking reason and actions."
            override val controlRewrites = "DNS Rewrites"
            override val rewritesSummaryFormat = "%d custom rules"
            override val rewritesSubtitle = "Map custom or local domains to an IP address or hostname"
            override val addRewriteTitle = "Add DNS rewrite"
            override val rewriteDomainLabel = "Domain"
            override val rewriteDomainPlaceholder = "nas.local"
            override val rewriteTargetLabel = "IP address or target domain"
            override val rewriteTargetPlaceholder = "192.168.1.10"
            override val emptyRewritesHint = "No DNS rewrites yet. Useful for local servers, NAS, or homelab services."
            override val deleteRewriteDesc = "Delete rewrite"
            override val updateBadgeDesc = "App update available"
            override val navigateBack = "Back"
            override val thisDeviceLabel = "This device"
            override val deviceStatusVerified = "Using the selected profile"
            override val deviceStatusChecking = "Verifying this device..."
            override val deviceStatusDifferentProfile = "Using a different profile"
            override val deviceStatusReversedHostname = "Private DNS format reversed"
            override val deviceStatusPrivateDnsOff = "Private DNS is off"
            override val deviceStatusNotUsingNextDns = "Not using NextDNS"
            override val deviceStatusCheckFailed = "Could not verify the connection"
            override val deviceStatusUnverified = "Connection not verified yet"
            override val guideDetailsSearchPlaceholder = "Search guide toggles..."
            override val profileControlsSearchPlaceholder = "Search controls..."
            override val tileStatusActive = "NextDNS active"
            override val tileStatusNotActive = "Not active"
            override val checkedTimePrefix = "Checked"
            override val lastUpdatedTimeFormat = "Updated %s"
            override val staleRefreshBannerPrefix = "Refresh failed."
            override val showingDataFromFormat = "Showing data from %s."
            override val chartActivityA11yFormat = "Query activity chart: %d intervals, %d total queries, %d blocked"
            override val aboutRepoTitle = "GitHub Repository"
            override val aboutRepoSubtitle = "Source code, issues & contributions"
            override val aboutWikiTitle = "Documentation & Wiki"
            override val aboutWikiSubtitle = "Setup guides, FAQ & architecture"
            override val aboutChangelogTitle = "Changelog & Releases"
            override val aboutChangelogSubtitle = "Release history & official APK checksums"
            override val aboutLicenseTitle = "MIT License"
            override val aboutLicenseSubtitle = "Open-source license terms"
            override val aboutPrivacyNote = "Privacy: No telemetry or analytics SDKs. Your API key is encrypted locally with Android Keystore and sent only to api.nextdns.io."
            override val aboutAffiliationDisclaimer = "Independent open-source client. Not affiliated with or endorsed by NextDNS, Inc."
            override val glossaryTitle = "Glossary"
            override val glossarySubtitle = "What the technical terms in this app mean"
            override val glossaryBody = "CSAM — blocks child sexual abuse material (Project Arachnid list).\nNRD — Newly Registered Domains: blocks domains registered in the last 30 days.\nECS — EDNS Client Subnet: lets websites/CDNs see your approximate region for faster routing.\nBAV — Bypass Age Verification: skips age gates on sites that support it.\nCNAME — an alias record; CNAME flattening follows it so trackers hiding behind aliases still get blocked.\nDNS rebinding — an attack where a site makes your router talk to its LAN devices; blocking it protects home networks.\nBlock page — the warning page shown when a domain is blocked; needs the NextDNS root CA on some browsers.\nTLD — top-level domain ending, e.g. .zip or .com. Blocking a whole TLD affects every site with that ending.\nDoT / DoH — Private DNS over TLS / over HTTPS: the encrypted connection your phone uses to reach NextDNS."
            override val whyBlockedAction = "Why blocked?"
            override val whyBlockedMenuTitle = "Why was this blocked?"
            override val queryDetailsMenuTitle = "Query details"
            override val whyBlockedNoReasonHint = "NextDNS did not report which rule blocked this request."
            override val whyBlockedReasonsTitle = "Matched blocking rules"
            override val logQueryReasonsTitle = "Matched rules"
            override val whyBlockedActionsTitle = "What you can do"
            override val whyBlockedAllowExactHint = "If this block is unexpected, start with the domain shown above."
            override val whyBlockedMoreActions = "More actions"
            override val whyBlockedFewerActions = "Fewer actions"
            override val logQueryTechnicalDetails = "Technical details"
            override val copyLogDomain = "Copy domain"
            override val whyBlockedAllowExactFormat = "Allow %s"
            override val whyBlockedAllowRootFormat = "Allow %s and subdomains"
            override val whyBlockedRootNote = "Allowing the root domain covers all its subdomains in NextDNS."
            override val whyBlockedAlreadyAllowed = "Already in Allowlist"
            override val whyBlockedFilterByReason = "Filter logs by this rule"
            override val whyBlockedCategoryBlocklist = "Blocklist"
            override val whyBlockedCategorySecurity = "Security"
            override val whyBlockedCategoryNative = "Native Tracker"
            override val whyBlockedCategoryParental = "Parental Control"
            override val whyBlockedCategoryDenylist = "Denylist"
            override val whyBlockedCategoryRule = "Rule"
            override val onboardingTitle = "Quick Setup"
            override val onboardingStepFormat = "Step %d of 4"
            override val onboardingSkip = "Skip"
            override val onboardingNext = "Next"
            override val onboardingBack = "Back"
            override val onboardingFinish = "Finish"
            override val onboardingModeTitle = "Choose the intended use"
            override val onboardingReviewPreset = "Review my preset"
            override val onboardingFinishLater = "Finish for now"
            override val onboardingOtherDeviceHint = "Managing a different device? You can finish without connecting this phone."
            override val onboardingStep1Title = "Profile connected"
            override val onboardingStep1Body = "Your account is signed in. Optionally label this phone below so it appears clearly in NextDNS Logs."
            override val onboardingStep2Title = "Enable Private DNS"
            override val onboardingStep2Body = "Copy your hostname below, then set Android Private DNS to Private DNS provider hostname."
            override val onboardingStep2Instructions = "Settings -> Network & internet -> Private DNS -> Private DNS provider hostname"
            override val onboardingStep3Title = "Verify live connection"
            override val onboardingStep3Body = "Check that queries from this device are routing through your active NextDNS profile."
            override val onboardingReplayTitle = "Quick setup guide"
            override val onboardingReplaySubtitle = "Walk through Private DNS setup and live verification again"
            override val compareProfilesAction = "Compare profiles"
            override val compareProfilesTitle = "Compare Profiles"
            override val compareProfilesSubtitle = "Spot configuration differences between two profiles"
            override val compareLeftProfileLabel = "Profile A"
            override val compareRightProfileLabel = "Profile B"
            override val compareSwapProfilesDesc = "Swap profiles"
            override val compareIdenticalTitle = "Profiles match"
            override val compareIdenticalSubtitle = "No configuration differences found between these two profiles."
            override val compareDiffCountFormat = "%d differences"
            override val compareLoadingMessage = "Loading profile configuration..."
            override val compareNeedTwoProfiles = "Create or connect at least 2 profiles to compare."
            override val compareAllFilter = "All"
            override val compareOnlyInFormat = "Only in %s"
            override val compareSectionSecurity = "Security"
            override val compareSectionPrivacy = "Privacy"
            override val compareSectionParental = "Parental"
            override val compareSectionSettings = "Settings"
            override val compareSectionDenylist = "Denylist"
            override val compareSectionAllowlist = "Allowlist"
            override val compareSectionRewrites = "DNS Rewrites"
            override val listFilterAll = "All"
            override val listFilterActive = "Active"
            override val listFilterPaused = "Paused"
            override val listFilterConflict = "Conflict"
            override val listSortDefault = "Default"
            override val listSortAsc = "A–Z"
            override val listSortDesc = "Z–A"
            override val listSortLabel = "Sort"
            override val compareSyncActionFormat = "Copy %s to %s"
            override val compareSyncDialogTitle = "Copy profile configuration?"
            override val compareSyncDialogMessageFormat = "This will apply %d differences from \"%s\" onto \"%s\". A rollback snapshot of \"%s\" will be saved automatically first."
            override val compareSyncConfirmAction = "Copy & apply"
            override val searchSettingsPlaceholder = "Try backup, DNS rewrites, or app lock"
            override val searchSettingsLabel = "Search settings"
            override val noSettingsMatchTitle = "No matching settings"
            override val noSettingsMatchHint = "Try a different keyword such as DNS, blocklist, backup, or app lock."
        }
    }
}

val LocalStrings = staticCompositionLocalOf { AppStrings.En }
