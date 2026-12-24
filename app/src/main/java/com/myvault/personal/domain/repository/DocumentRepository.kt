package com.myvault.personal.domain.repository

import android.net.Uri
import com.myvault.personal.domain.model.Document
import com.myvault.personal.domain.model.DocumentType
import com.myvault.personal.domain.model.SortOrder
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.io.InputStream
import java.io.OutputStream

interface DocumentRepository {
    fun getAllDocuments(sortOrder: SortOrder = SortOrder.NEWEST): Flow<List<Document>>
    fun getDocumentById(id: String): Flow<Document?>
    fun getDocumentsByCategory(categoryId: String, sortOrder: SortOrder = SortOrder.NEWEST): Flow<List<Document>>
    fun getFavoriteDocuments(): Flow<List<Document>>
    fun getFavoriteDocumentsPreview(limit: Int = 2): Flow<List<Document>>
    fun getFavoriteDocumentsCount(): Flow<Int>
    fun getRecentDocuments(limit: Int = 2): Flow<List<Document>>
    fun searchDocuments(query: String): Flow<List<Document>>
    fun getPhotos(): Flow<List<Document>>
    fun getDocumentCount(): Flow<Int>
    fun getTotalStorageUsed(): Flow<Long>

    suspend fun addDocument(
        name: String,
        categoryId: String,
        tempFile: File,
        originalFileName: String,
        mimeType: String,
        documentType: DocumentType,
        notes: String,
        isFavorite: Boolean
    ): Result<Document>

    suspend fun updateDocument(
        id: String,
        name: String,
        categoryId: String,
        notes: String,
        documentType: DocumentType,
        isFavorite: Boolean
    ): Result<Unit>

    suspend fun setFavorite(id: String, isFavorite: Boolean)
    suspend fun deleteDocument(id: String): Result<Unit>

    suspend fun getDecryptedTempFile(documentId: String): Result<File>
    suspend fun getDecryptedBytes(documentId: String): Result<ByteArray>
    suspend fun saveDocumentToUri(documentId: String, destinationUri: Uri): Result<Unit>

    suspend fun exportEncryptedBackup(password: CharArray, destinationUri: Uri): Result<Unit>
    suspend fun importEncryptedBackup(password: CharArray, sourceUri: Uri): Result<Unit>
}
