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
    fun `profile controls separate basic and technical features while preserving opt-ins`() {
        val queryLogs = FeatureMetadata.fromDto(
            FeatureMetadataDto(key = "logs.enabled", section = "settings", isSimple = true),
        )
        val cacheBoost = queryLogs.copy(key = "performance.cacheBoost")
        val ecs = cacheBoost.copy(key = "performance.ecs", isSimple = false)
        val beta = queryLogs.copy(key = "beta.example", isBeta = true)

        assertTrue(queryLogs.isVisibleInProfileControls(advanced = false, modeEnabled = true, betaEnabled = true))
        assertFalse(queryLogs.isVisibleInProfileControls(advanced = true, modeEnabled = true, betaEnabled = true))
        assertFalse(cacheBoost.isVisibleInProfileControls(advanced = false, modeEnabled = true, betaEnabled = true))
        assertTrue(cacheBoost.isVisibleInProfileControls(advanced = true, modeEnabled = false, betaEnabled = false))
        assertFalse(ecs.isVisibleInProfileControls(advanced = true, modeEnabled = false, betaEnabled = false))
        assertTrue(ecs.isVisibleInProfileControls(advanced = true, modeEnabled = true, betaEnabled = false))
        assertFalse(beta.isVisibleInProfileControls(advanced = false, modeEnabled = false, betaEnabled = true))
        assertFalse(beta.isVisibleInProfileControls(advanced = true, modeEnabled = true, betaEnabled = false))
        assertTrue(beta.isVisibleInProfileControls(advanced = true, modeEnabled = false, betaEnabled = true))
        assertFalse(beta.copy(isSimple = false).isVisibleInProfileControls(advanced = true, modeEnabled = false, betaEnabled = true))
    }

    @Test
    fun `guide details visibility hides technical toggles outside advanced mode`() {
        val queryLogs = FeatureMetadata.fromDto(
            FeatureMetadataDto(key = "logs.enabled", section = "settings", isSimple = true),
        )
        val cacheBoost = queryLogs.copy(key = "performance.cacheBoost", isSimple = true)
        val ecs = queryLogs.copy(key = "performance.ecs", isSimple = false)
        val beta = queryLogs.copy(key = "beta.example", isBeta = true)

        assertTrue(queryLogs.isVisibleInCurrentMode(isAdvancedMode = false, betaEnabled = true))
        assertFalse(cacheBoost.isVisibleInCurrentMode(isAdvancedMode = false, betaEnabled = true))
        assertTrue(cacheBoost.isVisibleInCurrentMode(isAdvancedMode = true, betaEnabled = true))
        assertFalse(ecs.isVisibleInCurrentMode(isAdvancedMode = false, betaEnabled = true))
        assertTrue(ecs.isVisibleInCurrentMode(isAdvancedMode = true, betaEnabled = true))
        assertFalse(beta.isVisibleInCurrentMode(isAdvancedMode = false, betaEnabled = true))
        assertTrue(beta.isVisibleInCurrentMode(isAdvancedMode = true, betaEnabled = true))
        assertFalse(beta.isVisibleInCurrentMode(isAdvancedMode = true, betaEnabled = false))
    }
}
