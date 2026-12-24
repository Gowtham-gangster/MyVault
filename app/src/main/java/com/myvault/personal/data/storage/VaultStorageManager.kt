package com.myvault.personal.data.storage

import android.content.Context
import com.myvault.personal.security.encryption.VaultCrypto
import com.myvault.personal.utils.FileUtils
import com.myvault.personal.utils.ImageUtils
import com.myvault.personal.utils.PdfRendererHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

class VaultStorageManager(private val context: Context) {

    private val vaultRootDir = File(context.filesDir, "vault")
    val documentsDir = File(vaultRootDir, "documents").apply { mkdirs() }
    val photosDir = File(vaultRootDir, "photos").apply { mkdirs() }
    val thumbnailsDir = File(vaultRootDir, "thumbnails").apply { mkdirs() }
    val decryptedCacheDir = File(context.cacheDir, "decrypted_documents").apply { mkdirs() }

    init {
        // Clear any orphaned temporary files on initialization
        clearAllDecryptedCache()
    }

    suspend fun saveEncryptedFile(
        tempSourceFile: File,
        documentId: String,
        isPhoto: Boolean
    ): File = withContext(Dispatchers.IO) {
        val targetDir = if (isPhoto) photosDir else documentsDir
        targetDir.mkdirs()
        val encryptedFile = File(targetDir, "$documentId.enc")
        val stagingFile = File(targetDir, "$documentId.enc.tmp")

        try {
            VaultCrypto.encryptFile(tempSourceFile, stagingFile)
            if (!stagingFile.renameTo(encryptedFile)) {
                stagingFile.copyTo(encryptedFile, overwrite = true)
                stagingFile.delete()
            }
        } catch (e: Exception) {
            if (stagingFile.exists()) stagingFile.delete()
            if (encryptedFile.exists()) encryptedFile.delete()
            throw e
        }

        // Invalidate any existing decrypted cache for this ID
        clearCacheForDocument(documentId)
        encryptedFile
    }

    /**
     * Optimized thumbnail generation:
     * Only generate thumbnails for image files (JPG, PNG, WebP) to avoid expensive
     * PDF rendering during import and list rendering. Other file formats (PDF, DOCX, XLSX, etc.)
     * utilize fast, beautiful vector file-manager icons.
     */
    suspend fun createThumbnail(
        documentId: String,
        plainFile: File,
        mimeType: String
    ): String? = withContext(Dispatchers.IO) {
        if (!mimeType.startsWith("image/", ignoreCase = true) &&
            !plainFile.name.endsWith(".jpg", ignoreCase = true) &&
            !plainFile.name.endsWith(".jpeg", ignoreCase = true) &&
            !plainFile.name.endsWith(".png", ignoreCase = true) &&
            !plainFile.name.endsWith(".webp", ignoreCase = true)
        ) {
            return@withContext null
        }

        val thumbFile = File(thumbnailsDir, "thumb_$documentId.jpg")
        val plainTmp = File(thumbnailsDir, "thumb_$documentId.plain.tmp")
        try {
            if (ImageUtils.generateThumbnail(plainFile, plainTmp)) {
                // The thumbnail is stored encrypted, like the photo itself.
                VaultCrypto.encryptFile(plainTmp, thumbFile)
                return@withContext thumbFile.absolutePath
            }
        } catch (_: Exception) {
            if (thumbFile.exists()) thumbFile.delete()
        } finally {
            if (plainTmp.exists()) plainTmp.delete()
        }
        null
    }

    /**
     * Returns the image bytes of a thumbnail. Thumbnails are encrypted; thumbnails made by older
     * versions are plain JPEGs, which are returned as they are until [encryptLegacyThumbnails] converts them.
     */
    fun readThumbnailBytes(file: File): ByteArray? {
        return try {
            if (!file.exists() || file.length() <= 0L) return null
            val raw = file.readBytes()
            try {
                VaultCrypto.decryptBytes(raw)
            } catch (_: Exception) {
                if (isJpeg(raw)) raw else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /** One-time upgrade: encrypts thumbnails that older versions saved as plain JPEG files. */
    fun encryptLegacyThumbnails() {
        thumbnailsDir.listFiles()?.filter { it.isFile && it.name.endsWith(".jpg") }?.forEach { file ->
            try {
                val raw = file.readBytes()
                val alreadyEncrypted = try {
                    VaultCrypto.decryptBytes(raw)
                    true
                } catch (_: Exception) {
                    false
                }
                if (!alreadyEncrypted && isJpeg(raw)) {
                    val tmp = File(thumbnailsDir, file.name + ".enc.tmp")
                    tmp.writeBytes(VaultCrypto.encryptBytes(raw))
                    if (!tmp.renameTo(file)) tmp.delete()
                }
            } catch (_: Exception) {}
        }
    }

    private fun isJpeg(bytes: ByteArray): Boolean =
        bytes.size > 3 &&
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()

    /**
     * Checks if a valid decrypted cached copy already exists on disk.
     */
    fun getExistingDecryptedCacheFile(
        documentId: String,
        encryptedFilePath: String,
        originalFileName: String
    ): File? {
        val encryptedFile = File(encryptedFilePath)
        if (!encryptedFile.exists()) return null
        val ext = originalFileName.substringAfterLast('.', "").filter { it.isLetterOrDigit() }
        val dotExt = if (ext.isNotEmpty()) ".$ext" else ""
        val cacheKey = "dec_${documentId}_${encryptedFile.lastModified()}_${encryptedFile.length()}$dotExt"
        val cachedFile = File(decryptedCacheDir, cacheKey)
        return if (cachedFile.exists() && cachedFile.length() > 0L) cachedFile else null
    }

    /**
     * Smart temporary decrypted-file cache:
     * Reuses previously decrypted file if the encrypted original's timestamp and size match.
     * Decrypts asynchronously with 64KB buffered I/O only when necessary.
     */
    suspend fun decryptToTempFile(
        documentId: String,
        encryptedFilePath: String,
        originalFileName: String
    ): File = withContext(Dispatchers.IO) {
        val encryptedFile = File(encryptedFilePath)
        if (!encryptedFile.exists()) {
            throw IllegalStateException("Encrypted document file does not exist")
        }

        val ext = originalFileName.substringAfterLast('.', "").filter { it.isLetterOrDigit() }
        val dotExt = if (ext.isNotEmpty()) ".$ext" else ""
        val cacheKey = "dec_${documentId}_${encryptedFile.lastModified()}_${encryptedFile.length()}$dotExt"
        val cachedFile = File(decryptedCacheDir, cacheKey)

        if (cachedFile.exists() && cachedFile.length() > 0L) {
            return@withContext cachedFile
        }

        // Remove any obsolete cache versions for this document ID
        clearCacheForDocument(documentId)

        // Prune overall cache if size or count limit exceeded
        pruneDecryptedCacheIfNeeded()

        val tempDec = File(decryptedCacheDir, "tmp_${System.currentTimeMillis()}_${documentId}$dotExt")
        VaultCrypto.decryptFile(encryptedFile, tempDec)

        if (cachedFile.exists()) {
            cachedFile.delete()
            if (tempDec.renameTo(cachedFile)) cachedFile else tempDec
        } else if (tempDec.renameTo(cachedFile)) {
            cachedFile
        } else {
            try {
                tempDec.copyTo(cachedFile, overwrite = true)
                tempDec.delete()
                cachedFile
            } catch (_: Exception) {
                tempDec
            }
        }
    }

    suspend fun decryptToTempFile(encryptedFilePath: String, originalFileName: String): File {
        val docId = File(encryptedFilePath).nameWithoutExtension
        return decryptToTempFile(docId, encryptedFilePath, originalFileName)
    }

    suspend fun decryptToBytes(encryptedFilePath: String): ByteArray = withContext(Dispatchers.IO) {
        val encryptedFile = File(encryptedFilePath)
        if (!encryptedFile.exists()) {
            throw IllegalStateException("Encrypted document file does not exist")
        }
        VaultCrypto.decryptToBytes(encryptedFile)
    }

    suspend fun deleteVaultFiles(filePath: String, thumbnailPath: String?) = withContext(Dispatchers.IO) {
        try {
            val file = File(filePath)
            if (file.exists()) file.delete()
            clearCacheForDocument(file.nameWithoutExtension)
        } catch (_: Exception) {}

        thumbnailPath?.let {
            try {
                val thumb = File(it)
                if (thumb.exists()) thumb.delete()
            } catch (_: Exception) {}
        }
    }

    fun clearCacheForDocument(documentId: String) {
        try {
            decryptedCacheDir.listFiles()?.filter {
                it.name.startsWith("dec_${documentId}_") || it.name.contains(documentId)
            }?.forEach { it.delete() }
        } catch (_: Exception) {}
    }

    fun clearAllDecryptedCache() {
        try {
            FileUtils.cleanDirectory(decryptedCacheDir)
        } catch (_: Exception) {}
    }

    private fun pruneDecryptedCacheIfNeeded() {
        try {
            val files = decryptedCacheDir.listFiles() ?: return
            val maxFiles = 12
            val maxSizeBytes = 120L * 1024L * 1024L // 120 MB

            var totalSize = files.sumOf { it.length() }
            if (files.size > maxFiles || totalSize > maxSizeBytes) {
                // Delete oldest accessed/modified files first
                val sorted = files.sortedBy { it.lastModified() }
                for (f in sorted) {
                    if (files.size <= maxFiles / 2 && totalSize <= maxSizeBytes / 2) break
                    totalSize -= f.length()
                    f.delete()
                }
            }
        } catch (_: Exception) {}
    }

    fun calculateTotalVaultSize(): Long {
        return vaultRootDir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
    }
}
