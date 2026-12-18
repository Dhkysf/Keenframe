package io.github.dhkysf.keenframe.settings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.keyDataStore by preferencesDataStore(name = "keenframe_key")

data class ApiKeyMeta(
    val hasKey: Boolean = false,
    val last4: String = ""
)

class ApiKeyStore(context: Context) {

    private val dataStore = context.applicationContext.keyDataStore

    private object Keys {
        val ENCRYPTED_API_KEY = stringPreferencesKey("encrypted_api_key")
    }

    suspend fun loadMeta(): Pair<ApiKeyMeta, Boolean> {
        val stored = readStored() ?: return ApiKeyMeta() to false
        return try {
            val plain = decrypt(stored)
            ApiKeyMeta(hasKey = true, last4 = plain.takeLast(4)) to false
        } catch (_: Exception) {
            clearStoredAndKeystore()
            ApiKeyMeta() to true
        }
    }

    suspend fun saveKey(rawKey: String): ApiKeyMeta {
        val trimmed = rawKey.trim()
        require(trimmed.isNotEmpty()) { "API key must not be empty" }
        val encoded = encrypt(trimmed)
        dataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_API_KEY] = encoded
        }
        return ApiKeyMeta(hasKey = true, last4 = trimmed.takeLast(4))
    }

    suspend fun removeKey() {
        clearStoredAndKeystore()
    }

    suspend fun <T> withKey(
        onMissing: suspend () -> T,
        onCorrupted: suspend () -> T,
        block: suspend (String) -> T
    ): T {
        val stored = readStored() ?: return onMissing()
        val plain = try {
            decrypt(stored)
        } catch (_: Exception) {
            clearStoredAndKeystore()
            return onCorrupted()
        }
        return block(plain)
    }

    private suspend fun readStored(): String? {
        val prefs = dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .first()
        return prefs[Keys.ENCRYPTED_API_KEY]
    }

    private suspend fun clearStoredAndKeystore() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_API_KEY)
        }
        runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (ks.containsAlias(KEY_ALIAS)) {
                ks.deleteEntry(KEY_ALIAS)
            }
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun getExistingKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        return ks.getKey(KEY_ALIAS, null) as? SecretKey
            ?: throw IllegalStateException("Keystore key missing")
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val sep = encoded.indexOf(':')
        if (sep <= 0) throw IllegalArgumentException("Malformed key payload")
        val iv = Base64.decode(encoded.substring(0, sep), Base64.NO_WRAP)
        val ciphertext = Base64.decode(encoded.substring(sep + 1), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getExistingKey(), GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(ciphertext)
        return String(plainBytes, Charsets.UTF_8)
    }

    private companion object {
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val KEY_ALIAS = "keenframe_api_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
