package com.nathargo.caloriefit.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Coffre local chiffré : clé AES-256 générée et stockée dans le Keystore Android,
 * chiffrement AES/GCM, fichier dans noBackupFilesDir (jamais sauvegardé vers le cloud).
 * V1 : lecture seule de Health Connect, les corrections restent 100 % locales et chiffrées.
 */
class SecureStore(private val context: Context) {

    private val key: SecretKey by lazy { getOrCreateKey() }

    private val vaultFile: File get() = File(context.noBackupFilesDir, VAULT_FILE_NAME)

    fun save(plain: ByteArray) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain)
        vaultFile.writeBytes(iv + encrypted)
    }

    fun load(): ByteArray? {
        if (!vaultFile.exists()) return null
        val all = vaultFile.readBytes()
        if (all.size <= IV_SIZE_BYTES) return null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, all, 0, IV_SIZE_BYTES))
        return cipher.doFinal(all, IV_SIZE_BYTES, all.size - IV_SIZE_BYTES)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "calorie_fit_vault"
        private const val VAULT_FILE_NAME = "vault.bin"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val IV_SIZE_BYTES = 12
    }
}
