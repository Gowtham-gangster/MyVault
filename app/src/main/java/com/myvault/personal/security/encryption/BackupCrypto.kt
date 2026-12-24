package com.myvault.personal.security.encryption

import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Handles portable, password-based AES-256-GCM encryption for manual Vault backups.
 * File structure:
 * [4-byte MAGIC: 'M','V','B','K']
 * [2-byte VERSION: 0x00, 0x02]  (version 1 backups used 20,000 PBKDF2 rounds and can still be read)
 * [16-byte random SALT]
 * [12-byte random IV]
 * [Ciphertext + 16-byte GCM TAG]
 */
object BackupCrypto {

    private val MAGIC = byteArrayOf('M'.code.toByte(), 'V'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte())
    private const val VERSION: Short = 2
    private const val SALT_LENGTH = 16
    private const val IV_LENGTH = 12
    // Version 2: 600,000 rounds of PBKDF2-HMAC-SHA256 (current OWASP guidance).
    private const val PBKDF2_ITERATIONS = 600_000
    // Version 1 backups used 20,000 rounds. Kept only so those backups can still be restored.
    private const val LEGACY_PBKDF2_ITERATIONS_V1 = 20_000
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_TAG_LENGTH = 128

    fun encryptBackupStream(password: CharArray, input: InputStream, output: OutputStream) {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LENGTH).also { random.nextBytes(it) }
        val iv = ByteArray(IV_LENGTH).also { random.nextBytes(it) }

        val key = deriveKey(password, salt, PBKDF2_ITERATIONS)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.ENCRYPT_MODE, key, spec)

        // Write header
        output.write(MAGIC)
        output.write((VERSION.toInt() shr 8).toByte().toInt())
        output.write((VERSION.toInt() and 0xFF).toByte().toInt())
        output.write(salt)
        output.write(iv)

        val buffer = ByteArray(64 * 1024)
        var bytesRead: Int
        while (input.read(buffer).also { bytesRead = it } != -1) {
            val chunk = cipher.update(buffer, 0, bytesRead)
            if (chunk != null && chunk.isNotEmpty()) {
                output.write(chunk)
            }
        }
        val finalChunk = cipher.doFinal()
        if (finalChunk != null && finalChunk.isNotEmpty()) {
            output.write(finalChunk)
        }
        output.flush()
    }

    fun decryptBackupStream(password: CharArray, input: InputStream, output: OutputStream) {
        val magic = ByteArray(MAGIC.size)
        if (input.read(magic) != MAGIC.size || !magic.contentEquals(MAGIC)) {
            throw IllegalArgumentException("Not a valid MyVault backup file format")
        }

        val versionHigh = input.read()
        val versionLow = input.read()
        val version = ((versionHigh shl 8) or versionLow).toShort()
        val iterations = when (version.toInt()) {
            1 -> LEGACY_PBKDF2_ITERATIONS_V1
            2 -> PBKDF2_ITERATIONS
            else -> throw IllegalArgumentException("Unsupported backup version: $version")
        }

        val salt = ByteArray(SALT_LENGTH)
        if (input.read(salt) != SALT_LENGTH) {
            throw IllegalArgumentException("Corrupted backup: invalid salt")
        }

        val iv = ByteArray(IV_LENGTH)
        if (input.read(iv) != IV_LENGTH) {
            throw IllegalArgumentException("Corrupted backup: invalid IV")
        }

        val key = deriveKey(password, salt, iterations)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, key, spec)

        val buffer = ByteArray(64 * 1024)
        var bytesRead: Int
        while (input.read(buffer).also { bytesRead = it } != -1) {
            val chunk = cipher.update(buffer, 0, bytesRead)
            if (chunk != null && chunk.isNotEmpty()) {
                output.write(chunk)
            }
        }
        val finalChunk = cipher.doFinal()
        if (finalChunk != null && finalChunk.isNotEmpty()) {
            output.write(finalChunk)
        }
        output.flush()
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        val secretKey = factory.generateSecret(spec)
        return SecretKeySpec(secretKey.encoded, "AES")
    }
}
