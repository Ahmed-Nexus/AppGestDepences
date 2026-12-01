package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class NecessityLevel(val displayName: String, val shortHint: String) {
    ESSENTIAL("Essential", "Must-have needs"),
    USEFUL("Useful", "Adds clear value"),
    IMPULSE("Impulse", "Unplanned splurge")
}

enum class CustomFieldType(val displayName: String) {
    TEXT("Text"),
    NUMBER("Number"),
    BOOLEAN("Yes / No Toggle"),
    CHOICE("Quick Choice Chips")
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Entity(
    tableName = "custom_categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CustomCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    @ColumnInfo(name = "color_hex") val colorHex: Long,
    @ColumnInfo(name = "is_hidden") val isHidden: Boolean = false,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    @ColumnInfo(name = "is_default") val isDefault: Boolean = false
)

@Entity(
    tableName = "custom_input_fields",
    indices = [Index(value = ["field_key"], unique = true)]
)
data class CustomInputFieldEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "field_key") val fieldKey: String,
    val label: String,
    @ColumnInfo(name = "field_type") val fieldType: CustomFieldType,
    val options: List<String> = emptyList(),
    @ColumnInfo(name = "is_visible") val isVisible: Boolean = true,
    @ColumnInfo(name = "is_required") val isRequired: Boolean = false,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0
)

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = CustomCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["year", "month"]),
        Index(value = ["iso_week_year", "week_of_year"]),
        Index(value = ["category_id"]),
        Index(value = ["necessity_level"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amount: Double,
    @ColumnInfo(name = "category_id") val categoryId: Long?,
    @ColumnInfo(name = "category_name_snapshot") val categoryNameSnapshot: String,
    @ColumnInfo(name = "payment_method") val paymentMethod: String,
    @ColumnInfo(name = "necessity_level") val necessityLevel: NecessityLevel,
    val notes: String = "",
    val tags: List<String> = emptyList(),
    @ColumnInfo(name = "custom_field_values") val customFieldValues: Map<String, String> = emptyMap(),
    val timestamp: Long,
    val year: Int,
    val month: Int,
    @ColumnInfo(name = "iso_week_year") val isoWeekYear: Int,
    @ColumnInfo(name = "week_of_year") val weekOfYear: Int,
    @ColumnInfo(name = "day_of_week") val dayOfWeek: Int,
    @ColumnInfo(name = "day_of_month") val dayOfMonth: Int
)

data class ExpenseWithCategory(
    @Embedded val expense: ExpenseEntity,
    @Relation(
        parentColumn = "category_id",
        entityColumn = "id"
    )
    val category: CustomCategoryEntity?
) {
    val resolvedCategoryName: String
        get() = category?.name ?: expense.categoryNameSnapshot

    val resolvedColorHex: Long
        get() = category?.colorHex ?: 0xFF64748BL

    val resolvedIconKey: String
        get() = category?.iconKey ?: "receipt"
}

data class CategoryTotalRow(
    val categoryId: Long?,
    val categoryName: String,
    val totalAmount: Double,
    val transactionCount: Int
)

data class WeeklyTotalRow(
    val isoWeekYear: Int,
    val weekOfYear: Int,
    val totalAmount: Double,
    val transactionCount: Int
)

data class DailyTotalRow(
    val dayOfWeek: Int,
    val totalAmount: Double,
    val transactionCount: Int
)

data class NecessityTotalRow(
    val necessityLevel: NecessityLevel,
    val totalAmount: Double,
    val transactionCount: Int
)
