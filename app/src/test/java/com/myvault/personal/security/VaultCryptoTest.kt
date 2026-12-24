package com.myvault.personal.security

import com.myvault.personal.security.encryption.KeystoreHelper
import com.myvault.personal.security.encryption.VaultCrypto
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.GeneralSecurityException
import java.util.Random
import javax.crypto.spec.SecretKeySpec

class VaultCryptoTest {

    private val testAesKey = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")

    @Before
    fun setUp() {
        KeystoreHelper.setTestMasterKey(testAesKey)
    }

    @After
    fun tearDown() {
        KeystoreHelper.setTestMasterKey(null)
    }

    @Test
    fun testSmallStreamEncryptionAndDecryptionMatches() {
        val originalData = "Aadhaar Card Document Content - Verified 2026".toByteArray(Charsets.UTF_8)
        val encryptedOut = ByteArrayOutputStream()

        VaultCrypto.encryptStream(ByteArrayInputStream(originalData), encryptedOut)
        val cipherBytes = encryptedOut.toByteArray()

        // 12 bytes IV + data + 16 bytes GCM tag
        assertEquals(originalData.size + 12 + 16, cipherBytes.size)

        val decryptedOut = ByteArrayOutputStream()
        VaultCrypto.decryptStream(ByteArrayInputStream(cipherBytes), decryptedOut)

        assertArrayEquals("Decrypted data must match original", originalData, decryptedOut.toByteArray())
    }

    @Test
    fun testMultiChunkLargeStreamDecryptionMatches() {
        // 256 KB spanning four 64KB buffer chunks
        val size = 256 * 1024
        val originalData = ByteArray(size)
        Random(42).nextBytes(originalData)

        val encryptedOut = ByteArrayOutputStream()
        VaultCrypto.encryptStream(ByteArrayInputStream(originalData), encryptedOut)
        val cipherBytes = encryptedOut.toByteArray()

        val decryptedOut = ByteArrayOutputStream()
        VaultCrypto.decryptStream(ByteArrayInputStream(cipherBytes), decryptedOut)

        assertArrayEquals("Large multi-chunk decrypted data must match original byte-for-byte", originalData, decryptedOut.toByteArray())
    }

    @Test
    fun testCorruptedCiphertextThrowsSecurityException() {
        val originalData = "Sensitive bank statement payload".toByteArray(Charsets.UTF_8)
        val encryptedOut = ByteArrayOutputStream()
        VaultCrypto.encryptStream(ByteArrayInputStream(originalData), encryptedOut)
        val cipherBytes = encryptedOut.toByteArray()

        // Corrupt a byte in the encrypted ciphertext
        cipherBytes[cipherBytes.size - 5] = (cipherBytes[cipherBytes.size - 5] + 1).toByte()

        val decryptedOut = ByteArrayOutputStream()
        assertThrows(GeneralSecurityException::class.java) {
            VaultCrypto.decryptStream(ByteArrayInputStream(cipherBytes), decryptedOut)
        }
    }

    @Test
    fun testMissingIvThrowsIllegalArgumentException() {
        val truncatedIv = ByteArray(8) // Needs 12 bytes
        val decryptedOut = ByteArrayOutputStream()
        assertThrows(IllegalArgumentException::class.java) {
            VaultCrypto.decryptStream(ByteArrayInputStream(truncatedIv), decryptedOut)
        }
    }

    @Test
    fun testFileEncryptionAndDecryption() {
        val tempSrc = File.createTempFile("vault_test_src_", ".tmp")
        val tempEnc = File.createTempFile("vault_test_enc_", ".enc")
        val tempDec = File.createTempFile("vault_test_dec_", ".tmp")

        try {
            val sampleContent = "Testing direct file-to-file streaming encryption and decryption".toByteArray(Charsets.UTF_8)
            tempSrc.writeBytes(sampleContent)

            VaultCrypto.encryptFile(tempSrc, tempEnc)
            assertTrue("Encrypted file must exist and be non-empty", tempEnc.exists() && tempEnc.length() > 0)

            VaultCrypto.decryptFile(tempEnc, tempDec)
            assertTrue("Decrypted file must exist", tempDec.exists())

            val decryptedContent = tempDec.readBytes()
            assertArrayEquals("File content must match", sampleContent, decryptedContent)
        } finally {
            tempSrc.delete()
            tempEnc.delete()
            tempDec.delete()
        }
    }
}
