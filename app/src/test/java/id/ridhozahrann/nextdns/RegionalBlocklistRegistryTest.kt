package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.data.guide.RegionDetectionSource
import id.ridhozahrann.nextdns.data.guide.RegionalBlocklistRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegionalBlocklistRegistryTest {

    @Test
    fun `resolves regional blocklists from device locale without GPS or network`() {
        val id = RegionalBlocklistRegistry.resolve(overrideCode = null, localeCountry = "ID", timezoneId = "UTC")
        assertEquals(RegionDetectionSource.DEVICE_LOCALE, id.source)
        assertEquals("ID", id.matchedSignal)
        assertEquals(listOf("abpindo"), id.preset?.blocklists?.map { it.id })

        val vn = RegionalBlocklistRegistry.resolve(overrideCode = null, localeCountry = "vn", timezoneId = "UTC")
        assertEquals(RegionDetectionSource.DEVICE_LOCALE, vn.source)
        assertEquals("VN", vn.matchedSignal)
        assertEquals(listOf("abpvn-list", "hostsvn"), vn.preset?.blocklists?.map { it.id })

        val jp = RegionalBlocklistRegistry.resolve(overrideCode = null, localeCountry = "JP", timezoneId = "UTC")
        assertEquals(listOf("280blocker", "ad-wars"), jp.preset?.blocklists?.map { it.id })

        val de = RegionalBlocklistRegistry.resolve(overrideCode = null, localeCountry = "DE", timezoneId = "UTC")
        assertEquals(listOf("easylist-germany"), de.preset?.blocklists?.map { it.id })

        val sa = RegionalBlocklistRegistry.resolve(overrideCode = null, localeCountry = "SA", timezoneId = "UTC")
        assertEquals(listOf("liste-ar"), sa.preset?.blocklists?.map { it.id })
    }

    @Test
    fun `falls back to device timezone when locale is English US and returns global otherwise`() {
        val jakarta = RegionalBlocklistRegistry.resolve(
            overrideCode = null,
            localeCountry = "US",
            timezoneId = "Asia/Jakarta",
        )
        assertEquals(RegionDetectionSource.DEVICE_TIMEZONE, jakarta.source)
        assertEquals("Asia/Jakarta", jakarta.matchedSignal)
        assertEquals("ID", jakarta.preset?.code)

        val tokyo = RegionalBlocklistRegistry.resolve(
            overrideCode = null,
            localeCountry = "US",
            timezoneId = "Asia/Tokyo",
        )
        assertEquals(RegionDetectionSource.DEVICE_TIMEZONE, tokyo.source)
        assertEquals("JP", tokyo.preset?.code)

        val us = RegionalBlocklistRegistry.resolve(
            overrideCode = null,
            localeCountry = "US",
            timezoneId = "America/New_York",
            preferIndonesianFallback = false,
        )
        assertEquals(RegionDetectionSource.GLOBAL_FALLBACK, us.source)
        assertNull(us.preset)
    }

    @Test
    fun `respects manual preset and manual global overrides and registry entries stay unique`() {
        val manualJp = RegionalBlocklistRegistry.resolve(
            overrideCode = "JP",
            localeCountry = "ID",
            timezoneId = "Asia/Jakarta",
        )
        assertEquals(RegionDetectionSource.MANUAL_PRESET, manualJp.source)
        assertEquals("JP", manualJp.preset?.code)

        val manualGlobal = RegionalBlocklistRegistry.resolve(
            overrideCode = RegionalBlocklistRegistry.MANUAL_GLOBAL_CODE,
            localeCountry = "ID",
            timezoneId = "Asia/Jakarta",
            preferIndonesianFallback = true,
        )
        assertEquals(RegionDetectionSource.MANUAL_GLOBAL, manualGlobal.source)
        assertNull(manualGlobal.preset)

        val codes = RegionalBlocklistRegistry.presets.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
        for (preset in RegionalBlocklistRegistry.presets) {
            assertTrue(preset.blocklists.isNotEmpty())
            for (entry in preset.blocklists) {
                assertNotNull(RegionalBlocklistRegistry.findEntryByBlocklistId(entry.id))
            }
        }
    }
}
