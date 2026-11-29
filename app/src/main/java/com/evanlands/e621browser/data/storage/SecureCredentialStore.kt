package com.evanlands.e621browser.data.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecureCredentialStore(context: Context) {
    private val prefs = context.getSharedPreferences("e621_secure_creds", Context.MODE_PRIVATE)
    private val keyAlias = "com.evanlands.e621browser.apikey"
    private val encryptedKeyPref = "encrypted_api_key"
    private val ivPref = "encrypted_api_key_iv"
    private val fallbackPref = "e621_api_key_fallback"

    fun saveApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            prefs.edit()
                .remove(encryptedKeyPref)
                .remove(ivPref)
                .remove(fallbackPref)
                .apply()
            return
        }

        val encrypted = runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(cipherBytes, Base64.NO_WRAP) to
                Base64.encodeToString(iv, Base64.NO_WRAP)
        }.getOrNull()

        if (encrypted != null) {
            prefs.edit()
                .putString(encryptedKeyPref, encrypted.first)
                .putString(ivPref, encrypted.second)
                .remove(fallbackPref)
                .apply()
        } else {
            prefs.edit()
                .putString(fallbackPref, trimmed)
                .apply()
        }
    }

    fun loadApiKey(): String {
        val enc = prefs.getString(encryptedKeyPref, null)
        val ivStr = prefs.getString(ivPref, null)
        if (!enc.isNullOrEmpty() && !ivStr.isNullOrEmpty()) {
            val decrypted = runCatching {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                val spec = GCMParameterSpec(128, Base64.decode(ivStr, Base64.NO_WRAP))
                cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec)
                val bytes = cipher.doFinal(Base64.decode(enc, Base64.NO_WRAP))
                String(bytes, Charsets.UTF_8)
            }.getOrNull()
            if (decrypted != null) return decrypted
        }
        return prefs.getString(fallbackPref, null) ?: ""
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
