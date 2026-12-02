package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.core.util.validateDomain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DomainValidatorTest {

    @Test
    fun `valid domains, Punycode, wildcard stripping, and Denylist bare TLDs work per API rules`() {
        assertNull(validateDomain("example.com"))
        assertNull(validateDomain("sub.domain.co.id"))
        assertNull(validateDomain("*.ads.example.com"))
        assertEquals("ads.example.com", normalizeDomainInput("*.ads.example.com"))
        assertEquals("xn--mnchen-3ya.de", normalizeDomainInput("MÜnchen.DE"))
        assertNull(validateDomain("https://Tracker.Example.COM/path"))
        assertEquals("tracker.example.com", normalizeDomainInput("https://Tracker.Example.COM/path/to/file"))
        assertNotNull(validateDomain("zip", allowBareTld = false))
        assertNull(validateDomain(".zip", allowBareTld = true))
        assertEquals("zip", normalizeDomainInput(".ZIP"))
    }

    @Test
    fun `invalid domains return descriptive Indonesian error`() {
        assertNotNull(validateDomain(""))
        assertNotNull(validateDomain("localhost"))
        assertNotNull(validateDomain("bad domain.com"))
        assertNotNull(validateDomain("example.123"))
        assertNotNull(validateDomain("-bad.com"))
    }
}
