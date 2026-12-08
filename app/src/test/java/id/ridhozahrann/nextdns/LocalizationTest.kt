package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.stringsFor
import id.ridhozahrann.nextdns.core.storage.AppLanguage
import id.ridhozahrann.nextdns.core.util.formatClockTime
import id.ridhozahrann.nextdns.core.util.formatLocationLabel
import id.ridhozahrann.nextdns.core.util.formatRetentionLabel
import id.ridhozahrann.nextdns.core.util.validateDomain
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationTest {

    @Test
    fun `stringsFor resolves En and Id accurately`() {
        val en = stringsFor(AppLanguage.EN)
        val id = stringsFor(AppLanguage.ID)

        assertTrue(en.isEnglish)
        assertFalse(id.isEnglish)

        assertEquals("Home", en.navHome)
        assertEquals("Beranda", id.navHome)
        assertEquals("Settings", en.navSettings)
        assertEquals("Setelan", id.navSettings)
        assertEquals(AppStrings.En, en)
        assertEquals(AppStrings.Id, id)
    }

    @Test
    fun `formatters and enums support both English and Indonesian`() {
        assertNull(validateDomain("example.com", isEnglish = true))
        assertTrue(validateDomain("invalid", isEnglish = true)!!.contains("example.com"))
        assertTrue(validateDomain("invalid", isEnglish = false)!!.contains("misalnya"))

        assertEquals("7 Days", formatRetentionLabel(604800, isEnglish = true))
        assertEquals("7 Hari", formatRetentionLabel(604800, isEnglish = false))

        assertEquals("Switzerland (CH)", formatLocationLabel("ch", isEnglish = true))
        assertEquals("Swiss (CH)", formatLocationLabel("ch", isEnglish = false))

        assertEquals("Allowlist (Allow)", DomainListType.ALLOWLIST.localizedLabel(true))
        assertEquals("Allowlist (Izinkan)", DomainListType.ALLOWLIST.localizedLabel(false))
        assertEquals("Denylist (Block)", DomainListType.DENYLIST.localizedLabel(true))
        assertEquals("Denylist (Blokir)", DomainListType.DENYLIST.localizedLabel(false))
        assertEquals("Allowlist", DomainListType.ALLOWLIST.shortLabel(true))
        assertEquals("Denylist", DomainListType.DENYLIST.shortLabel(false))
        assertEquals("Check", AppStrings.En.checkAction)
        assertEquals("Periksa", AppStrings.Id.checkAction)
        assertEquals("DNS Rewrites", AppStrings.En.controlRewrites)
        assertEquals("DNS Rewrites", AppStrings.Id.controlRewrites)
        assertEquals("Blocked", LogStatusFilter.BLOCKED.localizedLabel(true))
        assertEquals("Diblokir", LogStatusFilter.BLOCKED.localizedLabel(false))
        assertEquals("Balanced (PRO)", YokoffingTier.RECOMMENDED.localizedLabel(true))
        assertEquals("Disarankan", YokoffingTier.RECOMMENDED.localizedLabel(false))
    }

    @Test
    fun `formatClockTime and Sprint 1 trust copy behave accurately in En and Id`() {
        assertNull(formatClockTime(null))
        assertNull(formatClockTime(0L))
        val formatted = formatClockTime(1_700_000_000_000L)
        assertTrue(formatted != null && Regex("\\d{2}:\\d{2}").matches(formatted))

        assertEquals("Back", AppStrings.En.navigateBack)
        assertEquals("Kembali", AppStrings.Id.navigateBack)
        assertEquals("Matches preset", AppStrings.En.statusProtected)
        assertEquals("Sesuai preset", AppStrings.Id.statusProtected)
        assertFalse(AppStrings.En.dailyAppsSafe.contains("unobstructed", ignoreCase = true))
        assertTrue(AppStrings.En.checkForUpdatesSubtitle.contains("manual", ignoreCase = true))
        assertTrue(AppStrings.Id.checkForUpdatesSubtitle.contains("manual", ignoreCase = true))
    }
}
