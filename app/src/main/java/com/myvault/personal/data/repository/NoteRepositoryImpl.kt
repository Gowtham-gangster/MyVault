package com.myvault.personal.data.repository

import com.myvault.personal.MyVaultApp
import com.myvault.personal.data.local.dao.NoteDao
import com.myvault.personal.data.local.entities.NoteEntity
import com.myvault.personal.domain.model.Note
import com.myvault.personal.domain.repository.NoteRepository
import com.myvault.personal.security.encryption.NoteCryptoHelper
import com.myvault.personal.security.vault.SessionManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class NoteRepositoryImpl(
    private val noteDao: NoteDao,
    private val sessionManager: SessionManager? = try { MyVaultApp.instance.sessionManager } catch (_: Exception) { null }
) : NoteRepository {

    private fun isVaultUnlocked(): Boolean {
        return sessionManager?.isUnlocked?.value ?: true
    }

    override fun getAllNotes(): Flow<List<Note>> {
        if (!isVaultUnlocked()) return flowOf(emptyList())
        return noteDao.getAllNotes().map { list ->
            if (!isVaultUnlocked()) {
                emptyList()
            } else {
                list.map { entity ->
                    // Auto-migrate legacy unencrypted notes to encrypted format atomically
                    if (!NoteCryptoHelper.isEncrypted(entity.title) || !NoteCryptoHelper.isEncrypted(entity.content)) {
                        try {
                            val domain = entity.toDomain()
                            noteDao.insertNote(NoteEntity.fromDomain(domain))
                        } catch (_: Exception) {}
                    }
                    entity.toDomain()
                }
            }
        }
    }

    override fun getNoteById(id: String): Flow<Note?> {
        if (!isVaultUnlocked()) return flowOf(null)
        return noteDao.getNoteById(id).map { entity ->
            if (!isVaultUnlocked()) null else entity?.toDomain()
        }
    }

    override suspend fun getNoteByIdDirect(id: String): Note? {
        if (!isVaultUnlocked()) return null
        return noteDao.getNoteByIdDirect(id)?.toDomain()
    }

    override fun searchNotes(query: String): Flow<List<Note>> {
        val trimmed = query.trim()
        return getAllNotes().map { list ->
            if (trimmed.isEmpty()) {
                list
            } else {
                list.filter { note ->
                    note.title.contains(trimmed, ignoreCase = true) ||
                    note.content.contains(trimmed, ignoreCase = true)
                }
            }
        }
    }

    override fun getFavoriteNotes(): Flow<List<Note>> {
        if (!isVaultUnlocked()) return flowOf(emptyList())
        return getAllNotes().map { list -> list.filter { it.isFavorite } }
    }

    override suspend fun saveNote(id: String?, title: String, content: String, isFavorite: Boolean): Note {
        if (!isVaultUnlocked()) {
            throw SecurityException("Vault is locked: Cannot modify notes.")
        }
        val now = System.currentTimeMillis()
        val noteId = id ?: UUID.randomUUID().toString()
        val noteDomain = Note(
            id = noteId,
            title = title.trim(),
            content = content.trim(),
            createdAt = now,
            updatedAt = now,
            isFavorite = isFavorite
        )
        val noteEntity = NoteEntity.fromDomain(noteDomain)
        noteDao.insertNote(noteEntity)
        return noteDomain
    }

    override suspend fun deleteNote(id: String) {
        noteDao.deleteNoteById(id)
    }

    override suspend fun toggleFavorite(id: String, isFavorite: Boolean) {
        noteDao.setFavorite(id, isFavorite)
    }

    override fun getNoteCount(): Flow<Int> = noteDao.getNoteCount()
}
