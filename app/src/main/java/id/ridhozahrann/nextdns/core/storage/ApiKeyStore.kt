package id.ridhozahrann.nextdns.core.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.InvalidKeyException
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.IllegalBlockSizeException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class StoredAccountSummary(
    val id: String,
    val label: String,
    val maskedKeyHint: String,
)

data class StoredApiAccount(
    val id: String,
    val label: String,
    val apiKey: String,
) {
    fun toSummary(): StoredAccountSummary = StoredAccountSummary(
        id = id,
        label = label,
        maskedKeyHint = maskApiKeyHint(apiKey),
    )
}

sealed interface ApiKeyReadResult {
    data class Found(val apiKey: String) : ApiKeyReadResult
    data object NotFound : ApiKeyReadResult
    data object CorruptedOrReset : ApiKeyReadResult
    data object TransientError : ApiKeyReadResult
}

sealed interface AccountsReadResult {
    data class Found(
        val accounts: List<StoredApiAccount>,
        val activeAccountId: String,
    ) : AccountsReadResult

    data object NotFound : AccountsReadResult
    data object CorruptedOrReset : AccountsReadResult
    data object TransientError : AccountsReadResult
}

internal const val LEGACY_ACCOUNT_ID = "legacy_default"

internal fun maskApiKeyHint(apiKey: String): String {
    val trimmed = apiKey.trim()
    return if (trimmed.length >= 8) {
        "••••${trimmed.takeLast(4)}"
    } else {
        "••••"
    }
}

internal fun encodeAccountsVaultJson(
    accounts: List<StoredApiAccount>,
    activeAccountId: String?,
): String {
    val resolvedActive = activeAccountId
        ?.takeIf { id -> accounts.any { it.id == id } }
        ?: accounts.firstOrNull()?.id
        ?: ""
    val obj = buildJsonObject {
        put("v", 2)
        put("activeId", resolvedActive)
        put(
            "accounts",
            buildJsonArray {
                accounts.forEach { acc ->
                    add(
                        buildJsonObject {
                            put("id", acc.id)
                            put("label", acc.label)
                            put("apiKey", acc.apiKey)
                        },
                    )
                }
            },
        )
    }
    return obj.toString()
}

internal fun decodeAccountsVaultJson(rawJson: String): Pair<List<StoredApiAccount>, String>? {
    val root = runCatching { Json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
    val arr = root["accounts"] as? JsonArray ?: return null
    val parsed = arr.mapNotNull { elem ->
        val obj = elem as? JsonObject ?: return@mapNotNull null
        val id = (obj["id"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim().orEmpty()
        val label = (obj["label"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim().orEmpty()
        val apiKey = (obj["apiKey"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim().orEmpty()
        if (id.isEmpty() || apiKey.isEmpty()) null else StoredApiAccount(id = id, label = label, apiKey = apiKey)
    }.distinctBy { it.id }
    if (parsed.isEmpty()) return null
    val rawActive = (root["activeId"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
    val resolvedActive = rawActive?.takeIf { id -> parsed.any { it.id == id } } ?: parsed.first().id
    return parsed to resolvedActive
}

interface ApiKeyStore {
    suspend fun readApiKey(): String?
    suspend fun readApiKeyDetailed(): ApiKeyReadResult {
        val key = readApiKey()?.trim()
        return if (key.isNullOrEmpty()) ApiKeyReadResult.NotFound else ApiKeyReadResult.Found(key)
    }
    suspend fun writeApiKey(apiKey: String)
    suspend fun deleteApiKey()

    suspend fun readAccountsDetailed(): AccountsReadResult = when (val legacy = readApiKeyDetailed()) {
        is ApiKeyReadResult.Found -> {
            val acct = StoredApiAccount(id = LEGACY_ACCOUNT_ID, label = "", apiKey = legacy.apiKey)
            AccountsReadResult.Found(listOf(acct), acct.id)
        }
        ApiKeyReadResult.NotFound -> AccountsReadResult.NotFound
        ApiKeyReadResult.CorruptedOrReset -> AccountsReadResult.CorruptedOrReset
        ApiKeyReadResult.TransientError -> AccountsReadResult.TransientError
    }

    suspend fun saveAccounts(accounts: List<StoredApiAccount>, activeAccountId: String?) {
        val active = accounts.firstOrNull { it.id == activeAccountId } ?: accounts.firstOrNull()
        if (active == null) {
            deleteApiKey()
        } else {
            writeApiKey(active.apiKey)
        }
    }
}

/**
 * Stores `X-Api-Key` accounts encrypted with AES-256-GCM backed by hardware AndroidKeyStore.
 * Never logs or exposes plaintext API keys outside the encrypted store.
 */
class AndroidKeystoreApiKeyStore(context: Context) : ApiKeyStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override suspend fun readApiKey(): String? = when (val result = readApiKeyDetailed()) {
        is ApiKeyReadResult.Found -> result.apiKey
        else -> null
    }

    override suspend fun readApiKeyDetailed(): ApiKeyReadResult = withContext(Dispatchers.IO) {
        if (prefs.contains(KEY_ACCOUNTS_VAULT)) {
            when (val accounts = readAccountsDetailedInternal()) {
                is AccountsReadResult.Found -> {
                    val active = accounts.accounts.firstOrNull { it.id == accounts.activeAccountId }
                        ?: accounts.accounts.firstOrNull()
                    if (active == null) ApiKeyReadResult.NotFound else ApiKeyReadResult.Found(active.apiKey)
                }
                AccountsReadResult.NotFound -> ApiKeyReadResult.NotFound
                AccountsReadResult.CorruptedOrReset -> ApiKeyReadResult.CorruptedOrReset
                AccountsReadResult.TransientError -> ApiKeyReadResult.TransientError
            }
        } else {
            decryptBlob(KEY_CIPHERTEXT)
        }
    }

    override suspend fun readAccountsDetailed(): AccountsReadResult = withContext(Dispatchers.IO) {
        readAccountsDetailedInternal()
    }

    private fun readAccountsDetailedInternal(): AccountsReadResult {
        if (prefs.contains(KEY_ACCOUNTS_VAULT)) {
            return when (val decrypted = decryptBlob(KEY_ACCOUNTS_VAULT)) {
                is ApiKeyReadResult.Found -> {
                    val decoded = decodeAccountsVaultJson(decrypted.apiKey)
                    if (decoded == null) {
                        prefs.edit().remove(KEY_ACCOUNTS_VAULT).apply()
                        AccountsReadResult.CorruptedOrReset
                    } else {
                        AccountsReadResult.Found(accounts = decoded.first, activeAccountId = decoded.second)
                    }
                }
                ApiKeyReadResult.NotFound -> AccountsReadResult.NotFound
                ApiKeyReadResult.CorruptedOrReset -> AccountsReadResult.CorruptedOrReset
                ApiKeyReadResult.TransientError -> AccountsReadResult.TransientError
            }
        }

        return when (val legacy = decryptBlob(KEY_CIPHERTEXT)) {
            is ApiKeyReadResult.Found -> {
                val migrated = StoredApiAccount(id = LEGACY_ACCOUNT_ID, label = "", apiKey = legacy.apiKey)
                runCatching { persistVault(listOf(migrated), migrated.id) }
                AccountsReadResult.Found(listOf(migrated), migrated.id)
            }
            ApiKeyReadResult.NotFound -> AccountsReadResult.NotFound
            ApiKeyReadResult.CorruptedOrReset -> AccountsReadResult.CorruptedOrReset
            ApiKeyReadResult.TransientError -> AccountsReadResult.TransientError
        }
    }

    override suspend fun saveAccounts(
        accounts: List<StoredApiAccount>,
        activeAccountId: String?,
    ) = withContext(Dispatchers.IO) {
        if (accounts.isEmpty()) {
            prefs.edit()
                .remove(KEY_ACCOUNTS_VAULT)
                .remove(KEY_CIPHERTEXT)
                .apply()
        } else {
            persistVault(accounts, activeAccountId)
        }
    }

    override suspend fun writeApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            deleteApiKey()
            return
        }
        saveAccounts(listOf(StoredApiAccount(id = LEGACY_ACCOUNT_ID, label = "", apiKey = trimmed)), LEGACY_ACCOUNT_ID)
    }

    override suspend fun deleteApiKey() = withContext(Dispatchers.IO) {
        prefs.edit()
            .remove(KEY_ACCOUNTS_VAULT)
            .remove(KEY_CIPHERTEXT)
            .apply()
    }

    private fun decryptBlob(prefKey: String): ApiKeyReadResult {
        val encoded = prefs.getString(prefKey, null) ?: return ApiKeyReadResult.NotFound
        val parts = encoded.split(':', limit = 2)
        if (parts.size != 2) {
            prefs.edit().remove(prefKey).apply()
            return ApiKeyReadResult.CorruptedOrReset
        }

        return try {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plaintext = String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8).trim()
            if (plaintext.isEmpty()) {
                prefs.edit().remove(prefKey).apply()
                ApiKeyReadResult.CorruptedOrReset
            } else {
                ApiKeyReadResult.Found(plaintext)
            }
        } catch (e: Exception) {
            val isPermanentCryptoFailure = e is AEADBadTagException ||
                e is BadPaddingException ||
                e is IllegalBlockSizeException ||
                e is InvalidKeyException ||
                e is IllegalArgumentException
            if (isPermanentCryptoFailure) {
                // Ciphertext or hardware key was permanently invalidated/corrupted; clear unreadable blob.
                prefs.edit().remove(prefKey).apply()
                ApiKeyReadResult.CorruptedOrReset
            } else {
                // Keep ciphertext intact on transient AndroidKeyStore/provider failures so a retry can succeed.
                ApiKeyReadResult.TransientError
            }
        }
    }

    private fun persistVault(accounts: List<StoredApiAccount>, activeAccountId: String?) {
        val payload = encodeAccountsVaultJson(accounts, activeAccountId)
        try {
            encryptAndPersistBlob(KEY_ACCOUNTS_VAULT, payload, removeLegacyKey = true)
        } catch (_: GeneralSecurityException) {
            deleteSecretKey()
            encryptAndPersistBlob(KEY_ACCOUNTS_VAULT, payload, removeLegacyKey = true)
        }
    }

    private fun encryptAndPersistBlob(
        prefKey: String,
        plaintext: String,
        removeLegacyKey: Boolean = false,
    ) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encrypted = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val ivBase64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val cipherBase64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        val editor = prefs.edit().putString(prefKey, "$ivBase64:$cipherBase64")
        if (removeLegacyKey) {
            editor.remove(KEY_CIPHERTEXT)
        }
        editor.apply()
    }

    private fun deleteSecretKey() {
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE,
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "nextdns_api_key_aes_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
        const val PREFS_NAME = "nextdns_secure_vault"
        const val KEY_CIPHERTEXT = "encrypted_api_key"
        const val KEY_ACCOUNTS_VAULT = "encrypted_accounts_v2"
    }
}

class InMemoryApiKeyStore(initialKey: String? = null) : ApiKeyStore {
    private var accounts: List<StoredApiAccount> = initialKey
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { listOf(StoredApiAccount(id = LEGACY_ACCOUNT_ID, label = "", apiKey = it)) }
        ?: emptyList()
    private var activeId: String? = accounts.firstOrNull()?.id

    override suspend fun readApiKey(): String? =
        accounts.firstOrNull { it.id == activeId }?.apiKey ?: accounts.firstOrNull()?.apiKey

    override suspend fun readAccountsDetailed(): AccountsReadResult {
        if (accounts.isEmpty()) return AccountsReadResult.NotFound
        val resolvedActive = activeId?.takeIf { id -> accounts.any { it.id == id } } ?: accounts.first().id
        return AccountsReadResult.Found(accounts = accounts, activeAccountId = resolvedActive)
    }

    override suspend fun saveAccounts(accounts: List<StoredApiAccount>, activeAccountId: String?) {
        this.accounts = accounts.toList()
        this.activeId = activeAccountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id
    }

    override suspend fun writeApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            deleteApiKey()
            return
        }
        val single = StoredApiAccount(id = LEGACY_ACCOUNT_ID, label = "", apiKey = trimmed)
        accounts = listOf(single)
        activeId = single.id
    }

    override suspend fun deleteApiKey() {
        accounts = emptyList()
        activeId = null
    }
}
