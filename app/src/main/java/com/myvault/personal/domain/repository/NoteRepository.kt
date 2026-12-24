package com.myvault.personal.domain.repository

import com.myvault.personal.domain.model.Note
import kotlinx.coroutines.flow.Flow

interface NoteRepository {
    fun getAllNotes(): Flow<List<Note>>
    fun getNoteById(id: String): Flow<Note?>
    suspend fun getNoteByIdDirect(id: String): Note?
    fun searchNotes(query: String): Flow<List<Note>>
    fun getFavoriteNotes(): Flow<List<Note>>
    suspend fun saveNote(id: String?, title: String, content: String, isFavorite: Boolean = false): Note
    suspend fun deleteNote(id: String)
    suspend fun toggleFavorite(id: String, isFavorite: Boolean)
    fun getNoteCount(): Flow<Int>
}
