package com.myvault.personal.security

import com.myvault.personal.security.encryption.BackupCrypto
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class BackupCryptoTest {

    @Test
    fun testBackupEncryptionAndDecryptionMatches() {
        val originalData = "MyVault Sensitive Data - Aadhaar 1234-5678-9012 - Secret Document".toByteArray(Charsets.UTF_8)
        val password = "MySuperSecretBackupPassword2026!".toCharArray()

        val encryptedStream = ByteArrayOutputStream()
        BackupCrypto.encryptBackupStream(password, ByteArrayInputStream(originalData), encryptedStream)

        val cipherBytes = encryptedStream.toByteArray()
        assertTrue("Ciphertext should be longer than plaintext due to header, salt, IV, and tag", cipherBytes.size > originalData.size)

        val decryptedStream = ByteArrayOutputStream()
        BackupCrypto.decryptBackupStream(password, ByteArrayInputStream(cipherBytes), decryptedStream)

        val decryptedData = decryptedStream.toByteArray()
        assertArrayEquals("Decrypted data must match original plaintext", originalData, decryptedData)
    }

    @Test
    fun testBackupDecryptionFailsWithWrongPassword() {
        val originalData = "Secret Financial Statement".toByteArray(Charsets.UTF_8)
        val correctPassword = "CorrectPassword123".toCharArray()
        val wrongPassword = "WrongPassword456".toCharArray()

        val encryptedStream = ByteArrayOutputStream()
        BackupCrypto.encryptBackupStream(correctPassword, ByteArrayInputStream(originalData), encryptedStream)

        val cipherBytes = encryptedStream.toByteArray()
        val decryptedStream = ByteArrayOutputStream()

        assertThrows(Exception::class.java) {
            BackupCrypto.decryptBackupStream(wrongPassword, ByteArrayInputStream(cipherBytes), decryptedStream)
        }
    }

    @Test
    fun testBackupFailsWithCorruptedData() {
        val originalData = "Test document integrity".toByteArray(Charsets.UTF_8)
        val password = "TestPassword".toCharArray()

        val encryptedStream = ByteArrayOutputStream()
        BackupCrypto.encryptBackupStream(password, ByteArrayInputStream(originalData), encryptedStream)

        val cipherBytes = encryptedStream.toByteArray()
        // Corrupt a byte in the payload
        cipherBytes[cipherBytes.size - 5] = (cipherBytes[cipherBytes.size - 5] + 1).toByte()

        val decryptedStream = ByteArrayOutputStream()
        assertThrows(Exception::class.java) {
            BackupCrypto.decryptBackupStream(password, ByteArrayInputStream(cipherBytes), decryptedStream)
        }
    }
}
