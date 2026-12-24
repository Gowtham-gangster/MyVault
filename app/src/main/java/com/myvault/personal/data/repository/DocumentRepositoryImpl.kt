package com.myvault.personal.data.repository

import android.content.Context
import android.net.Uri
import com.myvault.personal.MyVaultApp
import com.myvault.personal.data.local.dao.CategoryDao
import com.myvault.personal.data.local.dao.DocumentDao
import com.myvault.personal.data.local.dao.NoteDao
import com.myvault.personal.data.local.entities.NoteEntity
import com.myvault.personal.security.encryption.NoteCryptoHelper
import com.myvault.personal.data.local.database.VaultDatabase
import com.myvault.personal.data.local.entities.CategoryEntity
import com.myvault.personal.data.local.entities.DocumentEntity
import com.myvault.personal.data.storage.VaultStorageManager
import com.myvault.personal.domain.model.Document
import com.myvault.personal.domain.model.DocumentType
import com.myvault.personal.domain.model.SortOrder
import com.myvault.personal.domain.repository.DocumentRepository
import com.myvault.personal.security.encryption.BackupCrypto
import com.myvault.personal.security.encryption.VaultCrypto
import com.myvault.personal.security.vault.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val FORMAT_ENTRY = "backup_format.txt"
private const val BACKUP_FORMAT_PLAIN_FILES = "2"

class DocumentRepositoryImpl(
    private val context: Context,
    private val documentDao: DocumentDao,
    private val categoryDao: CategoryDao,
    private val storageManager: VaultStorageManager,
    private val noteDao: NoteDao? = null,
    private val sessionManager: SessionManager? = try { MyVaultApp.instance.sessionManager } catch (_: Exception) { null }
) : DocumentRepository {

    private fun isVaultUnlocked(): Boolean {
        return sessionManager?.isUnlocked?.value ?: true
    }

    override fun getAllDocuments(sortOrder: SortOrder): Flow<List<Document>> {
        return combine(
            documentDao.getDocumentsOnly(),
            categoryDao.getAllCategories()
        ) { docEntities, catEntities ->
            val catMap = catEntities.associate { it.id to it.name }
            val list = docEntities.map { it.toDomain(catMap[it.categoryId].orEmpty()) }.filter { it.isDocument }
            sortList(list, sortOrder)
        }
    }

    override fun getDocumentById(id: String): Flow<Document?> {
        return documentDao.getDocumentById(id).map { entity ->
            if (entity == null) null
            else {
                val cat = categoryDao.getCategoryByIdDirect(entity.categoryId)
                entity.toDomain(cat?.name.orEmpty())
            }
        }
    }

    override fun getDocumentsByCategory(categoryId: String, sortOrder: SortOrder): Flow<List<Document>> {
        return combine(
            documentDao.getDocumentsByCategory(categoryId),
            categoryDao.getCategoryById(categoryId)
        ) { docEntities, categoryEntity ->
            val catName = categoryEntity?.name.orEmpty()
            val list = docEntities.map { it.toDomain(catName) }
            sortList(list, sortOrder)
        }
    }

    override fun getFavoriteDocuments(): Flow<List<Document>> {
        return combine(
            documentDao.getFavoriteDocuments(),
            categoryDao.getAllCategories()
        ) { docEntities, catEntities ->
            val catMap = catEntities.associate { it.id to it.name }
            docEntities.map { it.toDomain(catMap[it.categoryId].orEmpty()) }
        }
    }

    override fun getFavoriteDocumentsPreview(limit: Int): Flow<List<Document>> {
        return combine(
            documentDao.getFavoriteDocumentsPreview(limit),
            categoryDao.getAllCategories()
        ) { docEntities, catEntities ->
            val catMap = catEntities.associate { it.id to it.name }
            docEntities.map { it.toDomain(catMap[it.categoryId].orEmpty()) }
        }
    }

    override fun getFavoriteDocumentsCount(): Flow<Int> = documentDao.getFavoriteDocumentsCount()

    override fun getRecentDocuments(limit: Int): Flow<List<Document>> {
        return combine(
            documentDao.getRecentDocuments(limit),
            categoryDao.getAllCategories()
        ) { docEntities, catEntities ->
            val catMap = catEntities.associate { it.id to it.name }
            docEntities.map { it.toDomain(catMap[it.categoryId].orEmpty()) }
        }
    }

    override fun searchDocuments(query: String): Flow<List<Document>> {
        val trimmed = query.trim()
        val flow = if (trimmed.isEmpty()) documentDao.getAllDocuments() else documentDao.searchDocuments(trimmed)
        return combine(flow, categoryDao.getAllCategories()) { docEntities, catEntities ->
            val catMap = catEntities.associate { it.id to it.name }
            docEntities.map { it.toDomain(catMap[it.categoryId].orEmpty()) }
        }
    }

    override fun getPhotos(): Flow<List<Document>> {
        return combine(
            documentDao.getPhotos(),
            categoryDao.getAllCategories()
        ) { docEntities, catEntities ->
            val catMap = catEntities.associate { it.id to it.name }
            docEntities.map { it.toDomain(catMap[it.categoryId].orEmpty()) }
        }
    }

    override fun getDocumentCount(): Flow<Int> = documentDao.getDocumentCount()

    override fun getTotalStorageUsed(): Flow<Long> = documentDao.getTotalStorageUsed()

    override suspend fun addDocument(
        name: String,
        categoryId: String,
        tempFile: File,
        originalFileName: String,
        mimeType: String,
        documentType: DocumentType,
        notes: String,
        isFavorite: Boolean
    ): Result<Document> = withContext(Dispatchers.IO) {
        val documentId = UUID.randomUUID().toString()
        var encryptedFile: File? = null
        var thumbnailPath: String? = null

        try {
            val isPhoto = mimeType.startsWith("image/", ignoreCase = true) ||
                    documentType == DocumentType.JPG ||
                    documentType == DocumentType.JPEG ||
                    documentType == DocumentType.PNG ||
                    documentType == DocumentType.WEBP

            // 1. Generate thumbnail from unencrypted temp file first
            thumbnailPath = storageManager.createThumbnail(documentId, tempFile, mimeType)

            // 2. Encrypt and save to vault storage
            encryptedFile = storageManager.saveEncryptedFile(tempFile, documentId, isPhoto)

            val now = System.currentTimeMillis()
            val entity = DocumentEntity(
                id = documentId,
                name = name.trim().ifEmpty { originalFileName },
                categoryId = categoryId,
                fileName = originalFileName,
                filePath = encryptedFile.absolutePath,
                thumbnailPath = thumbnailPath,
                mimeType = mimeType,
                fileSize = tempFile.length(),
                createdAt = now,
                updatedAt = now,
                isFavorite = isFavorite,
                notes = notes.trim(),
                documentType = documentType.name,
                isEncrypted = true
            )

            // 3. Insert Room metadata
            documentDao.insertDocument(entity)

            val cat = categoryDao.getCategoryByIdDirect(categoryId)
            Result.success(entity.toDomain(cat?.name.orEmpty()))
        } catch (e: Exception) {
            // Safe cleanup on any failure
            encryptedFile?.let { if (it.exists()) it.delete() }
            thumbnailPath?.let { File(it).takeIf { f -> f.exists() }?.delete() }
            Result.failure(e)
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    override suspend fun updateDocument(
        id: String,
        name: String,
        categoryId: String,
        notes: String,
        documentType: DocumentType,
        isFavorite: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val existing = documentDao.getDocumentByIdDirect(id)
                ?: return@withContext Result.failure(IllegalArgumentException("Document not found"))

            val updated = existing.copy(
                name = name.trim().ifEmpty { existing.name },
                categoryId = categoryId,
                notes = notes.trim(),
                documentType = documentType.name,
                isFavorite = isFavorite,
                updatedAt = System.currentTimeMillis()
            )
            documentDao.updateDocument(updated)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setFavorite(id: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        documentDao.updateFavorite(id, isFavorite, System.currentTimeMillis())
    }

    override suspend fun deleteDocument(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val doc = documentDao.getDocumentByIdDirect(id)
                ?: return@withContext Result.failure(IllegalArgumentException("Document not found"))

            // Delete storage files and cached decrypted files
            storageManager.deleteVaultFiles(doc.filePath, doc.thumbnailPath)
            storageManager.clearCacheForDocument(id)

            // Delete Room record
            documentDao.deleteDocument(doc)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDecryptedTempFile(documentId: String): Result<File> = withContext(Dispatchers.IO) {
        if (!isVaultUnlocked()) {
            return@withContext Result.failure(SecurityException("Vault is locked: Access denied."))
        }
        try {
            val doc = documentDao.getDocumentByIdDirect(documentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Document not found"))
            val tempFile = storageManager.decryptToTempFile(documentId, doc.filePath, doc.fileName)
            Result.success(tempFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDecryptedBytes(documentId: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        if (!isVaultUnlocked()) {
            return@withContext Result.failure(SecurityException("Vault is locked: Access denied."))
        }
        try {
            val doc = documentDao.getDocumentByIdDirect(documentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Document not found"))
            val bytes = storageManager.decryptToBytes(doc.filePath)
            Result.success(bytes)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun saveDocumentToUri(documentId: String, destinationUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isVaultUnlocked()) {
            return@withContext Result.failure(SecurityException("Vault is locked: Access denied."))
        }
        try {
            val doc = documentDao.getDocumentByIdDirect(documentId)
                ?: return@withContext Result.failure(FileNotFoundException("The original file could not be found."))

            val encryptedFile = File(doc.filePath)
            if (!encryptedFile.exists()) {
                return@withContext Result.failure(FileNotFoundException("The original file could not be found."))
            }

            val destOut = context.contentResolver.openOutputStream(destinationUri)
                ?: return@withContext Result.failure(IOException("Unable to save the file to the selected location."))

            val bufferSize = 64 * 1024

            // If a decrypted copy is already cached from recent viewing, stream directly from cache
            val cachedFile = storageManager.getExistingDecryptedCacheFile(documentId, doc.filePath, doc.fileName)
            if (cachedFile != null && cachedFile.exists() && cachedFile.length() > 0L) {
                destOut.use { outStream ->
                    BufferedInputStream(FileInputStream(cachedFile), bufferSize).use { inStream ->
                        inStream.copyTo(outStream, bufferSize = bufferSize)
                    }
                }
            } else {
                // Stream-decrypt directly from encrypted vault storage into destinationUri
                // No plaintext file is created or left on disk
                BufferedInputStream(FileInputStream(encryptedFile), bufferSize).use { inStream ->
                    BufferedOutputStream(destOut, bufferSize).use { outStream ->
                        VaultCrypto.decryptStream(inStream, outStream)
                    }
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            val errorMsg = when {
                e is FileNotFoundException || e.message?.contains("does not exist", ignoreCase = true) == true ->
                    "The original file could not be found."
                e.message?.contains("ENOSPC", ignoreCase = true) == true ||
                e.message?.contains("No space left", ignoreCase = true) == true ->
                    "Not enough storage space to save this file."
                e is GeneralSecurityException ||
                e.cause is GeneralSecurityException ||
                e.message?.contains("tag", ignoreCase = true) == true ||
                e.message?.contains("IV", ignoreCase = true) == true ->
                    "Unable to save this file."
                e is IOException ->
                    "Unable to save the file to the selected location."
                else ->
                    "Unable to save this file."
            }
            Result.failure(Exception(errorMsg, e))
        }
    }

    override suspend fun exportEncryptedBackup(password: CharArray, destinationUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isVaultUnlocked()) {
            return@withContext Result.failure(SecurityException("Vault is locked: Access denied."))
        }
        var tempZipFile: File? = null
        try {
            tempZipFile = File(context.cacheDir, "vault_backup_${System.currentTimeMillis()}.zip")

            // Create ZIP containing documents, photos, thumbnails, and metadata JSON / records
            ZipOutputStream(FileOutputStream(tempZipFile)).use { zos ->
                // Format 2: files inside the zip are stored decrypted (the whole zip is then
                // encrypted with the backup passphrase). The on-device .enc files are tied to this
                // phone's Keystore key, which cannot be restored on a new device.
                zos.putNextEntry(ZipEntry(FORMAT_ENTRY))
                zos.write(BACKUP_FORMAT_PLAIN_FILES.toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                // Backup files in documentsDir
                addDecryptedDirectoryToZip(storageManager.documentsDir, "vault/documents", zos)
                // Backup files in photosDir
                addDecryptedDirectoryToZip(storageManager.photosDir, "vault/photos", zos)
                // Backup thumbnails
                addDecryptedThumbnailsToZip(storageManager.thumbnailsDir, "vault/thumbnails", zos)

                // Backup database records as CSV/formatted text
                val allDocs = documentDao.getAllDocumentsDirect()
                val allCats = categoryDao.getAllCategoriesDirect()

                zos.putNextEntry(ZipEntry("metadata_categories.txt"))
                allCats.forEach { cat ->
                    val line = "${cat.id}\t${cat.name}\t${cat.iconName}\t${cat.isDefault}\t${cat.orderIndex}\n"
                    zos.write(line.toByteArray(Charsets.UTF_8))
                }
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("metadata_documents.txt"))
                allDocs.forEach { doc ->
                    val line = "${doc.id}\t${doc.name}\t${doc.categoryId}\t${doc.fileName}\t${File(doc.filePath).name}\t" +
                            "${doc.thumbnailPath?.let { File(it).name } ?: ""}\t${doc.mimeType}\t${doc.fileSize}\t" +
                            "${doc.createdAt}\t${doc.updatedAt}\t${doc.isFavorite}\t${doc.notes.replace("\n", "\\n")}\t" +
                            "${doc.documentType}\t${doc.isEncrypted}\n"
                    zos.write(line.toByteArray(Charsets.UTF_8))
                }
                zos.closeEntry()

                // Notes are stored encrypted with this device's key, so export them as plain text
                // (inside the passphrase-encrypted zip) to make them restorable anywhere.
                zos.putNextEntry(ZipEntry("metadata_notes.txt"))
                noteDao?.getAllNotesDirect()?.forEach { note ->
                    val domain = note.toDomain()
                    val line = "${note.id}\t${b64(domain.title)}\t${b64(domain.content)}\t" +
                            "${note.createdAt}\t${note.updatedAt}\t${note.isFavorite}\n"
                    zos.write(line.toByteArray(Charsets.UTF_8))
                }
                zos.closeEntry()
            }

            // Now encrypt tempZipFile to user's destinationUri
            context.contentResolver.openOutputStream(destinationUri)?.use { destOut ->
                FileInputStream(tempZipFile).use { zipIn ->
                    BackupCrypto.encryptBackupStream(password, zipIn, destOut)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Could not open destination for writing"))

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempZipFile?.delete()
        }
    }

    override suspend fun importEncryptedBackup(password: CharArray, sourceUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        var tempZipFile: File? = null
        try {
            tempZipFile = File(context.cacheDir, "vault_restore_${System.currentTimeMillis()}.zip")

            // 1. Decrypt incoming backup into temp zip
            context.contentResolver.openInputStream(sourceUri)?.use { srcIn ->
                FileOutputStream(tempZipFile).use { zipOut ->
                    BackupCrypto.decryptBackupStream(password, srcIn, zipOut)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Could not open backup file for reading"))

            // 2. Unpack zip and restore files & metadata
            ZipInputStream(FileInputStream(tempZipFile)).use { zis ->
                // Backups made before format 2 hold raw .enc files that only this device's key can read.
                var plainFiles = false
                var entry = zis.nextEntry
                while (entry != null) {
                    val entryName = entry.name
                    if (entryName == FORMAT_ENTRY) {
                        plainFiles = zis.readBytes().toString(Charsets.UTF_8).trim() == BACKUP_FORMAT_PLAIN_FILES
                    } else if (entryName == "metadata_notes.txt") {
                        parseAndRestoreNotes(zis.readBytes().toString(Charsets.UTF_8))
                    } else if (entryName == "metadata_categories.txt") {
                        val content = zis.readBytes().toString(Charsets.UTF_8)
                        parseAndRestoreCategories(content)
                    } else if (entryName == "metadata_documents.txt") {
                        val content = zis.readBytes().toString(Charsets.UTF_8)
                        parseAndRestoreDocuments(content)
                    } else if (entryName.startsWith("vault/documents/")) {
                        val fileName = File(entryName).name
                        val target = File(storageManager.documentsDir, fileName)
                        target.parentFile?.mkdirs()
                        restoreVaultFile(zis, target, plainFiles)
                    } else if (entryName.startsWith("vault/photos/")) {
                        val fileName = File(entryName).name
                        val target = File(storageManager.photosDir, fileName)
                        target.parentFile?.mkdirs()
                        restoreVaultFile(zis, target, plainFiles)
                    } else if (entryName.startsWith("vault/thumbnails/")) {
                        val fileName = File(entryName).name
                        val target = File(storageManager.thumbnailsDir, fileName)
                        target.parentFile?.mkdirs()
                        restoreVaultFile(zis, target, plainFiles)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempZipFile?.delete()
        }
    }

    private suspend fun parseAndRestoreCategories(content: String) {
        content.lineSequence().forEach { line ->
            if (line.isNotBlank()) {
                val parts = line.split("\t")
                if (parts.size >= 5) {
                    val entity = CategoryEntity(
                        id = parts[0],
                        name = parts[1],
                        iconName = parts[2],
                        isDefault = parts[3].toBoolean(),
                        orderIndex = parts[4].toIntOrNull() ?: 0
                    )
                    categoryDao.insertCategory(entity)
                }
            }
        }
    }

    private suspend fun parseAndRestoreDocuments(content: String) {
        content.lineSequence().forEach { line ->
            if (line.isNotBlank()) {
                val parts = line.split("\t")
                if (parts.size >= 14) {
                    val id = parts[0]
                    val encFileName = parts[4]
                    val thumbName = parts[5]
                    val isPhoto = parts[6].startsWith("image/") || parts[12] == "PHOTO"

                    val docDir = if (isPhoto) storageManager.photosDir else storageManager.documentsDir
                    val filePath = File(docDir, encFileName).absolutePath
                    val thumbnailPath = if (thumbName.isNotEmpty()) File(storageManager.thumbnailsDir, thumbName).absolutePath else null

                    val entity = DocumentEntity(
                        id = id,
                        name = parts[1],
                        categoryId = parts[2],
                        fileName = parts[3],
                        filePath = filePath,
                        thumbnailPath = thumbnailPath,
                        mimeType = parts[6],
                        fileSize = parts[7].toLongOrNull() ?: 0L,
                        createdAt = parts[8].toLongOrNull() ?: System.currentTimeMillis(),
                        updatedAt = parts[9].toLongOrNull() ?: System.currentTimeMillis(),
                        isFavorite = parts[10].toBoolean(),
                        notes = parts[11].replace("\\n", "\n"),
                        documentType = parts[12],
                        isEncrypted = parts[13].toBoolean()
                    )
                    documentDao.insertDocument(entity)
                }
            }
        }
    }

    /** Writes one file from the zip into the vault, encrypting it with this device's key if the backup holds plain files. */
    private fun restoreVaultFile(zis: ZipInputStream, target: File, plainFiles: Boolean) {
        if (plainFiles) {
            FileOutputStream(target).use { out -> VaultCrypto.encryptStream(zis, out) }
        } else {
            FileOutputStream(target).use { out -> zis.copyTo(out) }
        }
    }

    private suspend fun parseAndRestoreNotes(content: String) {
        val dao = noteDao ?: return
        content.lineSequence().forEach { line ->
            if (line.isNotBlank()) {
                val parts = line.split("\t")
                if (parts.size >= 6) {
                    val entity = NoteEntity(
                        id = parts[0],
                        title = NoteCryptoHelper.encryptText(unb64(parts[1])),
                        content = NoteCryptoHelper.encryptText(unb64(parts[2])),
                        createdAt = parts[3].toLongOrNull() ?: System.currentTimeMillis(),
                        updatedAt = parts[4].toLongOrNull() ?: System.currentTimeMillis(),
                        isFavorite = parts[5].toBoolean()
                    )
                    dao.insertNote(entity)
                }
            }
        }
    }

    private fun b64(text: String): String =
        java.util.Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))

    private fun unb64(text: String): String =
        String(java.util.Base64.getDecoder().decode(text), Charsets.UTF_8)

    /** Adds each vault file to the zip decrypted, so the backup does not depend on this device's Keystore key. */
    private fun addDecryptedDirectoryToZip(dir: File, basePrefix: String, zos: ZipOutputStream) {
        if (!dir.exists()) return
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.endsWith(".enc")) {
                zos.putNextEntry(ZipEntry("$basePrefix/${file.name}"))
                FileInputStream(file).use { fis -> VaultCrypto.decryptStream(fis, zos) }
                zos.closeEntry()
            }
        }
    }

    /** Thumbnails are encrypted on the device; store them decrypted in the (passphrase-encrypted) backup. Skips any that cannot be read. */
    private fun addDecryptedThumbnailsToZip(dir: File, basePrefix: String, zos: ZipOutputStream) {
        if (!dir.exists()) return
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.endsWith(".jpg")) {
                val bytes = storageManager.readThumbnailBytes(file) ?: return@forEach
                zos.putNextEntry(ZipEntry("$basePrefix/${file.name}"))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
    }

    private fun sortList(list: List<Document>, sortOrder: SortOrder): List<Document> {
        return when (sortOrder) {
            SortOrder.NEWEST -> list.sortedByDescending { it.createdAt }
            SortOrder.OLDEST -> list.sortedBy { it.createdAt }
            SortOrder.NAME_ASC -> list.sortedBy { it.name.lowercase() }
            SortOrder.NAME_DESC -> list.sortedByDescending { it.name.lowercase() }
            SortOrder.LARGEST -> list.sortedByDescending { it.fileSize }
            SortOrder.SMALLEST -> list.sortedBy { it.fileSize }
        }
    }

    private fun DocumentEntity.toDomain(categoryName: String): Document {
        return Document(
            id = id,
            name = name,
            categoryId = categoryId,
            categoryName = categoryName,
            fileName = fileName,
            filePath = filePath,
            thumbnailPath = thumbnailPath,
            mimeType = mimeType,
            fileSize = fileSize,
            createdAt = createdAt,
            updatedAt = updatedAt,
            isFavorite = isFavorite,
            notes = notes,
            documentType = DocumentType.fromString(documentType),
            isEncrypted = isEncrypted
        )
    }
}
