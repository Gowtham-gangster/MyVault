package com.myvault.personal.ui.screens.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myvault.personal.MyVaultApp
import com.myvault.personal.domain.model.Category
import com.myvault.personal.domain.model.Document
import com.myvault.personal.domain.model.SortOrder
import com.myvault.personal.domain.repository.CategoryRepository
import com.myvault.personal.domain.repository.DocumentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CategoryViewModel : ViewModel() {

    private val categoryRepository: CategoryRepository = MyVaultApp.instance.categoryRepository
    private val documentRepository: DocumentRepository = MyVaultApp.instance.documentRepository

    val categories: StateFlow<List<Category>> = categoryRepository.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.NEWEST)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _searchFilter = MutableStateFlow("")
    val searchFilter: StateFlow<String> = _searchFilter.asStateFlow()

    val currentCategory: StateFlow<Category?> = _selectedCategoryId
        .flatMapLatest { id ->
            if (id == null) MutableStateFlow(null)
            else categoryRepository.getCategoryById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val categoryDocuments: StateFlow<List<Document>> = combine(
        _selectedCategoryId,
        _sortOrder,
        _searchFilter
    ) { catId, sort, query ->
        Triple(catId, sort, query)
    }.flatMapLatest { (catId, sort, query) ->
        if (catId == null) MutableStateFlow(emptyList())
        else {
            combine(
                documentRepository.getDocumentsByCategory(catId, sort),
                MutableStateFlow(query)
            ) { docs, q ->
                if (q.isBlank()) docs
                else docs.filter { it.name.contains(q, ignoreCase = true) || it.notes.contains(q, ignoreCase = true) }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSelectedCategory(categoryId: String) {
        _selectedCategoryId.value = categoryId
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun setSearchFilter(query: String) {
        _searchFilter.value = query
    }

    fun addCategory(name: String, iconName: String = "folder", onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = categoryRepository.addCategory(name, iconName)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.message ?: "Failed to add category")
            }
        }
    }

    fun renameCategory(id: String, newName: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = categoryRepository.updateCategory(id, newName, "")
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.message ?: "Failed to rename category")
            }
        }
    }

    fun deleteCategory(id: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = categoryRepository.deleteCategory(id, Category.ID_PERSONAL)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                onResult(false, result.exceptionOrNull()?.message ?: "Failed to delete category")
            }
        }
    }

    fun toggleFavorite(document: Document) {
        viewModelScope.launch {
            documentRepository.setFavorite(document.id, !document.isFavorite)
        }
    }
}
