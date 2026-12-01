package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        ExpenseEntity::class,
        CustomCategoryEntity::class,
        CustomInputFieldEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(SpendPulseConverters::class)
abstract class SpendPulseDatabase : RoomDatabase() {

    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao
    abstract fun customFieldDao(): CustomFieldDao

    companion object {
        private const val DB_NAME = "spendpulse_offline.db"

        @Volatile
        private var INSTANCE: SpendPulseDatabase? = null

        fun getInstance(context: Context): SpendPulseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): SpendPulseDatabase {
            val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return Room.databaseBuilder(
                context,
                SpendPulseDatabase::class.java,
                DB_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        appScope.launch {
                            val database = getInstance(context)
                            seedDefaultsIfNeeded(database)
                        }
                    }
                })
                .build()
        }

        suspend fun seedDefaultsIfNeeded(database: SpendPulseDatabase) {
            val categoryDao = database.categoryDao()
            if (categoryDao.getCategoryCount() == 0) {
                categoryDao.insertAll(defaultCategories())
            }
            val customFieldDao = database.customFieldDao()
            if (customFieldDao.getFieldCount() == 0) {
                customFieldDao.insertAll(defaultCustomFields())
            }
        }

        fun defaultCategories(): List<CustomCategoryEntity> = listOf(
            CustomCategoryEntity(
                name = "Groceries",
                iconKey = "groceries",
                colorHex = 0xFF0F766EL,
                sortOrder = 0,
                isDefault = true
            ),
            CustomCategoryEntity(
                name = "Dining",
                iconKey = "dining",
                colorHex = 0xFFD97706L,
                sortOrder = 1,
                isDefault = true
            ),
            CustomCategoryEntity(
                name = "Transport",
                iconKey = "transport",
                colorHex = 0xFF2563EBL,
                sortOrder = 2,
                isDefault = true
            ),
            CustomCategoryEntity(
                name = "Housing",
                iconKey = "housing",
                colorHex = 0xFF0E6245L,
                sortOrder = 3,
                isDefault = true
            ),
            CustomCategoryEntity(
                name = "Utilities",
                iconKey = "utilities",
                colorHex = 0xFF0891B2L,
                sortOrder = 4,
                isDefault = true
            ),
            CustomCategoryEntity(
                name = "Health",
                iconKey = "health",
                colorHex = 0xFF059669L,
                sortOrder = 5,
                isDefault = true
            ),
            CustomCategoryEntity(
                name = "Shopping",
                iconKey = "shopping",
                colorHex = 0xFFDB2777L,
                sortOrder = 6,
                isDefault = true
            ),
            CustomCategoryEntity(
                name = "Entertainment",
                iconKey = "entertainment",
                colorHex = 0xFF7C3AEDL,
                sortOrder = 7,
                isDefault = true
            ),
            CustomCategoryEntity(
                name = "Subscriptions",
                iconKey = "subscriptions",
                colorHex = 0xFF4F46E5L,
                sortOrder = 8,
                isDefault = true
            ),
            CustomCategoryEntity(
                name = "Other",
                iconKey = "receipt",
                colorHex = 0xFF475569L,
                sortOrder = 9,
                isDefault = true
            )
        )

        fun defaultCustomFields(): List<CustomInputFieldEntity> = listOf(
            CustomInputFieldEntity(
                fieldKey = "merchant",
                label = "Merchant / Store",
                fieldType = CustomFieldType.TEXT,
                isVisible = true,
                isRequired = false,
                sortOrder = 0
            ),
            CustomInputFieldEntity(
                fieldKey = "mood",
                label = "Spending Mood",
                fieldType = CustomFieldType.CHOICE,
                options = listOf("Planned", "Calm", "Rushed", "Stressed", "Treat"),
                isVisible = true,
                isRequired = false,
                sortOrder = 1
            ),
            CustomInputFieldEntity(
                fieldKey = "recurring",
                label = "Recurring Expense",
                fieldType = CustomFieldType.BOOLEAN,
                isVisible = true,
                isRequired = false,
                sortOrder = 2
            )
        )
    }
}
