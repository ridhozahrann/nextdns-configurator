package id.ridhozahrann.nextdns.core.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

sealed interface ApiKeyReadResult {
    data class Found(val apiKey: String) : ApiKeyReadResult
    data object NotFound : ApiKeyReadResult
    data object CorruptedOrReset : ApiKeyReadResult
    data object TransientError : ApiKeyReadResult
}

interface ApiKeyStore {
    suspend fun readApiKey(): String?
    suspend fun readApiKeyDetailed(): ApiKeyReadResult {
        val key = readApiKey()?.trim()
        return if (key.isNullOrEmpty()) ApiKeyReadResult.NotFound else ApiKeyReadResult.Found(key)
    }
    suspend fun writeApiKey(apiKey: String)
    suspend fun deleteApiKey()
}

/**
 * Stores `X-Api-Key` encrypted with AES-256-GCM backed by hardware AndroidKeyStore.
 * Never logs or exposes the plaintext API key outside the encrypted store.
 */
class AndroidKeystoreApiKeyStore(context: Context) : ApiKeyStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override suspend fun readApiKey(): String? = when (val result = readApiKeyDetailed()) {
        is ApiKeyReadResult.Found -> result.apiKey
        else -> null
    }

    override suspend fun readApiKeyDetailed(): ApiKeyReadResult = withContext(Dispatchers.IO) {
        val encoded = prefs.getString(KEY_CIPHERTEXT, null) ?: return@withContext ApiKeyReadResult.NotFound
        val parts = encoded.split(':', limit = 2)
        if (parts.size != 2) {
            prefs.edit().remove(KEY_CIPHERTEXT).apply()
            return@withContext ApiKeyReadResult.CorruptedOrReset
        }

        try {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plaintext = String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8).trim()
            if (plaintext.isEmpty()) {
                prefs.edit().remove(KEY_CIPHERTEXT).apply()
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
                prefs.edit().remove(KEY_CIPHERTEXT).apply()
                ApiKeyReadResult.CorruptedOrReset
            } else {
                // Keep ciphertext intact on transient AndroidKeyStore/provider failures so a retry can succeed.
                ApiKeyReadResult.TransientError
            }
        }
    }

    override suspend fun writeApiKey(apiKey: String) = withContext(Dispatchers.IO) {
        val trimmed = apiKey.trim()
        try {
            encryptAndPersist(trimmed)
        } catch (_: GeneralSecurityException) {
            deleteSecretKey()
            encryptAndPersist(trimmed)
        }
    }

    override suspend fun deleteApiKey() = withContext(Dispatchers.IO) {
        prefs.edit().remove(KEY_CIPHERTEXT).apply()
    }

    private fun encryptAndPersist(plaintext: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encrypted = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val ivBase64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val cipherBase64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        prefs.edit().putString(KEY_CIPHERTEXT, "$ivBase64:$cipherBase64").apply()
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
    }
}

class InMemoryApiKeyStore(initialKey: String? = null) : ApiKeyStore {
    private var key: String? = initialKey

    override suspend fun readApiKey(): String? = key

    override suspend fun writeApiKey(apiKey: String) {
        key = apiKey.trim()
    }

    override suspend fun deleteApiKey() {
        key = null
    }
}
