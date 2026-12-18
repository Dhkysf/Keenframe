package io.github.dhkysf.keenframe.settings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.dhkysf.keenframe.core.scan.ScanProvider
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import java.util.Locale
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

    private fun prefKeyFor(provider: ScanProvider): Preferences.Key<String> =
        if (provider == ScanProvider.GEMINI) {
            stringPreferencesKey("encrypted_api_key")
        } else {
            stringPreferencesKey("encrypted_api_key_${provider.name.lowercase(Locale.ROOT)}")
        }

    private fun keyAliasFor(provider: ScanProvider): String =
        if (provider == ScanProvider.GEMINI) {
            KEY_ALIAS
        } else {
            "${KEY_ALIAS}_${provider.name.lowercase(Locale.ROOT)}"
        }

    suspend fun loadMeta(provider: ScanProvider): Pair<ApiKeyMeta, Boolean> {
        val stored = readStored(provider) ?: return ApiKeyMeta() to false
        return try {
            val plain = decrypt(provider, stored)
            ApiKeyMeta(hasKey = true, last4 = plain.takeLast(4)) to false
        } catch (_: Exception) {
            clearStoredAndKeystore(provider)
            ApiKeyMeta() to true
        }
    }

    suspend fun saveKey(provider: ScanProvider, rawKey: String): Result<ApiKeyMeta> {
        val trimmed = rawKey.trim()
        require(trimmed.isNotEmpty()) { "API key must not be empty" }
        val encoded = try {
            encrypt(provider, trimmed)
        } catch (e: Exception) {
            if (e !is GeneralSecurityException && e !is IllegalStateException && e !is ProviderException) {
                throw e
            }
            Log.w("Keenframe", "Keystore encrypt failed for ${provider.name}: ${e.javaClass.simpleName}, retrying")
            deleteKeystoreAlias(provider)
            try {
                encrypt(provider, trimmed)
            } catch (retryError: Exception) {
                if (retryError !is GeneralSecurityException &&
                    retryError !is IllegalStateException &&
                    retryError !is ProviderException
                ) {
                    throw retryError
                }
                Log.w(
                    "Keenframe",
                    "Keystore encrypt retry failed for ${provider.name}: ${retryError.javaClass.simpleName}"
                )
                return Result.failure(retryError)
            }
        }
        return try {
            dataStore.edit { prefs ->
                prefs[prefKeyFor(provider)] = encoded
            }
            Result.success(ApiKeyMeta(hasKey = true, last4 = trimmed.takeLast(4)))
        } catch (e: IOException) {
            Log.w("Keenframe", "Keystore DataStore write failed for ${provider.name}: ${e.javaClass.simpleName}")
            Result.failure(e)
        }
    }

    suspend fun removeKey(provider: ScanProvider) {
        clearStoredAndKeystore(provider)
    }

    suspend fun <T> withKey(
        provider: ScanProvider,
        onMissing: suspend () -> T,
        onCorrupted: suspend () -> T,
        block: suspend (String) -> T
    ): T {
        val stored = readStored(provider) ?: return onMissing()
        val plain = try {
            decrypt(provider, stored)
        } catch (_: Exception) {
            clearStoredAndKeystore(provider)
            return onCorrupted()
        }
        return block(plain)
    }

    private suspend fun readStored(provider: ScanProvider): String? {
        val prefs = dataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .first()
        return prefs[prefKeyFor(provider)]
    }

    private suspend fun clearStoredAndKeystore(provider: ScanProvider) {
        dataStore.edit { prefs ->
            prefs.remove(prefKeyFor(provider))
        }
        deleteKeystoreAlias(provider)
    }

    private fun deleteKeystoreAlias(provider: ScanProvider) {
        runCatching {
            val alias = keyAliasFor(provider)
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (ks.containsAlias(alias)) {
                ks.deleteEntry(alias)
            }
        }
    }

    private fun getOrCreateKey(provider: ScanProvider): SecretKey {
        val alias = keyAliasFor(provider)
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(alias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun getExistingKey(provider: ScanProvider): SecretKey {
        val alias = keyAliasFor(provider)
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        return ks.getKey(alias, null) as? SecretKey
            ?: throw IllegalStateException("Keystore key missing")
    }

    private fun encrypt(provider: ScanProvider, plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey(provider))
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    }

    private fun decrypt(provider: ScanProvider, encoded: String): String {
        val sep = encoded.indexOf(':')
        if (sep <= 0) throw IllegalArgumentException("Malformed key payload")
        val iv = Base64.decode(encoded.substring(0, sep), Base64.NO_WRAP)
        val ciphertext = Base64.decode(encoded.substring(sep + 1), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getExistingKey(provider), GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(ciphertext)
        return String(plainBytes, Charsets.UTF_8)
    }

    private companion object {
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val KEY_ALIAS = "keenframe_api_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
