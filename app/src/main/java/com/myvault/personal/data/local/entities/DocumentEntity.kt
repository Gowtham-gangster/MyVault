package com.myvault.personal.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "documents",
    indices = [
        Index(value = ["name"]),
        Index(value = ["categoryId"]),
        Index(value = ["isFavorite"]),
        Index(value = ["createdAt"]),
        Index(value = ["updatedAt"]),
        Index(value = ["documentType"])
    ]
)
data class DocumentEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val categoryId: String,
    val fileName: String,
    val filePath: String,
    val thumbnailPath: String?,
    val mimeType: String,
    val fileSize: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val isFavorite: Boolean,
    val notes: String,
    val documentType: String,
    val isEncrypted: Boolean
)
