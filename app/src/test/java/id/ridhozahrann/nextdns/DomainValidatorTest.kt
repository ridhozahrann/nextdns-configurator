package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.util.extractDomainFromSharedText
import id.ridhozahrann.nextdns.core.util.hasLeadingWildcard
import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.core.util.parseBulkDomains
import id.ridhozahrann.nextdns.core.util.validateDomain
import id.ridhozahrann.nextdns.core.util.validateRewriteTarget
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

    @Test
    fun `parseBulkDomains handles multi-line, comments, commas, wildcards, and deduplication`() {
        val raw = """
            # comment line
            *.ads.example.com, tracker.example.com
            https://ADS.Example.COM/foo ; analytics.example.org # inline comment
            
            sub.test.net
        """.trimIndent()
        val parsed = parseBulkDomains(raw)
        assertEquals(
            listOf(
                "ads.example.com",
                "tracker.example.com",
                "analytics.example.org",
                "sub.test.net",
            ),
            parsed,
        )
    }

    @Test
    fun `validateRewriteTarget accepts IPv4, IPv6, and hostnames and rejects invalid targets`() {
        assertNull(validateRewriteTarget("192.168.1.10", isEnglish = true))
        assertNull(validateRewriteTarget("10.0.0.1", isEnglish = true))
        assertNull(validateRewriteTarget("fd00::1", isEnglish = true))
        assertNull(validateRewriteTarget("2001:db8:85a3::8a2e:370:7334", isEnglish = true))
        assertNull(validateRewriteTarget("home.example.com", isEnglish = true))

        assertNotNull(validateRewriteTarget("", isEnglish = true))
        assertNotNull(validateRewriteTarget("999.168.1.1", isEnglish = true))
        assertNotNull(validateRewriteTarget("192.168.01.1", isEnglish = true))
        assertNotNull(validateRewriteTarget("bad target", isEnglish = true))
        assertNotNull(validateRewriteTarget("not_valid_host", isEnglish = false))
    }

    @Test
    fun `extractDomainFromSharedText handles urls, shared prose, bare domains, and invalid input`() {
        assertEquals(
            "sub.example.com",
            extractDomainFromSharedText("https://sub.example.com/path?a=1#frag"),
        )
        assertEquals(
            "example.org",
            extractDomainFromSharedText("Check this out: https://Example.org/news, cool!"),
        )
        assertEquals(
            "tracker.example.net",
            extractDomainFromSharedText("tracker.example.net"),
        )
        assertNull(extractDomainFromSharedText("hello world without domains"))
        assertNull(extractDomainFromSharedText(""))
        assertNull(extractDomainFromSharedText(null))
    }
}
