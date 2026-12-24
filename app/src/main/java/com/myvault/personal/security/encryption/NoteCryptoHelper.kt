package com.myvault.personal.security.encryption

import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * Handles field-level authenticated AES-256-GCM encryption and decryption
 * for sensitive Note contents and titles stored in SQLite/Room.
 * Format: "ENC:" + Base64([12-byte IV + Ciphertext + 16-byte GCM Tag])
 */
object NoteCryptoHelper {

    private const val ENCRYPTION_PREFIX = "ENC:"

    /**
     * Encrypts plaintext string using AES-256-GCM with a fresh random IV.
     * Returns an empty string if input is blank.
     */
    fun encryptText(plainText: String): String {
        if (plainText.isEmpty()) return ""
        val bytes = plainText.toByteArray(StandardCharsets.UTF_8)
        val encrypted = VaultCrypto.encryptBytes(bytes)
        val base64 = Base64.getEncoder().encodeToString(encrypted)
        return ENCRYPTION_PREFIX + base64
    }

    /**
     * Decrypts ciphertext stored in SQLite.
     * Gracefully returns plaintext as-is if string does not have the "ENC:" prefix
     * to ensure seamless backward compatibility with existing notes.
     */
    fun decryptText(storedText: String): String {
        if (storedText.isEmpty()) return ""
        if (!isEncrypted(storedText)) {
            // Legacy unencrypted note (backward compatibility)
            return storedText
        }
        return try {
            val base64 = storedText.substring(ENCRYPTION_PREFIX.length)
            val encryptedBytes = Base64.getDecoder().decode(base64)
            val decryptedBytes = VaultCrypto.decryptBytes(encryptedBytes)
            String(decryptedBytes, StandardCharsets.UTF_8)
        } catch (_: Exception) {
            // Safe fallback if decryption fails (e.g. tampered data)
            ""
        }
    }

    /**
     * Checks if a stored string is encrypted.
     */
    fun isEncrypted(storedText: String): Boolean {
        return storedText.startsWith(ENCRYPTION_PREFIX)
    }
}
