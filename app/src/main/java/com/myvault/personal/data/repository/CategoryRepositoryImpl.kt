package com.myvault.personal.data.repository

import com.myvault.personal.data.local.dao.CategoryDao
import com.myvault.personal.data.local.dao.DocumentDao
import com.myvault.personal.data.local.entities.CategoryEntity
import com.myvault.personal.domain.model.Category
import com.myvault.personal.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

class CategoryRepositoryImpl(
    private val categoryDao: CategoryDao,
    private val documentDao: DocumentDao
) : CategoryRepository {

    override fun getAllCategories(): Flow<List<Category>> {
        return combine(
            categoryDao.getAllCategories(),
            documentDao.getAllDocuments()
        ) { categories, documents ->
            val counts = documents.groupingBy { it.categoryId }.eachCount()
            categories.map { entity ->
                Category(
                    id = entity.id,
                    name = entity.name,
                    iconName = entity.iconName,
                    isDefault = entity.isDefault,
                    orderIndex = entity.orderIndex,
                    documentCount = counts[entity.id] ?: 0
                )
            }
        }
    }

    override fun getCategoryById(id: String): Flow<Category?> {
        return categoryDao.getCategoryById(id).map { entity ->
            entity?.let {
                Category(
                    id = it.id,
                    name = it.name,
                    iconName = it.iconName,
                    isDefault = it.isDefault,
                    orderIndex = it.orderIndex
                )
            }
        }
    }

    override suspend fun addCategory(name: String, iconName: String): Result<Category> {
        return try {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) {
                return Result.failure(IllegalArgumentException("Category name cannot be empty"))
            }
            val count = categoryDao.getAllCategoriesDirect().size
            val id = "cat_custom_${UUID.randomUUID()}"
            val entity = CategoryEntity(
                id = id,
                name = trimmed,
                iconName = iconName.ifEmpty { "folder" },
                isDefault = false,
                orderIndex = count
            )
            categoryDao.insertCategory(entity)
            Result.success(Category(id, trimmed, entity.iconName, false, count, 0))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateCategory(id: String, name: String, iconName: String): Result<Unit> {
        return try {
            val existing = categoryDao.getCategoryByIdDirect(id)
                ?: return Result.failure(IllegalArgumentException("Category not found"))
            val updated = existing.copy(
                name = name.trim().ifEmpty { existing.name },
                iconName = iconName.ifEmpty { existing.iconName }
            )
            categoryDao.updateCategory(updated)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteCategory(id: String, targetMoveCategoryId: String?): Result<Unit> {
        return try {
            val existing = categoryDao.getCategoryByIdDirect(id)
                ?: return Result.failure(IllegalArgumentException("Category not found"))

            if (existing.isDefault) {
                return Result.failure(IllegalStateException("Default categories cannot be deleted"))
            }

            val docCount = documentDao.getDocumentCountByCategoryDirect(id)
            if (docCount > 0) {
                val targetId = targetMoveCategoryId ?: Category.ID_PERSONAL
                documentDao.moveCategory(id, targetId, System.currentTimeMillis())
            }

            categoryDao.deleteCategory(existing)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDocumentCount(categoryId: String): Int {
        return documentDao.getDocumentCountByCategoryDirect(categoryId)
    }
}
