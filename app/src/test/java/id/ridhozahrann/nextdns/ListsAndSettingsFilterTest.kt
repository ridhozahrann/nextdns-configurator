package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureMetadata
import id.ridhozahrann.nextdns.data.model.FeatureMetadataDto
import id.ridhozahrann.nextdns.ui.screens.ListRuleFilter
import id.ridhozahrann.nextdns.ui.screens.ListRuleSort
import id.ridhozahrann.nextdns.ui.screens.filterAndSortDomainRules
import id.ridhozahrann.nextdns.ui.screens.isVisibleInCurrentMode
import id.ridhozahrann.nextdns.ui.screens.isVisibleInProfileControls
import id.ridhozahrann.nextdns.ui.screens.settingsMatchesQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListsAndSettingsFilterTest {

    private val sampleRules = listOf(
        DomainRule(id = "zeta.example", active = true),
        DomainRule(id = "alpha.example", active = false),
        DomainRule(id = "beta.conflict.example", active = true),
    )

    @Test
    fun `filterAndSortDomainRules filters by status, conflict, search, and sort order`() {
        val allSortedAsc = filterAndSortDomainRules(
            rules = sampleRules,
            query = "",
            filter = ListRuleFilter.ALL,
            sort = ListRuleSort.NAME_ASC,
            listType = DomainListType.DENYLIST,
            oppositeActiveLower = setOf("beta.conflict.example"),
        )
        assertEquals(
            listOf("alpha.example", "beta.conflict.example", "zeta.example"),
            allSortedAsc.map { it.id },
        )

        val pausedOnly = filterAndSortDomainRules(
            rules = sampleRules,
            query = "",
            filter = ListRuleFilter.PAUSED,
            sort = ListRuleSort.DEFAULT,
            listType = DomainListType.DENYLIST,
            oppositeActiveLower = emptySet(),
        )
        assertEquals(listOf("alpha.example"), pausedOnly.map { it.id })

        val conflictsOnly = filterAndSortDomainRules(
            rules = sampleRules,
            query = "",
            filter = ListRuleFilter.CONFLICT,
            sort = ListRuleSort.DEFAULT,
            listType = DomainListType.DENYLIST,
            oppositeActiveLower = setOf("beta.conflict.example"),
        )
        assertEquals(listOf("beta.conflict.example"), conflictsOnly.map { it.id })

        val sortedDescQuery = filterAndSortDomainRules(
            rules = sampleRules,
            query = ".example",
            filter = ListRuleFilter.ACTIVE,
            sort = ListRuleSort.NAME_DESC,
            listType = DomainListType.DENYLIST,
            oppositeActiveLower = emptySet(),
        )
        assertEquals(listOf("zeta.example", "beta.conflict.example"), sortedDescQuery.map { it.id })
    }

    @Test
    fun `settingsMatchesQuery requires every whitespace token to match at least one term`() {
        assertTrue(settingsMatchesQuery("", "Backup", "Rollback"))
        assertTrue(settingsMatchesQuery("   ", "Backup"))
        assertTrue(settingsMatchesQuery("biometric lock", "App Lock", "Biometric authentication", "Fingerprint"))
        assertFalse(settingsMatchesQuery("biometric ecs", "App Lock", "Biometric authentication"))
        assertTrue(settingsMatchesQuery("ECS cname", "NextDNS Settings", "ecs", "cnameFlattening"))
    }

    @Test
    fun `profile controls show all non-beta features together while gating beta opt-in`() {
        val queryLogs = FeatureMetadata.fromDto(
            FeatureMetadataDto(key = "logs.enabled", section = "settings", isSimple = true),
        )
        val cacheBoost = queryLogs.copy(key = "performance.cacheBoost")
        val ecs = cacheBoost.copy(key = "performance.ecs", isSimple = false)
        val beta = queryLogs.copy(key = "beta.example", isBeta = true)

        assertTrue(queryLogs.isVisibleInProfileControls(betaEnabled = false))
        assertTrue(cacheBoost.isVisibleInProfileControls(betaEnabled = false))
        assertTrue(ecs.isVisibleInProfileControls(betaEnabled = false))
        assertFalse(beta.isVisibleInProfileControls(betaEnabled = false))
        assertTrue(beta.isVisibleInProfileControls(betaEnabled = true))
        assertTrue(beta.copy(isSimple = false).isVisibleInProfileControls(betaEnabled = true))
    }

    @Test
    fun `guide details visibility shows technical toggles and only gates beta opt-in`() {
        val queryLogs = FeatureMetadata.fromDto(
            FeatureMetadataDto(key = "logs.enabled", section = "settings", isSimple = true),
        )
        val cacheBoost = queryLogs.copy(key = "performance.cacheBoost", isSimple = true)
        val ecs = queryLogs.copy(key = "performance.ecs", isSimple = false)
        val beta = queryLogs.copy(key = "beta.example", isBeta = true)

        assertTrue(queryLogs.isVisibleInCurrentMode(betaEnabled = false))
        assertTrue(cacheBoost.isVisibleInCurrentMode(betaEnabled = false))
        assertTrue(ecs.isVisibleInCurrentMode(betaEnabled = false))
        assertFalse(beta.isVisibleInCurrentMode(betaEnabled = false))
        assertTrue(beta.isVisibleInCurrentMode(betaEnabled = true))
    }
}
