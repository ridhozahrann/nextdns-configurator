package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.storage.AppLockTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {

    @Test
    fun `AppLockTimeout defaults to 5 minutes, parses IDs safely, and exposes localized labels`() {
        assertEquals(AppLockTimeout.FIVE_MINUTES, AppLockTimeout.DEFAULT)
        assertEquals(AppLockTimeout.FIVE_MINUTES, AppLockTimeout.fromId(null))
        assertEquals(AppLockTimeout.FIVE_MINUTES, AppLockTimeout.fromId("unknown"))
        assertEquals(AppLockTimeout.IMMEDIATE, AppLockTimeout.fromId(" IMMEDIATE "))
        assertEquals(AppLockTimeout.ONE_MINUTE, AppLockTimeout.fromId("1m"))
        assertEquals(AppLockTimeout.FIVE_MINUTES, AppLockTimeout.fromId("5m"))
        assertEquals(AppLockTimeout.FIFTEEN_MINUTES, AppLockTimeout.fromId("15m"))

        assertEquals(0L, AppLockTimeout.IMMEDIATE.timeoutMillis)
        assertEquals(60_000L, AppLockTimeout.ONE_MINUTE.timeoutMillis)
        assertEquals(300_000L, AppLockTimeout.FIVE_MINUTES.timeoutMillis)
        assertEquals(900_000L, AppLockTimeout.FIFTEEN_MINUTES.timeoutMillis)

        AppLockTimeout.entries.forEach { option ->
            assertTrue(option.localizedLabel(isEnglish = true).isNotBlank())
            assertTrue(option.localizedLabel(isEnglish = false).isNotBlank())
            assertTrue(option.localizedSubtitle(isEnglish = true).isNotBlank())
            assertTrue(option.localizedSubtitle(isEnglish = false).isNotBlank())
        }
        assertEquals("5 Menit", AppLockTimeout.FIVE_MINUTES.localizedLabel(isEnglish = false))
        assertEquals("5 minutes", AppLockTimeout.FIVE_MINUTES.localizedLabel(isEnglish = true))
    }
}
