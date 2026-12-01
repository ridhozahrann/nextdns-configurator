package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.core.storage.InMemoryApiKeyStore
import id.ridhozahrann.nextdns.core.storage.InMemoryPreferencesStore
import id.ridhozahrann.nextdns.data.api.NextDnsRepository
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.FeatureMetadata
import id.ridhozahrann.nextdns.data.model.LogsPage
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.RecreationConfig
import id.ridhozahrann.nextdns.data.model.RiskLevel
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.ui.state.AuthStage
import id.ridhozahrann.nextdns.ui.state.MainViewModel
import id.ridhozahrann.nextdns.ui.state.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `rapid toggles back to baseline skip redundant PATCH and failed toggle rolls back to baseline`() = runTest {
        val repo = FakeRepository()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 300L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        assertEquals(AuthStage.AUTHENTICATED, vm.uiState.value.authStage)
        assertTrue(vm.uiState.value.security.valueFor("threatIntelligenceFeeds"))

        // Toggling true -> false -> true within debounce window should send 0 PATCH requests
        vm.toggleSectionBoolean("security", "threatIntelligenceFeeds", false, "Malware")
        assertFalse(vm.uiState.value.security.valueFor("threatIntelligenceFeeds"))
        vm.toggleSectionBoolean("security", "threatIntelligenceFeeds", true, "Malware")
        assertTrue(vm.uiState.value.security.valueFor("threatIntelligenceFeeds"))

        advanceTimeBy(350L)
        advanceUntilIdle()
        assertEquals(0, repo.securityPatches.size)
        assertEquals(SyncStatus.Idle, vm.uiState.value.syncStatus)

        // Toggling to false and failing should roll back to original baseline (true)
        repo.failNextSecurityPatch = true
        vm.toggleSectionBoolean("security", "threatIntelligenceFeeds", false, "Malware")
        assertFalse(vm.uiState.value.security.valueFor("threatIntelligenceFeeds"))

        advanceTimeBy(350L)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.security.valueFor("threatIntelligenceFeeds"))

        vm.dispose()
    }

    @Test
    fun `concurrent blocklist failure rolls back only the failing item`() = runTest {
        val repo = FakeRepository()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        repo.failingBlocklistId = "oisd"

        vm.toggleBlocklist("oisd", true, "OISD")
        vm.toggleBlocklist("stevenblack", true, "StevenBlack")

        advanceTimeBy(150L)
        advanceUntilIdle()

        assertFalse("oisd" in vm.uiState.value.privacy.activeBlocklistIds)
        assertTrue("stevenblack" in vm.uiState.value.privacy.activeBlocklistIds)
        vm.dispose()
    }

    @Test
    fun `dynamic unknown boolean key sends raw key name to PATCH`() = runTest {
        val repo = FakeRepository()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        vm.toggleSectionBoolean("security", "quantumSafeDnsBeta", true, "Quantum Safe Dns Beta")
        advanceTimeBy(150L)
        advanceUntilIdle()

        assertEquals(mapOf("quantumSafeDnsBeta" to true), repo.securityPatches.last())
        vm.dispose()
    }

    @Test
    fun `applySafePreset patches settings cacheBoost alongside security`() = runTest {
        val repo = FakeRepository()
        val catalog = FeatureCatalog(
            version = "1.0.0",
            features = listOf(
                FeatureMetadata(
                    key = "threatIntelligenceFeeds",
                    section = "security",
                    title = "Malware",
                    description = "",
                    impact = "",
                    riskLevel = RiskLevel.SAFE,
                    isSimple = true,
                    isBeta = false,
                    confirmOnEnable = false,
                    confirmOnDisable = false,
                    confirmMessage = null,
                    safePresetValue = true,
                ),
                FeatureMetadata(
                    key = "performance.cacheBoost",
                    section = "settings",
                    title = "Cache Boost",
                    description = "",
                    impact = "",
                    riskLevel = RiskLevel.SAFE,
                    isSimple = true,
                    isBeta = false,
                    confirmOnEnable = false,
                    confirmOnDisable = false,
                    confirmMessage = null,
                    safePresetValue = true,
                ),
            ),
            blocklists = emptyList(),
            natives = emptyList(),
            parentalCategories = emptyList(),
            parentalServices = emptyList(),
        )
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = catalog,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        vm.applySafePreset()
        advanceUntilIdle()

        assertEquals(mapOf("threatIntelligenceFeeds" to true), repo.securityPatches.last())
        assertEquals(listOf("performance.cacheBoost" to true), repo.settingsPatches)
        assertTrue(vm.uiState.value.settings.valueFor("performance.cacheBoost"))
        vm.dispose()
    }

    @Test
    fun `switching profile clears stale state and ignores late responses from previous profile`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(
                NextDnsProfile(id = "prof1", name = "Rumah"),
                NextDnsProfile(id = "prof2", name = "Kantor"),
            )
            securityDelayByProfile["prof1"] = 500L
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )

        // Start loading prof1, then immediately switch to prof2 before prof1 finishes
        advanceTimeBy(50L)
        vm.selectProfile(NextDnsProfile(id = "prof2", name = "Kantor"))
        advanceUntilIdle()

        assertEquals("prof2", vm.uiState.value.activeProfile?.id)
        assertFalse(vm.uiState.value.security.valueFor("threatIntelligenceFeeds"))
        assertTrue(vm.uiState.value.hasLoadedProfileData)
        vm.dispose()
    }

    @Test
    fun `applyFullYokoffingGuide applies toggles, blocklists, log location, TLDs, and allowlist`() = runTest {
        val repo = FakeRepository().apply {
            initialPrivacy = PrivacyConfig(
                boolToggles = mapOf("disguisedTrackers" to true, "allowAffiliate" to false),
                activeBlocklistIds = setOf("nextdns-recommended"),
            )
            initialSettings = SettingsConfig(
                boolToggles = mapOf("blockPage.enabled" to true, "performance.ecs" to false),
                logLocation = "us",
            )
        }
        val guide = id.ridhozahrann.nextdns.data.guide.YokoffingMarkdownParser.parse(
            """
            # Security
            ## Threat Intelligence Feeds
            ![Enabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/enabled.svg)
            ## Google Safe Browsing
            ![Disabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/disabled.svg)
            ## Top-Level Domains (TLDs)
            ```
            .autos
            .best
            ```
            # Privacy
            ## Blocklists
            Remove nextdns-recommended.
            | HaGeZi - Multi **PRO** | Recommended |
            ## Block Disguised Third-Party Trackers
            ![Disabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/disabled.svg)
            ## Allow Tracking Links
            ![Enabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/enabled.svg)
            # Allowlist
            ### NextDNS
            	nextdns.io
            # Settings
            ## Logs
            **Storage location** → Switzerland
            ## Block Page
            ![Disabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/disabled.svg)
            ## Anonymized EDNS Client Subnet
            ![Enabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/enabled.svg)
            """.trimIndent(),
        )
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            guideRepository = id.ridhozahrann.nextdns.data.guide.StaticYokoffingGuideRepository(guide),
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        vm.applyFullYokoffingGuide(
            tier = id.ridhozahrann.nextdns.data.guide.YokoffingTier.RECOMMENDED,
            includeTlds = true,
            includeEssentialAllowlist = true,
        )
        advanceUntilIdle()

        assertTrue("hagezi-multi-pro" in vm.uiState.value.privacy.activeBlocklistIds)
        assertFalse("nextdns-recommended" in vm.uiState.value.privacy.activeBlocklistIds)
        assertEquals("ch", vm.uiState.value.settings.logLocation)
        assertEquals(false, vm.uiState.value.settings.valueFor("blockPage.enabled"))
        assertEquals(true, vm.uiState.value.settings.valueFor("performance.ecs"))
        assertEquals(setOf("autos", "best"), vm.uiState.value.security.normalizedTldSet())
        assertTrue(vm.uiState.value.allowlist.any { it.id == "nextdns.io" && it.active })
        assertEquals(listOf("autos" to true, "best" to true), repo.tldUpdates)
        vm.dispose()
    }

    @Test
    fun `addDomain re-activates paused domain instead of failing with duplicate error`() = runTest {
        val repo = FakeRepository().apply {
            initialAllowlist = listOf(DomainRule(id = "whatsapp.net", active = false))
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        var validationError: String? = null
        vm.addDomain(DomainListType.ALLOWLIST, "whatsapp.net") { validationError = it }
        advanceUntilIdle()

        assertEquals(null, validationError)
        assertTrue(vm.uiState.value.allowlist.first { it.id == "whatsapp.net" }.active)
        assertEquals(listOf("whatsapp.net" to true), repo.domainActivePatches)
        vm.dispose()
    }

    private class FakeRepository : NextDnsRepository {
        var profiles = listOf(NextDnsProfile(id = "prof1", name = "Rumah"))
        var initialPrivacy = PrivacyConfig.EMPTY
        var initialSettings = SettingsConfig.EMPTY
        var initialAllowlist = emptyList<DomainRule>()
        val securityPatches = mutableListOf<Map<String, Boolean>>()
        val settingsPatches = mutableListOf<Pair<String, Boolean>>()
        val tldUpdates = mutableListOf<Pair<String, Boolean>>()
        val domainActivePatches = mutableListOf<Pair<String, Boolean>>()
        val securityDelayByProfile = mutableMapOf<String, Long>()
        var failNextSecurityPatch = false
        var failingBlocklistId: String? = null

        override suspend fun getProfiles(apiKey: String) = profiles

        override suspend fun getSecurity(apiKey: String, profileId: String): SecurityConfig {
            val delayMs = securityDelayByProfile[profileId] ?: 0L
            if (delayMs > 0) delay(delayMs)
            return if (profileId == "prof2") {
                SecurityConfig(boolToggles = mapOf("threatIntelligenceFeeds" to false))
            } else {
                SecurityConfig(
                    boolToggles = mapOf(
                        "threatIntelligenceFeeds" to true,
                        "quantumSafeDnsBeta" to false,
                    ),
                )
            }
        }

        override suspend fun patchSecurity(
            apiKey: String,
            profileId: String,
            updates: Map<String, Boolean>,
        ) {
            if (failNextSecurityPatch) {
                failNextSecurityPatch = false
                throw NextDnsException(statusCode = 500, userMessage = "Server error")
            }
            securityPatches.add(updates)
        }

        override suspend fun setTldBlocked(apiKey: String, profileId: String, tld: String, blocked: Boolean) {
            tldUpdates.add(tld to blocked)
        }

        override suspend fun getPrivacy(apiKey: String, profileId: String) = initialPrivacy
        override suspend fun patchPrivacy(apiKey: String, profileId: String, updates: Map<String, Boolean>) = Unit
        override suspend fun setBlocklistEnabled(apiKey: String, profileId: String, blocklistId: String, enabled: Boolean) {
            if (blocklistId == failingBlocklistId) {
                throw NextDnsException(statusCode = 500, userMessage = "Server error")
            }
        }

        override suspend fun setNativeTrackerEnabled(apiKey: String, profileId: String, nativeId: String, enabled: Boolean) = Unit
        override suspend fun getParentalControl(apiKey: String, profileId: String) = ParentalControlConfig.EMPTY
        override suspend fun patchParentalControl(apiKey: String, profileId: String, updates: Map<String, Boolean>) = Unit
        override suspend fun setParentalService(apiKey: String, profileId: String, serviceId: String, active: Boolean) = Unit
        override suspend fun setParentalCategory(apiKey: String, profileId: String, categoryId: String, active: Boolean) = Unit
        override suspend fun patchRecreation(apiKey: String, profileId: String, recreation: RecreationConfig) = Unit
        override suspend fun getDomainList(apiKey: String, profileId: String, type: DomainListType) =
            if (type == DomainListType.ALLOWLIST) initialAllowlist else emptyList()
        override suspend fun addDomain(apiKey: String, profileId: String, type: DomainListType, domain: String) = Unit
        override suspend fun patchDomainActive(apiKey: String, profileId: String, type: DomainListType, domain: String, active: Boolean) {
            domainActivePatches.add(domain to active)
        }
        override suspend fun deleteDomain(apiKey: String, profileId: String, type: DomainListType, domain: String) = Unit
        override suspend fun getSettings(apiKey: String, profileId: String) = initialSettings
        override suspend fun patchSettingsKey(apiKey: String, profileId: String, key: String, value: Boolean) {
            settingsPatches.add(key to value)
        }

        override suspend fun patchLogMetadata(apiKey: String, profileId: String, retention: Int?, location: String?) = Unit

        val createdProfileNames = mutableListOf<String>()
        val renamedProfiles = mutableListOf<Pair<String, String>>()
        val deletedProfileIds = mutableListOf<String>()
        var lastLogsDeviceParam: String? = null
        var lastTopDomainsReasonParam: String? = null

        override suspend fun createProfile(apiKey: String, name: String): NextDnsProfile {
            createdProfileNames += name
            return NextDnsProfile(id = "new_${createdProfileNames.size}", name = name)
        }

        override suspend fun renameProfile(apiKey: String, profileId: String, newName: String) {
            renamedProfiles += profileId to newName
        }

        override suspend fun deleteProfile(apiKey: String, profileId: String) {
            deletedProfileIds += profileId
        }

        override suspend fun getLogs(
            apiKey: String,
            profileId: String,
            status: String?,
            search: String?,
            device: String?,
            cursor: String?,
            limit: Int,
        ): LogsPage {
            lastLogsDeviceParam = device
            return LogsPage(emptyList(), null)
        }

        override suspend fun getAnalyticsSummary(
            apiKey: String,
            profileId: String,
            from: String?,
            device: String?,
            reason: String?,
        ) = AnalyticsStatusSummary.EMPTY

        override suspend fun getTopDomainsByReason(
            apiKey: String,
            profileId: String,
            reasonId: String,
            from: String?,
            device: String?,
            limit: Int,
        ): List<id.ridhozahrann.nextdns.data.model.TopDomainStat> {
            lastTopDomainsReasonParam = reasonId
            return listOf(id.ridhozahrann.nextdns.data.model.TopDomainStat("ads.example.com", 42L))
        }
    }

    @Test
    fun `profile CRUD creates, renames, deletes profiles and guards deleting the last profile`() = runTest {
        val repo = FakeRepository()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        // Deleting the sole profile must be blocked
        vm.deleteProfile(vm.uiState.value.profiles.first())
        advanceUntilIdle()
        assertEquals(0, repo.deletedProfileIds.size)

        // Creating a new profile adds it and switches activeProfile to it
        vm.createProfile("HP Pribadi")
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.profiles.size)
        assertEquals("new_1", vm.uiState.value.activeProfile?.id)

        // Renaming updates both list and activeProfile
        vm.renameProfile(vm.uiState.value.activeProfile!!, "HP Ridho")
        advanceUntilIdle()
        assertEquals("HP Ridho", vm.uiState.value.activeProfile?.name)

        // Deleting active profile switches back to remaining profile
        vm.deleteProfile(vm.uiState.value.activeProfile!!)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.profiles.size)
        assertEquals("prof1", vm.uiState.value.activeProfile?.id)
        vm.dispose()
    }

    @Test
    fun `reason and device log filters propagate parameters and load top domains by reason`() = runTest {
        val repo = FakeRepository()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        vm.setLogDeviceFilter("dev1", "Pixel 8")
        advanceUntilIdle()
        assertEquals("dev1", repo.lastLogsDeviceParam)

        vm.setLogStatusFilter(id.ridhozahrann.nextdns.data.model.LogStatusFilter.DEFAULT)
        advanceUntilIdle()
        vm.setLogReasonFilter(id.ridhozahrann.nextdns.data.model.LogReason("blocklist:oisd", "oisd"))
        advanceUntilIdle()

        assertEquals(id.ridhozahrann.nextdns.data.model.LogStatusFilter.BLOCKED, vm.uiState.value.logStatusFilter)
        assertEquals("blocklist:oisd", repo.lastTopDomainsReasonParam)
        assertEquals(1, vm.uiState.value.reasonTopDomains.size)
        assertEquals("ads.example.com", vm.uiState.value.reasonTopDomains.first().domain)
        vm.dispose()
    }
}
