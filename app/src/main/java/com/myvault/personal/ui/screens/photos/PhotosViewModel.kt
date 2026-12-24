package com.myvault.personal.ui.screens.photos

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myvault.personal.MyVaultApp
import com.myvault.personal.domain.model.Category
import com.myvault.personal.domain.model.Document
import com.myvault.personal.domain.model.DocumentType
import com.myvault.personal.domain.repository.DocumentRepository
import com.myvault.personal.utils.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PhotosViewModel : ViewModel() {

    private val documentRepository: DocumentRepository = MyVaultApp.instance.documentRepository

    val photos: StateFlow<List<Document>> = documentRepository.getPhotos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    var currentCameraFile: File? = null

    fun toggleFavorite(document: Document) {
        viewModelScope.launch {
            documentRepository.setFavorite(document.id, !document.isFavorite)
        }
    }

    fun importPhoto(context: Context, uri: Uri, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val fileName = FileUtils.getFileName(context, uri)
                val mimeType = FileUtils.getMimeType(context, uri, fileName)
                val docType = DocumentType.detect(fileName, mimeType)

                val tempFile = withContext(Dispatchers.IO) {
                    val ext = fileName.substringAfterLast('.', "").let { e ->
                        if (e.isNotEmpty()) ".$e" else if (docType.extension.isNotEmpty()) ".${docType.extension}" else ".tmp"
                    }
                    val temp = File(context.cacheDir, "import_photo_${System.currentTimeMillis()}$ext")
                    FileUtils.copyUriToTempFile(context, uri, temp)
                    temp
                }

                if (!tempFile.exists() || tempFile.length() <= 0L) {
                    _isProcessing.value = false
                    onResult(false, "Failed to read the selected photo")
                    return@launch
                }

                val docName = fileName.substringBeforeLast('.').trim().ifBlank { "Photo" }
                val result = documentRepository.addDocument(
                    name = docName,
                    categoryId = Category.ID_PERSONAL,
                    tempFile = tempFile,
                    originalFileName = fileName,
                    mimeType = mimeType,
                    documentType = docType,
                    notes = "",
                    isFavorite = false
                )

                _isProcessing.value = false
                if (result.isSuccess) onResult(true, null)
                else onResult(false, result.exceptionOrNull()?.message ?: "Failed to import photo")
            } catch (e: Exception) {
                _isProcessing.value = false
                onResult(false, e.message ?: "Failed to import photo")
            }
        }
    }

    fun importCapturedPhoto(context: Context, tempFile: File, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val fileName = "Photo_${System.currentTimeMillis()}.jpg"
                val result = documentRepository.addDocument(
                    name = "Photo ${System.currentTimeMillis() / 1000}",
                    categoryId = Category.ID_PERSONAL,
                    tempFile = tempFile,
                    originalFileName = fileName,
                    mimeType = "image/jpeg",
                    documentType = DocumentType.JPG,
                    notes = "",
                    isFavorite = false
                )
                _isProcessing.value = false
                if (result.isSuccess) onResult(true, null)
                else onResult(false, result.exceptionOrNull()?.message ?: "Failed to save captured photo")
            } catch (e: Exception) {
                _isProcessing.value = false
                onResult(false, e.message)
            }
        }
    }
}
