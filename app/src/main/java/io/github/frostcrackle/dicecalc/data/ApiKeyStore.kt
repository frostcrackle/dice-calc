package io.github.frostcrackle.dicecalc.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class ApiKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences("dice_calc_secure", Context.MODE_PRIVATE)

    fun load(): String? {
        val encoded = prefs.getString(KEY_API_KEY, null) ?: return null
        return runCatching { decrypt(encoded) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    fun save(apiKey: String): Boolean {
        val clean = apiKey.trim()
        if (clean.isEmpty()) {
            clear()
            return true
        }
        return runCatching {
            prefs.edit().putString(KEY_API_KEY, encrypt(clean)).apply()
            true
        }.getOrDefault(false)
    }

    fun clear() {
        prefs.edit().remove(KEY_API_KEY).apply()
    }

    fun isRandomOrgEnabled(): Boolean {
        return prefs.getBoolean(KEY_USE_RANDOM_ORG, true)
    }

    fun setRandomOrgEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_RANDOM_ORG, enabled).apply()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = iv + encrypted
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if (combined.size <= IV_SIZE) return ""
        val iv = combined.copyOfRange(0, IV_SIZE)
        val encrypted = combined.copyOfRange(IV_SIZE, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey?.let {
            return it
        }
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "dicecalc_random_org_key"
        const val KEY_API_KEY = "random_org_api_key"
        const val KEY_USE_RANDOM_ORG = "use_random_org"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
    }
}
