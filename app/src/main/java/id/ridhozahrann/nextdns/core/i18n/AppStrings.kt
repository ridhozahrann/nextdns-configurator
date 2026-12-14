package id.ridhozahrann.nextdns.core.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import id.ridhozahrann.nextdns.core.storage.AppLanguage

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
    val apiKeyLabel: String
    val pasteApiKeyDesc: String
    val apiKeyPlaceholder: String
    val showKeyDesc: String
    val hideKeyDesc: String
    val connecting: String
    val connectAccount: String
    val keystoreNote: String
    // Top bar & Profile Sheet
    val defaultProfileName: String
    val switchProfileDesc: String
    val selectProfileTitle: String
    val selectProfileSubtitle: String
    val openPhoneDnsSettings: String
    val copiedPrefix: String
    // Home Screen & Troubleshooter
    val statusProtected: String
    val statusCustom: String
    val queriesLabel: String
    val blockedLabel: String
    val dailyAppsSafe: String
    val dailyAppsCheckWarningPrefix: String
    val profileStatusHeader: String
    val homeQueryRangeDesc: String
    val protectionLevelHeader: String
    val protectionLevelSubtitle: String
    val applyPresetPrefix: String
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
    val applyDialogWebNote: String
    val applyNow: String
    // Logs Screen
    val searchLogsPlaceholder: String
    val clearSearchDesc: String
    val querySummaryTitle: String
    val totalQueriesLabel: String
    val blockedCountLabel: String
    val allowedNormalLabel: String
    val topBlockedTitle: String
    val noMatchingLogs: String
    val noMatchingLogsHint: String
    val loadMore: String
    val loadingMore: String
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
    val emptyDenylistHint: String
    val emptyAllowlistHint: String
    val activeBlocked: String
    val activeAllowed: String
    val pausedNotDeleted: String
    val deleteDomainDesc: String
    val addDomainButton: String
    val addToTitlePrefix: String
    val addDenylistHint: String
    val addAllowlistHint: String
    val domainFieldLabel: String
    val domainFieldPlaceholder: String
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
    val languageLabel: String
    val appearanceLabel: String
    val showBetaTitle: String
    val showBetaSubtitle: String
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
    val healthCheckSheetTitle: String
    val healthCheckSheetSubtitle: String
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
    val healthReassuranceNote: String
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
    val changesCountFormat: String // %d
    val blockRateLabel: String
    val searchInLogsAction: String
    val bulkAddHint: String
    val bulkDomainsDetectedFormat: String // %d
    val troubleshooterSearchPlaceholder: String
    val troubleshooterAllDevices: String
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
    // Why blocked inspector
    val whyBlockedAction: String
    val whyBlockedMenuTitle: String
    val queryDetailsMenuTitle: String
    val whyBlockedSubtitle: String
    val whyBlockedNoReasonHint: String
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
    val onboardingStepFormat: String // %d = current step (1..3)
    val onboardingSkip: String
    val onboardingNext: String
    val onboardingBack: String
    val onboardingFinish: String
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
    // Profile comparison sync
    val compareSyncActionFormat: String // %s source -> %s target
    val compareSyncDialogTitle: String
    val compareSyncDialogMessageFormat: String // %d diffs, %s source, %s target, %s target snapshot
    val compareSyncConfirmAction: String
    // Settings quick search
    val searchSettingsPlaceholder: String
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
            override val authSubtitle = "Manage your NextDNS security, privacy, and query logs with clear, safe-by-default controls."
            override val authCardTitle = "Sign in with X-Api-Key"
            override val authCardHint = "Open my.nextdns.io/account in a browser, scroll to the API section, and copy your key."
            override val apiKeyLabel = "API Key"
            override val pasteApiKeyDesc = "Paste API key from clipboard"
            override val apiKeyPlaceholder = "e.g. a8f4e42e896ff37f..."
            override val showKeyDesc = "Show key"
            override val hideKeyDesc = "Hide key"
            override val connecting = "Verifying..."
            override val connectAccount = "Connect Account"
            override val keystoreNote = "Your API key is encrypted with Android Keystore (AES-256-GCM) and stays only on this device."
            override val defaultProfileName = "NextDNS Profile"
            override val switchProfileDesc = "Switch profile"
            override val selectProfileTitle = "Select NextDNS Profile"
            override val selectProfileSubtitle = "Changes apply directly to the selected cloud profile."
            override val openPhoneDnsSettings = "Open Android Network Settings"
            override val copiedPrefix = "Copied"
            override val statusProtected = "Matches preset"
            override val statusCustom = "Custom setup"
            override val queriesLabel = "Queries"
            override val blockedLabel = "Blocked"
            override val dailyAppsSafe = "No rules known to break common daily apps"
            override val dailyAppsCheckWarningPrefix = "May affect apps"
            override val profileStatusHeader = "Profile status"
            override val homeQueryRangeDesc = "Query range"
            override val protectionLevelHeader = "Protection level"
            override val protectionLevelSubtitle = "Referenced from yokoffing/NextDNS-Config"
            override val applyPresetPrefix = "Apply"
            override val profileAlreadyMatches = "Profile matches this preset"
            override val applyingPreset = "Applying preset..."
            override val reviewGuideDetails = "Review settings & packs"
            override val guideSyncedCaptionPrefix = "Yokoffing Guide"
            override val troubleshooterTitle = "Something not loading?"
            override val troubleshooterSubtitle = "Inspect recently blocked domains and allow them in one tap."
            override val troubleshooterOpenAction = "Check"
            override val troubleshooterSheetTitle = "Instant Troubleshooter"
            override val troubleshooterSheetSubtitle = "If an app, notification, or link stopped working, allow the blocked domain below."
            override val recentBlockedHeader = "Recently blocked"
            override val noRecentBlocked = "No recently blocked domains found."
            override val commonAppFixesHeader = "Common app allowlists"
            override val resetToSetAndForgetTitle = "Reset to Safe Baseline"
            override val resetToSetAndForgetSubtitle = "Restore the safest baseline tier of the selected reference guide."
            override val resetAction = "Reset"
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
            override val applyDialogWebNote = "Web-only options are left untouched so your profile stays predictable."
            override val applyNow = "Apply preset"
            override val searchLogsPlaceholder = "Search domain in DNS logs..."
            override val clearSearchDesc = "Clear"
            override val querySummaryTitle = "Query summary"
            override val totalQueriesLabel = "Total"
            override val blockedCountLabel = "Blocked"
            override val allowedNormalLabel = "Allowed"
            override val topBlockedTitle = "Top blocked domains"
            override val noMatchingLogs = "No matching logs"
            override val noMatchingLogsHint = "Make sure query logging is enabled in Settings or adjust filters."
            override val loadMore = "Load more"
            override val loadingMore = "Loading..."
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
            override val emptyDenylistHint = "Add domains you always want blocked."
            override val emptyAllowlistHint = "Add trusted domains so filters never block them."
            override val activeBlocked = "Active (blocked)"
            override val activeAllowed = "Active (allowed)"
            override val pausedNotDeleted = "Paused (kept in list)"
            override val deleteDomainDesc = "Delete domain"
            override val addDomainButton = "Add domain"
            override val addToTitlePrefix = "Add to"
            override val addDenylistHint = "Enter a domain (subdomains match automatically, e.g. ads.example.com) or a bare TLD like zip."
            override val addAllowlistHint = "Enter a domain (e.g. example.com) to allow it and its subdomains even if blocked by filter lists."
            override val domainFieldLabel = "Domain name"
            override val domainFieldPlaceholder = "e.g. tracker.example.com"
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
            override val languageLabel = "Language"
            override val appearanceLabel = "Appearance"
            override val showBetaTitle = "Show beta & experimental toggles"
            override val showBetaSubtitle = "Displays BETA features and newly detected API boolean keys."
            override val sectionDeviceDns = "Device Private DNS"
            override val deviceDnsHint = "This app configures your NextDNS cloud profile. To route DNS on this phone, set Private DNS in Android network settings to:"
            override val androidDnsSettings = "Network settings"
            override val sectionProfileControls = "Manual profile controls"
            override val sectionProfileControlsSubtitle = "Fine-tune individual NextDNS sections"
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
            override val healthCheckSheetTitle = "Configuration & device check"
            override val healthCheckSheetSubtitle = "Verify this phone is actively using this profile and review daily-app safety."
            override val healthScoreGoodLabel = "Great & safe"
            override val healthScoreFairLabel = "Good, minor tips"
            override val healthScoreNeedsAttentionLabel = "Needs attention"
            override val healthConnectionHeader = "This phone's live DNS"
            override val healthConnectionChecking = "Checking live connection via test.nextdns.io..."
            override val healthConnectionMatched = "Active & protected by this profile"
            override val healthConnectionDifferentProfilePrefix = "Connected to NextDNS, but using another profile:"
            override val healthConnectionNotUsing = "This phone is not using NextDNS yet"
            override val healthConnectionNotUsingHint = "Changes here update your NextDNS cloud profile. Copy the Private DNS hostname below into Android Network Settings."
            override val healthAuditHeader = "Profile configuration audit"
            override val healthReassuranceNote = "No need to overthink: every change can be undone or restored to Set & Forget anytime without harming your phone."
            override val listsExplainerDenylist = "Denylist always blocks domains. Turning a switch off only pauses it safely."
            override val listsExplainerAllowlist = "Allowlist always allows domains (overrides blocklists). Turning off only pauses it safely."
            override val listConflictBadge = "Also in Allowlist"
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
            override val applyDialogCleanListsNote = "Existing Allowlist & Denylist entries are kept untouched unless you enable cleanup."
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
            override val sectionBackupAndHistory = "Backup & History"
            override val exportBackupTitle = "Export profile backup (.json)"
            override val exportBackupSubtitle = "Save all toggles, blocklists, parental rules, and Denylist/Allowlist to a JSON file."
            override val importBackupTitle = "Import backup file (.json)"
            override val importBackupSubtitle = "Apply a saved JSON backup onto the active profile (a rollback snapshot is saved first)."
            override val restoreBackupRowTitle = "Restore backup"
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
            override val changesCountFormat = "%d changes"
            override val blockRateLabel = "Blocked rate"
            override val searchInLogsAction = "Search in Logs"
            override val bulkAddHint = "Paste one or multiple domains (one per line)"
            override val bulkDomainsDetectedFormat = "%d domains ready to add"
            override val troubleshooterSearchPlaceholder = "Filter blocked domains..."
            override val troubleshooterAllDevices = "All devices"
            override val tapToExpandOrCopyHint = "Tap domain to inspect & copy"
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
            override val deviceStatusVerified = "Private DNS verified"
            override val deviceStatusChecking = "Verifying this device..."
            override val deviceStatusDifferentProfile = "Using a different profile"
            override val deviceStatusReversedHostname = "Private DNS format reversed"
            override val deviceStatusPrivateDnsOff = "Private DNS is off"
            override val deviceStatusNotUsingNextDns = "Not using NextDNS"
            override val deviceStatusCheckFailed = "Verification failed · Tap to retry"
            override val deviceStatusUnverified = "Not verified yet · Tap to check"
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
            override val whyBlockedAction = "Why?"
            override val whyBlockedMenuTitle = "Why was this blocked?"
            override val queryDetailsMenuTitle = "Query details"
            override val whyBlockedSubtitle = "Matched rules & blocklists for this query"
            override val whyBlockedNoReasonHint = "NextDNS did not attach a specific blocklist reason to this query record."
            override val whyBlockedAllowExactFormat = "Allow exact: %s"
            override val whyBlockedAllowRootFormat = "Allow root: %s"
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
            override val onboardingStepFormat = "Step %d of 3"
            override val onboardingSkip = "Skip"
            override val onboardingNext = "Next"
            override val onboardingBack = "Back"
            override val onboardingFinish = "Finish"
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
            override val compareSyncActionFormat = "Copy %s to %s"
            override val compareSyncDialogTitle = "Copy profile configuration?"
            override val compareSyncDialogMessageFormat = "This will apply %d differences from \"%s\" onto \"%s\". A rollback snapshot of \"%s\" will be saved automatically first."
            override val compareSyncConfirmAction = "Copy & apply"
            override val searchSettingsPlaceholder = "Search settings (e.g. ECS, CNAME, biometric)..."
            override val noSettingsMatchTitle = "No matching settings"
            override val noSettingsMatchHint = "Try a different keyword such as DNS, blocklist, backup, or app lock."
        }

        val Id: AppStrings = object : AppStrings {
            override val isEnglish = false
            override val navHome = "Beranda"
            override val navLogs = "Log"
            override val navLists = "Daftar"
            override val navSettings = "Setelan"
            override val savingChanges = "Menyimpan ke NextDNS..."
            override val savedDefault = "Tersimpan"
            override val saveFailedUnchanged = "Gagal disimpan — setelan tidak berubah"
            override val undo = "Urungkan"
            override val cancel = "Batal"
            override val save = "Simpan"
            override val delete = "Hapus"
            override val apply = "Terapkan"
            override val update = "Sinkron"
            override val refresh = "Segarkan"
            override val reload = "Muat ulang"
            override val copy = "Salin"
            override val close = "Tutup"
            override val allow = "Izinkan"
            override val block = "Blokir"
            override val enable = "Aktifkan"
            override val disable = "Matikan"
            override val yesEnable = "Aktifkan"
            override val yesDisable = "Matikan"
            override val change = "Ubah"
            override val loadingSession = "Memuat sesi NextDNS..."
            override val appTitle = "NextDNS Configurator"
            override val authSubtitle = "Kelola keamanan, privasi, dan log DNS profil NextDNS Anda dengan penjelasan yang jelas dan aman."
            override val authCardTitle = "Masuk dengan X-Api-Key"
            override val authCardHint = "Buka my.nextdns.io/account di browser, gulir ke bagian API, lalu salin kunci akun Anda."
            override val apiKeyLabel = "API Key"
            override val pasteApiKeyDesc = "Tempel API key dari clipboard"
            override val apiKeyPlaceholder = "Contoh: a8f4e42e896ff37f..."
            override val showKeyDesc = "Tampilkan kunci"
            override val hideKeyDesc = "Sembunyikan kunci"
            override val connecting = "Memverifikasi..."
            override val connectAccount = "Hubungkan Akun"
            override val keystoreNote = "API Key dienkripsi memakai Android Keystore (AES-256-GCM) dan hanya tersimpan di perangkat ini."
            override val defaultProfileName = "Profil NextDNS"
            override val switchProfileDesc = "Ganti profil"
            override val selectProfileTitle = "Pilih Profil NextDNS"
            override val selectProfileSubtitle = "Perubahan diterapkan langsung ke profil cloud yang dipilih."
            override val openPhoneDnsSettings = "Buka Setelan Jaringan HP"
            override val copiedPrefix = "Disalin"
            override val statusProtected = "Sesuai preset"
            override val statusCustom = "Setelan kustom"
            override val queriesLabel = "Kueri"
            override val blockedLabel = "Diblokir"
            override val dailyAppsSafe = "Tidak ada aturan yang diketahui mengganggu aplikasi umum"
            override val dailyAppsCheckWarningPrefix = "Perlu perhatian"
            override val profileStatusHeader = "Status profil"
            override val homeQueryRangeDesc = "Rentang kueri"
            override val protectionLevelHeader = "Tingkat perlindungan"
            override val protectionLevelSubtitle = "Berdasarkan panduan referensi"
            override val applyPresetPrefix = "Terapkan"
            override val profileAlreadyMatches = "Profil sudah sesuai preset ini"
            override val applyingPreset = "Menerapkan preset..."
            override val reviewGuideDetails = "Tinjau setelan & paket"
            override val guideSyncedCaptionPrefix = "Panduan"
            override val troubleshooterTitle = "Ada aplikasi tidak bisa memuat?"
            override val troubleshooterSubtitle = "Cek domain yang baru diblokir dan izinkan dalam satu ketukan."
            override val troubleshooterOpenAction = "Periksa"
            override val troubleshooterSheetTitle = "Pemecah Masalah Cepat"
            override val troubleshooterSheetSubtitle = "Jika aplikasi, notifikasi, atau tautan terganggu, izinkan domain terblokir di bawah ini."
            override val recentBlockedHeader = "Baru saja diblokir"
            override val noRecentBlocked = "Belum ada domain yang terblokir baru-baru ini."
            override val commonAppFixesHeader = "Allowlist aplikasi umum"
            override val resetToSetAndForgetTitle = "Kembalikan ke Mode Aman"
            override val resetToSetAndForgetSubtitle = "Pulihkan preset dasar paling aman dari panduan yang sedang dipilih."
            override val resetAction = "Pulihkan"
            override val guideDetailsTitle = "Rincian Panduan"
            override val guideDetailsFilterAll = "Semua"
            override val guideDetailsFilterDiff = "Belum sesuai"
            override val guideDetailsFilterLists = "Daftar & TLD"
            override val matchedStatus = "Sesuai"
            override val differsStatus = "Belum sesuai"
            override val manualOnWebStatus = "Manual di Web"
            override val optionalTag = "Opsional"
            override val newFromGitHubTag = "Baru di GitHub"
            override val suggestionPrefix = "Saran"
            override val webOnlyNote = "Belum tersedia di REST API publik NextDNS. Atur lewat dashboard web NextDNS."
            override val openGitHubRepo = "Buka GitHub"
            override val blocklistsHeader = "Daftar blokir (Blocklists)"
            override val blocklistMissingPrefix = "Belum aktif"
            override val blocklistExtraPrefix = "Tidak sesuai preset"
            override val logLocationHeader = "Lokasi simpan log"
            override val tldPackTitlePrefix = "TLD rawan penyalahgunaan"
            override val tldPackSubtitleSuffix = "Opsional — lewati bila ingin set-and-forget."
            override val tldPackStrictSubtitleSuffix = "Termasuk dalam preset Ketat (PRO++)."
            override val parentalExtraHintPrefix = "Nonaktifkan untuk preset ini"
            override val guideExtrasNotMatchedTitle = "Proteksi tambahan aktif"
            override val guideExtrasNotMatchedSubtitle = "Panduan ini menyarankan menonaktifkan item berikut agar tidak tumpang tindih atau memicu gangguan."
            override val guideExtrasCleanAction = "Bersihkan"
            override val blockAll = "Blokir semua"
            override val unblockAll = "Buka semua"
            override val nativeTrackingTitle = "Native tracking protection"
            override val nativeTrackingSubtitle = "Pilih hanya merek perangkat yang Anda gunakan. Opsional dengan HaGeZi."
            override val applyDialogTitle = "Terapkan preset"
            override val applyDialogTldTitleSuffix = "TLD berisiko"
            override val applyDialogTldSubtitle = "Opsional; lewati untuk pemakaian santai."
            override val applyDialogAllowTitle = "Izinkan nextdns.io"
            override val applyDialogAllowSubtitle = "Mencegah akses NextDNS ikut terblokir oleh blocklist ketat."
            override val applyDialogWebNote = "Opsi khusus web tidak diubah agar profil tetap aman dan terprediksi."
            override val applyNow = "Terapkan"
            override val searchLogsPlaceholder = "Cari domain di log DNS..."
            override val clearSearchDesc = "Bersihkan"
            override val querySummaryTitle = "Ringkasan kueri"
            override val totalQueriesLabel = "Total"
            override val blockedCountLabel = "Diblokir"
            override val allowedNormalLabel = "Normal/Izin"
            override val topBlockedTitle = "Paling sering diblokir"
            override val noMatchingLogs = "Belum ada log yang cocok"
            override val noMatchingLogsHint = "Pastikan pencatatan log aktif di Setelan atau ubah filter."
            override val loadMore = "Muat lebih banyak"
            override val loadingMore = "Memuat..."
            override val logStatusBlocked = "Diblokir"
            override val logStatusAllowed = "Diizinkan"
            override val logStatusNormal = "Normal"
            override val reasonPrefix = "Alasan"
            override val allowInAllowlist = "Izinkan domain"
            override val blockInDenylist = "Blokir domain"
            override val quickActionsDesc = "Aksi domain"
            override val denylistLabel = "Denylist"
            override val allowlistLabel = "Allowlist"
            override val searchDomainPlaceholderPrefix = "Cari di"
            override val emptyListTitlePrefix = "Belum ada domain di"
            override val noDomainMatch = "Tidak ada domain yang cocok"
            override val emptyDenylistHint = "Tambahkan domain yang ingin selalu diblokir."
            override val emptyAllowlistHint = "Tambahkan domain tepercaya agar tidak ikut terblokir."
            override val activeBlocked = "Aktif diblokir"
            override val activeAllowed = "Aktif diizinkan"
            override val pausedNotDeleted = "Dijeda (tetap tersimpan)"
            override val deleteDomainDesc = "Hapus domain"
            override val addDomainButton = "Tambah domain"
            override val addToTitlePrefix = "Tambah ke"
            override val addDenylistHint = "Masukkan domain (subdomain ikut diblokir otomatis, mis. ads.example.com) atau TLD saja seperti zip."
            override val addAllowlistHint = "Masukkan domain (mis. example.com) untuk selalu mengizinkannya beserta seluruh subdomain."
            override val domainFieldLabel = "Nama domain"
            override val domainFieldPlaceholder = "contoh: tracker.example.com"
            override val addAction = "Tambahkan"
            override val quickPacksHeader = "Paket domain cepat"
            override val quickPacksSubtitle = "Paket kurasi dari panduan GitHub yang dipilih."
            override val troubleshootingPacksHeader = "Allowlist troubleshooting aplikasi"
            override val troubleshootingPacksSubtitle = "Aktifkan hanya jika aplikasi atau fitur perangkat tertentu terganggu."
            override val viewDomains = "Lihat"
            override val hideDomains = "Tutup"
            override val essentialBadge = "Disarankan"
            override val cautionBadge = "Ketat"
            override val sectionPreferences = "Preferensi"
            override val languageLabel = "Bahasa"
            override val appearanceLabel = "Tampilan"
            override val showBetaTitle = "Tampilkan fitur Beta & eksperimental"
            override val showBetaSubtitle = "Menampilkan fitur BETA dan key boolean baru dari API."
            override val sectionDeviceDns = "Private DNS perangkat"
            override val deviceDnsHint = "Aplikasi ini mengatur profil cloud NextDNS. Untuk mengaktifkan di HP ini, masukkan hostname berikut pada Setelan Jaringan > DNS Pribadi:"
            override val androidDnsSettings = "Setelan jaringan"
            override val sectionProfileControls = "Kontrol profil manual"
            override val sectionProfileControlsSubtitle = "Atur bagian NextDNS satu per satu"
            override val controlSecurity = "Keamanan"
            override val controlPrivacy = "Privasi & blocklist"
            override val controlParental = "Kontrol orang tua"
            override val controlNextDnsSettings = "Log, performa & Web3"
            override val sectionAccount = "Akun"
            override val manageApiKeyTitle = "Kelola X-Api-Key"
            override val manageApiKeySubtitle = "Terenkripsi di Android Keystore. Ganti atau hapus kapan saja."
            override val replaceOrRemove = "Keluar"
            override val logoutDialogTitle = "Hapus API Key?"
            override val logoutDialogMessage = "X-Api-Key akan dihapus dari penyimpanan terenkripsi perangkat ini. Anda bisa masuk kembali kapan saja."
            override val logoutConfirm = "Hapus & keluar"
            override val defaultAccountLabel = "Akun Utama"
            override val accountLabelPrefix = "Akun"
            override val accountLabelField = "Nama akun"
            override val accountLabelOptionalField = "Label akun (opsional)"
            override val accountLabelPlaceholder = "Contoh: HP, Laptop, Kantor"
            override val accountLabelEmptyError = "Masukkan nama akun."
            override val addAccountAction = "Tambah akun"
            override val addAccountChipLabel = "Tambah"
            override val addAccountTitle = "Tambah akun NextDNS"
            override val addAccountSubtitle = "Simpan X-Api-Key lain agar bisa pindah akun tanpa perlu keluar."
            override val renameAccountAction = "Ubah nama akun"
            override val renameAccountTitle = "Ubah nama akun"
            override val removeAccountAction = "Hapus akun"
            override val removeAccountTitle = "Hapus akun?"
            override val removeAccountMessage = "API Key ini akan dihapus dari penyimpanan terenkripsi perangkat ini. Anda bisa menambahkannya lagi kapan saja."
            override val removeLastAccountMessage = "Ini satu-satunya akun yang tersimpan. Menghapusnya akan mengeluarkan Anda dari aplikasi."
            override val removeAllAccountsAction = "Keluar semua akun"
            override val removeAllAccountsTitle = "Keluar dari semua akun?"
            override val removeAllAccountsMessage = "Semua X-Api-Key yang tersimpan akan dihapus dari penyimpanan terenkripsi perangkat ini."
            override val activeAccountBadge = "Aktif"
            override val accountsHeader = "Akun"
            override val accountsEncryptedNote = "Terenkripsi di Android Keystore. Ketuk akun untuk berpindah langsung."
            override val sectionAppLock = "Keamanan aplikasi"
            override val appLockSectionSubtitle = "Lindungi profil dan API Key tersimpan dengan kunci sistem HP Anda."
            override val appLockToggleTitle = "Kunci sidik jari & layar"
            override val appLockToggleSubtitle = "Memakai sidik jari sistem Android dengan fallback PIN/Pola HP."
            override val appLockNotEnrolledHint = "Atur sidik jari atau kunci layar di Setelan HP terlebih dahulu."
            override val appLockUnavailableHint = "Perangkat ini tidak mendukung biometrik atau kunci layar."
            override val openSecuritySettingsAction = "Buka Setelan keamanan HP"
            override val appLockTimeoutTitle = "Jeda kunci otomatis"
            override val appLockTimeoutSubtitle = "Berlaku saat keluar sementara. Selalu mengunci saat buka aplikasi dari awal."
            override val hideAppPreviewTitle = "Sembunyikan di Recent Apps"
            override val hideAppPreviewSubtitle = "Menyembunyikan pratinjau di Recent Apps dan mencegah tangkapan layar saat kunci aktif."
            override val appLockScreenTitle = "Aplikasi terkunci"
            override val appLockScreenSubtitle = "Verifikasi dengan sidik jari atau kunci layar HP untuk melanjutkan."
            override val appLockUnlockAction = "Buka kunci"
            override val appLockPromptTitle = "Buka NextDNS Configurator"
            override val appLockPromptSubtitle = "Konfirmasi identitas untuk mengakses profil NextDNS Anda"
            override val appLockEnablePromptTitle = "Aktifkan kunci aplikasi"
            override val appLockDisablePromptTitle = "Matikan kunci aplikasi"
            override val appLockFallbackButton = "Gunakan kunci layar"
            override val appLockEnabledToast = "Kunci aplikasi diaktifkan"
            override val appLockDisabledToast = "Kunci aplikasi dimatikan"
            override val appLockCancelledHint = "Verifikasi dibatalkan. Ketuk Buka kunci untuk mencoba lagi."
            override val experimentalSectionTitle = "Toggle API baru terdeteksi"
            override val experimentalSectionSubtitle = "Key boolean baru dari API NextDNS dapat langsung dikontrol."
            override val newBadge = "BARU"
            override val betaNote = "BETA: fitur eksperimental NextDNS; terkadang dapat memicu false positive."
            override val categoriesHeader = "Kategori yang diblokir"
            override val servicesHeader = "Aplikasi & layanan yang diblokir"
            override val searchServicesPlaceholder = "Cari aplikasi (mis. TikTok, YouTube, Roblox)..."
            override val recreationHeader = "Jadwal waktu bebas"
            override val recreationSubtitle = "Izinkan aplikasi/kategori yang diblokir pada jam tertentu"
            override val recreationDialogTitlePrefix = "Jadwal bebas —"
            override val recreationStartPrefix = "Mulai"
            override val recreationEndPrefix = "Selesai"
            override val recreationSameTimeError = "Jam mulai dan selesai tidak boleh sama."
            override val logRetentionTitle = "Masa simpan log"
            override val logLocationTitle = "Lokasi server log"
            override val blocklistsSubtitle = "Daftar blokir iklan & pelacak pihak ketiga"
            override val nativeTrackingEditorTitle = "Native tracking protection"
            override val confirmDialogFallback = "Perubahan ini berdampak langsung pada akses atau perlindungan jaringan."
            override val confirmEnablePrefix = "Aktifkan"
            override val confirmDisablePrefix = "Matikan"
            override val confirmBlockCategoryPrefix = "Blokir kategori"
            override val confirmBlockServicePrefix = "Blokir"
            override val blockCategoryConfirm = "Blokir kategori"
            override val blockServiceConfirm = "Blokir layanan"
            override val customTldsHeader = "TLD diblokir"
            override val newProfileAction = "Profil baru"
            override val renameProfileAction = "Ubah nama"
            override val deleteProfileAction = "Hapus profil"
            override val createProfileTitle = "Buat profil NextDNS"
            override val renameProfileTitle = "Ubah nama profil"
            override val profileNameLabel = "Nama profil"
            override val profileNamePlaceholder = "Contoh: Wi-Fi Rumah, HP Pribadi"
            override val profileNameEmptyError = "Nama profil tidak boleh kosong."
            override val deleteProfileTitle = "Hapus profil?"
            override val deleteProfileMessagePrefix = "Hapus permanen profil"
            override val deleteProfileMessageSuffix = "Semua setelan, blocklist, dan log pada profil ini akan dihapus permanen."
            override val cannotDeleteLastProfile = "Minimal harus ada satu profil di akun Anda."
            override val createAction = "Buat"
            override val deviceNameLabel = "Nama perangkat (opsional)"
            override val deviceNamePlaceholder = "Contoh: HP Pribadi, Pixel 9"
            override val deviceNameHelper = "Spasi diubah menjadi \"--\" pada hostname DoT agar HP ini dikenali berdasarkan nama di Log & Analitik."
            override val dotHostnameLabel = "Private DNS (DoT)"
            override val dohUrlLabel = "DNS-over-HTTPS (DoH)"
            override val analyticsDetailsShow = "Detail"
            override val analyticsDetailsHide = "Tutup"
            override val analyticsTimelineTitle = "Aktivitas kueri"
            override val analyticsMonthlyQuotaLabel = "Kuota bulanan paket gratis"
            override val analyticsEncryptedLabel = "DNS Terenkripsi"
            override val analyticsDnssecLabel = "Validasi DNSSEC"
            override val analyticsProtocolsTitle = "Protokol DNS"
            override val analyticsReasonsTitle = "Alasan blokir teratas"
            override val analyticsReasonsHint = "Ketuk alasan untuk memfilter log & domain terblokir"
            override val analyticsDevicesTitle = "Perangkat aktif"
            override val analyticsDevicesHint = "Ketuk perangkat untuk memfilter log"
            override val analyticsGafamTitle = "Platform besar (GAFAM)"
            override val analyticsNoData = "Belum ada data analitik untuk rentang waktu ini."
            override val filterReasonPrefix = "Alasan"
            override val filterDevicePrefix = "Perangkat"
            override val filterByDeviceAction = "Filter perangkat ini"
            override val topDomainsByReasonTitlePrefix = "Paling sering diblokir oleh"
            override val noTopDomainsForReason = "Belum ada ringkasan domain terblokir untuk alasan ini pada periode ini."
            override val clearFiltersAction = "Hapus filter"
            override val packTradeoffBadge = "Ada konsekuensi"
            override val packDomainsIncludedHeader = "Daftar domain dalam paket ini"
            override val packConfirmWarningAction = "Tetap aktifkan"
            override val packActiveInList = "Aktif"
            override val blocklistScopeLabel = "Cakupan blokir"
            override val blocklistSampleDomainsLabel = "Contoh domain yang diblokir"
            override val blocklistOpenSource = "Lihat daftar resmi lengkap"
            override val blocklistTapToInspectHint = "Ketuk blocklist untuk lihat cakupan, konsekuensi & contoh domain"
            override val healthCheckEntryTitle = "Skor konfigurasi"
            override val healthCheckSheetTitle = "Cek konfigurasi & perangkat"
            override val healthCheckSheetSubtitle = "Pastikan HP ini benar-benar memakai profil aktif dan aman untuk aplikasi harian."
            override val healthScoreGoodLabel = "Bagus & aman"
            override val healthScoreFairLabel = "Bagus, ada saran ringan"
            override val healthScoreNeedsAttentionLabel = "Perlu perhatian"
            override val healthConnectionHeader = "Koneksi DNS HP ini"
            override val healthConnectionChecking = "Memeriksa koneksi langsung via test.nextdns.io..."
            override val healthConnectionMatched = "Aktif & terlindungi oleh profil ini"
            override val healthConnectionDifferentProfilePrefix = "Terhubung ke NextDNS, tapi memakai profil lain:"
            override val healthConnectionNotUsing = "HP ini belum memakai NextDNS"
            override val healthConnectionNotUsingHint = "Perubahan di aplikasi ini berlaku di cloud NextDNS. Salin hostname Private DNS di bawah lalu tempel di Setelan Jaringan > DNS Pribadi HP Anda."
            override val healthAuditHeader = "Audit keamanan & kenyamanan profil"
            override val healthReassuranceNote = "Tenang, tidak perlu overthinking: semua perubahan di sini bisa di-Undo atau dikembalikan ke mode Aman (Set & Forget) kapan saja tanpa merusak HP."
            override val listsExplainerDenylist = "Denylist memblokir domain tertentu. Mematikan switch hanya menjeda sementara tanpa menghapus."
            override val listsExplainerAllowlist = "Allowlist selalu mengizinkan domain (menang atas blocklist). Mematikan switch hanya menjeda sementara."
            override val listConflictBadge = "Juga ada di Allowlist"
            override val noLogsForReasonHint = "Belum ada log di halaman ini yang cocok dengan alasan tersebut. Lihat daftar Paling sering diblokir di atas atau ketuk Muat lebih banyak."
            override val openNextDnsAccount = "Buka my.nextdns.io/account"
            override val roleEditor = "Editor"
            override val roleViewer = "Viewer"
            override val readOnlyProfileBanner = "Profil bersama (Viewer) — tampilan hanya-baca, perubahan tidak dapat disimpan."
            override val leaveProfileAction = "Keluar dari profil"
            override val leaveProfileTitle = "Keluar dari profil bersama?"
            override val leaveProfileMessagePrefix = "Hapus akses Anda dari profil"
            override val leaveProfileMessageSuffix = "Pemilik dan anggota lain tetap dapat memakai profil ini."
            override val leaveAction = "Keluar"
            override val logLocationChangeTitle = "Ubah wilayah penyimpanan log?"
            override val logLocationChangeMessage = "Mengubah lokasi penyimpanan membuat log dan analitik dari wilayah sebelumnya tidak lagi tersedia di profil ini."
            override val clearLogsTitle = "Hapus seluruh log kueri"
            override val clearLogsSubtitle = "Menghapus permanen seluruh riwayat log dan analitik pada profil ini."
            override val clearLogsAction = "Hapus log"
            override val clearLogsDialogTitle = "Hapus semua log kueri?"
            override val clearLogsDialogMessage = "Seluruh riwayat log kueri dan statistik analitik profil ini akan dihapus permanen dan tidak dapat dikembalikan."
            override val clearLogsConfirm = "Hapus semua log"
            override val logStatusError = "Error"
            override val logStatusRewritten = "Diarahkan ulang"
            override val logStatusRelayed = "Diteruskan"
            override val guideReferenceLabel = "Panduan referensi"
            override val referenceGuidePrefix = "Referensi dari"
            override val applyDialogCleanListsTitle = "Bersihkan Allowlist & Denylist di luar panduan"
            override val applyDialogCleanListsNote = "Allowlist & Denylist yang sudah ada tetap aman tidak dihapus kecuali opsi pembersihan dicentang."
            override val applyDialogCleanGuideExtrasTitle = "Bersihkan sisa panduan sebelumnya"
            override val logRetentionHeader = "Retensi log"
            override val parentalCategoriesHeader = "Kategori Parental Control"
            override val viewerReadOnlyActionBlocked = "Profil bersama ini bersifat hanya-baca (peran Viewer)."
            override val readOnlyShortBadge = "Hanya baca"
            override val applyDialogSummaryHeader = "Ringkasan perubahan"
            override val regionalBlocklistNoteHeader = "Catatan blocklist regional"
            override val regionalAbpindoTitle = "Tambah ABPindo (Filter Indonesia)"
            override val regionalAbpindoSubtitle = "Pelengkap regional opsional untuk iklan & pop-up situs Indonesia."
            override val undoFailedMessage = "Gagal membatalkan — memuat ulang status server terbaru"
            override val noneLabel = "Tidak ada"
            override val ownerOnlyRenameProfile = "Hanya pemilik profil yang dapat mengubah nama profil."
            override val cleanExtraItemsFormat = "Rapikan %d item tambahan (daftar/tracker)..."
            override val warningNrdLabel = "Domain Baru (NRD)"
            override val warningDisguisedTrackersLabel = "Pelacak Tersamar"
            override val warningBlockPageLabel = "Halaman Blokir"
            override val warningBlockBypassLabel = "Blokir Metode Bypass"
            override val summarySecurityPrefix = "Keamanan"
            override val summaryPrivacyBlocklistsPrefix = "Privasi & Blocklist"
            override val summaryParentalPrefix = "Parental"
            override val summarySettingsLogsPrefix = "Pengaturan & Log"
            override val summaryTldsPrefix = "TLD"
            override val summaryAllowlistPrefix = "Allowlist"
            override val summaryListCleanupPrefix = "Pembersihan Daftar"
            override val summaryGuideExtrasPrefix = "Sisa Panduan"
            override val applyDialogPreviewToggle = "Lihat pratinjau perubahan per item"
            override val applyDialogNoChangesSelected = "Belum ada perubahan dipilih"
            override val applyDialogRemovesPrefix = "Menghapus"
            override val applyDialogRemovesSuffixPrefix = "agar 100% sesuai panduan"
            override val applyDialogDisablesPrefix = "Menonaktifkan"
            override val applyDialogDisablesSuffixPrefix = "agar sesuai panduan"
            override val applyDialogNativeTrackerUnit = "Native Tracker"
            override val applyDialogParentalServiceUnit = "Layanan Parental"
            override val applyDialogExtraAllowUnit = "Allowlist tambahan"
            override val guideFallbackNoticePrefix = "Memakai snapshot offline/cache:"
            override val guideRetrySyncAction = "Coba sinkron"
            override val regionalYokoffingNote = "Untuk situs/aplikasi Indonesia, Yokoffing menyarankan opsi pelengkap blocklist regional seperti ABPindo."
            override val viewerAskOwnerHint = "Minta Owner profil untuk akses Editor agar bisa menyimpan perubahan."
            override val sectionBackupAndHistory = "Backup & Riwayat"
            override val exportBackupTitle = "Ekspor backup profil (.json)"
            override val exportBackupSubtitle = "Simpan seluruh toggle, blocklist, aturan parental, dan Denylist/Allowlist ke file JSON."
            override val importBackupTitle = "Impor file backup (.json)"
            override val importBackupSubtitle = "Terapkan file backup JSON ke profil aktif (snapshot rollback disimpan otomatis)."
            override val restoreBackupRowTitle = "Pulihkan backup"
            override val restoreBackupRowSubtitle = "Impor file .json atau tempel teks JSON hasil ekspor"
            override val deviceEndpointsRowTitle = "Nama perangkat & URL DoH"
            override val rollbackHistoryTitle = "Riwayat perubahan & rollback"
            override val rollbackHistorySubtitleEmpty = "Snapshot otomatis disimpan sebelum menerapkan panduan atau memulihkan backup."
            override val rollbackHistorySubtitleCountFormat = "%d snapshot tersimpan — kembalikan ke setelan sebelumnya"
            override val rollbackSheetTitle = "Snapshot konfigurasi"
            override val rollbackSheetSubtitle = "Kembalikan profil ini ke konfigurasi sebelumnya (maksimal 5 snapshot terbaru di perangkat)."
            override val rollbackRestoreAction = "Pulihkan"
            override val rollbackConfirmTitle = "Pulihkan snapshot ini?"
            override val rollbackConfirmMessagePrefix = "Timpa setelan dan daftar pada profil aktif dengan snapshot"
            override val importConfirmTitle = "Pulihkan backup ke profil aktif?"
            override val importConfirmMessage = "Setelan, blocklist, dan daftar pada profil aktif akan disesuaikan dengan isi backup. Snapshot sebelumnya disimpan otomatis."
            override val importInvalidJsonError = "File JSON backup tidak valid atau kosong."
            override val backupExportedSuccess = "Backup profil berhasil disimpan."
            override val backupExportFailed = "Gagal mengekspor backup profil."
            override val pasteJsonFallbackAction = "Tempel JSON"
            override val pasteJsonDialogTitle = "Pulihkan dari teks JSON"
            override val pasteJsonSubtitle = "Tempel teks JSON hasil ekspor langsung tanpa memilih file."
            override val pasteJsonHint = "Tempel JSON hasil ekspor NextDNS Configurator di sini"
            override val guideNotesExpandHint = "Lihat catatan"
            override val guideNotesCollapseHint = "Tutup catatan"
            override val clearSearchAction = "Hapus pencarian"
            override val scorePointsSuffix = "poin"
            override val backupImportReadFailed = "Gagal membaca file backup yang dipilih."
            override val backupImportTooLarge = "Ukuran file backup terlalu besar (maksimal 2 MB)."
            override val importSourceProfilePrefix = "Sumber"
            override val importExportedAtPrefix = "Diekspor"
            override val importSelectSectionsLabel = "Bagian yang akan dipulihkan"
            override val importSelectAtLeastOneSection = "Pilih minimal satu bagian untuk dipulihkan."
            override val rollbackDiffHeader = "Perubahan dibanding profil saat ini"
            override val rollbackDiffNoChanges = "Profil aktif sudah sama dengan snapshot ini."
            override val androidPrivateDnsActiveLabel = "DNS Pribadi Android"
            override val androidPrivateDnsAutoOrOff = "Otomatis / Nonaktif (tanpa hostname khusus)"
            override val androidPrivateDnsMismatchFormat = "DNS Pribadi Android memakai profil %s, bukan profil aktif %s."
            override val androidPrivateDnsDeviceLabelNote = "Nama perangkat hanya label untuk Log & Analitik — tidak mengubah ID profil Anda."
            override val noProfilesTitle = "Belum ada profil NextDNS"
            override val noProfilesSubtitle = "API key Anda masih terhubung, tetapi akun ini belum memiliki profil aktif. Buat profil baru, muat ulang, atau ganti API key."
            override val createFirstProfileAction = "Buat profil baru"
            override val switchApiKeyAction = "Keluar / Ganti API Key"
            override val authApiKeyTooShort = "API key terlalu pendek. Salin X-Api-Key lengkap dari my.nextdns.io/account."
            override val authKeystoreCorrupted = "Sesi tersimpan tidak dapat dibaca dan telah direset. Silakan masukkan ulang API key Anda."
            override val authKeystoreTransientError = "Gagal mengakses Android Keystore sementara. Coba lagi atau masukkan ulang API key Anda."
            override val retryAction = "Coba lagi"
            override val logsCapReachedNotice = "Menampilkan hingga 2.000 entri log. Gunakan pencarian atau filter untuk mempersempit hasil."
            override val wildcardStrippedHintFormat = "Wildcard \"*.\" dihapus otomatis — NextDNS sudah mencakup semua subdomain dari %s."
            override val normalizedPreviewPrefix = "Akan disimpan sebagai:"
            override val androidPrivateDnsAutoMode = "Otomatis (DoT oportunistik, tanpa hostname NextDNS)"
            override val androidPrivateDnsOffMode = "Nonaktif"
            override val androidPrivateDnsReversedFormat = "Format hostname terbalik. Taruh nama perangkat di depan, lalu ID profil (mis. HP-%s.dns.nextdns.io)."
            override val healthConnectionDifferentProfileGeneric = "Terhubung ke NextDNS, tapi memakai profil NextDNS yang berbeda."
            override val noServiceMatch = "Tidak ada aplikasi atau layanan yang cocok."
            override val addTldLabel = "Tambah TLD (mis. zip, mov)"
            override val addTldPlaceholder = "zip"
            override val addTldAction = "Blokir TLD"
            override val emptyTldsHint = "Belum ada TLD kustom yang diblokir."
            override val recreationTimezoneLabel = "Zona waktu jadwal"
            override val recreationPresetWeekdays = "Hari kerja 16:00–19:00"
            override val recreationPresetWeekend = "Akhir pekan 09:00–21:00"
            override val recreationClearAll = "Hapus semua jadwal"
            override val recreationCopyWeekdays = "Salin ke Sen–Jum"
            override val recreationMidnightLabel = "24:00 (tengah malam)"
            override val liveLogToggle = "Live"
            override val logsDisabledTitle = "Pencatatan log DNS sedang nonaktif"
            override val logsDisabledSubtitle = "Aktifkan log kueri di profil ini untuk memantau domain yang diblokir dan analitik."
            override val enableLogsAction = "Aktifkan Log"
            override val reasonFilterLoadedHintFormat = "Menyaring %d entri log yang termuat"
            override val deviceQuotaNote = "Khusus perangkat ini (bukan total kuota akun)"
            override val analyticsLoadError = "Gagal memuat analitik terperinci."
            override val logDetailProtocol = "Protokol"
            override val logDetailEncrypted = "Terenkripsi"
            override val logDetailPlain = "Polos"
            override val logDetailType = "Tipe"
            override val logDetailMatched = "Cocok"
            override val logDetailTracker = "Pelacak"
            override val logDetailRoot = "Akar"
            override val logDetailIp = "IP"
            override val importDiffPreviewTitle = "Perkiraan perubahan untuk bagian terpilih"
            override val importNoChangesHint = "Profil aktif sudah sesuai dengan bagian backup terpilih."
            override val sectionAboutAndUpdates = "Tentang & Pembaruan"
            override val appVersionLabel = "Versi terpasang"
            override val checkForUpdatesTitle = "Cek pembaruan aplikasi"
            override val checkForUpdatesSubtitle = "Periksa rilis terbaru GitHub & tampilkan SHA-256 resmi untuk verifikasi manual"
            override val checkingUpdates = "Memeriksa rilis GitHub..."
            override val appUpToDateMessage = "Anda sudah memakai versi terbaru."
            override val updateAvailableTitleFormat = "Pembaruan tersedia: %s"
            override val downloadUpdateAction = "Unduh APK / Buka Rilis"
            override val updateSha256Label = "SHA-256 APK resmi (untuk verifikasi manual)"
            override val regionalSelectorAuto = "Otomatis (Perangkat)"
            override val regionalSelectorGlobal = "Global (Tanpa regional)"
            override val regionalSelectorButtonPrefix = "Wilayah"
            override val regionalGlobalEnoughNote = "HaGeZi + OISD sudah mencukupi untuk situs global. Pilih wilayah di atas jika Anda sering mengakses situs lokal negara tertentu."
            override val regionalYokoffingCountryFormat = "Pelengkap opsional bila iklan atau pop-up situs lokal %s masih lolos HaGeZi + OISD."
            override val regionalPrivacyAutoLocaleFormat = "Hanya lokal — dibaca dari setelan wilayah perangkat (%s). Tanpa GPS, izin lokasi, atau pelacakan IP."
            override val regionalPrivacyAutoTimezoneFormat = "Hanya lokal — dibaca dari zona waktu perangkat (%s). Tanpa GPS, izin lokasi, atau pelacakan IP."
            override val regionalPrivacyAutoGlobal = "Hanya lokal — dibaca dari setelan wilayah/zona waktu perangkat. Tanpa GPS, izin lokasi, atau pelacakan IP."
            override val regionalPrivacyManual = "Tersimpan lokal di perangkat Anda — tanpa GPS, izin lokasi, atau pelacakan IP."
            override val regionalSectionTitle = "Filter Iklan Regional"
            override val regionalSectionSubtitle = "Daftar lokal opsional (tanpa GPS atau pelacakan IP)"
            override val regionalOtherActiveHeader = "Daftar regional aktif lainnya"
            override val checkAction = "Periksa"
            override val changesCountFormat = "%d perubahan"
            override val blockRateLabel = "Rasio blokir"
            override val searchInLogsAction = "Cari di Log"
            override val bulkAddHint = "Tempel satu atau banyak domain (satu per baris)"
            override val bulkDomainsDetectedFormat = "%d domain siap ditambahkan"
            override val troubleshooterSearchPlaceholder = "Filter domain diblokir..."
            override val troubleshooterAllDevices = "Semua perangkat"
            override val tapToExpandOrCopyHint = "Ketuk domain untuk melihat penuh & salin"
            override val controlRewrites = "DNS Rewrites"
            override val rewritesSummaryFormat = "%d aturan kustom"
            override val rewritesSubtitle = "Arahkan domain lokal atau kustom ke alamat IP atau hostname"
            override val addRewriteTitle = "Tambah DNS rewrite"
            override val rewriteDomainLabel = "Domain"
            override val rewriteDomainPlaceholder = "nas.local"
            override val rewriteTargetLabel = "Alamat IP atau domain tujuan"
            override val rewriteTargetPlaceholder = "192.168.1.10"
            override val emptyRewritesHint = "Belum ada DNS rewrite. Berguna untuk server lokal, NAS, atau homelab."
            override val deleteRewriteDesc = "Hapus rewrite"
            override val updateBadgeDesc = "Pembaruan aplikasi tersedia"
            override val navigateBack = "Kembali"
            override val thisDeviceLabel = "Perangkat ini"
            override val deviceStatusVerified = "Private DNS terverifikasi"
            override val deviceStatusChecking = "Memeriksa perangkat ini..."
            override val deviceStatusDifferentProfile = "Memakai profil berbeda"
            override val deviceStatusReversedHostname = "Format Private DNS terbalik"
            override val deviceStatusPrivateDnsOff = "Private DNS nonaktif"
            override val deviceStatusNotUsingNextDns = "Belum memakai NextDNS"
            override val deviceStatusCheckFailed = "Verifikasi gagal · Ketuk untuk coba lagi"
            override val deviceStatusUnverified = "Belum diverifikasi · Ketuk untuk cek"
            override val checkedTimePrefix = "Dicek"
            override val lastUpdatedTimeFormat = "Diperbarui %s"
            override val staleRefreshBannerPrefix = "Gagal menyegarkan."
            override val showingDataFromFormat = "Menampilkan data terakhir pukul %s."
            override val chartActivityA11yFormat = "Grafik aktivitas kueri: %d interval, %d total kueri, %d diblokir"
            override val aboutRepoTitle = "Repositori GitHub"
            override val aboutRepoSubtitle = "Kode sumber, laporan bug & kontribusi"
            override val aboutWikiTitle = "Dokumentasi & Wiki"
            override val aboutWikiSubtitle = "Panduan pengaturan, FAQ & arsitektur"
            override val aboutChangelogTitle = "Catatan Rilis"
            override val aboutChangelogSubtitle = "Riwayat rilis & checksum APK resmi"
            override val aboutLicenseTitle = "Lisensi MIT"
            override val aboutLicenseSubtitle = "Ketentuan lisensi open-source"
            override val aboutPrivacyNote = "Privasi: Tanpa telemetri atau SDK analitik. API Key dienkripsi lokal dengan Android Keystore dan hanya dikirim ke api.nextdns.io."
            override val aboutAffiliationDisclaimer = "Klien open-source independen. Tidak berafiliasi atau didukung oleh NextDNS, Inc."
            override val whyBlockedAction = "Kenapa?"
            override val whyBlockedMenuTitle = "Kenapa diblokir?"
            override val queryDetailsMenuTitle = "Detail kueri"
            override val whyBlockedSubtitle = "Aturan & blocklist yang cocok untuk kueri ini"
            override val whyBlockedNoReasonHint = "NextDNS tidak menyertakan alasan blocklist spesifik pada catatan kueri ini."
            override val whyBlockedAllowExactFormat = "Izinkan persis: %s"
            override val whyBlockedAllowRootFormat = "Izinkan root: %s"
            override val whyBlockedRootNote = "Mengizinkan domain root otomatis mencakup semua subdomain-nya di NextDNS."
            override val whyBlockedAlreadyAllowed = "Sudah di Allowlist"
            override val whyBlockedFilterByReason = "Filter log berdasarkan aturan ini"
            override val whyBlockedCategoryBlocklist = "Blocklist"
            override val whyBlockedCategorySecurity = "Keamanan"
            override val whyBlockedCategoryNative = "Pelacak Bawaan"
            override val whyBlockedCategoryParental = "Kontrol Orang Tua"
            override val whyBlockedCategoryDenylist = "Denylist"
            override val whyBlockedCategoryRule = "Aturan"
            override val onboardingTitle = "Panduan Setup Awal"
            override val onboardingStepFormat = "Langkah %d dari 3"
            override val onboardingSkip = "Lewati"
            override val onboardingNext = "Lanjut"
            override val onboardingBack = "Kembali"
            override val onboardingFinish = "Selesai"
            override val onboardingStep1Title = "Profil terhubung"
            override val onboardingStep1Body = "Akun Anda sudah masuk. Beri nama perangkat di bawah (opsional) agar mudah dikenali di Log NextDNS."
            override val onboardingStep2Title = "Aktifkan Private DNS"
            override val onboardingStep2Body = "Salin hostname di bawah, lalu tempel di menu Private DNS Android pada opsi Hostname penyedia Private DNS."
            override val onboardingStep2Instructions = "Setelan -> Jaringan & internet -> DNS Pribadi -> Nama host penyedia DNS pribadi"
            override val onboardingStep3Title = "Verifikasi koneksi"
            override val onboardingStep3Body = "Pastikan kueri dari ponsel ini sudah berjalan melalui profil NextDNS yang dipilih."
            override val onboardingReplayTitle = "Panduan setup awal"
            override val onboardingReplaySubtitle = "Ulangi langkah pemasangan Private DNS dan verifikasi koneksi"
            override val compareProfilesAction = "Bandingkan profil"
            override val compareProfilesTitle = "Bandingkan Profil"
            override val compareProfilesSubtitle = "Lihat perbedaan konfigurasi antara dua profil"
            override val compareLeftProfileLabel = "Profil A"
            override val compareRightProfileLabel = "Profil B"
            override val compareSwapProfilesDesc = "Tukar profil"
            override val compareIdenticalTitle = "Konfigurasi sama"
            override val compareIdenticalSubtitle = "Tidak ditemukan perbedaan konfigurasi di antara kedua profil ini."
            override val compareDiffCountFormat = "%d perbedaan"
            override val compareLoadingMessage = "Memuat konfigurasi profil..."
            override val compareNeedTwoProfiles = "Buat atau hubungkan minimal 2 profil untuk membandingkan."
            override val compareAllFilter = "Semua"
            override val compareOnlyInFormat = "Hanya di %s"
            override val compareSectionSecurity = "Keamanan"
            override val compareSectionPrivacy = "Privasi"
            override val compareSectionParental = "Orang Tua"
            override val compareSectionSettings = "Setelan"
            override val compareSectionDenylist = "Denylist"
            override val compareSectionAllowlist = "Allowlist"
            override val compareSectionRewrites = "DNS Rewrites"
            override val listFilterAll = "Semua"
            override val listFilterActive = "Aktif"
            override val listFilterPaused = "Dijeda"
            override val listFilterConflict = "Bentrok"
            override val listSortDefault = "Bawaan"
            override val listSortAsc = "A–Z"
            override val listSortDesc = "Z–A"
            override val compareSyncActionFormat = "Salin %s ke %s"
            override val compareSyncDialogTitle = "Salin konfigurasi profil?"
            override val compareSyncDialogMessageFormat = "Ini akan menerapkan %d perbedaan dari \"%s\" ke \"%s\". Snapshot rollback \"%s\" akan disimpan otomatis terlebih dahulu."
            override val compareSyncConfirmAction = "Salin & terapkan"
            override val searchSettingsPlaceholder = "Cari setelan (mis. ECS, CNAME, biometrik)..."
            override val noSettingsMatchTitle = "Setelan tidak ditemukan"
            override val noSettingsMatchHint = "Coba kata kunci lain seperti DNS, blocklist, backup, atau kunci aplikasi."
        }
    }
}

fun stringsFor(language: AppLanguage): AppStrings =
    if (language.isEnglish()) AppStrings.En else AppStrings.Id

val LocalStrings = staticCompositionLocalOf { AppStrings.En }
