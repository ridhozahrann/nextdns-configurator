package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.util.AndroidPrivateDnsStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidPrivateDnsStatusTest {

    @Test
    fun `extracts profile ID and device label from NextDNS DoT hostnames`() {
        val bare = AndroidPrivateDnsStatus(
            isSupported = true,
            isPrivateDnsActive = true,
            serverHostname = "abc123.dns.nextdns.io",
        )
        assertTrue(bare.isNextDnsHostname)
        assertEquals("abc123", bare.extractedProfileId)
        assertNull(bare.extractedDeviceLabel)
        assertTrue(bare.matchesProfile("ABC123"))
        assertFalse(bare.isDifferentNextDnsProfile("abc123"))

        val withDevice = AndroidPrivateDnsStatus(
            isSupported = true,
            isPrivateDnsActive = true,
            serverHostname = "Pixel--9--Pro-abc123.dns.nextdns.io",
        )
        assertTrue(withDevice.isNextDnsHostname)
        assertEquals("abc123", withDevice.extractedProfileId)
        assertEquals("Pixel 9 Pro", withDevice.extractedDeviceLabel)
        assertTrue(withDevice.matchesProfile("abc123"))
        assertTrue(withDevice.isDifferentNextDnsProfile("xyz789"))

        val uppercase = AndroidPrivateDnsStatus(
            isSupported = true,
            isPrivateDnsActive = true,
            serverHostname = "Pixel--9-Abc123.DNS.NextDNS.io",
        )
        assertTrue(uppercase.isNextDnsHostname)
        assertEquals("Abc123", uppercase.extractedProfileId)
        assertEquals("Pixel 9", uppercase.extractedDeviceLabel)
        assertTrue(uppercase.matchesProfile("abc123"))
    }

    @Test
    fun `handles non-NextDNS and inactive Private DNS states safely`() {
        val quad9 = AndroidPrivateDnsStatus(
            isSupported = true,
            isPrivateDnsActive = true,
            serverHostname = "dns.quad9.net",
        )
        assertFalse(quad9.isNextDnsHostname)
        assertNull(quad9.extractedProfileId)
        assertNull(quad9.extractedDeviceLabel)
        assertFalse(quad9.matchesProfile("abc123"))
        assertFalse(quad9.isDifferentNextDnsProfile("abc123"))

        val off = AndroidPrivateDnsStatus(
            isSupported = true,
            isPrivateDnsActive = false,
            serverHostname = null,
        )
        assertFalse(off.isNextDnsHostname)
        assertNull(off.normalizedHostname)
        assertNull(off.extractedProfileId)
        assertTrue(off.isOff)
        assertFalse(off.isOpportunisticMode)

        val opportunistic = AndroidPrivateDnsStatus(
            isSupported = true,
            isPrivateDnsActive = true,
            serverHostname = null,
        )
        assertTrue(opportunistic.isOpportunisticMode)
        assertFalse(opportunistic.isOff)
        assertFalse(opportunistic.isNextDnsHostname)
    }

    @Test
    fun `detects reversed profileId-deviceName Private DNS format`() {
        val reversed = AndroidPrivateDnsStatus(
            isSupported = true,
            isPrivateDnsActive = true,
            serverHostname = "abc123-Pixel9.dns.nextdns.io",
        )
        assertTrue(reversed.isLikelyReversedFormat("abc123"))
        assertFalse(reversed.matchesProfile("abc123"))

        val normal = AndroidPrivateDnsStatus(
            isSupported = true,
            isPrivateDnsActive = true,
            serverHostname = "Pixel9-abc123.dns.nextdns.io",
        )
        assertFalse(normal.isLikelyReversedFormat("abc123"))
        assertTrue(normal.matchesProfile("abc123"))
    }
}
