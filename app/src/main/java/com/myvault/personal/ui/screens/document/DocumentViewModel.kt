package com.myvault.personal.ui.screens.document

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myvault.personal.MyVaultApp
import com.myvault.personal.domain.model.Category
import com.myvault.personal.domain.model.Document
import com.myvault.personal.domain.model.DocumentType
import com.myvault.personal.domain.repository.CategoryRepository
import com.myvault.personal.domain.repository.DocumentRepository
import com.myvault.personal.utils.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

import kotlinx.coroutines.ExperimentalCoroutinesApi

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentViewModel : ViewModel() {

    companion object {
        private const val TAG = "MyVault_DocImport"
    }

    private val documentRepository: DocumentRepository = MyVaultApp.instance.documentRepository
    private val categoryRepository: CategoryRepository = MyVaultApp.instance.categoryRepository

    val categories: StateFlow<List<Category>> = categoryRepository.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedDocId = MutableStateFlow<String?>(null)
    val selectedDocId: StateFlow<String?> = _selectedDocId.asStateFlow()

    val currentDocument: StateFlow<Document?> = _selectedDocId
        .flatMapLatest { id ->
            if (id == null) MutableStateFlow(null)
            else documentRepository.getDocumentById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isSavingToDevice = MutableStateFlow(false)
    val isSavingToDevice: StateFlow<Boolean> = _isSavingToDevice.asStateFlow()

    // --- State for Document Import Flow ---
    private val _pendingTempFile = MutableStateFlow<File?>(null)
    val pendingTempFile: StateFlow<File?> = _pendingTempFile.asStateFlow()

    private val _pendingFileName = MutableStateFlow("")
    val pendingFileName: StateFlow<String> = _pendingFileName.asStateFlow()

    private val _pendingMimeType = MutableStateFlow("")
    val pendingMimeType: StateFlow<String> = _pendingMimeType.asStateFlow()

    private val _pendingFileSize = MutableStateFlow(0L)
    val pendingFileSize: StateFlow<Long> = _pendingFileSize.asStateFlow()

    private val _documentName = MutableStateFlow("")
    val documentName: StateFlow<String> = _documentName.asStateFlow()

    private val _selectedCategory = MutableStateFlow<Category?>(null)
    val selectedCategory: StateFlow<Category?> = _selectedCategory.asStateFlow()

    private val _selectedDocType = MutableStateFlow(DocumentType.OTHER)
    val selectedDocType: StateFlow<DocumentType> = _selectedDocType.asStateFlow()

    private val _notes = MutableStateFlow("")
    val notes: StateFlow<String> = _notes.asStateFlow()

    private val _isFavorite = MutableStateFlow(false)
    val isFavorite: StateFlow<Boolean> = _isFavorite.asStateFlow()

    private val _isReadingFile = MutableStateFlow(false)
    val isReadingFile: StateFlow<Boolean> = _isReadingFile.asStateFlow()

    private val _importError = MutableStateFlow<String?>(null)
    val importError: StateFlow<String?> = _importError.asStateFlow()

    fun setSelectedDocumentId(id: String) {
        _selectedDocId.value = id
    }

    fun setDocumentName(name: String) {
        _documentName.value = name
    }

    fun setSelectedCategory(category: Category) {
        _selectedCategory.value = category
    }

    fun setSelectedDocType(type: DocumentType) {
        _selectedDocType.value = type
    }

    fun setNotes(notes: String) {
        _notes.value = notes
    }

    fun setIsFavorite(favorite: Boolean) {
        _isFavorite.value = favorite
    }

    fun clearImportError() {
        _importError.value = null
    }

    fun clearPendingDocument() {
        _pendingTempFile.value?.let { file ->
            try {
                if (file.exists()) file.delete()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clean up pending temp file: ${e.message}")
            }
        }
        _pendingTempFile.value = null
        _pendingFileName.value = ""
        _pendingMimeType.value = ""
        _pendingFileSize.value = 0L
        _documentName.value = ""
        _notes.value = ""
        _isFavorite.value = false
        _isReadingFile.value = false
        _importError.value = null
    }

    var currentCameraFile: File? = null

    private data class PendingImportData(
        val file: File,
        val fileName: String,
        val mimeType: String,
        val docType: DocumentType,
        val fileSize: Long
    )

    fun processSelectedUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isReadingFile.value = true
            _importError.value = null
            try {
                val metadata = withContext(Dispatchers.IO) {
                    val rawName = FileUtils.getFileName(context, uri)
                    val mime = FileUtils.getMimeType(context, uri, rawName)
                    val detectedFormat = DocumentType.detect(rawName, mime)

                    // Retain proper extension on temp cache file
                    val extension = rawName.substringAfterLast('.', "").let { ext ->
                        if (ext.isNotEmpty()) ".$ext" else if (detectedFormat.extension.isNotEmpty()) ".${detectedFormat.extension}" else ".tmp"
                    }

                    val cacheTempFile = File(context.cacheDir, "import_doc_${System.currentTimeMillis()}$extension")
                    val bytesCopied = FileUtils.copyUriToTempFile(context, uri, cacheTempFile)

                    if (!cacheTempFile.exists() || bytesCopied <= 0L) {
                        throw IllegalStateException("File copied from provider is empty or missing")
                    }

                    // Delete previously staged file if uncommitted
                    val old = _pendingTempFile.value
                    if (old != null && old.exists() && old != cacheTempFile) {
                        try { old.delete() } catch (_: Exception) {}
                    }

                    PendingImportData(
                        file = cacheTempFile,
                        fileName = rawName,
                        mimeType = mime,
                        docType = detectedFormat,
                        fileSize = bytesCopied
                    )
                }

                // Update metadata before activating pending file
                _pendingFileName.value = metadata.fileName
                _pendingMimeType.value = metadata.mimeType
                _pendingFileSize.value = metadata.fileSize
                _selectedDocType.value = metadata.docType

                val nameWithoutExt = metadata.fileName.substringBeforeLast('.').trim()
                _documentName.value = if (nameWithoutExt.isNotBlank()) nameWithoutExt else metadata.fileName

                autoSuggestCategory(metadata.fileName, metadata.mimeType)

                // Finally activate the pending file to trigger details screen
                _pendingTempFile.value = metadata.file
            } catch (e: Exception) {
                Log.e(TAG, "Error processing selected URI: ${e.message}", e)
                _importError.value = "Unable to read this file. Please check permissions or try again."
            } finally {
                _isReadingFile.value = false
            }
        }
    }

    fun processCapturedPhoto(tempFile: File) {
        _isReadingFile.value = true
        _importError.value = null
        try {
            if (tempFile.exists() && tempFile.length() > 0) {
                val fileName = "Scan_${System.currentTimeMillis()}.jpg"
                _pendingFileName.value = fileName
                _pendingMimeType.value = "image/jpeg"
                _pendingFileSize.value = tempFile.length()
                _documentName.value = "Document Scan"
                _selectedDocType.value = DocumentType.JPG
                if (_selectedCategory.value == null) {
                    _selectedCategory.value = categories.value.find { it.id == Category.ID_IDENTITY } 
                        ?: categories.value.firstOrNull() 
                        ?: Category.DEFAULT_CATEGORIES[0]
                }
                _pendingTempFile.value = tempFile
            } else {
                _importError.value = "Unable to capture image. Please try again."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing camera capture: ${e.message}", e)
            _importError.value = "Unable to add this document. Please try again."
        } finally {
            _isReadingFile.value = false
        }
    }

    private fun autoSuggestCategory(fileName: String, mimeType: String) {
        val lower = fileName.lowercase()
        val allCats = categories.value
        val suggestedCatId = when {
            "aadhaar" in lower || "pan" in lower || "voter" in lower || "passport" in lower || "id" in lower -> Category.ID_IDENTITY
            "college" in lower || "marksheet" in lower || "certificate" in lower || "degree" in lower || "school" in lower -> Category.ID_EDUCATION
            "bank" in lower || "statement" in lower || "insurance" in lower || "tax" in lower || "salary" in lower -> Category.ID_FINANCE
            "rc" in lower || "vehicle" in lower || "car" in lower || "bike" in lower || "license" in lower || "dl" in lower -> Category.ID_VEHICLE
            mimeType.startsWith("image/") -> Category.ID_PERSONAL
            else -> Category.ID_OTHER
        }
        allCats.find { it.id == suggestedCatId }?.let { _selectedCategory.value = it }
            ?: run {
                if (_selectedCategory.value == null) {
                    _selectedCategory.value = allCats.firstOrNull() ?: Category.DEFAULT_CATEGORIES[0]
                }
            }
    }

    fun savePendingDocument(onResult: (Boolean, String?) -> Unit) {
        val tempFile = _pendingTempFile.value
        val name = _documentName.value.trim()
        val cat = _selectedCategory.value ?: categories.value.firstOrNull() ?: Category.DEFAULT_CATEGORIES[0]

        if (tempFile == null || !tempFile.exists()) {
            onResult(false, "Please select or scan a document first")
            return
        }
        if (name.isBlank()) {
            onResult(false, "Please enter a document name")
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            val result = documentRepository.addDocument(
                name = name,
                categoryId = cat.id,
                tempFile = tempFile,
                originalFileName = _pendingFileName.value,
                mimeType = _pendingMimeType.value,
                documentType = _selectedDocType.value,
                notes = _notes.value,
                isFavorite = _isFavorite.value
            )
            _isSaving.value = false
            if (result.isSuccess) {
                // Clear state
                _pendingTempFile.value = null
                _pendingFileName.value = ""
                _pendingMimeType.value = ""
                _pendingFileSize.value = 0L
                _documentName.value = ""
                _notes.value = ""
                _isFavorite.value = false
                onResult(true, null)
            } else {
                Log.e(TAG, "Save failed: ${result.exceptionOrNull()?.message}")
                onResult(false, "Unable to add this document. Please try again.")
            }
        }
    }

    fun saveNewDocument(
        context: Context,
        name: String,
        categoryId: String,
        tempFile: File,
        originalFileName: String,
        mimeType: String,
        documentType: DocumentType,
        notes: String,
        isFavorite: Boolean,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = documentRepository.addDocument(
                name = name,
                categoryId = categoryId,
                tempFile = tempFile,
                originalFileName = originalFileName,
                mimeType = mimeType,
                documentType = documentType,
                notes = notes,
                isFavorite = isFavorite
            )
            _isSaving.value = false
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                Log.e(TAG, "saveNewDocument failed: ${result.exceptionOrNull()?.message}")
                onResult(false, "Unable to add this document. Please try again.")
            }
        }
    }

    fun updateDocument(
        id: String,
        name: String,
        categoryId: String,
        notes: String,
        documentType: DocumentType,
        isFavorite: Boolean,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val result = documentRepository.updateDocument(
                id = id,
                name = name,
                categoryId = categoryId,
                notes = notes,
                documentType = documentType,
                isFavorite = isFavorite
            )
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.message ?: "Failed to update document")
            }
        }
    }

    fun toggleFavorite(document: Document) {
        viewModelScope.launch {
            documentRepository.setFavorite(document.id, !document.isFavorite)
        }
    }

    fun deleteDocument(id: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = documentRepository.deleteDocument(id)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.message ?: "Failed to delete document")
            }
        }
    }

    suspend fun getDecryptedTempFile(documentId: String): Result<File> {
        return documentRepository.getDecryptedTempFile(documentId)
    }

    fun getExportFileName(document: Document): String = FileUtils.getExportFileName(document)

    fun getExportMimeType(document: Document): String = FileUtils.getExportMimeType(document)

    fun saveDocumentToUri(
        documentId: String,
        destinationUri: Uri,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _isSavingToDevice.value = true
            try {
                val result = withContext(Dispatchers.IO) {
                    documentRepository.saveDocumentToUri(documentId, destinationUri)
                }
                result.fold(
                    onSuccess = {
                        val isPhoto = currentDocument.value?.isImage == true
                        val successMessage = if (isPhoto) "Photo saved successfully." else "Document saved successfully."
                        onResult(true, successMessage)
                    },
                    onFailure = { err ->
                        val failMsg = err.message ?: "Unable to save this file."
                        onResult(false, failMsg)
                    }
                )
            } catch (e: Exception) {
                Log.e(TAG, "Save to device failed: ${e.message}", e)
                onResult(false, "Unable to save this file.")
            } finally {
                _isSavingToDevice.value = false
            }
        }
    }

    fun openWithExternalApp(context: Context, document: Document) {
        openWithExternalApp(context, document.id, document.mimeType, document.fileName)
    }

    fun openWithExternalApp(
        context: Context,
        documentId: String,
        knownMimeType: String? = null,
        fileNameHint: String? = null
    ) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    documentRepository.getDecryptedTempFile(documentId)
                }
                result.onSuccess { tempFile ->
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        tempFile
                    )
                    val mime = if (!knownMimeType.isNullOrBlank() && knownMimeType != "application/octet-stream") {
                        knownMimeType
                    } else {
                        FileUtils.getMimeType(context, uri, fileNameHint ?: tempFile.name)
                    }
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, mime)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(viewIntent, "Open with").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                }.onFailure { err ->
                    Log.e(TAG, "Open with external app failed: ${err.message}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception during openWithExternalApp: ${e.message}", e)
            }
        }
    }
}
