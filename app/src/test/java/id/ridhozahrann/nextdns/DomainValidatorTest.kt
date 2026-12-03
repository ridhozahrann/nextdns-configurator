package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.util.hasLeadingWildcard
import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.core.util.validateDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainValidatorTest {

    @Test
    fun `valid domains, Punycode, wildcard stripping, underscore DNS labels, and Denylist bare TLDs work`() {
        assertNull(validateDomain("example.com"))
        assertNull(validateDomain("sub.domain.co.id"))
        assertNull(validateDomain("*.ads.example.com"))
        assertTrue(hasLeadingWildcard("*.ads.example.com"))
        assertTrue(hasLeadingWildcard("https://*.ads.example.com/path"))
        assertFalse(hasLeadingWildcard("ads.example.com"))
        assertEquals("ads.example.com", normalizeDomainInput("*.ads.example.com"))
        assertEquals("xn--mnchen-3ya.de", normalizeDomainInput("MÜnchen.DE"))
        assertNull(validateDomain("_dmarc.example.com"))
        assertNull(validateDomain("_sip._tcp.example.com"))
        assertNull(validateDomain("https://Tracker.Example.COM/path"))
        assertEquals("tracker.example.com", normalizeDomainInput("https://Tracker.Example.COM/path/to/file"))
        assertNotNull(validateDomain("zip", allowBareTld = false))
        assertNull(validateDomain(".zip", allowBareTld = true))
        assertEquals("zip", normalizeDomainInput(".ZIP"))
    }

    @Test
    fun `invalid domains and emails return descriptive errors`() {
        assertNotNull(validateDomain(""))
        assertNotNull(validateDomain("localhost"))
        assertNotNull(validateDomain("bad domain.com"))
        assertNotNull(validateDomain("example.123"))
        assertNotNull(validateDomain("-bad.com"))
        assertNotNull(validateDomain("example._com"))
        assertTrue(validateDomain("user@example.com", isEnglish = true)!!.contains("email", ignoreCase = true))
        assertTrue(validateDomain("user@example.com", isEnglish = false)!!.contains("email", ignoreCase = true))
    }
}
