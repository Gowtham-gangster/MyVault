package com.myvault.personal.security.encryption

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import javax.crypto.CipherOutputStream

/**
 * Handles AES-256-GCM file and stream encryption/decryption using the Android Keystore master key.
 * Formats data as: [12 bytes IV][Ciphertext + GCM Tag]
 * All methods are synchronized to ensure thread safety with Android Keystore hardware (TEE).
 */
object VaultCrypto {

    private const val IV_SIZE_BYTES = 12
    private const val BUFFER_SIZE_BYTES = 64 * 1024 // 64 KB buffer

    /**
     * Encrypts an input stream into an output stream.
     * Writes 12-byte IV first, followed by encrypted payload and GCM authentication tag.
     */
    @Synchronized
    fun encryptStream(input: InputStream, output: OutputStream) {
        val cipher = KeystoreHelper.getEncryptCipher()
        val iv = cipher.iv
        output.write(iv)

        val cipherOutputStream = CipherOutputStream(output, cipher)
        val buffer = ByteArray(BUFFER_SIZE_BYTES)
        var bytesRead: Int
        while (input.read(buffer).also { bytesRead = it } != -1) {
            cipherOutputStream.write(buffer, 0, bytesRead)
        }
        cipherOutputStream.flush()
        cipherOutputStream.close()
    }

    /**
     * Decrypts an input stream into an output stream.
     * Reads 12-byte IV first, initializes decrypt cipher, and decrypts remaining payload.
     * Verifies AES-256-GCM authentication tag upon completion.
     */
    @Synchronized
    fun decryptStream(input: InputStream, output: OutputStream) {
        val iv = ByteArray(IV_SIZE_BYTES)
        var totalIvRead = 0
        while (totalIvRead < IV_SIZE_BYTES) {
            val read = input.read(iv, totalIvRead, IV_SIZE_BYTES - totalIvRead)
            if (read == -1) {
                throw IllegalArgumentException("Invalid encrypted payload: missing or truncated IV")
            }
            totalIvRead += read
        }

        val cipher = KeystoreHelper.getDecryptCipher(iv)
        val buffer = ByteArray(BUFFER_SIZE_BYTES)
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

    /**
     * Encrypts a source file directly to a destination file using buffered streams.
     */
    @Synchronized
    fun encryptFile(sourceFile: File, destinationFile: File) {
        destinationFile.parentFile?.mkdirs()
        java.io.BufferedInputStream(FileInputStream(sourceFile), BUFFER_SIZE_BYTES).use { inStream ->
            java.io.BufferedOutputStream(FileOutputStream(destinationFile), BUFFER_SIZE_BYTES).use { outStream ->
                encryptStream(inStream, outStream)
            }
        }
    }

    /**
     * Decrypts an encrypted file directly to a destination file using buffered streams.
     */
    @Synchronized
    fun decryptFile(encryptedFile: File, destinationFile: File) {
        destinationFile.parentFile?.mkdirs()
        java.io.BufferedInputStream(FileInputStream(encryptedFile), BUFFER_SIZE_BYTES).use { inStream ->
            java.io.BufferedOutputStream(FileOutputStream(destinationFile), BUFFER_SIZE_BYTES).use { outStream ->
                decryptStream(inStream, outStream)
            }
        }
    }

    /**
     * Decrypts an encrypted file directly into a byte array in memory without leaving files on disk.
     */
    @Synchronized
    fun decryptToBytes(encryptedFile: File): ByteArray {
        val outStream = ByteArrayOutputStream()
        FileInputStream(encryptedFile).use { inStream ->
            decryptStream(inStream, outStream)
        }
        return outStream.toByteArray()
    }

    /**
     * Encrypts arbitrary bytes and returns [IV + Ciphertext].
     */
    @Synchronized
    fun encryptBytes(plainBytes: ByteArray): ByteArray {
        val cipher = KeystoreHelper.getEncryptCipher()
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainBytes)
        val result = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, result, 0, iv.size)
        System.arraycopy(encrypted, 0, result, iv.size, encrypted.size)
        return result
    }

    /**
     * Decrypts bytes formatted as [12-byte IV + Ciphertext].
     */
    @Synchronized
    fun decryptBytes(encryptedBytes: ByteArray): ByteArray {
        if (encryptedBytes.size < IV_SIZE_BYTES) {
            throw IllegalArgumentException("Ciphertext too short")
        }
        val iv = ByteArray(IV_SIZE_BYTES)
        System.arraycopy(encryptedBytes, 0, iv, 0, IV_SIZE_BYTES)
        val cipher = KeystoreHelper.getDecryptCipher(iv)
        return cipher.doFinal(encryptedBytes, IV_SIZE_BYTES, encryptedBytes.size - IV_SIZE_BYTES)
    }
}
