package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.core.storage.ApiKeyReadResult
import id.ridhozahrann.nextdns.core.storage.ApiKeyStore
import id.ridhozahrann.nextdns.core.storage.AppLockTimeout
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.core.storage.InMemoryApiKeyStore
import id.ridhozahrann.nextdns.core.storage.InMemoryPreferencesStore
import id.ridhozahrann.nextdns.core.util.AndroidPrivateDnsStatus
import id.ridhozahrann.nextdns.core.util.AppReleaseInfo
import id.ridhozahrann.nextdns.core.util.AppUpdateChecker
import id.ridhozahrann.nextdns.core.util.PrivateDnsInspector
import id.ridhozahrann.nextdns.core.util.UpdateCheckResult
import id.ridhozahrann.nextdns.core.util.UpdateCheckState
import id.ridhozahrann.nextdns.data.api.NextDnsRepository
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.GuideSyncResult
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideRepository
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.guide.YokoffingToggleItem
import id.ridhozahrann.nextdns.data.model.AnalyticsMetricItem
import id.ridhozahrann.nextdns.data.model.AnalyticsRange
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DetailedAnalytics
import id.ridhozahrann.nextdns.data.model.DnsConnectionTestResult
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.DnsRewrite
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.FeatureMetadata
import id.ridhozahrann.nextdns.data.model.HomeQueryRange
import id.ridhozahrann.nextdns.data.model.LiveLogRefreshInterval
import id.ridhozahrann.nextdns.data.model.LogReason
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.data.model.LogsPage
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.ProfileRole
import id.ridhozahrann.nextdns.data.model.RecreationConfig
import id.ridhozahrann.nextdns.data.model.RecreationWindow
import id.ridhozahrann.nextdns.data.model.RiskLevel
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.ui.state.AuthStage
import id.ridhozahrann.nextdns.ui.state.LastChangeRecord
import id.ridhozahrann.nextdns.ui.state.MainViewModel
import id.ridhozahrann.nextdns.ui.state.decodeDomainChangeId
import id.ridhozahrann.nextdns.ui.state.decodeLastChange
import id.ridhozahrann.nextdns.ui.state.encodeDomainChangeId
import id.ridhozahrann.nextdns.ui.state.encodeLastChange
import id.ridhozahrann.nextdns.ui.state.SyncStatus
import id.ridhozahrann.nextdns.ui.state.UiEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import java.time.Instant
import org.junit.Assert.assertNull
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
    fun `last change codec round-trips titles with separators`() {
        val record = LastChangeRecord(
            kind = "section",
            id = "security:csam",
            enabled = true,
            atMillis = 123456789L,
            title = "Block CSAM | pipe & amp",
        )
        assertEquals(record, decodeLastChange(encodeLastChange(record)))
        val scoped = record.copy(accountId = "account1", profileId = "prof1")
        assertEquals(scoped, decodeLastChange(encodeLastChange(scoped)))
        assertNull(decodeLastChange(null))
        assertNull(decodeLastChange(""))
        assertNull(decodeLastChange("not-a-record"))
        assertNull(decodeLastChange("section|security:csam|maybe|123|Title"))
    }

    @Test
    fun `theme mode supports AMOLED and persists selection`() = runTest {
        assertEquals(AppThemeMode.AMOLED, AppThemeMode.fromString("AMOLED"))
        assertEquals(AppThemeMode.AMOLED, AppThemeMode.fromString("amoled"))
        assertEquals(AppThemeMode.SHIELD_DARK, AppThemeMode.fromString("SHIELD_DARK"))
        assertEquals(AppThemeMode.SHIELD_DARK, AppThemeMode.fromString("shield_dark"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromString("UNKNOWN"))

        val prefs = InMemoryPreferencesStore()
        val vm = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.setThemeMode(AppThemeMode.AMOLED)
        assertEquals(AppThemeMode.AMOLED, vm.uiState.value.themeMode)
        assertEquals(AppThemeMode.AMOLED, prefs.themeMode)

        vm.setThemeMode(AppThemeMode.SHIELD_DARK)
        assertEquals(AppThemeMode.SHIELD_DARK, vm.uiState.value.themeMode)
        assertEquals(AppThemeMode.SHIELD_DARK, prefs.themeMode)

        vm.dispose()
    }

    @Test
    fun `domain change id codec round-trips list type and domain`() {
        assertEquals(
            DomainListType.ALLOWLIST to "api.example.com",
            decodeDomainChangeId(encodeDomainChangeId(DomainListType.ALLOWLIST, "api.example.com")),
        )
        assertNull(decodeDomainChangeId(""))
        assertNull(decodeDomainChangeId("DENYLIST:"))
        assertNull(decodeDomainChangeId("UNKNOWN:example.com"))
    }

    @Test
    fun `domain add, toggle, and delete actions support undo`() = runTest {
        val repo = FakeRepository().apply {
            initialDenylist = listOf(
                DomainRule("keep.test", active = true),
                DomainRule("paused.test", active = false),
            )
        }
        val prefs = InMemoryPreferencesStore()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.addDomain(DomainListType.DENYLIST, "new.test")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.denylist.any { it.id == "new.test" && it.active })
        assertEquals("new.test", vm.uiState.value.lastChangeTitle)
        vm.undoLastChange()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.denylist.any { it.id == "new.test" })
        assertTrue((DomainListType.DENYLIST to "new.test") in repo.deletedDomains)
        assertNull(vm.uiState.value.lastChangeTitle)

        vm.toggleDomainActive(DomainListType.DENYLIST, "keep.test", false)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.denylist.first { it.id == "keep.test" }.active)
        assertEquals("keep.test", vm.uiState.value.lastChangeTitle)
        assertTrue(Triple(DomainListType.DENYLIST, "keep.test", false) in repo.patchedDomainActives)
        vm.undoLastChange()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.denylist.first { it.id == "keep.test" }.active)
        assertTrue(Triple(DomainListType.DENYLIST, "keep.test", true) in repo.patchedDomainActives)

        vm.deleteDomain(DomainListType.DENYLIST, "keep.test")
        advanceUntilIdle()
        assertFalse(vm.uiState.value.denylist.any { it.id == "keep.test" })
        assertEquals("keep.test", vm.uiState.value.lastChangeTitle)
        vm.undoLastChange()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.denylist.any { it.id == "keep.test" && it.active })
        assertTrue((DomainListType.DENYLIST to "keep.test") in repo.addedDomains)

        vm.deleteDomain(DomainListType.DENYLIST, "paused.test")
        advanceUntilIdle()
        assertEquals("paused.test", vm.uiState.value.lastChangeTitle)
        vm.undoLastChange()
        advanceUntilIdle()
        val restoredPaused = vm.uiState.value.denylist.first { it.id == "paused.test" }
        assertFalse(restoredPaused.active)
        assertTrue((DomainListType.DENYLIST to "paused.test") in repo.addedDomains)
        assertTrue(Triple(DomainListType.DENYLIST, "paused.test", false) in repo.patchedDomainActives)

        vm.dispose()
    }

    @Test
    fun `domain undo via snackbar does not re-record last change or loop undo`() = runTest {
        val repo = FakeRepository().apply {
            initialDenylist = listOf(DomainRule("keep.test", active = true))
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        val events = mutableListOf<UiEvent>()
        val collectJob = launch { vm.events.collect { events.add(it) } }
        advanceUntilIdle()

        // 1. Add domain with snackbar Undo -> clicking Undo removes it without recording a new lastChange
        //    and without showing another Undo action on the resulting snackbar.
        vm.allowDomainQuick("loop.test")
        advanceUntilIdle()
        assertEquals("loop.test", vm.uiState.value.lastChangeTitle)
        val addSnackbar = events.filterIsInstance<UiEvent.ShowSnackbar>().last()
        assertEquals("Undo", addSnackbar.actionLabel)
        events.clear()
        addSnackbar.onAction?.invoke()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.allowlist.any { it.id == "loop.test" })
        assertNull(vm.uiState.value.lastChangeTitle)
        val undoAddSnackbar = events.filterIsInstance<UiEvent.ShowSnackbar>().last()
        assertNull(undoAddSnackbar.actionLabel)
        assertNull(undoAddSnackbar.onAction)

        // 2. Delete domain -> clicking snackbar Undo restores it without re-recording lastChange.
        events.clear()
        vm.deleteDomain(DomainListType.DENYLIST, "keep.test")
        advanceUntilIdle()
        assertEquals("keep.test", vm.uiState.value.lastChangeTitle)
        val deleteSnackbar = events.filterIsInstance<UiEvent.ShowSnackbar>().last()
        assertEquals("Undo", deleteSnackbar.actionLabel)
        deleteSnackbar.onAction?.invoke()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.denylist.any { it.id == "keep.test" && it.active })
        assertNull(vm.uiState.value.lastChangeTitle)

        // 3. undoLastChange() on domainAdd emits a snackbar with no Undo action.
        events.clear()
        vm.addDomain(DomainListType.DENYLIST, "added.test")
        advanceUntilIdle()
        assertEquals("added.test", vm.uiState.value.lastChangeTitle)
        events.clear()
        vm.undoLastChange()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.denylist.any { it.id == "added.test" })
        assertNull(vm.uiState.value.lastChangeTitle)
        val lastUndoSnackbar = events.filterIsInstance<UiEvent.ShowSnackbar>().last()
        assertNull(lastUndoSnackbar.actionLabel)
        assertNull(lastUndoSnackbar.onAction)

        collectJob.cancel()
        vm.dispose()
    }

    @Test
    fun `bulk domain add and rewrite changes clear stale last change`() = runTest {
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

        vm.addDomain(DomainListType.DENYLIST, "first.test")
        advanceUntilIdle()
        assertEquals("first.test", vm.uiState.value.lastChangeTitle)

        vm.addDomainsBulk(DomainListType.DENYLIST, "second.test\nthird.test")
        advanceUntilIdle()
        assertNull(vm.uiState.value.lastChangeTitle)

        vm.addDomain(DomainListType.DENYLIST, "fourth.test")
        advanceUntilIdle()
        assertEquals("fourth.test", vm.uiState.value.lastChangeTitle)

        vm.addRewrite("nas.local", "192.168.1.10")
        advanceUntilIdle()
        assertNull(vm.uiState.value.lastChangeTitle)

        vm.addDomain(DomainListType.DENYLIST, "fifth.test")
        advanceUntilIdle()
        assertEquals("fifth.test", vm.uiState.value.lastChangeTitle)
        val rewrite = vm.uiState.value.rewrites.first()
        vm.deleteRewrite(rewrite)
        advanceUntilIdle()
        assertNull(vm.uiState.value.lastChangeTitle)

        vm.dispose()
    }

    @Test
    fun `active profile id and name follow select and rename for the tile`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(NextDnsProfile("prof1", "Home"), NextDnsProfile("prof2", "Work"))
        }
        val prefs = InMemoryPreferencesStore()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        assertEquals("prof1", prefs.activeProfileId)
        assertEquals("Home", prefs.activeProfileName)

        vm.selectProfile(repo.profiles[1])
        advanceUntilIdle()
        assertEquals("prof2", prefs.activeProfileId)
        assertEquals("Work", prefs.activeProfileName)

        vm.renameProfile(repo.profiles[1], "Office")
        advanceUntilIdle()
        assertEquals("prof2", prefs.activeProfileId)
        assertEquals("Office", prefs.activeProfileName)

        vm.dispose()
    }

    @Test
    fun `home section visibility preferences persist and survive logout`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(NextDnsProfile("prof1", "Home"))
        }
        val prefs = InMemoryPreferencesStore()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showHomeQuerySummary)
        assertTrue(vm.uiState.value.showHomeProtectionMode)
        assertTrue(vm.uiState.value.showHomeTroubleshooter)

        vm.setShowHomeQuerySummary(false)
        vm.setShowHomeProtectionMode(false)
        vm.setShowHomeTroubleshooter(false)
        assertFalse(prefs.showHomeQuerySummary)
        assertFalse(prefs.showHomeProtectionMode)
        assertFalse(prefs.showHomeTroubleshooter)
        assertFalse(vm.uiState.value.showHomeQuerySummary)
        assertFalse(vm.uiState.value.showHomeProtectionMode)
        assertFalse(vm.uiState.value.showHomeTroubleshooter)

        vm.logout()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.showHomeQuerySummary)
        assertFalse(vm.uiState.value.showHomeProtectionMode)
        assertFalse(vm.uiState.value.showHomeTroubleshooter)

        vm.dispose()
    }

    @Test
    fun `hidden Home summary skips startup refresh and profile switch but Logs still loads analytics`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(NextDnsProfile("prof1", "Home"), NextDnsProfile("prof2", "Work"))
        }
        val prefs = InMemoryPreferencesStore().apply { showHomeQuerySummary = false }
        val vm = MainViewModel(repo, InMemoryApiKeyStore("valid-key"), prefs,
            FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasLoadedProfileData)
        assertTrue(repo.analyticsSummaryFromCalls.isEmpty())

        vm.refreshProfileData()
        vm.ensureHomeAnalyticsLoaded()
        advanceUntilIdle()
        assertTrue(repo.analyticsSummaryFromCalls.isEmpty())

        vm.selectProfile(repo.profiles[1])
        advanceUntilIdle()
        assertTrue(repo.analyticsSummaryFromCalls.isEmpty())

        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertEquals(1, repo.analyticsSummaryFromCalls.size)

        vm.setShowHomeQuerySummary(true)
        vm.refreshProfileData()
        advanceUntilIdle()
        assertEquals(2, repo.analyticsSummaryFromCalls.size)
        vm.dispose()
    }

    @Test
    fun `profile switch does not reuse a previous profile's domain searches or status filter`() = runTest {
        val requests = mutableListOf<Triple<String, String?, String?>>()
        val repo = object : FakeRepository() {
            override suspend fun getLogs(
                apiKey: String, profileId: String, status: String?, search: String?, device: String?,
                cursor: String?, limit: Int, locale: String?,
            ): LogsPage {
                requests += Triple(profileId, status, search)
                return LogsPage(emptyList(), null)
            }
        }.apply {
            profiles = listOf(NextDnsProfile("prof1", "Home"), NextDnsProfile("prof2", "Work"))
        }
        val vm = MainViewModel(repo, InMemoryApiKeyStore("valid-key"), InMemoryPreferencesStore(),
            FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()
        vm.openTroubleshooterLogs("private.example", null, null)
        vm.showAllowlistRule("private.example")
        advanceUntilIdle()
        assertEquals("private.example", vm.uiState.value.logSearchQuery)
        assertEquals("private.example", vm.uiState.value.listSearchQuery)

        vm.selectProfile(repo.profiles[1])
        advanceUntilIdle()
        assertEquals(LogStatusFilter.ALL, vm.uiState.value.logStatusFilter)
        assertEquals("", vm.uiState.value.logSearchQuery)
        assertEquals("", vm.uiState.value.listSearchQuery)
        assertEquals(DomainListType.DENYLIST, vm.uiState.value.activeListType)
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertEquals(Triple("prof2", null, ""), requests.last())
        assertTrue(requests.none { it.first == "prof2" && it.third == "private.example" })
        vm.dispose()
    }

    @Test
    fun `undo actions and persisted last change belong to their original profile`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(NextDnsProfile("prof1", "Home"), NextDnsProfile("prof2", "Work"))
        }
        val prefs = InMemoryPreferencesStore()
        val keyStore = InMemoryApiKeyStore("valid-key")
        val vm = MainViewModel(repo, keyStore, prefs, FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        val events = mutableListOf<UiEvent.ShowSnackbar>()
        val collectJob = launch {
            vm.events.collect { if (it is UiEvent.ShowSnackbar) events.add(it) }
        }
        advanceUntilIdle()
        vm.toggleSectionBoolean("security", "threatIntelligenceFeeds", false, "Threat feeds")
        advanceUntilIdle()
        assertEquals("Threat feeds", vm.uiState.value.lastChangeTitle)
        val oldUndo = checkNotNull(events.last { it.onAction != null }.onAction)
        assertEquals(1, repo.securityPatches.size)

        vm.selectProfile(repo.profiles[1])
        advanceUntilIdle()
        assertNull(vm.uiState.value.lastChangeTitle)
        oldUndo()
        vm.undoLastChange()
        advanceUntilIdle()
        assertEquals(1, repo.securityPatches.size)
        assertFalse(vm.uiState.value.security.valueFor("threatIntelligenceFeeds"))

        vm.selectProfile(repo.profiles[0])
        advanceUntilIdle()
        assertEquals("Threat feeds", vm.uiState.value.lastChangeTitle)
        collectJob.cancel()
        vm.dispose()

        val restored = MainViewModel(repo, keyStore, prefs, FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()
        assertEquals("Threat feeds", restored.uiState.value.lastChangeTitle)
        restored.dispose()
    }

    @Test
    fun `switching profiles releases canceled DNS check and permits a new check`() = runTest {
        val repo = object : FakeRepository() {
            override suspend fun testDnsConnection(): DnsConnectionTestResult {
                dnsConnectionTestCalls++
                if (dnsConnectionTestCalls == 1) delay(5000)
                return DnsConnectionTestResult(status = "ok", profileId = "prof2")
            }
        }.apply {
            profiles = listOf(NextDnsProfile("prof1", "Home"), NextDnsProfile("prof2", "Work"))
        }
        val vm = MainViewModel(repo, InMemoryApiKeyStore("valid-key"), InMemoryPreferencesStore(),
            FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()
        vm.checkDnsConnectionIfStale()
        runCurrent()
        assertTrue(vm.uiState.value.isTestingDnsConnection)

        vm.selectProfile(repo.profiles[1])
        runCurrent()
        assertFalse(vm.uiState.value.isTestingDnsConnection)
        vm.checkDnsConnectionIfStale()
        advanceUntilIdle()
        assertEquals(2, repo.dnsConnectionTestCalls)
        assertEquals("prof2", vm.uiState.value.dnsConnectionTest?.profileId)
        assertFalse(vm.uiState.value.isTestingDnsConnection)
        vm.dispose()
    }

    @Test
    fun `failed list load preserves the last complete configuration and recovers on retry`() = runTest {
        var failAllowlist = true
        val repo = object : FakeRepository() {
            override suspend fun getDomainList(apiKey: String, profileId: String, type: DomainListType): List<DomainRule> {
                if (failAllowlist && type == DomainListType.ALLOWLIST) {
                    throw NextDnsException(statusCode = 503, userMessage = "List unavailable")
                }
                return super.getDomainList(apiKey, profileId, type)
            }
        }.apply {
            initialDenylist = listOf(DomainRule("ads.example", active = true))
            initialAllowlist = listOf(DomainRule("media.example", active = true))
        }
        val vm = MainViewModel(repo, InMemoryApiKeyStore("valid-key"), InMemoryPreferencesStore(),
            FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.hasLoadedProfileData)
        assertFalse(vm.uiState.value.isLoadingLists)
        assertTrue(!vm.uiState.value.configError.isNullOrBlank())
        assertNull(vm.exportActiveProfileBackupJson())

        failAllowlist = false
        vm.refreshProfileConfig()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasLoadedProfileData)
        assertNull(vm.uiState.value.configError)
        assertEquals(repo.initialAllowlist, vm.uiState.value.allowlist)
        val previous = vm.uiState.value

        failAllowlist = true
        repo.initialDenylist = emptyList()
        vm.refreshProfileConfig()
        advanceUntilIdle()
        assertEquals(previous.denylist, vm.uiState.value.denylist)
        assertEquals(previous.allowlist, vm.uiState.value.allowlist)
        assertEquals(previous.lastLoadedAtMillis, vm.uiState.value.lastLoadedAtMillis)
        assertTrue(!vm.uiState.value.configError.isNullOrBlank())

        failAllowlist = false
        vm.refreshProfileConfig()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.denylist.isEmpty())
        assertNull(vm.uiState.value.configError)
        vm.dispose()
    }

    @Test
    fun `a delayed create profile from another account cannot replace the active account`() = runTest {
        val createResult = CompletableDeferred<NextDnsProfile>()
        val repo = object : FakeRepository() {
            override suspend fun createProfile(apiKey: String, name: String): NextDnsProfile =
                withContext(NonCancellable) { createResult.await() }
        }.apply {
            profilesByApiKey = mapOf(
                "first-account-key" to listOf(NextDnsProfile("first", "First")),
                "second-account-key" to listOf(NextDnsProfile("second", "Second")),
            )
        }
        val vm = MainViewModel(repo, InMemoryApiKeyStore("first-account-key"), InMemoryPreferencesStore(),
            FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()
        vm.createProfile("Delayed profile")
        runCurrent()
        assertTrue(vm.uiState.value.isMutatingProfile)

        vm.addAccount("Second account", "second-account-key")
        advanceUntilIdle()
        assertEquals("second", vm.uiState.value.activeProfile?.id)
        assertFalse(vm.uiState.value.isMutatingProfile)

        createResult.complete(NextDnsProfile("late", "Delayed profile"))
        advanceUntilIdle()
        assertEquals("second", vm.uiState.value.activeProfile?.id)
        assertEquals(listOf("second"), vm.uiState.value.profiles.map { it.id })
        vm.dispose()
    }

    @Test
    fun `retired security switches do not change state or send PATCH requests`() = runTest {
        val repo = FakeRepository()
        val vm = MainViewModel(repo, InMemoryApiKeyStore("valid-key"), InMemoryPreferencesStore(),
            FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()
        vm.toggleSectionBoolean("security", "googleSafeBrowsing", true)
        vm.toggleSectionBoolean("security", "dga", true)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.security.valueFor("googleSafeBrowsing"))
        assertFalse(vm.uiState.value.security.valueFor("dga"))
        assertTrue(repo.securityPatches.isEmpty())
        vm.dispose()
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
    fun `a newer toggle stays visible and saves after the in-flight request`() = runTest {
        val finishFirstPatch = CompletableDeferred<Unit>()
        val attemptedValues = mutableListOf<Boolean>()
        val key = "threatIntelligenceFeeds"
        val repo = object : FakeRepository() {
            override suspend fun patchSecurity(apiKey: String, profileId: String, updates: Map<String, Boolean>) {
                val value = updates.getValue(key)
                attemptedValues.add(value)
                if (!value) finishFirstPatch.await()
                super.patchSecurity(apiKey, profileId, updates)
            }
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

        vm.toggleSectionBoolean("security", key, false)
        advanceTimeBy(101L)
        vm.toggleSectionBoolean("security", key, true)
        advanceTimeBy(101L)

        assertEquals(listOf(false), attemptedValues)
        assertTrue(vm.uiState.value.security.valueFor(key))
        assertEquals(SyncStatus.Saving, vm.uiState.value.syncStatus)

        finishFirstPatch.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(mapOf(key to false), mapOf(key to true)), repo.securityPatches)
        assertTrue(vm.uiState.value.security.valueFor(key))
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
    fun `applySafePreset applies Set and Forget Yokoffing guide toggles and blocklists`() = runTest {
        val repo = FakeRepository()
        val guideData = YokoffingGuideData(
            toggles = listOf(
                YokoffingToggleItem(
                    id = "threat-intel",
                    section = "security",
                    apiKey = "threatIntelligenceFeeds",
                    heading = "Threat Intelligence Feeds",
                    title = "Threat Intelligence Feeds",
                    recommended = true,
                    rationale = "",
                ),
                YokoffingToggleItem(
                    id = "nrd",
                    section = "security",
                    apiKey = "nrd",
                    heading = "Block Newly Registered Domains",
                    title = "Newly Registered Domains",
                    recommended = true,
                    setAndForgetOverride = false,
                    rationale = "",
                ),
                YokoffingToggleItem(
                    id = "cache-boost",
                    section = "settings",
                    apiKey = "performance.cacheBoost",
                    heading = "Cache Boost",
                    title = "Cache Boost",
                    recommended = true,
                    rationale = "",
                ),
            ),
        )
        val guideRepo = object : YokoffingGuideRepository {
            override fun loadInitialGuide() = guideData
            override fun isCacheStale(maxAgeMillis: Long) = false
            override suspend fun syncFromGitHub(force: Boolean) = GuideSyncResult.UpToDate(guideData)
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            guideRepository = guideRepo,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        vm.applySafePreset()
        advanceUntilIdle()

        assertEquals(YokoffingTier.SET_AND_FORGET, vm.uiState.value.selectedYokoffingTier)
        assertEquals(listOf("performance.cacheBoost" to true), repo.settingsPatches)
        assertTrue(vm.uiState.value.settings.valueFor("performance.cacheBoost"))
        assertTrue("hagezi-multi-normal" in vm.uiState.value.privacy.activeBlocklistIds)
        assertTrue("oisd" in vm.uiState.value.privacy.activeBlocklistIds)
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
    fun `applyFullYokoffingGuide undo deletes newly added allowlist domains and skips double undo on applyTldPack`() = runTest {
        val repo = FakeRepository()
        val guide = id.ridhozahrann.nextdns.data.guide.YokoffingMarkdownParser.parse(
            """
            # Security
            ## Top-Level Domains (TLDs)
            ```
            .autos
            ```
            # Allowlist
            ### NextDNS
            	nextdns.io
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

        val emittedEvents = mutableListOf<UiEvent.ShowSnackbar>()
        val collectJob = launch {
            vm.events.collect { event ->
                if (event is UiEvent.ShowSnackbar) emittedEvents += event
            }
        }

        advanceUntilIdle()
        vm.applyFullYokoffingGuide(
            tier = id.ridhozahrann.nextdns.data.guide.YokoffingTier.RECOMMENDED,
            includeTlds = true,
            includeEssentialAllowlist = true,
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.allowlist.any { it.id == "nextdns.io" })
        val undoAction = emittedEvents.lastOrNull()?.onAction
        assertTrue("Expected Undo action on applyFullYokoffingGuide", undoAction != null)
        undoAction?.invoke()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.allowlist.any { it.id == "nextdns.io" })
        assertTrue(repo.deletedDomains.contains(DomainListType.ALLOWLIST to "nextdns.io"))

        // Calling applyTldPack with fromUndo = true must not emit another Undo Snackbar
        val beforeCount = emittedEvents.size
        vm.applyTldPack(listOf("autos"), blockAll = true, fromUndo = true)
        advanceUntilIdle()
        assertEquals(beforeCount, emittedEvents.size)

        collectJob.cancel()
        vm.dispose()
    }

    @Test
    fun `switching profile resets isApplyingGuidePreset flag`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(
                NextDnsProfile(id = "prof1", name = "Rumah"),
                NextDnsProfile(id = "prof2", name = "Kantor"),
            )
            tldDelayMs = 500L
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
        vm.applyTldPack(listOf("autos"), blockAll = true)
        assertTrue(vm.uiState.value.isApplyingGuidePreset)

        advanceTimeBy(50L)
        vm.selectProfile(NextDnsProfile(id = "prof2", name = "Kantor"))
        assertFalse(vm.uiState.value.isApplyingGuidePreset)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isApplyingGuidePreset)
        vm.dispose()
    }

    @Test
    fun `restoreSession keeps session on connection failure and recovers on retry`() = runTest {
        var failProfiles = true
        val repo = object : FakeRepository() {
            override suspend fun getProfiles(apiKey: String): List<NextDnsProfile> {
                if (failProfiles) throw NextDnsException.fromResponse(503, null)
                return super.getProfiles(apiKey)
            }
        }
        val keyStore = InMemoryApiKeyStore("valid-key")
        val vm = MainViewModel(
            repository = repo,
            keyStore = keyStore,
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        assertEquals(AuthStage.CONNECTION_ERROR, vm.uiState.value.authStage)
        assertTrue(!vm.uiState.value.authError.isNullOrBlank())
        assertEquals("valid-key", keyStore.readApiKey())

        failProfiles = false
        vm.restoreSession()
        advanceUntilIdle()
        assertEquals(AuthStage.AUTHENTICATED, vm.uiState.value.authStage)
        assertEquals("valid-key", keyStore.readApiKey())
        vm.dispose()
    }

    @Test
    fun `troubleshooter loads recent blocked domains and allows quick whitelisting`() = runTest {
        val repo = FakeRepository().apply {
            logsEntries = listOf(
                DnsLogEntry(
                    domain = "api.whatsapp.net",
                    status = "blocked",
                    timestamp = "2026-12-01T10:00:00Z",
                    reasons = listOf("hagezi-multi-pro"),
                    deviceId = "phone",
                    deviceName = "Phone",
                ),
                DnsLogEntry("api.whatsapp.net", "blocked", null, deviceId = "tablet", deviceName = "Tablet"),
                DnsLogEntry("api.whatsapp.net", "blocked", null, deviceId = "phone", deviceName = "Phone"),
            )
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

        vm.loadRecentBlockedForTroubleshooter()
        advanceUntilIdle()
        assertEquals(listOf("phone", "tablet"), vm.uiState.value.recentBlockedLogs.map { it.deviceId })
        assertEquals("api.whatsapp.net", vm.uiState.value.recentBlockedLogs.first().domain)

        val events = mutableListOf<UiEvent>()
        val job = launch { vm.events.collect { events.add(it) } }

        vm.allowDomainQuick("api.whatsapp.net")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.allowlist.any { it.id == "api.whatsapp.net" && it.active })
        assertEquals(listOf(DomainListType.ALLOWLIST to "api.whatsapp.net"), repo.addedDomains)

        // Calling allowDomainQuick again for already-allowed domain avoids duplicate API calls
        vm.allowDomainQuick("api.whatsapp.net")
        advanceUntilIdle()
        assertEquals(1, repo.addedDomains.size)
        assertTrue(events.any { it is UiEvent.ShowSnackbar })

        job.cancel()
        vm.dispose()
    }

    @Test
    fun `troubleshooter replaces stale filters with one log request and opens the matching rule`() = runTest {
        val queries = mutableListOf<Triple<String?, String?, String?>>()
        val repo = object : FakeRepository() {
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
                queries += Triple(status, search, device)
                return super.getLogs(apiKey, profileId, status, search, device, cursor, limit, locale)
            }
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
        vm.setLogReasonFilter(LogReason("oisd", "OISD"))
        vm.setLogDeviceFilter("old-device", "Old device")
        advanceUntilIdle()
        queries.clear()

        vm.updateLogSearchQuery("stale.example")
        vm.openTroubleshooterLogs("media.example.com", "phone", "Phone")
        advanceUntilIdle()

        assertEquals(listOf(Triple("blocked", "media.example.com", "phone")), queries)
        assertNull(vm.uiState.value.logReasonFilter)
        assertEquals("Phone", vm.uiState.value.logDeviceFilterLabel)

        val reason = LogReason("oisd", "OISD")
        vm.setLogReasonFilter(reason)
        vm.showAllowlistRule("media.example.com")
        assertEquals(DomainListType.ALLOWLIST, vm.uiState.value.activeListType)
        assertEquals("media.example.com", vm.uiState.value.listSearchQuery)
        assertEquals(LogStatusFilter.BLOCKED, vm.uiState.value.logStatusFilter)
        assertEquals("media.example.com", vm.uiState.value.logSearchQuery)
        assertEquals("phone", vm.uiState.value.logDeviceFilterId)
        assertEquals(reason, vm.uiState.value.logReasonFilter)
        assertTrue(repo.addedDomains.isEmpty())

        queries.clear()
        vm.openDomainLogs("media.example.com")
        advanceUntilIdle()
        assertEquals(listOf(Triple(null, "media.example.com", null)), queries)
        assertNull(vm.uiState.value.logDeviceFilterLabel)
        assertNull(vm.uiState.value.logReasonFilter)
        vm.dispose()
    }

    @Test
    fun `troubleshooter retains recent results on failure and clears error on retry and profile switch`() = runTest {
        var failLogs = true
        val repo = object : FakeRepository() {
            override suspend fun getLogs(
                apiKey: String, profileId: String, status: String?, search: String?,
                device: String?, cursor: String?, limit: Int, locale: String?,
            ): LogsPage {
                if (failLogs) throw NextDnsException(statusCode = 503, userMessage = "Logs temporarily unavailable")
                return super.getLogs(apiKey, profileId, status, search, device, cursor, limit, locale)
            }
        }.apply {
            profiles = listOf(NextDnsProfile("prof1", "Home"), NextDnsProfile("prof2", "Work"))
            logsEntries = listOf(DnsLogEntry("media.example.com", "blocked", null))
        }
        val vm = MainViewModel(repo, InMemoryApiKeyStore("valid-key"), InMemoryPreferencesStore(),
            FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()
        vm.loadRecentBlockedForTroubleshooter()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isLoadingRecentBlocked)
        assertEquals("Logs temporarily unavailable", vm.uiState.value.recentBlockedLoadError)
        assertTrue(vm.uiState.value.recentBlockedLogs.isEmpty())

        failLogs = false
        vm.loadRecentBlockedForTroubleshooter()
        advanceUntilIdle()
        assertNull(vm.uiState.value.recentBlockedLoadError)
        assertEquals(repo.logsEntries, vm.uiState.value.recentBlockedLogs)

        failLogs = true
        vm.loadRecentBlockedForTroubleshooter()
        advanceUntilIdle()
        assertEquals(repo.logsEntries, vm.uiState.value.recentBlockedLogs)
        assertTrue(!vm.uiState.value.recentBlockedLoadError.isNullOrBlank())
        vm.selectProfile(repo.profiles[1])
        advanceUntilIdle()
        assertNull(vm.uiState.value.recentBlockedLoadError)
        assertTrue(vm.uiState.value.recentBlockedLogs.isEmpty())
        vm.dispose()
    }

    @Test
    fun `profile CRUD creates, renames, deletes profiles and blocks deleting last profile`() = runTest {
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
        assertEquals(1, vm.uiState.value.profiles.size)

        // Cannot delete last remaining profile
        vm.deleteProfile(vm.uiState.value.profiles.first())
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.profiles.size)
        assertTrue(repo.deletedProfileIds.isEmpty())

        // Create second profile and auto-select it
        var createdOk = false
        vm.createProfile("HP Kerja", onSuccess = { createdOk = true })
        advanceUntilIdle()
        assertTrue(createdOk)
        assertEquals(2, vm.uiState.value.profiles.size)
        assertEquals("prof_new", vm.uiState.value.activeProfile?.id)
        assertEquals("HP Kerja", vm.uiState.value.activeProfile?.name)

        // Rename active profile
        val created = vm.uiState.value.activeProfile!!
        vm.renameProfile(created, "HP Pribadi")
        advanceUntilIdle()
        assertEquals("HP Pribadi", vm.uiState.value.activeProfile?.name)
        assertEquals("prof_new" to "HP Pribadi", repo.renamedProfiles.last())

        // Delete active profile falls back to remaining profile
        vm.deleteProfile(vm.uiState.value.activeProfile!!)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.profiles.size)
        assertEquals("prof1", vm.uiState.value.activeProfile?.id)
        assertEquals(listOf("prof_new"), repo.deletedProfileIds)

        vm.dispose()
    }

    @Test
    fun `privateDnsDeviceName persists in prefs and detailed analytics lazy-loads on expand`() = runTest {
        val prefs = InMemoryPreferencesStore()
        val repo = FakeRepository()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.setPrivateDnsDeviceName("Pixel 9 Pro")
        assertEquals("Pixel 9 Pro", vm.uiState.value.privateDnsDeviceName)
        assertEquals("Pixel 9 Pro", prefs.privateDnsDeviceName)

        // Detailed analytics is lazy: not fetched until expanded
        assertEquals(0, repo.detailedAnalyticsCalls.size)
        vm.toggleDetailedAnalyticsExpanded()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isDetailedAnalyticsExpanded)
        assertTrue(vm.uiState.value.hasLoadedDetailedAnalytics)
        assertEquals(1, repo.detailedAnalyticsCalls.size)

        vm.setAnalyticsRange(id.ridhozahrann.nextdns.data.model.AnalyticsRange.LAST_30D)
        advanceUntilIdle()
        assertEquals(id.ridhozahrann.nextdns.data.model.AnalyticsRange.LAST_30D, vm.uiState.value.analyticsRange)
        assertEquals(2, repo.detailedAnalyticsCalls.size)

        // Reason & Device filters trigger API queries and reset cleanly
        vm.setLogReasonFilter(id.ridhozahrann.nextdns.data.model.LogReason("oisd", "OISD"))
        advanceUntilIdle()
        assertEquals("oisd", vm.uiState.value.logReasonFilter?.id)
        assertEquals(id.ridhozahrann.nextdns.data.model.LogStatusFilter.BLOCKED, vm.uiState.value.logStatusFilter)
        assertEquals(listOf("oisd"), repo.reasonDomainQueries)

        vm.setLogDeviceFilter("dev1", "Pixel 9")
        advanceUntilIdle()
        assertEquals("dev1", vm.uiState.value.logDeviceFilterId)
        assertEquals("dev1", repo.lastLogDeviceFilter)

        vm.clearLogFilters()
        advanceUntilIdle()
        assertEquals(null, vm.uiState.value.logDeviceFilterId)
        assertEquals(null, vm.uiState.value.logReasonFilter)

        vm.dispose()
    }

    @Test
    fun `checkDnsConnection updates live state and applyHealthFix executes one-tap fixes`() = runTest {
        val repo = FakeRepository().apply {
            dnsConnectionResult = id.ridhozahrann.nextdns.data.model.DnsConnectionTestResult(
                status = "ok",
                protocol = "DOT",
                profileId = "prof1",
                server = "vultr-sin-1",
                deviceName = "Pixel 9",
            )
            initialDenylist = listOf(DomainRule("whatsapp.net", active = true))
            initialAllowlist = listOf(DomainRule("pubads.g.doubleclick.net", active = true))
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

        vm.checkDnsConnection()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.dnsConnectionTest?.matchesProfile("prof1") == true)
        assertFalse(vm.uiState.value.isTestingDnsConnection)

        vm.applyHealthFix(id.ridhozahrann.nextdns.data.model.HealthFixAction.AllowNextDnsDomain)
        vm.applyHealthFix(id.ridhozahrann.nextdns.data.model.HealthFixAction.RemoveFromDenylist(listOf("whatsapp.net")))
        vm.applyHealthFix(id.ridhozahrann.nextdns.data.model.HealthFixAction.PauseInAllowlist(listOf("pubads.g.doubleclick.net")))
        advanceUntilIdle()

        assertTrue(vm.uiState.value.allowlist.any { it.id == "nextdns.io" && it.active })
        assertFalse(vm.uiState.value.denylist.any { it.id == "whatsapp.net" })
        assertTrue(vm.uiState.value.allowlist.any { it.id == "pubads.g.doubleclick.net" && !it.active })

        vm.dispose()
    }

    @Test
    fun `stale guide triggers background GitHub sync on authentication`() = runTest {
        var syncForceArg: Boolean? = null
        val guideData = YokoffingGuideData()
        val guideRepo = object : YokoffingGuideRepository {
            override fun loadInitialGuide() = guideData
            override fun isCacheStale(maxAgeMillis: Long) = true
            override suspend fun syncFromGitHub(force: Boolean): GuideSyncResult {
                syncForceArg = force
                return GuideSyncResult.Updated(guideData)
            }
        }
        val vm = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            guideRepository = guideRepo,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        assertEquals(false, syncForceArg)
        vm.dispose()
    }

    @Test
    fun `updateLogLocation accepts valid regions, ignores invalid values, and preserves analytics on partial refresh failure`() = runTest {
        val repo = FakeRepository().apply {
            analyticsSummary = AnalyticsStatusSummary(totalQueries = 120, blockedQueries = 24)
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
        assertEquals(120, vm.uiState.value.analytics.totalQueries)

        vm.updateLogLocation("ch")
        advanceUntilIdle()
        assertEquals("ch", vm.uiState.value.settings.logLocation)

        vm.updateLogLocation("")
        vm.updateLogLocation("gb")
        advanceUntilIdle()
        assertEquals("ch", vm.uiState.value.settings.logLocation)
        assertEquals(listOf(null to "ch"), repo.logMetadataPatches)

        repo.initialSettings = repo.initialSettings.copy(logLocation = "ch")
        vm.refreshProfileData()
        advanceUntilIdle()
        assertEquals(120L, vm.uiState.value.analytics.totalQueries)
        repo.failAnalytics = true
        vm.refreshProfileData()
        advanceUntilIdle()
        assertEquals(120, vm.uiState.value.analytics.totalQueries)
        vm.dispose()
    }

    @Test
    fun `clearProfileLogs clears state on owner or editor and blocks viewer`() = runTest {
        val repo = FakeRepository().apply {
            logsEntries = listOf(DnsLogEntry(domain = "example.com", status = "default", timestamp = "2026-12-01T00:00:00Z"))
            analyticsSummary = AnalyticsStatusSummary(totalQueries = 55)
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
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.logs.size)

        vm.clearProfileLogs()
        advanceUntilIdle()
        assertEquals(1, repo.clearLogsCount)
        assertTrue(vm.uiState.value.logs.isEmpty())
        assertEquals(0L, vm.uiState.value.analytics.totalQueries)

        // Switch to viewer profile and verify clearProfileLogs is blocked client-side
        repo.profiles = listOf(
            NextDnsProfile(id = "prof1", name = "Rumah", role = ProfileRole.OWNER),
            NextDnsProfile(id = "prof2", name = "Read Only", role = ProfileRole.VIEWER),
        )
        vm.selectProfile(repo.profiles[1])
        advanceUntilIdle()
        vm.clearProfileLogs()
        advanceUntilIdle()
        assertEquals(1, repo.clearLogsCount)

        vm.dispose()
    }

    @Test
    fun `failed log clear stops canceled troubleshooting and reason loading indicators`() = runTest {
        val blocked = DnsLogEntry("media.example", "blocked", "2026-12-01T00:00:00Z")
        var slowReads = false
        val repo = object : FakeRepository() {
            override suspend fun getLogs(
                apiKey: String, profileId: String, status: String?, search: String?, device: String?,
                cursor: String?, limit: Int, locale: String?,
            ): LogsPage {
                if (slowReads) delay(5000)
                return LogsPage(listOf(blocked), null)
            }

            override suspend fun getTopDomainsByReason(
                apiKey: String, profileId: String, reasonId: String, from: String?, device: String?,
                limit: Int, locale: String?,
            ): List<id.ridhozahrann.nextdns.data.model.TopDomainStat> {
                if (slowReads) delay(5000)
                return super.getTopDomainsByReason(apiKey, profileId, reasonId, from, device, limit, locale)
            }

            override suspend fun clearLogs(apiKey: String, profileId: String) {
                throw NextDnsException(statusCode = 503, userMessage = "Unavailable")
            }
        }
        val vm = MainViewModel(repo, InMemoryApiKeyStore("valid-key"), InMemoryPreferencesStore(),
            FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()
        vm.loadRecentBlockedForTroubleshooter()
        advanceUntilIdle()
        assertEquals(listOf(blocked), vm.uiState.value.recentBlockedLogs)
        slowReads = true
        val reason = LogReason("blocklist:oisd", "OISD")
        vm.setLogReasonFilter(reason)
        vm.loadRecentBlockedForTroubleshooter()
        runCurrent()
        assertTrue(vm.uiState.value.isLoadingTopDomainsByReason)
        assertTrue(vm.uiState.value.isLoadingRecentBlocked)

        vm.clearProfileLogs()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isLoadingRecentBlocked)
        assertFalse(vm.uiState.value.isLoadingTopDomainsByReason)
        assertFalse(vm.uiState.value.isLoadingLogs)
        assertEquals(listOf(blocked), vm.uiState.value.recentBlockedLogs)

        slowReads = false
        vm.setLogReasonFilter(reason)
        vm.loadRecentBlockedForTroubleshooter()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.topDomainsByReason.isNotEmpty())
        assertEquals(listOf(blocked), vm.uiState.value.recentBlockedLogs)
        vm.dispose()
    }

    @Test
    fun `setGuideReferenceRepo persists selection, switches guide, and syncs if stale`() = runTest {
        val prefs = InMemoryPreferencesStore()
        val yokoffingGuide = YokoffingGuideData(repo = GuideReferenceRepo.YOKOFFING, repoUrl = GuideReferenceRepo.YOKOFFING.repoUrl)
        val khanhGuide = YokoffingGuideData(repo = GuideReferenceRepo.KHANH, repoUrl = GuideReferenceRepo.KHANH.repoUrl)
        val syncedRepos = mutableListOf<GuideReferenceRepo>()

        val guideRepo = object : YokoffingGuideRepository {
            override fun loadInitialGuide() = yokoffingGuide
            override fun loadInitialGuide(repo: GuideReferenceRepo) =
                if (repo == GuideReferenceRepo.KHANH) khanhGuide else yokoffingGuide
            override fun isCacheStale(maxAgeMillis: Long) = false
            override fun isCacheStale(repo: GuideReferenceRepo, maxAgeMillis: Long) =
                repo == GuideReferenceRepo.KHANH
            override suspend fun syncFromGitHub(force: Boolean) = GuideSyncResult.UpToDate(yokoffingGuide)
            override suspend fun syncFromGitHub(repo: GuideReferenceRepo, force: Boolean): GuideSyncResult {
                syncedRepos += repo
                return GuideSyncResult.Updated(loadInitialGuide(repo))
            }
        }

        val vm = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            guideRepository = guideRepo,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        assertEquals(GuideReferenceRepo.YOKOFFING, vm.uiState.value.selectedGuideRepo)
        assertEquals(GuideReferenceRepo.YOKOFFING, vm.uiState.value.yokoffingGuide.repo)

        vm.setGuideReferenceRepo(GuideReferenceRepo.KHANH)
        advanceUntilIdle()

        assertEquals(GuideReferenceRepo.KHANH, vm.uiState.value.selectedGuideRepo)
        assertEquals(GuideReferenceRepo.KHANH, vm.uiState.value.yokoffingGuide.repo)
        assertEquals(GuideReferenceRepo.KHANH.id, prefs.selectedGuideRepoId)
        assertEquals(listOf(GuideReferenceRepo.KHANH), syncedRepos)

        val previousSecurity = vm.uiState.value.security
        vm.selectProtectionReference(null)
        assertTrue(vm.uiState.value.isCustomProtection)
        assertTrue(prefs.isCustomProtection)
        assertEquals(previousSecurity, vm.uiState.value.security)
        assertEquals(GuideReferenceRepo.KHANH, vm.uiState.value.selectedGuideRepo)

        vm.setGuideReferenceRepo(GuideReferenceRepo.KHANH)
        assertFalse(vm.uiState.value.isCustomProtection)
        assertFalse(prefs.isCustomProtection)
        assertEquals(listOf(GuideReferenceRepo.KHANH), syncedRepos)

        vm.dispose()
    }

    @Test
    fun `applyHealthFix removes multiple denylist domains in batch with single summary snackbar`() = runTest {
        val repo = FakeRepository().apply {
            initialDenylist = listOf(
                DomainRule("a.com", active = true),
                DomainRule("b.com", active = true),
            )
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

        val events = mutableListOf<UiEvent>()
        val job = launch { vm.events.collect { events.add(it) } }

        vm.applyHealthFix(
            id.ridhozahrann.nextdns.data.model.HealthFixAction.RemoveFromDenylist(listOf("a.com", "b.com")),
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.denylist.isEmpty())
        assertEquals(listOf(DomainListType.DENYLIST to "a.com", DomainListType.DENYLIST to "b.com"), repo.deletedDomains)
        assertEquals(1, events.count { it is UiEvent.ShowSnackbar })

        job.cancel()
        vm.dispose()
    }

    @Test
    fun `applyFullYokoffingGuide with cleanExtraDomainLists matches khanh guide and Undo restores deleted rules`() = runTest {
        val repo = FakeRepository().apply {
            initialPrivacy = PrivacyConfig(activeBlocklistIds = setOf("adguard-dns-filter", "nextdns-recommended"))
            initialSettings = SettingsConfig(logLocation = "us", logRetention = 2592000)
            initialDenylist = listOf(
                DomainRule("ads.old.com", active = true),
                DomainRule("paused.old.com", active = false),
            )
            initialAllowlist = listOf(
                DomainRule("nextdns.io", active = true),
                DomainRule("extra.allowed.com", active = true),
            )
        }
        val khanhGuide = id.ridhozahrann.nextdns.data.guide.KhanhMarkdownParser.parse(
            """
            <h2>2. Privacy</h2>
            ### Blocklists
            | Blocklist | Status | Rationale |
            | :--- | :---: | :--- |
            | **OISD** + **HaGeZi - Multi NORMAL** | <code>🟢&nbsp;Active</code> | Balanced |
            | **NextDNS Ads & Trackers Blocklist**<br>**AdGuard DNS Filter** | <code>🚫&nbsp;Omitted</code> | Overlap |
            <h2>3. Parental Control, Denylist & Allowlist</h2>
            ### Parental Control
            | Setting | State | Rationale |
            | :--- | :---: | :--- |
            | **Categories** | <code>🟡&nbsp;Split</code> | • **Home:** <code>Gambling</code><br>• **Office:** <code>Porn</code> • <code>Gambling</code> • <code>Dating</code> • <code>Piracy</code> |
            ### Denylist & Allowlist
            | Setting | State | Rationale |
            | :--- | :---: | :--- |
            | **Denylist** | <code>⚪&nbsp;Empty</code> | Empty |
            | **Allowlist**<br>↳&nbsp;<code>nextdns.io</code> | <code>✅&nbsp;Allowed</code> | Failsafe |
            <h2>4. Settings & Performance</h2>
            ### Logs & Block Page
            | Setting | State | Rationale |
            | :--- | :---: | :--- |
            | **Enable Logs** | <code>🟢&nbsp;ON</code> | `Log client IP addresses`: `ON` • `Log domains`: `ON` • `Retention`: `1 week` |
            | **Storage Location** | <code>Switzerland</code> | CH |
            """.trimIndent(),
        )
        val guideRepo = object : YokoffingGuideRepository {
            override fun loadInitialGuide() = khanhGuide
            override fun loadInitialGuide(repo: GuideReferenceRepo) = khanhGuide
            override fun isCacheStale(maxAgeMillis: Long) = false
            override suspend fun syncFromGitHub(force: Boolean) = GuideSyncResult.UpToDate(khanhGuide)
        }

        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            guideRepository = guideRepo,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        val snackbars = mutableListOf<UiEvent.ShowSnackbar>()
        val collectJob = launch {
            vm.events.collect { if (it is UiEvent.ShowSnackbar) snackbars += it }
        }
        advanceUntilIdle()

        vm.applyFullYokoffingGuide(
            tier = YokoffingTier.SET_AND_FORGET,
            includeTlds = false,
            includeEssentialAllowlist = true,
            cleanExtraDomainLists = true,
        )
        advanceUntilIdle()

        // Lists cleaned to match khanh0209q: Denylist empty, Allowlist only nextdns.io
        assertTrue(vm.uiState.value.denylist.isEmpty())
        assertEquals(listOf("nextdns.io"), vm.uiState.value.allowlist.map { it.id })
        // Omitted AdGuard + default blocklist removed; Normal + OISD enabled
        assertEquals(setOf("hagezi-multi-normal", "oisd"), vm.uiState.value.privacy.activeBlocklistIds)
        // Log location & 1-week retention & gambling parental category applied
        assertEquals("ch", vm.uiState.value.settings.logLocation)
        assertEquals(604800, vm.uiState.value.settings.logRetention)
        assertEquals(true, vm.uiState.value.parentalControl.categories["gambling"])
        assertTrue(("gambling" to true) in repo.parentalCategoryUpdates)

        // Trigger Undo and verify everything (including paused Denylist rule) is restored
        val undoAction = snackbars.last().onAction
        assertTrue(undoAction != null)
        undoAction!!.invoke()
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.denylist.size)
        assertEquals(listOf("nextdns.io", "extra.allowed.com"), vm.uiState.value.allowlist.map { it.id })
        assertEquals(2592000, vm.uiState.value.settings.logRetention)
        assertTrue((DomainListType.DENYLIST to "paused.old.com") in repo.addedDomains)
        assertTrue(Triple(DomainListType.DENYLIST, "paused.old.com", false) in repo.patchedDomainActives)
        assertTrue(("gambling" to false) in repo.parentalCategoryUpdates)

        collectJob.cancel()
        vm.dispose()
    }

    @Test
    fun `viewer role blocks all mutations without calling repository`() = runTest(testDispatcher) {
        val repo = FakeRepository().apply {
            profiles = listOf(
                NextDnsProfile(
                    id = "prof_view",
                    name = "Read Only",
                    role = id.ridhozahrann.nextdns.data.model.ProfileRole.VIEWER,
                ),
            )
            initialDenylist = listOf(DomainRule("blocked.com", active = true))
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            guideRepository = id.ridhozahrann.nextdns.data.guide.StaticYokoffingGuideRepository(),
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        val snackbars = mutableListOf<UiEvent.ShowSnackbar>()
        val collectJob = launch {
            vm.events.collect { if (it is UiEvent.ShowSnackbar) snackbars += it }
        }
        advanceUntilIdle()

        vm.toggleSectionBoolean("security", "threatIntelligenceFeeds", false, "Threat Intelligence")
        vm.applySafePreset()
        vm.applyFullYokoffingGuide(YokoffingTier.SET_AND_FORGET, includeTlds = true, includeEssentialAllowlist = true)
        vm.addDomain(DomainListType.DENYLIST, "evil.com")
        vm.deleteDomain(DomainListType.DENYLIST, "blocked.com")
        vm.updateLogLocation("ch")
        advanceUntilIdle()

        assertTrue(repo.securityPatches.isEmpty())
        assertTrue(repo.addedDomains.isEmpty())
        assertTrue(repo.deletedDomains.isEmpty())
        assertTrue(repo.logMetadataPatches.isEmpty())
        assertTrue(repo.tldUpdates.isEmpty())
        assertTrue(snackbars.isNotEmpty())

        collectJob.cancel()
        vm.dispose()
    }

    @Test
    fun `applyFullYokoffingGuide with cleanGuideExtras disables native trackers and parental services with Undo`() = runTest(testDispatcher) {
        val repo = FakeRepository().apply {
            initialPrivacy = PrivacyConfig(activeNativeIds = setOf("apple", "windows"))
            initialParentalControl = ParentalControlConfig(services = mapOf("tiktok" to true, "roblox" to false))
        }
        val khanhGuide = id.ridhozahrann.nextdns.data.guide.KhanhMarkdownParser.parse(
            """
            <h2>2. Privacy</h2>
            | Setting | State | Rationale |
            | :--- | :---: | :--- |
            | **Native Tracking** | <code>⚪&nbsp;Empty</code> | None |
            <h2>3. Parental Control, Denylist & Allowlist</h2>
            ### Parental Control
            | Setting | State | Rationale |
            | :--- | :---: | :--- |
            | **Websites, Apps & Games** | <code>⚪&nbsp;Empty</code> | None |
            """.trimIndent(),
        )
        val guideRepo = object : YokoffingGuideRepository {
            override fun loadInitialGuide() = khanhGuide
            override fun loadInitialGuide(repo: GuideReferenceRepo) = khanhGuide
            override fun isCacheStale(maxAgeMillis: Long) = false
            override suspend fun syncFromGitHub(force: Boolean) = GuideSyncResult.UpToDate(khanhGuide)
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            guideRepository = guideRepo,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        val snackbars = mutableListOf<UiEvent.ShowSnackbar>()
        val collectJob = launch {
            vm.events.collect { if (it is UiEvent.ShowSnackbar) snackbars += it }
        }
        advanceUntilIdle()

        vm.applyFullYokoffingGuide(
            tier = YokoffingTier.SET_AND_FORGET,
            includeTlds = false,
            includeEssentialAllowlist = false,
            cleanExtraDomainLists = false,
            cleanGuideExtras = true,
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.privacy.activeNativeIds.isEmpty())
        assertEquals(null, vm.uiState.value.parentalControl.services["tiktok"])
        assertTrue(("apple" to false) in repo.nativeTrackerUpdates)
        assertTrue(("windows" to false) in repo.nativeTrackerUpdates)
        assertTrue(("tiktok" to false) in repo.parentalServiceUpdates)

        val undoAction = snackbars.last().onAction
        assertTrue(undoAction != null)
        undoAction!!.invoke()
        advanceUntilIdle()

        assertEquals(setOf("apple", "windows"), vm.uiState.value.privacy.activeNativeIds)
        assertEquals(true, vm.uiState.value.parentalControl.services["tiktok"])
        assertTrue(("apple" to true) in repo.nativeTrackerUpdates)
        assertTrue(("tiktok" to true) in repo.parentalServiceUpdates)

        collectJob.cancel()
        vm.dispose()
    }

    @Test
    fun `selectProfile defers expanded analytics until Logs is opened`() = runTest(testDispatcher) {
        val prof2 = NextDnsProfile(id = "prof2", name = "Kantor")
        val repo = FakeRepository().apply {
            profiles = listOf(
                NextDnsProfile(id = "prof1", name = "Rumah"),
                prof2,
            )
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            guideRepository = id.ridhozahrann.nextdns.data.guide.StaticYokoffingGuideRepository(),
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.toggleDetailedAnalyticsExpanded()
        advanceUntilIdle()
        val callsBeforeSwitch = repo.detailedAnalyticsCalls.size
        assertTrue(callsBeforeSwitch >= 1)

        vm.selectProfile(prof2)
        advanceUntilIdle()
        assertEquals("prof2", vm.uiState.value.activeProfile?.id)
        assertEquals(callsBeforeSwitch, repo.detailedAnalyticsCalls.size)

        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertTrue(repo.detailedAnalyticsCalls.size > callsBeforeSwitch)

        vm.dispose()
    }

    @Test
    fun `non-owner cannot rename profile (B5) and leaving sole shared profile is allowed (B6)`() = runTest {
        val sharedProfile = NextDnsProfile(id = "shared1", name = "Family Shared", role = ProfileRole.EDITOR)
        val repo = FakeRepository().apply {
            profiles = listOf(sharedProfile)
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 50L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()

        var renameError: String? = null
        vm.renameProfile(sharedProfile, "Hacked Name", onError = { renameError = it })
        advanceUntilIdle()
        assertTrue(repo.renamedProfiles.isEmpty())
        assertTrue(!renameError.isNullOrBlank())

        vm.deleteProfile(sharedProfile)
        advanceUntilIdle()
        assertEquals(listOf("shared1"), repo.deletedProfileIds)
        assertEquals(AuthStage.NO_PROFILES, vm.uiState.value.authStage)
        assertTrue(vm.uiState.value.profiles.isEmpty())

        // User can immediately create a new profile from NO_PROFILES without re-entering API key
        vm.createProfile("Fresh Profile")
        advanceUntilIdle()
        assertEquals(AuthStage.AUTHENTICATED, vm.uiState.value.authStage)
        assertEquals("Fresh Profile", vm.uiState.value.activeProfile?.name)

        vm.dispose()
    }

    @Test
    fun `applyFullYokoffingGuide saves rollback snapshot and rollbackToSnapshot restores prior config`() = runTest {
        val repo = FakeRepository().apply {
            initialPrivacy = PrivacyConfig(
                boolToggles = mapOf("disguisedTrackers" to true, "allowAffiliate" to false),
                activeBlocklistIds = setOf("nextdns-recommended"),
            )
            initialDenylist = listOf(DomainRule("custom.tracker.test", active = true))
        }
        val guideData = YokoffingGuideData(
            toggles = listOf(
                YokoffingToggleItem(
                    id = "disguised",
                    section = "privacy",
                    apiKey = "disguisedTrackers",
                    heading = "Disguised",
                    title = "Disguised",
                    recommended = false,
                    rationale = "",
                ),
            ),
        )
        val guideRepo = object : YokoffingGuideRepository {
            override fun loadInitialGuide() = guideData
            override fun isCacheStale(maxAgeMillis: Long) = false
            override suspend fun syncFromGitHub(force: Boolean) = GuideSyncResult.UpToDate(guideData)
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            guideRepository = guideRepo,
            debounceMillis = 50L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        vm.applyFullYokoffingGuide(
            tier = YokoffingTier.SET_AND_FORGET,
            includeTlds = false,
            includeEssentialAllowlist = false,
            cleanExtraDomainLists = true,
            cleanGuideExtras = false,
        )
        advanceUntilIdle()

        assertFalse(vm.uiState.value.privacy.valueFor("disguisedTrackers"))
        assertTrue(vm.uiState.value.denylist.isEmpty())
        assertEquals(1, vm.uiState.value.profileSnapshots.size)

        val snapId = vm.uiState.value.profileSnapshots.first().id
        val diff = vm.previewSnapshotDiff(snapId)
        assertTrue((diff?.totalChanges ?: 0) > 0)

        vm.rollbackToSnapshot(snapId)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.privacy.valueFor("disguisedTrackers"))
        assertEquals(listOf(DomainRule("custom.tracker.test", active = true)), vm.uiState.value.denylist)
        assertTrue("nextdns-recommended" in vm.uiState.value.privacy.activeBlocklistIds)

        vm.dispose()
    }

    @Test
    fun `export and importProfileBackup restores selected sections and blocks Viewer from import or deleteSnapshot`() = runTest {
        val repo = FakeRepository().apply {
            initialPrivacy = PrivacyConfig(activeBlocklistIds = setOf("hagezi-multi-normal"))
            initialSettings = SettingsConfig(logRetention = 86400, logLocation = "ch")
            initialDenylist = listOf(DomainRule("bad.test", active = true))
        }
        val prefs = InMemoryPreferencesStore()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 50L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        val exportedJson = vm.exportActiveProfileBackupJson()!!

        // Mutate profile state, then selectively restore ONLY settings (leaving denylist untouched)
        vm.addDomain(DomainListType.DENYLIST, "extra.test")
        vm.updateLogLocation("eu")
        advanceUntilIdle()
        assertEquals("eu", vm.uiState.value.settings.logLocation)

        vm.importProfileBackup(exportedJson, selectedSections = setOf("settings"))
        advanceUntilIdle()
        assertEquals("ch", vm.uiState.value.settings.logLocation)
        assertTrue(vm.uiState.value.denylist.any { it.id == "extra.test" })
        assertTrue(vm.uiState.value.profileSnapshots.isNotEmpty())

        // Restore full backup including denylist
        vm.importProfileBackup(exportedJson)
        advanceUntilIdle()
        assertEquals(listOf(DomainRule("bad.test", active = true)), vm.uiState.value.denylist)

        // Viewer role cannot import backup or delete local snapshots
        val viewerProfile = NextDnsProfile(id = "prof1", name = "Viewer", role = ProfileRole.VIEWER)
        val snapBefore = vm.uiState.value.profileSnapshots
        repo.profiles = listOf(viewerProfile)
        val vmViewer = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 50L,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        var viewerErr: String? = null
        vmViewer.importProfileBackup(exportedJson, onError = { viewerErr = it })
        advanceUntilIdle()
        assertTrue(!viewerErr.isNullOrBlank())

        vmViewer.deleteSnapshot(snapBefore.first().id)
        advanceUntilIdle()
        assertEquals(snapBefore.size, vmViewer.uiState.value.profileSnapshots.size)

        vm.dispose()
        vmViewer.dispose()
    }

    @Test
    fun `restoreSession surfaces clear authError when keystore reports corruption or transient failure`() = runTest {
        val corruptedStore = object : ApiKeyStore {
            override suspend fun readApiKey(): String? = null
            override suspend fun readApiKeyDetailed(): ApiKeyReadResult = ApiKeyReadResult.CorruptedOrReset
            override suspend fun writeApiKey(apiKey: String) {}
            override suspend fun deleteApiKey() {}
        }
        val vmCorrupted = MainViewModel(
            repository = FakeRepository(),
            keyStore = corruptedStore,
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        assertEquals(AuthStage.UNAUTHENTICATED, vmCorrupted.uiState.value.authStage)
        assertTrue(!vmCorrupted.uiState.value.authError.isNullOrBlank())
        vmCorrupted.dispose()

        val transientStore = object : ApiKeyStore {
            override suspend fun readApiKey(): String? = null
            override suspend fun readApiKeyDetailed(): ApiKeyReadResult = ApiKeyReadResult.TransientError
            override suspend fun writeApiKey(apiKey: String) {}
            override suspend fun deleteApiKey() {}
        }
        val vmTransient = MainViewModel(
            repository = FakeRepository(),
            keyStore = transientStore,
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        assertEquals(AuthStage.CONNECTION_ERROR, vmTransient.uiState.value.authStage)
        assertTrue(!vmTransient.uiState.value.authError.isNullOrBlank())
        vmTransient.dispose()
    }

    @Test
    fun `checkDnsConnection captures Android Private DNS inspector state alongside test endpoint`() = runTest {
        val repo = FakeRepository()
        val inspector = object : PrivateDnsInspector {
            override fun inspect() = AndroidPrivateDnsStatus(
                isSupported = true,
                isPrivateDnsActive = true,
                serverHostname = "Pixel--9-other99.dns.nextdns.io",
            )
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            privateDnsInspector = inspector,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        vm.checkDnsConnection()
        advanceUntilIdle()

        val androidDns = vm.uiState.value.androidPrivateDns!!
        assertEquals("other99", androidDns.extractedProfileId)
        assertTrue(androidDns.isDifferentNextDnsProfile("prof1"))
        vm.dispose()
    }

    @Test
    fun `loadMoreLogs deduplicates overlapping entries and surfaces inline retry error on failure`() = runTest {
        val e1 = DnsLogEntry(timestamp = "2026-12-03T10:00:00Z", domain = "a.example.com", status = "blocked")
        val e2 = DnsLogEntry(timestamp = "2026-12-03T09:59:00Z", domain = "b.example.com", status = "default")
        val e3 = DnsLogEntry(timestamp = "2026-12-03T09:58:00Z", domain = "c.example.com", status = "default")
        var failCursor: String? = null
        val repo = object : FakeRepository() {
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
                if (cursor != null && cursor == failCursor) {
                    throw NextDnsException.fromResponse(503, null)
                }
                return when (cursor) {
                    null -> LogsPage(entries = listOf(e1, e2), nextCursor = "cur_2")
                    "cur_2" -> LogsPage(entries = listOf(e2, e3), nextCursor = "cur_3")
                    else -> LogsPage(entries = emptyList(), nextCursor = null)
                }
            }
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.logs.size)

        vm.loadMoreLogs()
        advanceUntilIdle()
        // e2 was duplicated across pages and must be deduplicated
        assertEquals(listOf("a.example.com", "b.example.com", "c.example.com"), vm.uiState.value.logs.map { it.domain })
        assertEquals("cur_3", vm.uiState.value.nextCursor)

        // Next page fails -> logsLoadMoreError is populated while nextCursor stays retryable
        failCursor = "cur_3"
        vm.loadMoreLogs()
        advanceUntilIdle()
        assertTrue(!vm.uiState.value.logsLoadMoreError.isNullOrBlank())
        assertEquals("cur_3", vm.uiState.value.nextCursor)

        vm.dispose()
    }

    @Test
    fun `logs load on demand reuse empty pages and avoid redundant summary requests`() = runTest {
        var now = 1_700_000_000_000L
        val logProfiles = mutableListOf<String>()
        val summaryDevices = mutableListOf<String?>()
        val repo = object : FakeRepository() {
            override suspend fun getLogs(
                apiKey: String, profileId: String, status: String?, search: String?, device: String?,
                cursor: String?, limit: Int, locale: String?,
            ): LogsPage {
                logProfiles += profileId
                return LogsPage(emptyList(), null)
            }

            override suspend fun getAnalyticsSummary(
                apiKey: String, profileId: String, from: String?, device: String?, locale: String?,
            ): AnalyticsStatusSummary {
                summaryDevices += device
                return AnalyticsStatusSummary(totalQueries = if (device == null) 100L else 20L)
            }
        }.apply {
            profiles = listOf(NextDnsProfile("prof1", "Home"), NextDnsProfile("prof2", "Work"))
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
            clockMillis = { now },
        )
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasLoadedProfileData)
        assertEquals(emptyList<String>(), logProfiles)
        assertEquals(listOf<String?>(null), summaryDevices)

        vm.refreshProfileConfig()
        advanceUntilIdle()
        assertTrue(logProfiles.isEmpty())
        assertEquals(1, summaryDevices.size)

        vm.ensureLogsLoaded()
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertEquals(listOf("prof1"), logProfiles)
        assertEquals(now, vm.uiState.value.lastLogsLoadedAtMillis)
        assertEquals(1, summaryDevices.size)

        vm.openTroubleshooterLogs("media.example.com", "phone", "Phone")
        advanceUntilIdle()
        assertEquals(2, logProfiles.size)
        assertEquals(1, summaryDevices.size)

        vm.updateLogSearchQuery("")
        advanceUntilIdle()
        assertEquals(listOf(null, "phone"), summaryDevices)
        assertEquals(100L, vm.uiState.value.analytics.totalQueries)
        assertEquals(20L, vm.uiState.value.deviceAnalytics?.totalQueries)
        vm.setLogStatusFilter(LogStatusFilter.ALL)
        vm.reloadLogs(silent = true)
        advanceUntilIdle()
        assertEquals(2, summaryDevices.size)

        val beforeSwitch = logProfiles.size
        vm.selectProfile(repo.profiles[1])
        advanceUntilIdle()
        assertEquals(beforeSwitch, logProfiles.size)
        assertNull(vm.uiState.value.lastLogsLoadedAtMillis)
        assertNull(vm.uiState.value.deviceAnalytics)
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertEquals("prof2", logProfiles.last())

        now += 60_000L
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertEquals(beforeSwitch + 2, logProfiles.size)

        val beforeRetention = logProfiles.size
        vm.updateLogRetention(604800)
        advanceUntilIdle()
        assertEquals(beforeRetention, logProfiles.size)
        assertNull(vm.uiState.value.lastLogsLoadedAtMillis)
        assertNull(vm.uiState.value.analyticsLoadedAtMillis)
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertEquals(beforeRetention + 1, logProfiles.size)
        vm.dispose()
    }

    @Test
    fun `disabled logging pauses live refresh while manual refresh can load history`() = runTest {
        var logRequests = 0
        val repo = object : FakeRepository() {
            override suspend fun getLogs(
                apiKey: String, profileId: String, status: String?, search: String?, device: String?,
                cursor: String?, limit: Int, locale: String?,
            ): LogsPage {
                logRequests++
                return super.getLogs(apiKey, profileId, status, search, device, cursor, limit, locale)
            }
        }.apply {
            initialSettings = SettingsConfig(boolToggles = mapOf("logs.enabled" to false))
        }
        val vm = MainViewModel(repo, InMemoryApiKeyStore("valid-key"), InMemoryPreferencesStore(),
            FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()

        vm.reloadLogs(silent = true)
        advanceUntilIdle()
        assertEquals(0, logRequests)

        vm.reloadLogs()
        advanceUntilIdle()
        assertEquals(1, logRequests)

        vm.toggleSectionBoolean("settings", "logs.enabled", true)
        advanceUntilIdle()
        vm.reloadLogs(silent = true)
        advanceUntilIdle()
        assertEquals(2, logRequests)
        vm.dispose()
    }

    @Test
    fun `logs retain distinct query types and clients while deduplicating exact overlaps`() = runTest {
        val original = DnsLogEntry("media.example", "allowed", "2026-12-01T00:00:00Z",
            clientIp = "192.0.2.1", queryType = "A")
        val ipv6Query = original.copy(queryType = "AAAA")
        val otherClient = original.copy(clientIp = "192.0.2.2")
        val repo = object : FakeRepository() {
            override suspend fun getLogs(
                apiKey: String, profileId: String, status: String?, search: String?, device: String?,
                cursor: String?, limit: Int, locale: String?,
            ): LogsPage = if (cursor == null) {
                LogsPage(listOf(original, ipv6Query), "next")
            } else {
                LogsPage(listOf(ipv6Query, otherClient), null)
            }
        }
        val vm = MainViewModel(repo, InMemoryApiKeyStore("valid-key"), InMemoryPreferencesStore(),
            FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        vm.loadMoreLogs()
        advanceUntilIdle()
        assertEquals(listOf(original, ipv6Query, otherClient), vm.uiState.value.logs)
        vm.dispose()
    }

    @Test
    fun `final oversized log page reports cap even when server has no further cursor`() = runTest {
        val firstPage = List(MainViewModel.MAX_LOADED_LOGS - 1) {
            DnsLogEntry("domain$it.example", "allowed", null)
        }
        val lastPage = listOf(DnsLogEntry("final1.example", "allowed", null),
            DnsLogEntry("final2.example", "allowed", null))
        val repo = object : FakeRepository() {
            override suspend fun getLogs(
                apiKey: String, profileId: String, status: String?, search: String?, device: String?,
                cursor: String?, limit: Int, locale: String?,
            ): LogsPage = if (cursor == null) LogsPage(firstPage, "next") else LogsPage(lastPage, null)
        }
        val vm = MainViewModel(repo, InMemoryApiKeyStore("valid-key"), InMemoryPreferencesStore(),
            FeatureCatalog.EMPTY, dispatcher = testDispatcher)
        advanceUntilIdle()
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        vm.loadMoreLogs()
        advanceUntilIdle()
        assertEquals(MainViewModel.MAX_LOADED_LOGS, vm.uiState.value.logs.size)
        assertTrue(vm.uiState.value.logsCapReached)
        assertNull(vm.uiState.value.nextCursor)
        vm.dispose()
    }

    @Test
    fun `slow Home summary cannot delay logs and old profile results cannot overwrite new data`() = runTest {
        val slowSummary = CompletableDeferred<AnalyticsStatusSummary>()
        val lateLogs = CompletableDeferred<LogsPage>()
        val oldEntry = DnsLogEntry("old.example", "blocked", null)
        val newEntry = DnsLogEntry("new.example", "allowed", null)
        var oldLogRequests = 0
        val repo = object : FakeRepository() {
            override suspend fun getAnalyticsSummary(
                apiKey: String, profileId: String, from: String?, device: String?, locale: String?,
            ): AnalyticsStatusSummary =
                if (profileId == "prof1") slowSummary.await() else AnalyticsStatusSummary(totalQueries = 42L)

            override suspend fun getLogs(
                apiKey: String, profileId: String, status: String?, search: String?, device: String?,
                cursor: String?, limit: Int, locale: String?,
            ): LogsPage = when {
                profileId == "prof2" -> LogsPage(listOf(newEntry), null)
                ++oldLogRequests == 1 -> LogsPage(listOf(oldEntry), null)
                else -> lateLogs.await()
            }
        }.apply {
            profiles = listOf(NextDnsProfile("prof1", "Home"), NextDnsProfile("prof2", "Work"))
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasLoadedProfileData)
        assertTrue(vm.uiState.value.isLoadingHomeAnalytics)
        assertEquals(0, oldLogRequests)

        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertEquals(listOf(oldEntry), vm.uiState.value.logs)
        assertTrue(vm.uiState.value.isLoadingHomeAnalytics)

        vm.reloadLogs()
        runCurrent()
        assertTrue(vm.uiState.value.isLoadingLogs)
        vm.selectProfile(repo.profiles[1])
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isLoadingLogs)
        assertNull(vm.uiState.value.lastLogsLoadedAtMillis)
        slowSummary.complete(AnalyticsStatusSummary(totalQueries = 999L))
        lateLogs.complete(LogsPage(listOf(oldEntry), null))
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertEquals(listOf(newEntry), vm.uiState.value.logs)
        assertEquals(42L, vm.uiState.value.analytics.totalQueries)
        vm.dispose()
    }

    @Test
    fun `live log refresh lets pagination finish and preserves contiguous history`() = runTest {
        val newest = DnsLogEntry(timestamp = "2026-12-03T10:01:00Z", domain = "new.example", status = "blocked")
        val first = DnsLogEntry(timestamp = "2026-12-03T10:00:00Z", domain = "first.example", status = "default")
        val older = DnsLogEntry(timestamp = "2026-12-03T09:59:00Z", domain = "older.example", status = "default")
        val olderPage = CompletableDeferred<LogsPage>()
        var firstPageRequests = 0
        val repo = object : FakeRepository() {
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
                return when {
                    cursor == "older" -> olderPage.await()
                    cursor != null -> error("Unexpected cursor: $cursor")
                    ++firstPageRequests == 1 -> LogsPage(listOf(first), "older")
                    else -> LogsPage(listOf(newest, first), "older")
                }
            }
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.ensureLogsLoaded()
        advanceUntilIdle()
        vm.loadMoreLogs()
        runCurrent()
        vm.reloadLogs(silent = true)
        runCurrent()
        assertEquals(1, firstPageRequests)
        assertTrue(vm.uiState.value.isLoadingMoreLogs)

        olderPage.complete(LogsPage(listOf(older), "oldest"))
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isLoadingMoreLogs)
        assertEquals(listOf(first, older), vm.uiState.value.logs)

        vm.reloadLogs(silent = true)
        advanceUntilIdle()
        assertEquals(2, firstPageRequests)
        assertEquals(listOf(newest, first, older), vm.uiState.value.logs)
        assertEquals("oldest", vm.uiState.value.nextCursor)
        vm.dispose()
    }

    @Test
    fun `failed filter request clears old results and retry reloads the selected filter`() = runTest {
        val original = DnsLogEntry(timestamp = "2026-12-03T10:00:00Z", domain = "original.example", status = "default")
        val blocked = DnsLogEntry(timestamp = "2026-12-03T09:59:00Z", domain = "blocked.example", status = "blocked")
        val previousProfilePage = CompletableDeferred<LogsPage>()
        var allLogsRequests = 0
        var shouldFail = true
        val repo = object : FakeRepository() {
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
                if (status != LogStatusFilter.BLOCKED.apiValue) {
                    return if (++allLogsRequests == 1) LogsPage(listOf(original), "unfiltered") else previousProfilePage.await()
                }
                if (shouldFail) throw NextDnsException.fromResponse(503, null)
                return LogsPage(listOf(blocked), "filtered")
            }
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        vm.ensureLogsLoaded()
        advanceUntilIdle()
        assertEquals(listOf(original), vm.uiState.value.logs)

        vm.reloadLogs()
        runCurrent()
        vm.setLogStatusFilter(LogStatusFilter.BLOCKED)
        assertTrue(vm.uiState.value.logs.isEmpty())
        assertNull(vm.uiState.value.nextCursor)
        runCurrent()
        previousProfilePage.complete(LogsPage(listOf(original), "unfiltered"))
        advanceUntilIdle()
        assertEquals(LogStatusFilter.BLOCKED, vm.uiState.value.logStatusFilter)
        assertTrue(vm.uiState.value.logs.isEmpty())
        assertNull(vm.uiState.value.nextCursor)
        assertFalse(vm.uiState.value.isLoadingLogs)
        assertFalse(vm.uiState.value.logsLoadError.isNullOrBlank())

        shouldFail = false
        vm.reloadLogs()
        advanceUntilIdle()
        assertEquals(listOf(blocked), vm.uiState.value.logs)
        assertEquals("filtered", vm.uiState.value.nextCursor)
        assertNull(vm.uiState.value.logsLoadError)
        vm.dispose()
    }

    @Test
    fun `importProfileBackup surfaces actionable Retry snackbar on mid-batch 429 rate limit`() = runTest {
        var shouldFailSecondDomain = true
        val addedDomains = mutableListOf<String>()
        val repo = object : FakeRepository() {
            override suspend fun addDomain(
                apiKey: String,
                profileId: String,
                type: DomainListType,
                domain: String,
            ) {
                if (domain == "second.test" && shouldFailSecondDomain) {
                    throw NextDnsException.fromResponse(429, null, retryAfterSeconds = 30L)
                }
                addedDomains.add(domain)
                initialDenylist = (initialDenylist + DomainRule(domain, active = true)).distinctBy { it.id }
            }
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        val events = mutableListOf<UiEvent>()
        val job = launch { vm.events.collect { events.add(it) } }
        advanceUntilIdle()

        val backupJson = """
            {
              "version": 1,
              "denylist": [
                {"id": "first.test", "active": true},
                {"id": "second.test", "active": true}
              ]
            }
        """.trimIndent()

        vm.importProfileBackup(backupJson)
        advanceUntilIdle()

        assertEquals(listOf("first.test"), addedDomains)
        val retryEvent = events.filterIsInstance<UiEvent.ShowSnackbar>().lastOrNull { it.onAction != null }
        assertTrue(retryEvent != null)

        // Invoking the Retry action completes only the remaining failed domain
        shouldFailSecondDomain = false
        retryEvent!!.onAction!!.invoke()
        advanceUntilIdle()
        assertEquals(listOf("first.test", "second.test"), addedDomains)

        job.cancel()
        vm.dispose()
    }

    @Test
    fun `switching profile cancels in-flight profile mutation jobs for previous profile`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(
                NextDnsProfile(id = "prof1", name = "Rumah"),
                NextDnsProfile(id = "prof2", name = "Kantor"),
            )
            tldDelayMs = 200L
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
        vm.applyTldPack(listOf("autos", "best", "zip"), blockAll = true)
        advanceTimeBy(100L) // before first 200ms TLD finishes
        assertEquals(0, repo.tldUpdates.size)

        vm.selectProfile(NextDnsProfile(id = "prof2", name = "Kantor"))
        advanceUntilIdle()

        assertEquals("prof2", vm.uiState.value.activeProfile?.id)
        assertTrue(repo.tldUpdates.isEmpty())
        vm.dispose()
    }

    @Test
    fun `log filters do not trigger redundant detailed analytics fetches`() = runTest {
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

        vm.toggleDetailedAnalyticsExpanded()
        advanceUntilIdle()
        assertEquals(1, repo.detailedAnalyticsCalls.size)

        vm.updateLogSearchQuery("example.com")
        advanceTimeBy(150L)
        advanceUntilIdle()
        vm.setLogStatusFilter(id.ridhozahrann.nextdns.data.model.LogStatusFilter.BLOCKED)
        advanceUntilIdle()
        assertEquals(1, repo.detailedAnalyticsCalls.size)

        vm.setLogDeviceFilter("dev1", "Pixel 9")
        advanceUntilIdle()
        assertEquals(1, repo.detailedAnalyticsCalls.size)

        vm.reloadLogs(refreshDetailedAnalytics = true)
        advanceUntilIdle()
        assertEquals(1, repo.detailedAnalyticsCalls.size)

        vm.updateLogSearchQuery("")
        advanceUntilIdle()
        assertEquals(2, repo.detailedAnalyticsCalls.size)

        vm.reloadLogs(refreshDetailedAnalytics = true)
        advanceUntilIdle()
        assertEquals(3, repo.detailedAnalyticsCalls.size)

        vm.dispose()
    }

    @Test
    fun `applyFullYokoffingGuide list cleanup keeps essential nextdns io even if allowlist addition disabled`() = runTest {
        val repo = FakeRepository().apply {
            initialAllowlist = listOf(
                DomainRule("nextdns.io", active = true),
                DomainRule("custom-extra.example", active = true),
            )
            initialDenylist = listOf(
                DomainRule("blocked-extra.example", active = true),
            )
        }
        val guide = id.ridhozahrann.nextdns.data.guide.YokoffingMarkdownParser.parse(
            """
            # Allowlist
            ### NextDNS
            	nextdns.io
            """.trimIndent(),
        )
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            guideRepository = id.ridhozahrann.nextdns.data.guide.StaticYokoffingGuideRepository(guide),
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.applyFullYokoffingGuide(
            tier = YokoffingTier.SET_AND_FORGET,
            includeTlds = false,
            includeEssentialAllowlist = false,
            cleanExtraDomainLists = true,
        )
        advanceUntilIdle()

        assertTrue(vm.uiState.value.allowlist.any { it.id == "nextdns.io" })
        assertFalse(repo.deletedDomains.contains(DomainListType.ALLOWLIST to "nextdns.io"))
        assertTrue(repo.deletedDomains.contains(DomainListType.ALLOWLIST to "custom-extra.example"))
        assertTrue(repo.deletedDomains.contains(DomainListType.DENYLIST to "blocked-extra.example"))
        vm.dispose()
    }

    @Test
    fun `clearAuthError resets authError state`() = runTest {
        val repo = object : FakeRepository() {
            override suspend fun getProfiles(apiKey: String): List<NextDnsProfile> {
                throw NextDnsException(statusCode = 401, userMessage = "Invalid API key")
            }
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore(),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.loginWithApiKey("bad-key-1234567890")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.authError != null)

        vm.clearAuthError()
        assertNull(vm.uiState.value.authError)
        vm.dispose()
    }

    @Test
    fun `applyFullYokoffingGuide handles partial step failure with retry snackbar and completes remaining items on retry`() = runTest {
        var failSecondTld = true
        val repo = object : FakeRepository() {
            override suspend fun setTldBlocked(apiKey: String, profileId: String, tld: String, blocked: Boolean) {
                if (tld == "best" && failSecondTld) {
                    throw NextDnsException(statusCode = 500, userMessage = "Temporary server error")
                }
                super.setTldBlocked(apiKey, profileId, tld, blocked)
                if (blocked) {
                    // Simulate FakeRepository's server state having accepted "autos"
                }
            }
        }
        val guide = id.ridhozahrann.nextdns.data.guide.YokoffingMarkdownParser.parse(
            """
            # Security
            ## Top-Level Domains (TLDs)
            ```
            .autos
            .best
            ```
            """.trimIndent(),
        )
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            guideRepository = id.ridhozahrann.nextdns.data.guide.StaticYokoffingGuideRepository(guide),
            dispatcher = testDispatcher,
        )
        val events = mutableListOf<UiEvent>()
        val job = launch { vm.events.collect { events.add(it) } }
        advanceUntilIdle()

        vm.applyFullYokoffingGuide(
            tier = YokoffingTier.SET_AND_FORGET,
            includeTlds = true,
            includeEssentialAllowlist = false,
        )
        advanceUntilIdle()

        assertEquals(listOf("autos" to true), repo.tldUpdates)
        assertFalse(vm.uiState.value.isApplyingGuidePreset)
        assertNull(vm.uiState.value.applyProgressLabel)
        val retryEvent = events.filterIsInstance<UiEvent.ShowSnackbar>().lastOrNull { it.onAction != null }
        assertTrue(retryEvent != null)

        // Clear failure and retry — remaining TLD ("best") succeeds cleanly
        failSecondTld = false
        retryEvent!!.onAction!!.invoke()
        advanceUntilIdle()
        assertTrue(repo.tldUpdates.any { it == ("best" to true) })

        job.cancel()
        vm.dispose()
    }

    @Test
    fun `addDomain invokes onSuccess on server success and calls onValidationError with rollback on failure`() = runTest {
        var failAddDomain = false
        val repo = object : FakeRepository() {
            override suspend fun addDomain(apiKey: String, profileId: String, type: DomainListType, domain: String) {
                if (failAddDomain) {
                    throw NextDnsException(statusCode = 400, errorCode = "invalid", userMessage = "Domain rejected")
                }
                super.addDomain(apiKey, profileId, type, domain)
            }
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

        var successCount = 0
        val errors = mutableListOf<String>()
        vm.addDomain(
            type = DomainListType.DENYLIST,
            rawDomain = "good.example.com",
            onValidationError = { errors += it },
            onSuccess = { successCount++ },
        )
        advanceUntilIdle()

        assertEquals(1, successCount)
        assertTrue(errors.isEmpty())
        assertTrue(vm.uiState.value.denylist.any { it.id == "good.example.com" })

        failAddDomain = true
        vm.addDomain(
            type = DomainListType.DENYLIST,
            rawDomain = "bad.example.com",
            onValidationError = { errors += it },
            onSuccess = { successCount++ },
        )
        advanceUntilIdle()

        assertEquals(1, successCount)
        assertEquals(1, errors.size)
        assertTrue(errors.first().isNotBlank())
        assertFalse(vm.uiState.value.denylist.any { it.id == "bad.example.com" })

        vm.dispose()
    }

    @Test
    fun `loadDetailedAnalytics preserves previous data and sets detailedAnalyticsError on failure`() = runTest {
        var failDetailedAnalytics = false
        val repo = object : FakeRepository() {
            override suspend fun getDetailedAnalytics(
                apiKey: String,
                profileId: String,
                range: AnalyticsRange,
                device: String?,
                locale: String?,
            ): DetailedAnalytics {
                detailedAnalyticsCalls.add(range)
                if (failDetailedAnalytics) {
                    throw NextDnsException(statusCode = 500, userMessage = "Analytics error")
                }
                return DetailedAnalytics(
                    range = range,
                    topReasons = listOf(AnalyticsMetricItem("oisd", "OISD", 10L)),
                )
            }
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

        vm.toggleDetailedAnalyticsExpanded()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.detailedAnalytics.topReasons.size)
        assertNull(vm.uiState.value.detailedAnalyticsError)

        failDetailedAnalytics = true
        vm.loadDetailedAnalytics()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.detailedAnalytics.topReasons.size)
        assertTrue(vm.uiState.value.detailedAnalyticsError != null)

        failDetailedAnalytics = false
        vm.loadDetailedAnalytics()
        advanceUntilIdle()
        assertNull(vm.uiState.value.detailedAnalyticsError)

        vm.dispose()
    }

    @Test
    fun `updateRecreationTimezone updates optimistically and rolls back on failure`() = runTest {
        var failRecreation = false
        val recreationCalls = mutableListOf<RecreationConfig>()
        val repo = object : FakeRepository() {
            override suspend fun patchRecreation(apiKey: String, profileId: String, recreation: RecreationConfig) {
                if (failRecreation) {
                    throw NextDnsException(statusCode = 500, userMessage = "TZ error")
                }
                recreationCalls += recreation
            }
        }.apply {
            initialParentalControl = ParentalControlConfig(
                recreation = RecreationConfig(
                    timezone = "Asia/Jakarta",
                    times = mapOf("monday" to RecreationWindow("16:00", "20:00")),
                ),
            )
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

        vm.updateRecreationTimezone("UTC")
        advanceUntilIdle()
        assertEquals("UTC", vm.uiState.value.parentalControl.recreation.timezone)
        assertEquals("UTC", recreationCalls.last().timezone)

        val events = mutableListOf<UiEvent>()
        val job = launch { vm.events.collect { events += it } }
        failRecreation = true
        vm.updateRecreationTimezone("America/New_York")
        advanceUntilIdle()

        assertEquals("UTC", vm.uiState.value.parentalControl.recreation.timezone)
        assertTrue(events.any { it is UiEvent.ShowSnackbar })

        job.cancel()
        vm.dispose()
    }

    @Test
    fun `checkForAppUpdates transitions updateCheckState for UpdateAvailable, UpToDate, and Error`() = runTest {
        var nextResult: UpdateCheckResult = UpdateCheckResult.UpToDate("1.8.0")
        val fakeChecker = object : AppUpdateChecker {
            override suspend fun checkLatestRelease(currentVersion: String): UpdateCheckResult = nextResult
        }
        val vm = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            updateChecker = fakeChecker,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        val sampleRelease = AppReleaseInfo(
            tagName = "v1.9.0",
            versionName = "1.9.0",
            releaseName = "v1.9.0",
            htmlUrl = "https://github.com/ridhozahrann/nextdns-configurator/releases/tag/v1.9.0",
            apkDownloadUrl = "https://github.com/ridhozahrann/nextdns-configurator/releases/download/v1.9.0/app-release.apk",
            apkName = "app-release.apk",
            expectedSha256 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            notesPreview = "New release",
            publishedAt = "2026-12-06T00:00:00Z",
        )
        nextResult = UpdateCheckResult.UpdateAvailable(sampleRelease)
        vm.checkForAppUpdates("1.8.0")
        advanceUntilIdle()
        assertEquals(UpdateCheckState.UpdateAvailable(sampleRelease), vm.uiState.value.updateCheckState)

        nextResult = UpdateCheckResult.UpToDate("1.8.0")
        vm.checkForAppUpdates("1.8.0")
        advanceUntilIdle()
        assertEquals(UpdateCheckState.UpToDate("1.8.0"), vm.uiState.value.updateCheckState)

        nextResult = UpdateCheckResult.Failed(messageId = "Gagal", messageEn = "Failed")
        vm.checkForAppUpdates("1.8.0")
        advanceUntilIdle()
        assertEquals(UpdateCheckState.Error(messageId = "Gagal", messageEn = "Failed"), vm.uiState.value.updateCheckState)

        vm.dispose()
    }

    @Test
    fun `setRegionalBlocklistCode persists manual preset, Global, and Auto reset cleanly`() = runTest {
        val prefs = InMemoryPreferencesStore()
        val vm = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        assertNull(vm.uiState.value.regionalBlocklistCode)

        vm.setRegionalBlocklistCode("JP")
        assertEquals("JP", vm.uiState.value.regionalBlocklistCode)
        assertEquals("JP", prefs.regionalBlocklistCode)

        vm.setRegionalBlocklistCode("GLOBAL")
        assertEquals("GLOBAL", vm.uiState.value.regionalBlocklistCode)
        assertEquals("GLOBAL", prefs.regionalBlocklistCode)

        vm.setRegionalBlocklistCode(null)
        assertNull(vm.uiState.value.regionalBlocklistCode)
        assertNull(prefs.regionalBlocklistCode)

        vm.dispose()
    }

    @Test
    fun `addDomainsBulk adds multiple domains, skips active duplicates, and validates invalid entries`() = runTest {
        val repo = FakeRepository().apply {
            initialDenylist = listOf(DomainRule("existing.com", active = true))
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

        var validationErr: String? = null
        var succeeded = false
        vm.addDomainsBulk(
            type = DomainListType.DENYLIST,
            rawInput = "existing.com\n*.ads.one.com\ntracker.two.com",
            onValidationError = { validationErr = it },
            onSuccess = { succeeded = true },
        )
        advanceUntilIdle()

        assertNull(validationErr)
        assertTrue(succeeded)
        assertEquals(
            listOf(
                DomainListType.DENYLIST to "ads.one.com",
                DomainListType.DENYLIST to "tracker.two.com",
            ),
            repo.addedDomains,
        )
        assertEquals(3, vm.uiState.value.denylist.size)

        var badErr: String? = null
        vm.addDomainsBulk(
            type = DomainListType.DENYLIST,
            rawInput = "valid.com\nexample.123",
            onValidationError = { badErr = it },
        )
        assertTrue(badErr?.contains("example.123") == true)

        vm.dispose()
    }

    @Test
    fun `addRewrite and deleteRewrite support optimistic removal, undo, and error rollback`() = runTest {
        val repo = FakeRepository().apply {
            initialRewrites = listOf(DnsRewrite(id = "rw0", name = "old.local", content = "192.168.1.2"))
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        val events = mutableListOf<UiEvent>()
        val collectJob = launch { vm.events.collect { events += it } }
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.rewrites.size)

        var addedOk = false
        vm.addRewrite("nas.local", "192.168.1.10", onSuccess = { addedOk = true })
        advanceUntilIdle()
        assertTrue(addedOk)
        assertEquals(2, vm.uiState.value.rewrites.size)
        assertEquals("nas.local", vm.uiState.value.rewrites.first().name)

        // Delete with undo
        val target = vm.uiState.value.rewrites.first()
        vm.deleteRewrite(target)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.rewrites.size)
        val undoEvent = events.last() as UiEvent.ShowSnackbar
        assertEquals("Undo", undoEvent.actionLabel)
        undoEvent.onAction?.invoke()
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.rewrites.size)

        // Delete failure restores rewrite
        repo.failNextRewriteDelete = true
        vm.deleteRewrite(vm.uiState.value.rewrites.first())
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.rewrites.size)

        collectJob.cancel()
        vm.dispose()
    }

    @Test
    fun `silent auto update check runs only when stale and ignores failures quietly`() = runTest {
        val sampleRelease = AppReleaseInfo(
            tagName = "v1.9.0",
            versionName = "1.9.0",
            releaseName = "1.9.0",
            htmlUrl = "https://github.com/ridhozahrann/nextdns-configurator/releases/tag/v1.9.0",
            apkDownloadUrl = null,
            apkName = null,
            expectedSha256 = null,
            notesPreview = null,
            publishedAt = null,
        )
        var checkCalls = 0
        var nextResult: UpdateCheckResult = UpdateCheckResult.Failed("Err", "Err")
        val checker = object : AppUpdateChecker {
            override suspend fun checkLatestRelease(currentVersion: String): UpdateCheckResult {
                checkCalls++
                return nextResult
            }
        }
        val prefs = InMemoryPreferencesStore(lastUpdateCheckMillis = System.currentTimeMillis())
        val vmFresh = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            updateChecker = checker,
            enableAutoUpdateCheck = true,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        assertEquals(0, checkCalls)
        vmFresh.dispose()

        // Stale timestamp triggers silent check; failure stays Idle
        prefs.lastUpdateCheckMillis = 1L
        val vmStaleFail = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            updateChecker = checker,
            enableAutoUpdateCheck = true,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        assertEquals(1, checkCalls)
        assertEquals(UpdateCheckState.Idle, vmStaleFail.uiState.value.updateCheckState)
        vmStaleFail.dispose()

        // Stale timestamp with UpdateAvailable surfaces UpdateAvailable state
        prefs.lastUpdateCheckMillis = 1L
        nextResult = UpdateCheckResult.UpdateAvailable(sampleRelease)
        val vmStaleUpdate = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            updateChecker = checker,
            enableAutoUpdateCheck = true,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        assertEquals(2, checkCalls)
        assertEquals(UpdateCheckState.UpdateAvailable(sampleRelease), vmStaleUpdate.uiState.value.updateCheckState)
        vmStaleUpdate.dispose()
    }

    @Test
    fun `refresh failure after initial load preserves stale data and timestamp while exposing configError`() = runTest {
        var now = 1_700_000_000_000L
        val repo = FakeRepository()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
            clockMillis = { now },
        )

        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasLoadedProfileData)
        assertEquals(now, vm.uiState.value.lastLoadedAtMillis)
        assertNull(vm.uiState.value.configError)

        now += 120_000L
        repo.failGetSecurity = true
        vm.refreshProfileData()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.hasLoadedProfileData)
        assertEquals(1_700_000_000_000L, vm.uiState.value.lastLoadedAtMillis)
        assertTrue(!vm.uiState.value.configError.isNullOrBlank())
        assertTrue(vm.uiState.value.security.valueFor("threatIntelligenceFeeds"))

        vm.dispose()
    }

    @Test
    fun `partial logs or analytics failure sets partialLoadWarning while keeping profile loaded`() = runTest {
        val repo = FakeRepository().apply { failAnalytics = true }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasLoadedProfileData)
        assertNull(vm.uiState.value.configError)
        assertTrue(!vm.uiState.value.partialLoadWarning.isNullOrBlank())

        repo.failAnalytics = false
        vm.refreshProfileData()
        advanceUntilIdle()

        assertNull(vm.uiState.value.partialLoadWarning)
        vm.dispose()
    }

    @Test
    fun `checkDnsConnectionIfStale skips recent checks and re-runs once stale`() = runTest {
        var now = 1_700_000_000_000L
        val repo = FakeRepository().apply {
            dnsConnectionResult = DnsConnectionTestResult(status = "ok", profileId = "prof1")
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            debounceMillis = 100L,
            dispatcher = testDispatcher,
            clockMillis = { now },
        )

        advanceUntilIdle()
        assertEquals(0, repo.dnsConnectionTestCalls)

        vm.checkDnsConnectionIfStale()
        advanceUntilIdle()
        assertEquals(1, repo.dnsConnectionTestCalls)
        assertEquals(now, vm.uiState.value.dnsConnectionCheckedAtMillis)

        now += 2L * 60L * 1000L
        vm.checkDnsConnectionIfStale()
        advanceUntilIdle()
        assertEquals(1, repo.dnsConnectionTestCalls)

        now += 4L * 60L * 1000L
        vm.checkDnsConnectionIfStale()
        advanceUntilIdle()
        assertEquals(2, repo.dnsConnectionTestCalls)
        assertEquals(now, vm.uiState.value.dnsConnectionCheckedAtMillis)

        vm.dispose()
    }

    @Test
    fun `returning after a Private DNS change invalidates a recent connection result`() = runTest {
        var deviceDns = AndroidPrivateDnsStatus()
        val inspector = object : PrivateDnsInspector {
            override fun inspect() = deviceDns
        }
        val repo = FakeRepository().apply {
            dnsConnectionResult = DnsConnectionTestResult(status = "unconfigured")
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
            privateDnsInspector = inspector,
            clockMillis = { 1_700_000_000_000L },
        )
        advanceUntilIdle()
        vm.checkDnsConnectionIfStale()
        advanceUntilIdle()
        assertEquals(1, repo.dnsConnectionTestCalls)

        deviceDns = AndroidPrivateDnsStatus(isPrivateDnsActive = true, serverHostname = "prof1.dns.nextdns.io")
        repo.dnsConnectionResult = DnsConnectionTestResult(status = "ok", profileId = "prof1")
        vm.checkDnsConnectionIfStale()
        assertNull(vm.uiState.value.dnsConnectionTest)
        advanceUntilIdle()

        assertEquals(2, repo.dnsConnectionTestCalls)
        assertEquals(deviceDns, vm.uiState.value.androidPrivateDns)
        assertTrue(vm.uiState.value.dnsConnectionTest?.matchesProfile("prof1") == true)
        vm.dispose()
    }

    @Test
    fun `homeQueryRange defaults to 30d, persists selections, passes resolved API from, and survives profile switch and logout`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(
                NextDnsProfile(id = "prof1", name = "Rumah"),
                NextDnsProfile(id = "prof2", name = "Kantor"),
            )
            analyticsSummary = AnalyticsStatusSummary(totalQueries = 1000, blockedQueries = 200)
            analyticsSummaryByFrom = mapOf(
                "-30d" to AnalyticsStatusSummary(totalQueries = 3000, blockedQueries = 450),
                "2026-12-01T00:00:00Z" to AnalyticsStatusSummary(totalQueries = 1800, blockedQueries = 300),
                null to AnalyticsStatusSummary(totalQueries = 95000, blockedQueries = 12000),
                "-3M" to AnalyticsStatusSummary(totalQueries = 14000, blockedQueries = 2100),
            )
        }
        val prefs = InMemoryPreferencesStore()
        val fixedNowMillis = Instant.parse("2026-12-08T10:00:00Z").toEpochMilli()
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
            clockMillis = { fixedNowMillis },
        )

        advanceUntilIdle()
        assertEquals(HomeQueryRange.LAST_30D, vm.uiState.value.homeQueryRange)
        assertEquals(listOf("-30d"), repo.analyticsSummaryFromCalls)
        assertEquals(3000L, vm.uiState.value.analytics.totalQueries)
        assertFalse(vm.uiState.value.isLoadingHomeAnalytics)

        // Switching to THIS_MONTH uses UTC 1st of month start and persists id
        vm.setHomeQueryRange(HomeQueryRange.THIS_MONTH)
        advanceUntilIdle()
        assertEquals(HomeQueryRange.THIS_MONTH, vm.uiState.value.homeQueryRange)
        assertEquals("this_month", prefs.homeQueryRangeId)
        assertEquals("2026-12-01T00:00:00Z", repo.analyticsSummaryFromCalls.last())
        assertEquals(1800L, vm.uiState.value.analytics.totalQueries)
        assertFalse(vm.uiState.value.isLoadingHomeAnalytics)

        // Switching to ALL_TIME passes null from
        vm.setHomeQueryRange(HomeQueryRange.ALL_TIME)
        advanceUntilIdle()
        assertEquals(HomeQueryRange.ALL_TIME, vm.uiState.value.homeQueryRange)
        assertEquals("all", prefs.homeQueryRangeId)
        assertNull(repo.analyticsSummaryFromCalls.last())
        assertEquals(95000L, vm.uiState.value.analytics.totalQueries)

        // Switching to LAST_3M passes uppercase -3M
        vm.setHomeQueryRange(HomeQueryRange.LAST_3M)
        advanceUntilIdle()
        assertEquals(HomeQueryRange.LAST_3M, vm.uiState.value.homeQueryRange)
        assertEquals("3m", prefs.homeQueryRangeId)
        assertEquals("-3M", repo.analyticsSummaryFromCalls.last())
        assertEquals(14000L, vm.uiState.value.analytics.totalQueries)

        // Switching profile keeps homeQueryRange and loads with it
        vm.selectProfile(repo.profiles[1])
        advanceUntilIdle()
        assertEquals(HomeQueryRange.LAST_3M, vm.uiState.value.homeQueryRange)
        assertEquals("-3M", repo.analyticsSummaryFromCalls.last())

        // Reloading logs reuses the existing Home summary for the selected range.
        val summaryCalls = repo.analyticsSummaryFromCalls.size
        vm.reloadLogs()
        advanceUntilIdle()
        assertEquals(summaryCalls, repo.analyticsSummaryFromCalls.size)
        assertEquals("-3M", repo.analyticsSummaryFromCalls.last())

        // Logout preserves selected range in state & prefs
        vm.logout()
        advanceUntilIdle()
        assertEquals(HomeQueryRange.LAST_3M, vm.uiState.value.homeQueryRange)
        assertEquals("3m", prefs.homeQueryRangeId)
        vm.dispose()

        // New VM instance restores persisted range from prefs
        val repo2 = FakeRepository().apply {
            analyticsSummaryByFrom = mapOf(
                "-3M" to AnalyticsStatusSummary(totalQueries = 14000, blockedQueries = 2100),
            )
        }
        val vm2 = MainViewModel(
            repository = repo2,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
            clockMillis = { fixedNowMillis },
        )
        advanceUntilIdle()
        assertEquals(HomeQueryRange.LAST_3M, vm2.uiState.value.homeQueryRange)
        assertEquals(listOf("-3M"), repo2.analyticsSummaryFromCalls)
        assertEquals(14000L, vm2.uiState.value.analytics.totalQueries)
        vm2.dispose()
    }

    @Test
    fun `setHomeQueryRange failure clears loading, preserves prior analytics, and emits snackbar`() = runTest {
        val repo = FakeRepository().apply {
            analyticsSummary = AnalyticsStatusSummary(totalQueries = 500, blockedQueries = 50)
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        val events = mutableListOf<UiEvent>()
        val collectJob = launch { vm.events.collect { events.add(it) } }

        advanceUntilIdle()
        assertEquals(500L, vm.uiState.value.analytics.totalQueries)

        repo.failAnalytics = true
        vm.setHomeQueryRange(HomeQueryRange.LAST_24H)
        advanceUntilIdle()

        assertEquals(HomeQueryRange.LAST_24H, vm.uiState.value.homeQueryRange)
        assertFalse(vm.uiState.value.isLoadingHomeAnalytics)
        assertEquals(500L, vm.uiState.value.analytics.totalQueries)
        assertTrue(events.any { it is UiEvent.ShowSnackbar })

        collectJob.cancel()
        vm.dispose()
    }

    @Test
    fun `multi-account add, duplicate rejection, instant switch with per-account profile memory, rename, and session restore`() = runTest {
        val repo = FakeRepository().apply {
            profilesByApiKey = mapOf(
                "hp_api_key_11111111" to listOf(
                    NextDnsProfile(id = "hp1", name = "HP Utama"),
                    NextDnsProfile(id = "hp2", name = "HP Cadangan"),
                ),
                "laptop_key_22222222" to listOf(
                    NextDnsProfile(id = "lap1", name = "Laptop Kerja"),
                ),
            )
        }
        val keyStore = InMemoryApiKeyStore()
        val prefs = InMemoryPreferencesStore()
        val vm = MainViewModel(
            repository = repo,
            keyStore = keyStore,
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )

        advanceUntilIdle()
        assertEquals(AuthStage.UNAUTHENTICATED, vm.uiState.value.authStage)

        // Sign in first account ("HP") and choose 2nd profile ("hp2")
        vm.loginWithApiKey("hp_api_key_11111111", rawLabel = "HP")
        advanceUntilIdle()
        assertEquals(AuthStage.AUTHENTICATED, vm.uiState.value.authStage)
        assertEquals(1, vm.uiState.value.accounts.size)
        assertEquals("HP", vm.uiState.value.activeAccount?.label)
        assertEquals("hp1", vm.uiState.value.activeProfile?.id)

        vm.selectProfile(repo.profilesByApiKey["hp_api_key_11111111"]!![1])
        advanceUntilIdle()
        assertEquals("hp2", vm.uiState.value.activeProfile?.id)

        // Duplicate API key rejected cleanly
        var dupError: String? = null
        vm.addAccount(
            rawLabel = "Duplikat",
            rawApiKey = "hp_api_key_11111111",
            onError = { dupError = it },
        )
        assertTrue(!dupError.isNullOrBlank())
        assertEquals(1, vm.uiState.value.accounts.size)

        // Add second account ("Laptop") -> switches cleanly without logging out
        var addSucceeded = false
        var addErr: String? = null
        vm.addAccount(
            rawLabel = "Laptop",
            rawApiKey = "laptop_key_22222222",
            onError = { addErr = it },
            onSuccess = { addSucceeded = true },
        )
        advanceUntilIdle()
        assertNull(addErr)
        assertTrue(addSucceeded)
        assertEquals(2, vm.uiState.value.accounts.size)
        assertEquals("Laptop", vm.uiState.value.activeAccount?.label)
        assertEquals("lap1", vm.uiState.value.activeProfile?.id)
        assertFalse(vm.uiState.value.isSwitchingAccount)

        val hpAccountId = vm.uiState.value.accounts.first { it.label == "HP" }.id
        val laptopAccountId = vm.uiState.value.accounts.first { it.label == "Laptop" }.id

        // Switch back to HP -> restores remembered profile "hp2"
        vm.switchAccount(hpAccountId)
        advanceUntilIdle()
        assertEquals(hpAccountId, vm.uiState.value.activeAccountId)
        assertEquals("hp2", vm.uiState.value.activeProfile?.id)

        // Rename Laptop -> persists across restart
        var renameSucceeded = false
        vm.renameAccount(laptopAccountId, "Laptop Kantor", onSuccess = { renameSucceeded = true })
        advanceUntilIdle()
        assertTrue(renameSucceeded)
        assertEquals("Laptop Kantor", vm.uiState.value.accounts.first { it.id == laptopAccountId }.label)

        // Switch to Laptop Kantor before closing
        vm.switchAccount(laptopAccountId)
        advanceUntilIdle()
        assertEquals(laptopAccountId, vm.uiState.value.activeAccountId)
        vm.dispose()

        // New ViewModel instance restores active account & both accounts from encrypted vault
        val vmRestored = MainViewModel(
            repository = repo,
            keyStore = keyStore,
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        assertEquals(AuthStage.AUTHENTICATED, vmRestored.uiState.value.authStage)
        assertEquals(2, vmRestored.uiState.value.accounts.size)
        assertEquals(laptopAccountId, vmRestored.uiState.value.activeAccountId)
        assertEquals("lap1", vmRestored.uiState.value.activeProfile?.id)
        vmRestored.dispose()
    }

    @Test
    fun `switchAccount failure preserves active account and emits snackbar`() = runTest {
        val repo = FakeRepository().apply {
            profilesByApiKey = mapOf(
                "hp_api_key_11111111" to listOf(NextDnsProfile(id = "hp1", name = "HP")),
                "bad_laptop_key_2222" to listOf(NextDnsProfile(id = "lap1", name = "Laptop")),
            )
        }
        val keyStore = InMemoryApiKeyStore()
        val vm = MainViewModel(
            repository = repo,
            keyStore = keyStore,
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        val events = mutableListOf<UiEvent>()
        val collectJob = launch { vm.events.collect { events.add(it) } }

        vm.loginWithApiKey("hp_api_key_11111111", "HP")
        advanceUntilIdle()
        vm.addAccount("Laptop", "bad_laptop_key_2222")
        advanceUntilIdle()

        val hpId = vm.uiState.value.accounts.first { it.label == "HP" }.id
        val lapId = vm.uiState.value.accounts.first { it.label == "Laptop" }.id
        assertEquals(lapId, vm.uiState.value.activeAccountId)

        // Revoke HP key, try switching -> should stay on Laptop and emit snackbar
        repo.unauthorizedApiKeys = setOf("hp_api_key_11111111")
        events.clear()
        vm.switchAccount(hpId)
        advanceUntilIdle()

        assertEquals(lapId, vm.uiState.value.activeAccountId)
        assertEquals("lap1", vm.uiState.value.activeProfile?.id)
        assertFalse(vm.uiState.value.isSwitchingAccount)
        assertTrue(events.any { it is UiEvent.ShowSnackbar })

        collectJob.cancel()
        vm.dispose()
    }

    @Test
    fun `removeAccount switches to remaining account when active, and signs out when last account is removed`() = runTest {
        val repo = FakeRepository().apply {
            profilesByApiKey = mapOf(
                "hp_api_key_11111111" to listOf(NextDnsProfile(id = "hp1", name = "HP")),
                "laptop_key_22222222" to listOf(NextDnsProfile(id = "lap1", name = "Laptop")),
            )
        }
        val keyStore = InMemoryApiKeyStore()
        val vm = MainViewModel(
            repository = repo,
            keyStore = keyStore,
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )

        vm.loginWithApiKey("hp_api_key_11111111", "HP")
        advanceUntilIdle()
        vm.addAccount("Laptop", "laptop_key_22222222")
        advanceUntilIdle()

        val hpId = vm.uiState.value.accounts.first { it.label == "HP" }.id
        val lapId = vm.uiState.value.accounts.first { it.label == "Laptop" }.id
        assertEquals(lapId, vm.uiState.value.activeAccountId)

        // Removing active account ("Laptop") switches automatically to "HP"
        var removeDone = false
        vm.removeAccount(lapId) { removeDone = true }
        advanceUntilIdle()
        assertTrue(removeDone)
        assertEquals(AuthStage.AUTHENTICATED, vm.uiState.value.authStage)
        assertEquals(1, vm.uiState.value.accounts.size)
        assertEquals(hpId, vm.uiState.value.activeAccountId)
        assertEquals("hp1", vm.uiState.value.activeProfile?.id)

        // Removing the last remaining account ("HP") signs out cleanly
        vm.removeAccount(hpId)
        advanceUntilIdle()
        assertEquals(AuthStage.UNAUTHENTICATED, vm.uiState.value.authStage)
        assertTrue(vm.uiState.value.accounts.isEmpty())
        assertNull(vm.uiState.value.activeAccountId)
        assertNull(keyStore.readApiKey())

        vm.dispose()
    }

    @Test
    fun `appLock cold-start locks immediately when enabled, respects 5m default timeout on background resume, and honors immediate timeout`() = runTest {
        val prefs = InMemoryPreferencesStore(appLockEnabled = true)
        val vm = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )

        // Cold start locks immediately before idle
        assertTrue(vm.uiState.value.appLockEnabled)
        assertEquals(AppLockTimeout.FIVE_MINUTES, vm.uiState.value.appLockTimeout)
        assertTrue(vm.uiState.value.isAppLocked)

        advanceUntilIdle()
        assertTrue(vm.uiState.value.isAppLocked)

        vm.unlockApp()
        assertFalse(vm.uiState.value.isAppLocked)

        // Brief 2m background -> remains unlocked under default 5m timeout
        vm.onAppBackgrounded(1_000L)
        vm.onAppForegrounded(1_000L + 2L * 60_000L)
        assertFalse(vm.uiState.value.isAppLocked)

        // Exact 5m background -> locks automatically
        vm.onAppBackgrounded(10_000L)
        vm.onAppForegrounded(10_000L + 5L * 60_000L)
        assertTrue(vm.uiState.value.isAppLocked)

        vm.unlockApp()
        assertFalse(vm.uiState.value.isAppLocked)

        // Immediate timeout locks even at 0ms elapsed
        vm.setAppLockTimeout(AppLockTimeout.IMMEDIATE)
        assertEquals("immediate", prefs.appLockTimeoutId)
        vm.onAppBackgrounded(50_000L)
        vm.onAppForegrounded(50_000L)
        assertTrue(vm.uiState.value.isAppLocked)

        vm.dispose()
    }

    @Test
    fun `appLock unlocks safely if OS biometric availability is lost and persists timeout and preview privacy prefs`() = runTest {
        val prefs = InMemoryPreferencesStore()
        val vm = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        assertFalse(vm.uiState.value.appLockEnabled)
        assertFalse(vm.uiState.value.isAppLocked)
        assertTrue(vm.uiState.value.hideAppPreview)

        vm.setAppLockEnabled(true)
        assertTrue(prefs.appLockEnabled)
        assertTrue(vm.uiState.value.appLockEnabled)
        assertFalse(vm.uiState.value.isAppLocked)

        vm.setHideAppPreview(false)
        assertFalse(prefs.hideAppPreview)
        assertFalse(vm.uiState.value.hideAppPreview)

        // Simulate background lock, then OS credential removed -> foreground unlocks safely
        vm.setAppLockTimeout(AppLockTimeout.IMMEDIATE)
        vm.onAppBackgrounded(100L)
        vm.onAppForegrounded(200L, biometricStillAvailable = true)
        assertTrue(vm.uiState.value.isAppLocked)

        vm.onAppForegrounded(300L, biometricStillAvailable = false)
        assertFalse(vm.uiState.value.isAppLocked)

        vm.dispose()
    }

    @Test
    fun `setLiveLogRefreshInterval persists selected interval and restores on fresh instance`() = runTest {
        val prefs = InMemoryPreferencesStore()
        val vm = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        assertEquals(LiveLogRefreshInterval.SEC_10, vm.uiState.value.liveLogRefreshInterval)

        vm.setLiveLogRefreshInterval(LiveLogRefreshInterval.SEC_30)
        assertEquals("30s", prefs.liveLogRefreshIntervalId)
        assertEquals(LiveLogRefreshInterval.SEC_30, vm.uiState.value.liveLogRefreshInterval)
        vm.dispose()

        val restored = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        assertEquals(LiveLogRefreshInterval.SEC_30, restored.uiState.value.liveLogRefreshInterval)
        restored.dispose()
    }

    @Test
    fun `fresh login opens onboarding wizard when incomplete and completeOnboardingWizard persists flag`() = runTest {
        val prefs = InMemoryPreferencesStore(onboardingCompleted = false)
        val vm = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore(null),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()
        assertFalse(vm.uiState.value.showOnboardingWizard)

        vm.loginWithApiKey("nextdns_valid_test_key_123456")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.showOnboardingWizard)
        assertFalse(prefs.onboardingCompleted)

        vm.completeOnboardingWizard()
        assertFalse(vm.uiState.value.showOnboardingWizard)
        assertTrue(prefs.onboardingCompleted)

        vm.openOnboardingWizard()
        assertTrue(vm.uiState.value.showOnboardingWizard)
        vm.dispose()
    }

    @Test
    fun `restoreSession silently completes onboarding for existing signed-in accounts`() = runTest {
        val prefs = InMemoryPreferencesStore(onboardingCompleted = false)
        val vm = MainViewModel(
            repository = FakeRepository(),
            keyStore = InMemoryApiKeyStore("existing-valid-key"),
            prefsStore = prefs,
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        assertFalse(vm.uiState.value.showOnboardingWizard)
        assertTrue(prefs.onboardingCompleted)
        vm.dispose()
    }

    @Test
    fun `compareProfiles loads configurations for two profiles and populates comparison state`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(
                NextDnsProfile(id = "prof1", name = "Phone"),
                NextDnsProfile(id = "prof2", name = "Home"),
            )
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.compareProfiles(leftProfileId = "prof1", rightProfileId = "prof2")
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLoadingProfileComparison)
        assertNull(state.profileComparisonError)
        assertEquals("prof1", state.compareLeftProfileId)
        assertEquals("prof2", state.compareRightProfileId)
        assertEquals(true, state.compareLeftConfig?.security?.valueFor("threatIntelligenceFeeds"))
        assertEquals(false, state.compareRightConfig?.security?.valueFor("threatIntelligenceFeeds"))

        vm.clearProfileComparison()
        assertNull(vm.uiState.value.compareLeftProfileId)
        assertNull(vm.uiState.value.compareRightProfileId)
        assertNull(vm.uiState.value.compareLeftConfig)
        assertNull(vm.uiState.value.compareRightConfig)
        vm.dispose()
    }

    @Test
    fun `deleting compared profile clears stale comparison state`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(
                NextDnsProfile(id = "prof1", name = "Phone"),
                NextDnsProfile(id = "prof2", name = "Home"),
                NextDnsProfile(id = "prof3", name = "Office"),
            )
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.compareProfiles(leftProfileId = "prof1", rightProfileId = "prof2")
        advanceUntilIdle()
        assertEquals("prof1", vm.uiState.value.compareLeftProfileId)
        assertEquals("prof2", vm.uiState.value.compareRightProfileId)

        vm.deleteProfile(NextDnsProfile(id = "prof2", name = "Home"))
        advanceUntilIdle()

        assertNull(vm.uiState.value.compareLeftProfileId)
        assertNull(vm.uiState.value.compareRightProfileId)
        assertNull(vm.uiState.value.compareLeftConfig)
        assertNull(vm.uiState.value.compareRightConfig)
        vm.dispose()
    }

    @Test
    fun `switching account clears stale comparison state`() = runTest {
        val repo = FakeRepository().apply {
            profilesByApiKey = mapOf(
                "hp_api_key_11111111" to listOf(
                    NextDnsProfile(id = "hp1", name = "HP"),
                    NextDnsProfile(id = "hp2", name = "HP Guest"),
                ),
                "laptop_key_22222222" to listOf(
                    NextDnsProfile(id = "lap1", name = "Laptop"),
                    NextDnsProfile(id = "lap2", name = "Laptop Work"),
                ),
            )
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("hp_api_key_11111111"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        vm.compareProfiles(leftProfileId = "hp1", rightProfileId = "hp2")
        advanceUntilIdle()
        assertEquals("hp1", vm.uiState.value.compareLeftProfileId)
        assertEquals("hp2", vm.uiState.value.compareRightProfileId)

        vm.addAccount(rawLabel = "Laptop", rawApiKey = "laptop_key_22222222")
        advanceUntilIdle()

        assertNull(vm.uiState.value.compareLeftProfileId)
        assertNull(vm.uiState.value.compareRightProfileId)
        assertNull(vm.uiState.value.compareLeftConfig)
        assertNull(vm.uiState.value.compareRightConfig)
        vm.dispose()
    }

    @Test
    fun `syncProfileFromComparison invokes onError when underlying mutation fails`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(
                NextDnsProfile(id = "prof1", name = "Phone"),
                NextDnsProfile(id = "prof2", name = "Home"),
            )
            failingBlocklistId = "oisd"
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        val sourceConfig = ProfileFullConfig(
            security = SecurityConfig.EMPTY,
            privacy = PrivacyConfig(activeBlocklistIds = setOf("oisd")),
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig.EMPTY,
            denylist = emptyList(),
            allowlist = emptyList(),
        )
        var synced = false
        var errorMsg: String? = null
        vm.syncProfileFromComparison(
            sourceProfileId = "prof2",
            sourceProfileName = "Home",
            sourceConfig = sourceConfig,
            onError = { errorMsg = it },
            onSuccess = { synced = true },
        )
        advanceUntilIdle()

        assertFalse(synced)
        assertTrue(!errorMsg.isNullOrBlank())
        assertFalse(vm.uiState.value.isApplyingGuidePreset)
        vm.dispose()
    }

    @Test
    fun `syncProfileFromComparison copies target config to active profile and records rollback snapshot`() = runTest {
        val repo = FakeRepository().apply {
            profiles = listOf(
                NextDnsProfile(id = "prof1", name = "Phone"),
                NextDnsProfile(id = "prof2", name = "Home"),
            )
        }
        val vm = MainViewModel(
            repository = repo,
            keyStore = InMemoryApiKeyStore("valid-key"),
            prefsStore = InMemoryPreferencesStore(),
            catalog = FeatureCatalog.EMPTY,
            dispatcher = testDispatcher,
        )
        advanceUntilIdle()

        val sourceConfig = ProfileFullConfig(
            security = SecurityConfig(boolToggles = mapOf("threatIntelligenceFeeds" to false)),
            privacy = PrivacyConfig.EMPTY,
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig.EMPTY,
            denylist = emptyList(),
            allowlist = emptyList(),
        )
        var synced = false
        vm.syncProfileFromComparison(
            sourceProfileId = "prof2",
            sourceProfileName = "Home",
            sourceConfig = sourceConfig,
            onSuccess = { synced = true },
        )
        advanceUntilIdle()

        assertTrue(synced)
        assertTrue(repo.securityPatches.any { it["threatIntelligenceFeeds"] == false })
        assertTrue(vm.uiState.value.profileSnapshots.any { it.labelEn.contains("Before copy from") })
        vm.dispose()
    }

    private open class FakeRepository : NextDnsRepository {
        var profiles = listOf(NextDnsProfile(id = "prof1", name = "Rumah"))
        var profilesByApiKey: Map<String, List<NextDnsProfile>> = emptyMap()
        var unauthorizedApiKeys: Set<String> = emptySet()
        var initialPrivacy = PrivacyConfig.EMPTY
        var initialParentalControl = ParentalControlConfig.EMPTY
        var initialSettings = SettingsConfig.EMPTY
        var initialDenylist = emptyList<DomainRule>()
        var initialAllowlist = emptyList<DomainRule>()
        var initialRewrites = emptyList<DnsRewrite>()
        var failNextRewriteDelete = false
        var dnsConnectionResult = id.ridhozahrann.nextdns.data.model.DnsConnectionTestResult(status = "unconfigured")
        var logsEntries = emptyList<DnsLogEntry>()
        var analyticsSummary = AnalyticsStatusSummary.EMPTY
        var analyticsSummaryByFrom: Map<String?, AnalyticsStatusSummary> = emptyMap()
        val analyticsSummaryFromCalls = mutableListOf<String?>()
        var failAnalytics = false
        val securityPatches = mutableListOf<Map<String, Boolean>>()
        val settingsPatches = mutableListOf<Pair<String, Boolean>>()
        val logMetadataPatches = mutableListOf<Pair<Int?, String?>>()
        val tldUpdates = mutableListOf<Pair<String, Boolean>>()
        val parentalCategoryUpdates = mutableListOf<Pair<String, Boolean>>()
        val parentalServiceUpdates = mutableListOf<Pair<String, Boolean>>()
        val nativeTrackerUpdates = mutableListOf<Pair<String, Boolean>>()
        val addedDomains = mutableListOf<Pair<DomainListType, String>>()
        val patchedDomainActives = mutableListOf<Triple<DomainListType, String, Boolean>>()
        val deletedDomains = mutableListOf<Pair<DomainListType, String>>()
        val renamedProfiles = mutableListOf<Pair<String, String>>()
        val deletedProfileIds = mutableListOf<String>()
        var clearLogsCount = 0
        val detailedAnalyticsCalls = mutableListOf<id.ridhozahrann.nextdns.data.model.AnalyticsRange>()
        val reasonDomainQueries = mutableListOf<String>()
        var lastLogDeviceFilter: String? = null
        val securityDelayByProfile = mutableMapOf<String, Long>()
        var tldDelayMs = 0L
        var failNextSecurityPatch = false
        var failGetSecurity = false
        var failingBlocklistId: String? = null
        var dnsConnectionTestCalls = 0

        override suspend fun getProfiles(apiKey: String): List<NextDnsProfile> {
            if (apiKey in unauthorizedApiKeys) {
                throw NextDnsException(statusCode = 401, errorCode = "unauthorized", userMessage = "Invalid API key")
            }
            return profilesByApiKey[apiKey] ?: profiles
        }

        override suspend fun createProfile(apiKey: String, name: String): NextDnsProfile {
            val created = NextDnsProfile(id = "prof_new", name = name)
            profiles = profiles + created
            return created
        }

        override suspend fun renameProfile(apiKey: String, profileId: String, name: String) {
            renamedProfiles.add(profileId to name)
            profiles = profiles.map { if (it.id == profileId) it.copy(name = name) else it }
        }

        override suspend fun deleteProfile(apiKey: String, profileId: String) {
            deletedProfileIds.add(profileId)
            profiles = profiles.filterNot { it.id == profileId }
        }

        override suspend fun getSecurity(apiKey: String, profileId: String): SecurityConfig {
            if (failGetSecurity) {
                throw NextDnsException(statusCode = 503, userMessage = "Server error")
            }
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
            if (tldDelayMs > 0) delay(tldDelayMs)
            tldUpdates.add(tld to blocked)
        }

        override suspend fun getPrivacy(apiKey: String, profileId: String) = initialPrivacy
        override suspend fun patchPrivacy(apiKey: String, profileId: String, updates: Map<String, Boolean>) = Unit
        override suspend fun setBlocklistEnabled(apiKey: String, profileId: String, blocklistId: String, enabled: Boolean) {
            if (blocklistId == failingBlocklistId) {
                throw NextDnsException(statusCode = 500, userMessage = "Server error")
            }
        }

        override suspend fun setNativeTrackerEnabled(apiKey: String, profileId: String, nativeId: String, enabled: Boolean) {
            nativeTrackerUpdates.add(nativeId to enabled)
        }
        override suspend fun getParentalControl(apiKey: String, profileId: String) = initialParentalControl
        override suspend fun patchParentalControl(apiKey: String, profileId: String, updates: Map<String, Boolean>) = Unit
        override suspend fun setParentalService(apiKey: String, profileId: String, serviceId: String, active: Boolean, recreation: Boolean) {
            parentalServiceUpdates.add(serviceId to active)
        }
        override suspend fun setParentalCategory(apiKey: String, profileId: String, categoryId: String, active: Boolean, recreation: Boolean) {
            parentalCategoryUpdates.add(categoryId to active)
        }
        override suspend fun patchRecreation(apiKey: String, profileId: String, recreation: RecreationConfig) = Unit
        override suspend fun getDomainList(apiKey: String, profileId: String, type: DomainListType) =
            if (type == DomainListType.DENYLIST) initialDenylist else initialAllowlist
        override suspend fun addDomain(apiKey: String, profileId: String, type: DomainListType, domain: String) {
            addedDomains.add(type to domain)
        }
        override suspend fun patchDomainActive(apiKey: String, profileId: String, type: DomainListType, domain: String, active: Boolean) {
            patchedDomainActives.add(Triple(type, domain, active))
        }
        override suspend fun deleteDomain(apiKey: String, profileId: String, type: DomainListType, domain: String) {
            deletedDomains.add(type to domain)
        }
        override suspend fun getRewrites(apiKey: String, profileId: String): List<DnsRewrite> = initialRewrites
        override suspend fun addRewrite(apiKey: String, profileId: String, name: String, content: String): DnsRewrite {
            val created = DnsRewrite(id = "rw_${initialRewrites.size + 1}", name = name, content = content)
            initialRewrites = listOf(created) + initialRewrites
            return created
        }
        override suspend fun deleteRewrite(apiKey: String, profileId: String, rewriteId: String) {
            if (failNextRewriteDelete) {
                failNextRewriteDelete = false
                throw NextDnsException(statusCode = 500, userMessage = "Server error")
            }
            initialRewrites = initialRewrites.filterNot { it.id == rewriteId }
        }
        override suspend fun getSettings(apiKey: String, profileId: String) = initialSettings
        override suspend fun patchSettingsKey(apiKey: String, profileId: String, key: String, value: Boolean) {
            settingsPatches.add(key to value)
        }

        override suspend fun patchLogMetadata(apiKey: String, profileId: String, retention: Int?, location: String?) {
            logMetadataPatches.add(retention to location)
        }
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
            lastLogDeviceFilter = device
            return LogsPage(
                entries = if (status == "blocked") logsEntries.filter { it.isBlocked } else logsEntries,
                nextCursor = null,
            )
        }

        override suspend fun clearLogs(apiKey: String, profileId: String) {
            clearLogsCount++
        }

        override suspend fun getAnalyticsSummary(
            apiKey: String,
            profileId: String,
            from: String?,
            device: String?,
            locale: String?,
        ): AnalyticsStatusSummary {
            analyticsSummaryFromCalls.add(from)
            if (failAnalytics) throw NextDnsException(statusCode = 500, userMessage = "Analytics error")
            return analyticsSummaryByFrom[from] ?: analyticsSummary
        }

        override suspend fun getTopDomainsByReason(
            apiKey: String,
            profileId: String,
            reasonId: String,
            from: String?,
            device: String?,
            limit: Int,
            locale: String?,
        ): List<id.ridhozahrann.nextdns.data.model.TopDomainStat> {
            reasonDomainQueries.add(reasonId)
            return listOf(id.ridhozahrann.nextdns.data.model.TopDomainStat("ads.example.com", 42L))
        }

        override suspend fun getDetailedAnalytics(
            apiKey: String,
            profileId: String,
            range: id.ridhozahrann.nextdns.data.model.AnalyticsRange,
            device: String?,
            locale: String?,
        ): id.ridhozahrann.nextdns.data.model.DetailedAnalytics {
            detailedAnalyticsCalls.add(range)
            return id.ridhozahrann.nextdns.data.model.DetailedAnalytics(range = range)
        }

        override suspend fun testDnsConnection(): DnsConnectionTestResult {
            dnsConnectionTestCalls++
            return dnsConnectionResult
        }
    }
}
