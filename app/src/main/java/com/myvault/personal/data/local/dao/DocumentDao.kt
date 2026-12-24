package com.myvault.personal.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.myvault.personal.data.local.entities.DocumentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {

    @Query("""
        SELECT * FROM documents 
        WHERE mimeType NOT LIKE 'image/%' 
          AND documentType NOT IN ('PHOTO', 'JPG', 'JPEG', 'PNG', 'WEBP')
          AND fileName NOT LIKE '%.jpg'
          AND fileName NOT LIKE '%.jpeg'
          AND fileName NOT LIKE '%.png'
          AND fileName NOT LIKE '%.webp'
          AND fileName NOT LIKE '%.heic'
          AND fileName NOT LIKE '%.heif'
          AND fileName NOT LIKE '%.gif'
          AND fileName NOT LIKE '%.bmp'
        ORDER BY createdAt DESC
    """)
    fun getDocumentsOnly(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    fun getAllDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    fun getDocumentById(id: String): Flow<DocumentEntity?>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getDocumentByIdDirect(id: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE categoryId = :categoryId ORDER BY createdAt DESC")
    fun getDocumentsByCategory(categoryId: String): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun getFavoriteDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isFavorite = 1 ORDER BY createdAt DESC LIMIT :limit")
    fun getFavoriteDocumentsPreview(limit: Int = 2): Flow<List<DocumentEntity>>

    @Query("SELECT COUNT(*) FROM documents WHERE isFavorite = 1")
    fun getFavoriteDocumentsCount(): Flow<Int>

    @Query("""
        SELECT * FROM documents 
        WHERE mimeType NOT LIKE 'image/%' 
          AND documentType NOT IN ('PHOTO', 'JPG', 'JPEG', 'PNG', 'WEBP')
          AND fileName NOT LIKE '%.jpg'
          AND fileName NOT LIKE '%.jpeg'
          AND fileName NOT LIKE '%.png'
          AND fileName NOT LIKE '%.webp'
          AND fileName NOT LIKE '%.heic'
          AND fileName NOT LIKE '%.heif'
          AND fileName NOT LIKE '%.gif'
          AND fileName NOT LIKE '%.bmp'
        ORDER BY createdAt DESC 
        LIMIT :limit
    """)
    fun getRecentDocuments(limit: Int = 2): Flow<List<DocumentEntity>>

    @Query("""
        SELECT * FROM documents 
        WHERE name LIKE '%' || :query || '%' 
           OR notes LIKE '%' || :query || '%'
           OR documentType LIKE '%' || :query || '%'
           OR fileName LIKE '%' || :query || '%'
           OR categoryId IN (SELECT id FROM categories WHERE name LIKE '%' || :query || '%')
        ORDER BY createdAt DESC
    """)
    fun searchDocuments(query: String): Flow<List<DocumentEntity>>

    @Query("""
        SELECT * FROM documents 
        WHERE mimeType LIKE 'image/%' 
           OR documentType IN ('PHOTO', 'JPG', 'JPEG', 'PNG', 'WEBP')
           OR fileName LIKE '%.jpg'
           OR fileName LIKE '%.jpeg'
           OR fileName LIKE '%.png'
           OR fileName LIKE '%.webp'
           OR fileName LIKE '%.heic'
           OR fileName LIKE '%.heif'
           OR fileName LIKE '%.gif'
           OR fileName LIKE '%.bmp'
        ORDER BY createdAt DESC
    """)
    fun getPhotos(): Flow<List<DocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity)

    @Update
    suspend fun updateDocument(document: DocumentEntity)

    @Delete
    suspend fun deleteDocument(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocumentById(id: String)

    @Query("SELECT COUNT(*) FROM documents")
    fun getDocumentCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM documents WHERE categoryId = :categoryId")
    fun getDocumentCountByCategory(categoryId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM documents WHERE categoryId = :categoryId")
    suspend fun getDocumentCountByCategoryDirect(categoryId: String): Int

    @Query("SELECT COALESCE(SUM(fileSize), 0) FROM documents")
    fun getTotalStorageUsed(): Flow<Long>

    @Query("UPDATE documents SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFavorite(id: String, isFavorite: Boolean, updatedAt: Long)

    @Query("UPDATE documents SET categoryId = :newCategoryId, updatedAt = :updatedAt WHERE categoryId = :oldCategoryId")
    suspend fun moveCategory(oldCategoryId: String, newCategoryId: String, updatedAt: Long)

    @Query("SELECT * FROM documents")
    suspend fun getAllDocumentsDirect(): List<DocumentEntity>
}
