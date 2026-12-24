package com.myvault.personal.ui.screens.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myvault.personal.MyVaultApp
import com.myvault.personal.domain.repository.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NoteEditorViewModel : ViewModel() {

    private val noteRepository: NoteRepository = MyVaultApp.instance.noteRepository

    private var currentNoteId: String? = null

    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _content = MutableStateFlow("")
    val content: StateFlow<String> = _content.asStateFlow()

    private val _isFavorite = MutableStateFlow(false)
    val isFavorite: StateFlow<Boolean> = _isFavorite.asStateFlow()

    private val _updatedAt = MutableStateFlow(System.currentTimeMillis())
    val updatedAt: StateFlow<Long> = _updatedAt.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    fun loadNote(noteId: String) {
        if (_isLoaded.value) return
        if (noteId == "new" || noteId.isBlank()) {
            currentNoteId = null
            _title.value = ""
            _content.value = ""
            _isFavorite.value = false
            _updatedAt.value = System.currentTimeMillis()
            _isLoaded.value = true
        } else {
            currentNoteId = noteId
            viewModelScope.launch {
                val note = noteRepository.getNoteByIdDirect(noteId)
                if (note != null) {
                    _title.value = note.title
                    _content.value = note.content
                    _isFavorite.value = note.isFavorite
                    _updatedAt.value = note.updatedAt
                }
                _isLoaded.value = true
            }
        }
    }

    fun onTitleChange(newTitle: String) {
        _title.value = newTitle
    }

    fun onContentChange(newContent: String) {
        _content.value = newContent
    }

    fun toggleFavorite() {
        _isFavorite.value = !_isFavorite.value
    }

    suspend fun saveNote(): Boolean {
        val currentTitle = _title.value.trim()
        val currentContent = _content.value.trim()

        // Don't save empty notes if both title and content are blank
        if (currentTitle.isBlank() && currentContent.isBlank()) {
            if (currentNoteId != null) {
                noteRepository.deleteNote(currentNoteId!!)
            }
            return false
        }

        val savedNote = noteRepository.saveNote(
            id = currentNoteId,
            title = currentTitle,
            content = currentContent,
            isFavorite = _isFavorite.value
        )
        currentNoteId = savedNote.id
        _updatedAt.value = savedNote.updatedAt
        return true
    }

    suspend fun deleteNote(): Boolean {
        val id = currentNoteId ?: return false
        noteRepository.deleteNote(id)
        return true
    }
}
