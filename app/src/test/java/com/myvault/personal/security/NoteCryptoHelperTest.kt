package com.myvault.personal.security

import com.myvault.personal.security.encryption.KeystoreHelper
import com.myvault.personal.security.encryption.NoteCryptoHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import javax.crypto.spec.SecretKeySpec

class NoteCryptoHelperTest {

    private val testAesKey = SecretKeySpec(ByteArray(32) { (it * 3).toByte() }, "AES")

    @Before
    fun setUp() {
        KeystoreHelper.setTestMasterKey(testAesKey)
    }

    @After
    fun tearDown() {
        KeystoreHelper.setTestMasterKey(null)
    }

    @Test
    fun testEncryptAndDecryptNoteContent() {
        val originalTitle = "Confidential Bank Credentials"
        val originalContent = "Account: 9876543210\nIFSC: HDFC0001234\nPIN: 9876"

        val encryptedTitle = NoteCryptoHelper.encryptText(originalTitle)
        val encryptedContent = NoteCryptoHelper.encryptText(originalContent)

        // Must have ENC: prefix
        assertTrue(NoteCryptoHelper.isEncrypted(encryptedTitle))
        assertTrue(NoteCryptoHelper.isEncrypted(encryptedContent))
        assertTrue(encryptedTitle.startsWith("ENC:"))
        assertTrue(encryptedContent.startsWith("ENC:"))

        // Ciphertext must not contain the sensitive plaintext strings
        assertFalse(encryptedTitle.contains("Bank"))
        assertFalse(encryptedContent.contains("9876543210"))

        // Decrypt must reproduce exact plaintext
        val decryptedTitle = NoteCryptoHelper.decryptText(encryptedTitle)
        val decryptedContent = NoteCryptoHelper.decryptText(encryptedContent)

        assertEquals(originalTitle, decryptedTitle)
        assertEquals(originalContent, decryptedContent)
    }

    @Test
    fun testEmptyAndBlankFieldHandling() {
        assertEquals("", NoteCryptoHelper.encryptText(""))
        assertEquals("", NoteCryptoHelper.decryptText(""))
    }

    @Test
    fun testBackwardsCompatibilityWithLegacyPlaintextNotes() {
        val legacyPlaintextNote = "Meeting notes from yesterday with doctor"
        // Legacy note does not start with ENC:
        assertFalse(NoteCryptoHelper.isEncrypted(legacyPlaintextNote))

        // Decrypting legacy plaintext must safely return the plaintext as-is without crashing
        val result = NoteCryptoHelper.decryptText(legacyPlaintextNote)
        assertEquals(legacyPlaintextNote, result)
    }

    @Test
    fun testTamperedEncryptedPayloadFallback() {
        val originalText = "Secret message"
        val encrypted = NoteCryptoHelper.encryptText(originalText)
        val tampered = encrypted.substring(0, encrypted.length - 4) + "AAAA"

        // Tampered ciphertext fails GCM authentication tag verification and safely falls back
        val decrypted = NoteCryptoHelper.decryptText(tampered)
        // Does not throw an uncaught exception, returns empty string fallback
        assertEquals("", decrypted)
    }
}
