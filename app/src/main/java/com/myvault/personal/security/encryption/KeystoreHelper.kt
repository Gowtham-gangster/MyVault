package com.myvault.personal.security.encryption

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Handles Android Keystore operations for AES-256-GCM master key generation and retrieval.
 * Keys never leave the hardware-backed Keystore or secure enclave where supported.
 */
object KeystoreHelper {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val MASTER_KEY_ALIAS = "MyVault_Master_AES256"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH = 128

    @Volatile
    private var cachedMasterKey: SecretKey? = null

    init {
        ensureMasterKeyExists()
    }

    @Synchronized
    fun ensureMasterKeyExists() {
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (!keyStore.containsAlias(MASTER_KEY_ALIAS)) {
                val keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    ANDROID_KEYSTORE
                )
                val spec = KeyGenParameterSpec.Builder(
                    MASTER_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build()

                keyGenerator.init(spec)
                keyGenerator.generateKey()
                cachedMasterKey = null
            }
        } catch (_: Exception) {
            // AndroidKeyStore is unavailable in host JVM unit test environment
        }
    }

    @androidx.annotation.VisibleForTesting
    fun setTestMasterKey(key: SecretKey?) {
        cachedMasterKey = key
    }

    @Synchronized
    fun getMasterKey(): SecretKey {
        cachedMasterKey?.let { return it }
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (!keyStore.containsAlias(MASTER_KEY_ALIAS)) {
            ensureMasterKeyExists()
        }
        val entry = keyStore.getEntry(MASTER_KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            ?: run {
                ensureMasterKeyExists()
                val refreshedStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
                refreshedStore.getEntry(MASTER_KEY_ALIAS, null) as KeyStore.SecretKeyEntry
            }
        val key = entry.secretKey
        cachedMasterKey = key
        return key
    }

    /**
     * Determines whether the active encryption key is backed by hardware (TEE / StrongBox).
     * Distinguishes true hardware security from software fallback.
     */
    fun isHardwareBacked(): Boolean {
        return try {
            val key = getMasterKey()
            val factory = javax.crypto.SecretKeyFactory.getInstance(key.algorithm, ANDROID_KEYSTORE)
            val keyInfo = factory.getKeySpec(key, android.security.keystore.KeyInfo::class.java) as android.security.keystore.KeyInfo
            keyInfo.isInsideSecureHardware
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Accurate security description based on dynamic hardware verification.
     */
    fun getKeystoreSecurityDescription(): String {
        return if (isHardwareBacked()) {
            "Hardware-backed Android Keystore (TEE)"
        } else {
            "Android Keystore (AES-256-GCM)"
        }
    }

    @Synchronized
    fun getEncryptCipher(): Cipher {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getMasterKey())
        return cipher
    }

    @Synchronized
    fun getDecryptCipher(iv: ByteArray): Cipher {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, getMasterKey(), spec)
        return cipher
    }
}
