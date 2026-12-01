package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Transaction
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun observeAllExpensesWithCategory(): Flow<List<ExpenseWithCategory>>

    @Transaction
    @Query(
        """
        SELECT * FROM expenses
        WHERE iso_week_year = :isoWeekYear AND week_of_year = :weekOfYear
        ORDER BY timestamp DESC
        """
    )
    fun observeExpensesForWeek(isoWeekYear: Int, weekOfYear: Int): Flow<List<ExpenseWithCategory>>

    @Transaction
    @Query(
        """
        SELECT * FROM expenses
        WHERE year = :year AND month = :month
        ORDER BY timestamp DESC
        """
    )
    fun observeExpensesForMonth(year: Int, month: Int): Flow<List<ExpenseWithCategory>>

    @Transaction
    @Query(
        """
        SELECT * FROM expenses
        WHERE timestamp BETWEEN :startTimestamp AND :endTimestamp
        ORDER BY timestamp DESC
        """
    )
    fun observeExpensesInRange(startTimestamp: Long, endTimestamp: Long): Flow<List<ExpenseWithCategory>>

    @Query(
        """
        SELECT category_id AS categoryId,
               category_name_snapshot AS categoryName,
               SUM(amount) AS totalAmount,
               COUNT(*) AS transactionCount
        FROM expenses
        WHERE timestamp BETWEEN :startTimestamp AND :endTimestamp
        GROUP BY category_id, category_name_snapshot
        ORDER BY totalAmount DESC
        """
    )
    fun observeCategoryTotalsInRange(startTimestamp: Long, endTimestamp: Long): Flow<List<CategoryTotalRow>>

    @Query(
        """
        SELECT iso_week_year AS isoWeekYear,
               week_of_year AS weekOfYear,
               SUM(amount) AS totalAmount,
               COUNT(*) AS transactionCount
        FROM expenses
        WHERE year = :year AND month = :month
        GROUP BY iso_week_year, week_of_year
        ORDER BY iso_week_year ASC, week_of_year ASC
        """
    )
    fun observeWeeklyTotalsForMonth(year: Int, month: Int): Flow<List<WeeklyTotalRow>>

    @Query(
        """
        SELECT day_of_week AS dayOfWeek,
               SUM(amount) AS totalAmount,
               COUNT(*) AS transactionCount
        FROM expenses
        WHERE iso_week_year = :isoWeekYear AND week_of_year = :weekOfYear
        GROUP BY day_of_week
        ORDER BY day_of_week ASC
        """
    )
    fun observeDailyTotalsForWeek(isoWeekYear: Int, weekOfYear: Int): Flow<List<DailyTotalRow>>

    @Query(
        """
        SELECT necessity_level AS necessityLevel,
               SUM(amount) AS totalAmount,
               COUNT(*) AS transactionCount
        FROM expenses
        WHERE timestamp BETWEEN :startTimestamp AND :endTimestamp
        GROUP BY necessity_level
        """
    )
    fun observeNecessityTotalsInRange(startTimestamp: Long, endTimestamp: Long): Flow<List<NecessityTotalRow>>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: Long): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)
}

@Dao
interface CategoryDao {

    @Query("SELECT * FROM custom_categories ORDER BY sort_order ASC, name ASC")
    fun observeAllCategories(): Flow<List<CustomCategoryEntity>>

    @Query("SELECT * FROM custom_categories WHERE is_hidden = 0 ORDER BY sort_order ASC, name ASC")
    fun observeVisibleCategories(): Flow<List<CustomCategoryEntity>>

    @Query("SELECT COUNT(*) FROM custom_categories")
    suspend fun getCategoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: CustomCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CustomCategoryEntity>)

    @Update
    suspend fun updateCategory(category: CustomCategoryEntity)

    @Query("UPDATE custom_categories SET is_hidden = :hidden WHERE id = :id")
    suspend fun setCategoryHidden(id: Long, hidden: Boolean)

    @Query("DELETE FROM custom_categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long)
}

@Dao
interface CustomFieldDao {

    @Query("SELECT * FROM custom_input_fields ORDER BY sort_order ASC, id ASC")
    fun observeAllFields(): Flow<List<CustomInputFieldEntity>>

    @Query("SELECT * FROM custom_input_fields WHERE is_visible = 1 ORDER BY sort_order ASC, id ASC")
    fun observeVisibleFields(): Flow<List<CustomInputFieldEntity>>

    @Query("SELECT COUNT(*) FROM custom_input_fields")
    suspend fun getFieldCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertField(field: CustomInputFieldEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(fields: List<CustomInputFieldEntity>)

    @Update
    suspend fun updateField(field: CustomInputFieldEntity)

    @Query("UPDATE custom_input_fields SET is_visible = :visible WHERE id = :id")
    suspend fun setFieldVisible(id: Long, visible: Boolean)

    @Query("DELETE FROM custom_input_fields WHERE id = :id")
    suspend fun deleteFieldById(id: Long)
}
