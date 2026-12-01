package com.example.data.repository

import com.example.data.local.CategoryDao
import com.example.data.local.CustomCategoryEntity
import com.example.data.local.CustomFieldDao
import com.example.data.local.CustomFieldType
import com.example.data.local.CustomInputFieldEntity
import com.example.data.local.ExpenseDao
import com.example.data.local.ExpenseEntity
import com.example.data.local.ExpenseWithCategory
import com.example.data.local.NecessityLevel
import com.example.data.local.SpendPulseDatabase
import com.example.domain.DateTimeUtils
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(
    private val database: SpendPulseDatabase,
    private val expenseDao: ExpenseDao = database.expenseDao(),
    private val categoryDao: CategoryDao = database.categoryDao(),
    private val customFieldDao: CustomFieldDao = database.customFieldDao()
) {

    val allExpenses: Flow<List<ExpenseWithCategory>> = expenseDao.observeAllExpensesWithCategory()
    val allCategories: Flow<List<CustomCategoryEntity>> = categoryDao.observeAllCategories()
    val visibleCategories: Flow<List<CustomCategoryEntity>> = categoryDao.observeVisibleCategories()
    val allCustomFields: Flow<List<CustomInputFieldEntity>> = customFieldDao.observeAllFields()
    val visibleCustomFields: Flow<List<CustomInputFieldEntity>> = customFieldDao.observeVisibleFields()

    suspend fun ensureDefaultsSeeded() {
        SpendPulseDatabase.seedDefaultsIfNeeded(database)
    }

    fun observeExpensesForWeek(isoWeekYear: Int, weekOfYear: Int): Flow<List<ExpenseWithCategory>> =
        expenseDao.observeExpensesForWeek(isoWeekYear, weekOfYear)

    fun observeExpensesForMonth(year: Int, month: Int): Flow<List<ExpenseWithCategory>> =
        expenseDao.observeExpensesForMonth(year, month)

    fun observeExpensesInRange(startMillis: Long, endMillis: Long): Flow<List<ExpenseWithCategory>> =
        expenseDao.observeExpensesInRange(startMillis, endMillis)

    suspend fun saveExpense(
        id: Long = 0L,
        amount: Double,
        category: CustomCategoryEntity?,
        fallbackCategoryName: String = "Other",
        paymentMethod: String,
        necessityLevel: NecessityLevel,
        notes: String,
        tags: List<String>,
        customFieldValues: Map<String, String>,
        timestamp: Long
    ): Long {
        val parts = DateTimeUtils.extractCalendarParts(timestamp)
        val cleanedTags = tags.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val cleanedCustom = customFieldValues.filterValues { it.isNotBlank() }
        val entity = ExpenseEntity(
            id = id,
            amount = amount,
            categoryId = category?.id,
            categoryNameSnapshot = category?.name ?: fallbackCategoryName,
            paymentMethod = paymentMethod.trim().ifBlank { "Card" },
            necessityLevel = necessityLevel,
            notes = notes.trim(),
            tags = cleanedTags,
            customFieldValues = cleanedCustom,
            timestamp = parts.timestamp,
            year = parts.year,
            month = parts.month,
            isoWeekYear = parts.isoWeekYear,
            weekOfYear = parts.weekOfYear,
            dayOfWeek = parts.dayOfWeek,
            dayOfMonth = parts.dayOfMonth
        )
        return if (id == 0L) {
            expenseDao.insertExpense(entity)
        } else {
            expenseDao.updateExpense(entity)
            id
        }
    }

    suspend fun deleteExpense(id: Long) {
        expenseDao.deleteExpenseById(id)
    }

    suspend fun addCategory(name: String, iconKey: String, colorHex: Long): Long {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return -1L
        val count = categoryDao.getCategoryCount()
        return categoryDao.insertCategory(
            CustomCategoryEntity(
                name = trimmed,
                iconKey = iconKey,
                colorHex = colorHex,
                isHidden = false,
                sortOrder = count,
                isDefault = false
            )
        )
    }

    suspend fun updateCategory(category: CustomCategoryEntity) {
        categoryDao.updateCategory(category.copy(name = category.name.trim()))
    }

    suspend fun setCategoryHidden(id: Long, hidden: Boolean) {
        categoryDao.setCategoryHidden(id, hidden)
    }

    suspend fun deleteCategory(id: Long) {
        categoryDao.deleteCategoryById(id)
    }

    suspend fun addCustomField(
        label: String,
        fieldType: CustomFieldType,
        options: List<String>,
        isRequired: Boolean
    ): Long {
        val trimmed = label.trim()
        if (trimmed.isBlank()) return -1L
        val baseKey = trimmed.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            .ifBlank { "field" }
        val uniqueKey = "${baseKey}_${System.currentTimeMillis() % 10000}"
        val count = customFieldDao.getFieldCount()
        return customFieldDao.insertField(
            CustomInputFieldEntity(
                fieldKey = uniqueKey,
                label = trimmed,
                fieldType = fieldType,
                options = options.map { it.trim() }.filter { it.isNotBlank() }.distinct(),
                isVisible = true,
                isRequired = isRequired,
                sortOrder = count
            )
        )
    }

    suspend fun updateCustomField(field: CustomInputFieldEntity) {
        customFieldDao.updateField(
            field.copy(
                label = field.label.trim(),
                options = field.options.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            )
        )
    }

    suspend fun setCustomFieldVisible(id: Long, visible: Boolean) {
        customFieldDao.setFieldVisible(id, visible)
    }

    suspend fun deleteCustomField(id: Long) {
        customFieldDao.deleteFieldById(id)
    }
}
