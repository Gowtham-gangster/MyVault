package com.myvault.personal.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.myvault.personal.domain.model.Note
import com.myvault.personal.security.encryption.NoteCryptoHelper

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isFavorite: Boolean = false
) {
    fun toDomain(): Note = Note(
        id = id,
        title = NoteCryptoHelper.decryptText(title),
        content = NoteCryptoHelper.decryptText(content),
        createdAt = createdAt,
        updatedAt = updatedAt,
        isFavorite = isFavorite
    )

    companion object {
        fun fromDomain(note: Note): NoteEntity = NoteEntity(
            id = note.id,
            title = NoteCryptoHelper.encryptText(note.title),
            content = NoteCryptoHelper.encryptText(note.content),
            createdAt = note.createdAt,
            updatedAt = note.updatedAt,
            isFavorite = note.isFavorite
        )
    }
}
