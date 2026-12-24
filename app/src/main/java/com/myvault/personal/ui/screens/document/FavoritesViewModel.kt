package com.myvault.personal.ui.screens.document

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myvault.personal.MyVaultApp
import com.myvault.personal.domain.model.Document
import com.myvault.personal.domain.model.SortOrder
import com.myvault.personal.domain.repository.DocumentRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModel : ViewModel() {

    private val documentRepository: DocumentRepository = MyVaultApp.instance.documentRepository

    private val _sortOrder = MutableStateFlow(SortOrder.NEWEST)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _searchFilter = MutableStateFlow("")
    val searchFilter: StateFlow<String> = _searchFilter.asStateFlow()

    val favoriteDocuments: StateFlow<List<Document>> = combine(
        _sortOrder,
        _searchFilter
    ) { sort, query ->
        Pair(sort, query)
    }.flatMapLatest { (sort, query) ->
        combine(
            documentRepository.getFavoriteDocuments(),
            MutableStateFlow(query)
        ) { docs, q ->
            val sorted = sortList(docs, sort)
            if (q.isBlank()) sorted
            else sorted.filter {
                it.name.contains(q, ignoreCase = true) ||
                it.notes.contains(q, ignoreCase = true) ||
                it.categoryName.contains(q, ignoreCase = true) ||
                it.fileName.contains(q, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun sortList(list: List<Document>, sortOrder: SortOrder): List<Document> {
        return when (sortOrder) {
            SortOrder.NEWEST -> list.sortedByDescending { it.createdAt }
            SortOrder.OLDEST -> list.sortedBy { it.createdAt }
            SortOrder.NAME_ASC -> list.sortedBy { it.name.lowercase() }
            SortOrder.NAME_DESC -> list.sortedByDescending { it.name.lowercase() }
            SortOrder.LARGEST -> list.sortedByDescending { it.fileSize }
            SortOrder.SMALLEST -> list.sortedBy { it.fileSize }
        }
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun setSearchFilter(query: String) {
        _searchFilter.value = query
    }

    fun toggleFavorite(document: Document) {
        viewModelScope.launch {
            documentRepository.setFavorite(document.id, !document.isFavorite)
        }
    }
}
