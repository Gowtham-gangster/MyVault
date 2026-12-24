package com.myvault.personal.domain.repository

import com.myvault.personal.domain.model.Category
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun getAllCategories(): Flow<List<Category>>
    fun getCategoryById(id: String): Flow<Category?>
    suspend fun addCategory(name: String, iconName: String): Result<Category>
    suspend fun updateCategory(id: String, name: String, iconName: String): Result<Unit>
    suspend fun deleteCategory(id: String, targetMoveCategoryId: String?): Result<Unit>
    suspend fun getDocumentCount(categoryId: String): Int
}
