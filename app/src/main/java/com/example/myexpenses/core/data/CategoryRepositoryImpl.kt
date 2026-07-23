package com.example.myexpenses.core.data

import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepositoryImpl @Inject constructor(
    private val categoryDao: CategoryDao,
) : CategoryRepository {

    override fun observeAll(): Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeByType(type: TransactionType): Flow<List<Category>> =
        categoryDao.observeByType(type.name).map { list -> list.map { it.toDomain() } }

    override fun observeById(): Flow<Map<String, Category>> =
        categoryDao.observeAll().map { list -> list.associate { it.id to it.toDomain() } }

    override suspend fun getById(id: String): Category? =
        categoryDao.getById(id)?.toDomain()

    override suspend fun add(type: TransactionType, label: String, emoji: String): Category? {
        val clean = label.trim().uppercase()
        if (clean.isEmpty()) return null

        val id = clean.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        if (id.isEmpty() || categoryDao.getById(id) != null) return null

        val category = Category(
            id = id,
            label = clean,
            emoji = emoji.ifBlank { "🏷️" },
            tone = nextTone(type),
            type = type,
            isCustom = true,
            sortOrder = categoryDao.maxSortOrder(type.name) + 1,
        )
        categoryDao.upsert(category.toEntity())
        return category
    }

    override suspend fun delete(id: String) {
        if (id == DefaultCategories.FALLBACK_ID) return
        categoryDao.deleteCustomAndReassign(id, DefaultCategories.FALLBACK_ID)
    }

    /**
     * Golden-angle hue stepping so consecutive custom categories land on
     * visually distant tints without tracking which hues are taken.
     */
    private suspend fun nextTone(type: TransactionType): Int =
        (categoryDao.countByType(type.name) * 137) % 360
}
