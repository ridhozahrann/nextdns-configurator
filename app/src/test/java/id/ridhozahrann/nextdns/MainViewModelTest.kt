package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.core.storage.InMemoryApiKeyStore
import id.ridhozahrann.nextdns.core.storage.InMemoryPreferencesStore
import id.ridhozahrann.nextdns.data.api.NextDnsRepository
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.LogsPage
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.RecreationConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.ui.state.AuthStage
import id.ridhozahrann.nextdns.ui.state.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    fun `optimistic toggle updates immediately, debounces rapid taps, and rolls back on failure`() = runTest {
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

        // Rapid taps coalesce into one PATCH
        vm.toggleSectionBoolean("security", "threatIntelligenceFeeds", false, "Malware")
        assertFalse(vm.uiState.value.security.valueFor("threatIntelligenceFeeds"))
        vm.toggleSectionBoolean("security", "threatIntelligenceFeeds", true, "Malware")
        assertTrue(vm.uiState.value.security.valueFor("threatIntelligenceFeeds"))

        advanceTimeBy(350L)
        advanceUntilIdle()
        assertEquals(1, repo.securityPatches.size)
        assertEquals(mapOf("threatIntelligenceFeeds" to true), repo.securityPatches.first())

        // Rollback when API fails
        repo.failNextSecurityPatch = true
        vm.toggleSectionBoolean("security", "newDynamicBetaFlag", true, "New Dynamic Beta Flag")
        assertTrue(vm.uiState.value.security.valueFor("newDynamicBetaFlag"))

        advanceTimeBy(350L)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.security.valueFor("newDynamicBetaFlag"))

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

    private class FakeRepository : NextDnsRepository {
        val securityPatches = mutableListOf<Map<String, Boolean>>()
        var failNextSecurityPatch = false

        override suspend fun getProfiles(apiKey: String) =
            listOf(NextDnsProfile(id = "prof1", name = "Rumah"))

        override suspend fun getSecurity(apiKey: String, profileId: String) =
            SecurityConfig(
                boolToggles = mapOf(
                    "threatIntelligenceFeeds" to true,
                    "quantumSafeDnsBeta" to false,
                ),
            )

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

        override suspend fun getPrivacy(apiKey: String, profileId: String) = PrivacyConfig.EMPTY
        override suspend fun patchPrivacy(apiKey: String, profileId: String, updates: Map<String, Boolean>) = Unit
        override suspend fun setBlocklistEnabled(apiKey: String, profileId: String, blocklistId: String, enabled: Boolean) = Unit
        override suspend fun setNativeTrackerEnabled(apiKey: String, profileId: String, nativeId: String, enabled: Boolean) = Unit
        override suspend fun getParentalControl(apiKey: String, profileId: String) = ParentalControlConfig.EMPTY
        override suspend fun patchParentalControl(apiKey: String, profileId: String, updates: Map<String, Boolean>) = Unit
        override suspend fun setParentalService(apiKey: String, profileId: String, serviceId: String, active: Boolean) = Unit
        override suspend fun setParentalCategory(apiKey: String, profileId: String, categoryId: String, active: Boolean) = Unit
        override suspend fun patchRecreation(apiKey: String, profileId: String, recreation: RecreationConfig) = Unit
        override suspend fun getDomainList(apiKey: String, profileId: String, type: DomainListType) = emptyList<DomainRule>()
        override suspend fun addDomain(apiKey: String, profileId: String, type: DomainListType, domain: String) = Unit
        override suspend fun patchDomainActive(apiKey: String, profileId: String, type: DomainListType, domain: String, active: Boolean) = Unit
        override suspend fun deleteDomain(apiKey: String, profileId: String, type: DomainListType, domain: String) = Unit
        override suspend fun getSettings(apiKey: String, profileId: String) = SettingsConfig.EMPTY
        override suspend fun patchSettingsKey(apiKey: String, profileId: String, key: String, value: Boolean) = Unit
        override suspend fun patchLogMetadata(apiKey: String, profileId: String, retention: Int?, location: String?) = Unit
        override suspend fun getLogs(
            apiKey: String,
            profileId: String,
            status: String?,
            search: String?,
            cursor: String?,
            limit: Int,
        ) = LogsPage(emptyList(), null)

        override suspend fun getAnalyticsSummary(apiKey: String, profileId: String) = AnalyticsStatusSummary.EMPTY
    }
}
