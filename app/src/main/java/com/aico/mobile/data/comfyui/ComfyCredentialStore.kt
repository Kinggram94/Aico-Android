package com.aico.mobile.data.comfyui

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Encrypts optional ComfyUI basic-auth passwords with an Android Keystore key. */
class ComfyCredentialStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("comfy_credentials", Context.MODE_PRIVATE)
    private val alias = "comfy_credential_key"

    fun key(baseUrl: String, username: String): String = "$baseUrl|$username"

    fun save(baseUrl: String, username: String, password: String) {
        val target = key(baseUrl, username)
        if (password.isBlank()) {
            prefs.edit().remove(target).apply()
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val payload = cipher.iv + cipher.doFinal(password.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString(target, Base64.encodeToString(payload, Base64.NO_WRAP))
            .apply()
    }

    fun load(baseUrl: String, username: String): String? {
        val target = key(baseUrl, username)
        val raw = prefs.getString(target, null) ?: return null
        return runCatching {
            val payload = Base64.decode(raw, Base64.NO_WRAP)
            val iv = payload.copyOfRange(0, 12)
            val body = payload.copyOfRange(12, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(body), Charsets.UTF_8)
        }.getOrElse {
            prefs.edit().remove(target).apply()
            null
        }
    }

    fun remove(baseUrl: String, username: String) {
        prefs.edit().remove(key(baseUrl, username)).apply()
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }
}
