package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.storage.AccountsReadResult
import id.ridhozahrann.nextdns.core.storage.ApiKeyReadResult
import id.ridhozahrann.nextdns.core.storage.InMemoryApiKeyStore
import id.ridhozahrann.nextdns.core.storage.LEGACY_ACCOUNT_ID
import id.ridhozahrann.nextdns.core.storage.StoredApiAccount
import id.ridhozahrann.nextdns.core.storage.decodeAccountsVaultJson
import id.ridhozahrann.nextdns.core.storage.encodeAccountsVaultJson
import id.ridhozahrann.nextdns.core.storage.maskApiKeyHint
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiKeyStoreVaultTest {

    @Test
    fun `encodeAccountsVaultJson and decodeAccountsVaultJson preserve accounts, labels, and active id`() {
        val accounts = listOf(
            StoredApiAccount(id = "acct_hp", label = "HP Android", apiKey = "abcd1234efgh5678"),
            StoredApiAccount(id = "acct_laptop", label = "Laptop Kerja \"Utama\"", apiKey = "zzzz9999yyyy8888"),
        )
        val encoded = encodeAccountsVaultJson(accounts, activeAccountId = "acct_laptop")
        val decoded = decodeAccountsVaultJson(encoded)

        assertTrue(decoded != null)
        assertEquals(2, decoded!!.first.size)
        assertEquals("acct_hp", decoded.first[0].id)
        assertEquals("HP Android", decoded.first[0].label)
        assertEquals("abcd1234efgh5678", decoded.first[0].apiKey)
        assertEquals("acct_laptop", decoded.first[1].id)
        assertEquals("Laptop Kerja \"Utama\"", decoded.first[1].label)
        assertEquals("acct_laptop", decoded.second)

        // Unknown active id safely falls back to first account
        val fallbackEncoded = encodeAccountsVaultJson(accounts, activeAccountId = "missing")
        val fallbackDecoded = decodeAccountsVaultJson(fallbackEncoded)!!
        assertEquals("acct_hp", fallbackDecoded.second)

        // Invalid JSON / empty accounts list returns null
        assertNull(decodeAccountsVaultJson("not-json"))
        assertNull(decodeAccountsVaultJson("""{"v":2,"activeId":"","accounts":[]}"""))
    }

    @Test
    fun `maskApiKeyHint obscures API key except last 4 chars when long enough`() {
        assertEquals("••••5678", maskApiKeyHint("abcd1234efgh5678"))
        assertEquals("••••", maskApiKeyHint("short"))
        assertEquals("••••", maskApiKeyHint("   "))
    }

    @Test
    fun `InMemoryApiKeyStore supports legacy single key and multi-account persistence`() = runTest {
        val legacyStore = InMemoryApiKeyStore("legacy_api_key_1234")
        val legacyRead = legacyStore.readAccountsDetailed()
        assertTrue(legacyRead is AccountsReadResult.Found)
        val foundLegacy = legacyRead as AccountsReadResult.Found
        assertEquals(1, foundLegacy.accounts.size)
        assertEquals(LEGACY_ACCOUNT_ID, foundLegacy.activeAccountId)
        assertEquals("legacy_api_key_1234", (legacyStore.readApiKeyDetailed() as ApiKeyReadResult.Found).apiKey)

        val hp = StoredApiAccount("acct_hp", "HP", "hp_key_000011112222")
        val laptop = StoredApiAccount("acct_laptop", "Laptop", "laptop_key_33334444")
        legacyStore.saveAccounts(listOf(hp, laptop), activeAccountId = laptop.id)

        val multiRead = legacyStore.readAccountsDetailed() as AccountsReadResult.Found
        assertEquals(2, multiRead.accounts.size)
        assertEquals(laptop.id, multiRead.activeAccountId)
        assertEquals("laptop_key_33334444", legacyStore.readApiKey())

        legacyStore.deleteApiKey()
        assertEquals(AccountsReadResult.NotFound, legacyStore.readAccountsDetailed())
        assertNull(legacyStore.readApiKey())
    }
}
