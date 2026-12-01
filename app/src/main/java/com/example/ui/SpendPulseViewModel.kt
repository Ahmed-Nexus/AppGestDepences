package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.export.ExportArtifact
import com.example.data.export.ExportFormat
import com.example.data.export.ReportExportEngine
import com.example.data.local.CustomCategoryEntity
import com.example.data.local.CustomFieldType
import com.example.data.local.CustomInputFieldEntity
import com.example.data.local.ExpenseWithCategory
import com.example.data.local.NecessityLevel
import com.example.data.local.SpendPulseDatabase
import com.example.data.local.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ExpenseRepository
import com.example.domain.DateTimeUtils
import com.example.domain.IsoWeekKey
import com.example.domain.YearMonthKey
import com.example.domain.analytics.AnalyticsPeriodType
import com.example.domain.analytics.PeriodReportAnalytics
import com.example.domain.analytics.SpendingAnalyticsEngine
import com.example.domain.analytics.SummaryGroupBy
import com.example.domain.analytics.SummarySortColumn
import com.example.domain.analytics.SummaryTableRow
import com.example.domain.analytics.WeeklyAnalytics
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AnalyticsViewMode(val label: String) {
    VISUAL("Charts & Tips"),
    TABLE("Summary Table")
}

data class ExpenseFormState(
    val editingId: Long = 0L,
    val amountInput: String = "",
    val selectedCategoryId: Long? = null,
    val necessityLevel: NecessityLevel = NecessityLevel.ESSENTIAL,
    val paymentMethod: String = "Card",
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = "",
    val tagsInput: String = "",
    val customFieldValues: Map<String, String> = emptyMap(),
    val validationError: String? = null
)

data class AnalyticsFilterState(
    val periodType: AnalyticsPeriodType = AnalyticsPeriodType.MONTH,
    val selectedWeek: IsoWeekKey = DateTimeUtils.currentIsoWeek(),
    val selectedMonth: YearMonthKey = DateTimeUtils.currentYearMonth(),
    val customStartMillis: Long = DateTimeUtils.startOfDay(System.currentTimeMillis() - 13L * 86_400_000L),
    val customEndMillis: Long = DateTimeUtils.endOfDay(System.currentTimeMillis()),
    val viewMode: AnalyticsViewMode = AnalyticsViewMode.VISUAL,
    val tableGroupBy: SummaryGroupBy = SummaryGroupBy.CATEGORY,
    val tableSortColumn: SummarySortColumn = SummarySortColumn.AMOUNT,
    val tableAscending: Boolean = false
)

data class SpendPulseUiState(
    val preferences: UserPreferences = UserPreferences(),
    val allExpenses: List<ExpenseWithCategory> = emptyList(),
    val allCategories: List<CustomCategoryEntity> = emptyList(),
    val visibleCategories: List<CustomCategoryEntity> = emptyList(),
    val allCustomFields: List<CustomInputFieldEntity> = emptyList(),
    val visibleCustomFields: List<CustomInputFieldEntity> = emptyList(),
    val dashboardWeek: IsoWeekKey = DateTimeUtils.currentIsoWeek(),
    val weeklyAnalytics: WeeklyAnalytics? = null,
    val analyticsFilter: AnalyticsFilterState = AnalyticsFilterState(),
    val periodReport: PeriodReportAnalytics? = null,
    val summaryTableRows: List<SummaryTableRow> = emptyList(),
    val isExporting: Boolean = false
)

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class ShareExport(val artifact: ExportArtifact) : UiEvent
    data class NavigateToTab(val route: String) : UiEvent
}

class SpendPulseViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SpendPulseDatabase.getInstance(application)
    private val repository = ExpenseRepository(database)
    private val prefsRepo = UserPreferencesRepository(application)
    private val exportEngine = ReportExportEngine(application)

    private val _dashboardWeek = MutableStateFlow(DateTimeUtils.currentIsoWeek())
    private val _analyticsFilter = MutableStateFlow(AnalyticsFilterState())
    private val _isExporting = MutableStateFlow(false)

    private val _formState = MutableStateFlow(ExpenseFormState())
    val formState: StateFlow<ExpenseFormState> = _formState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val coreDataFlow = combine(
        prefsRepo.preferencesFlow,
        repository.allExpenses,
        repository.allCategories,
        repository.allCustomFields
    ) { prefs, expenses, categories, fields ->
        CoreBundle(prefs, expenses, categories, fields)
    }

    val uiState: StateFlow<SpendPulseUiState> = combine(
        coreDataFlow,
        _dashboardWeek,
        _analyticsFilter,
        _isExporting
    ) { core, dashWeek, filter, exporting ->
        val visibleCats = core.categories.filter { !it.isHidden }
        val visibleFields = core.fields.filter { it.isVisible }

        val weekly = SpendingAnalyticsEngine.computeWeeklyAnalytics(
            allExpenses = core.expenses,
            weekKey = dashWeek,
            weeklyBudget = core.prefs.weeklyBudgetTarget
        )

        val report = SpendingAnalyticsEngine.computePeriodReport(
            allExpenses = core.expenses,
            periodType = filter.periodType,
            selectedWeek = filter.selectedWeek,
            selectedMonth = filter.selectedMonth,
            customStartMillis = filter.customStartMillis,
            customEndMillis = filter.customEndMillis,
            weeklyBudget = core.prefs.weeklyBudgetTarget,
            currencySymbol = core.prefs.currencySymbol
        )

        val tableRows = SpendingAnalyticsEngine.buildSummaryTable(
            expenses = report.expenses,
            groupBy = filter.tableGroupBy,
            sortColumn = filter.tableSortColumn,
            ascending = filter.tableAscending
        )

        SpendPulseUiState(
            preferences = core.prefs,
            allExpenses = core.expenses,
            allCategories = core.categories,
            visibleCategories = visibleCats,
            allCustomFields = core.fields,
            visibleCustomFields = visibleFields,
            dashboardWeek = dashWeek,
            weeklyAnalytics = weekly,
            analyticsFilter = filter,
            periodReport = report,
            summaryTableRows = tableRows,
            isExporting = exporting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SpendPulseUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
        }
    }

    // --- Dashboard Week Navigation ---
    fun shiftDashboardWeek(delta: Int) {
        _dashboardWeek.update { DateTimeUtils.shiftIsoWeek(it, delta) }
    }

    fun resetDashboardToCurrentWeek() {
        _dashboardWeek.value = DateTimeUtils.currentIsoWeek()
    }

    // --- Expense Form ---
    fun startNewExpense() {
        val current = uiState.value
        val defaultCat = current.visibleCategories.firstOrNull()?.id
        val defaultPay = current.preferences.paymentMethods.firstOrNull() ?: "Card"
        _formState.value = ExpenseFormState(
            selectedCategoryId = defaultCat,
            paymentMethod = defaultPay,
            timestamp = System.currentTimeMillis()
        )
    }

    fun startEditingExpense(item: ExpenseWithCategory) {
        val e = item.expense
        _formState.value = ExpenseFormState(
            editingId = e.id,
            amountInput = if (e.amount % 1.0 == 0.0) e.amount.toLong().toString() else String.format("%.2f", e.amount),
            selectedCategoryId = e.categoryId,
            necessityLevel = e.necessityLevel,
            paymentMethod = e.paymentMethod,
            timestamp = e.timestamp,
            notes = e.notes,
            tagsInput = e.tags.joinToString(", "),
            customFieldValues = e.customFieldValues,
            validationError = null
        )
        _events.tryEmit(UiEvent.NavigateToTab(AppRoutes.ADD_EXPENSE))
    }

    fun updateAmountInput(raw: String) {
        val cleaned = raw.filter { it.isDigit() || it == '.' }
        val dotCount = cleaned.count { it == '.' }
        if (dotCount > 1) return
        val parts = cleaned.split('.')
        if (parts.size == 2 && parts[1].length > 2) return
        _formState.update { it.copy(amountInput = cleaned, validationError = null) }
    }

    fun applyQuickAmount(amount: Double) {
        val formatted = if (amount % 1.0 == 0.0) amount.toLong().toString() else String.format("%.2f", amount)
        _formState.update { it.copy(amountInput = formatted, validationError = null) }
    }

    fun selectCategory(categoryId: Long) {
        _formState.update { it.copy(selectedCategoryId = categoryId, validationError = null) }
    }

    fun selectNecessity(level: NecessityLevel) {
        _formState.update { it.copy(necessityLevel = level) }
    }

    fun selectPaymentMethod(method: String) {
        _formState.update { it.copy(paymentMethod = method) }
    }

    fun updateExpenseTimestamp(millis: Long) {
        _formState.update { it.copy(timestamp = millis) }
    }

    fun updateNotes(notes: String) {
        _formState.update { it.copy(notes = notes) }
    }

    fun updateTagsInput(tags: String) {
        _formState.update { it.copy(tagsInput = tags) }
    }

    fun updateCustomFieldValue(fieldKey: String, value: String) {
        _formState.update { state ->
            val updated = state.customFieldValues.toMutableMap()
            if (value.isBlank()) updated.remove(fieldKey) else updated[fieldKey] = value
            state.copy(customFieldValues = updated, validationError = null)
        }
    }

    fun submitExpense(onSuccess: () -> Unit = {}) {
        val form = _formState.value
        val state = uiState.value
        val amount = form.amountInput.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            _formState.update { it.copy(validationError = "Enter an amount greater than 0") }
            return
        }

        val resolvedCategory = state.allCategories.firstOrNull { it.id == form.selectedCategoryId }
            ?: state.visibleCategories.firstOrNull()

        if (resolvedCategory == null) {
            _formState.update { it.copy(validationError = "Select a category first") }
            return
        }

        // Validate required visible custom fields
        for (field in state.visibleCustomFields) {
            if (field.isRequired && form.customFieldValues[field.fieldKey].isNullOrBlank()) {
                _formState.update { it.copy(validationError = "${field.label} is required") }
                return
            }
        }

        val tags = form.tagsInput.split(",", "#")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        viewModelScope.launch {
            val isEdit = form.editingId != 0L
            repository.saveExpense(
                id = form.editingId,
                amount = amount,
                category = resolvedCategory,
                paymentMethod = form.paymentMethod,
                necessityLevel = form.necessityLevel,
                notes = form.notes,
                tags = tags,
                customFieldValues = form.customFieldValues,
                timestamp = form.timestamp
            )
            startNewExpense()
            _events.emit(
                UiEvent.ShowMessage(
                    if (isEdit) "Expense updated" else "Expense logged (${DateTimeUtils.formatCurrency(amount, state.preferences.currencySymbol)})"
                )
            )
            onSuccess()
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpense(id)
            _events.emit(UiEvent.ShowMessage("Expense deleted"))
        }
    }

    // --- Analytics & Reports Controls ---
    fun setAnalyticsPeriodType(type: AnalyticsPeriodType) {
        _analyticsFilter.update { it.copy(periodType = type) }
    }

    fun shiftAnalyticsPeriod(delta: Int) {
        _analyticsFilter.update { filter ->
            when (filter.periodType) {
                AnalyticsPeriodType.WEEK -> filter.copy(
                    selectedWeek = DateTimeUtils.shiftIsoWeek(filter.selectedWeek, delta)
                )
                AnalyticsPeriodType.MONTH -> filter.copy(
                    selectedMonth = DateTimeUtils.shiftYearMonth(filter.selectedMonth, delta)
                )
                AnalyticsPeriodType.CUSTOM -> {
                    val span = (filter.customEndMillis - filter.customStartMillis).coerceAtLeast(86_400_000L) + 1L
                    filter.copy(
                        customStartMillis = filter.customStartMillis + delta * span,
                        customEndMillis = filter.customEndMillis + delta * span
                    )
                }
            }
        }
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        _analyticsFilter.update {
            it.copy(
                periodType = AnalyticsPeriodType.CUSTOM,
                customStartMillis = DateTimeUtils.startOfDay(minOf(startMillis, endMillis)),
                customEndMillis = DateTimeUtils.endOfDay(maxOf(startMillis, endMillis))
            )
        }
    }

    fun setAnalyticsViewMode(mode: AnalyticsViewMode) {
        _analyticsFilter.update { it.copy(viewMode = mode) }
    }

    fun setTableGroupBy(groupBy: SummaryGroupBy) {
        _analyticsFilter.update { it.copy(tableGroupBy = groupBy) }
    }

    fun toggleTableSort(column: SummarySortColumn) {
        _analyticsFilter.update { current ->
            if (current.tableSortColumn == column) {
                current.copy(tableAscending = !current.tableAscending)
            } else {
                current.copy(tableSortColumn = column, tableAscending = column == SummarySortColumn.LABEL)
            }
        }
    }

    // --- Export Engine ---
    fun suggestedExportFileName(format: ExportFormat): String {
        val label = uiState.value.periodReport?.periodLabel ?: "report"
        return exportEngine.buildFileName(format, label)
    }

    fun exportAndShare(format: ExportFormat) {
        val state = uiState.value
        val report = state.periodReport ?: return
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val artifact = exportEngine.generateToCache(
                    format = format,
                    report = report,
                    categories = state.allCategories,
                    customFields = state.allCustomFields,
                    currencySymbol = state.preferences.currencySymbol,
                    weeklyBudget = state.preferences.weeklyBudgetTarget
                )
                _events.emit(UiEvent.ShareExport(artifact))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage("Export failed: ${e.message ?: "unknown error"}"))
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun exportToDocumentUri(format: ExportFormat, uri: Uri) {
        val state = uiState.value
        val report = state.periodReport ?: return
        viewModelScope.launch {
            _isExporting.value = true
            try {
                exportEngine.writeToUri(
                    uri = uri,
                    format = format,
                    report = report,
                    categories = state.allCategories,
                    customFields = state.allCustomFields,
                    currencySymbol = state.preferences.currencySymbol,
                    weeklyBudget = state.preferences.weeklyBudgetTarget
                )
                _events.emit(UiEvent.ShowMessage("${format.label} report saved successfully"))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage("Save failed: ${e.message ?: "unknown error"}"))
            } finally {
                _isExporting.value = false
            }
        }
    }

    // --- Dynamic Customizer & Settings ---
    fun setWeeklyBudget(amount: Double) {
        viewModelScope.launch {
            prefsRepo.setWeeklyBudget(amount)
            _events.emit(UiEvent.ShowMessage("Weekly budget updated"))
        }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch { prefsRepo.setCurrencySymbol(symbol) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun updateQuickAmounts(rawCsv: String) {
        val parsed = rawCsv.split(",", " ")
            .mapNotNull { it.trim().toDoubleOrNull() }
            .filter { it > 0.0 }
        if (parsed.isEmpty()) {
            _events.tryEmit(UiEvent.ShowMessage("Enter at least one positive quick amount"))
            return
        }
        viewModelScope.launch {
            prefsRepo.setQuickAmounts(parsed)
            _events.emit(UiEvent.ShowMessage("Quick-select chips updated"))
        }
    }

    fun updatePaymentMethods(rawCsv: String) {
        val parsed = rawCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (parsed.isEmpty()) {
            _events.tryEmit(UiEvent.ShowMessage("Keep at least one payment method"))
            return
        }
        viewModelScope.launch {
            prefsRepo.setPaymentMethods(parsed)
            _events.emit(UiEvent.ShowMessage("Payment methods updated"))
        }
    }

    fun saveCategory(existing: CustomCategoryEntity?, name: String, iconKey: String, colorHex: Long) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            _events.tryEmit(UiEvent.ShowMessage("Category name cannot be empty"))
            return
        }
        viewModelScope.launch {
            if (existing == null) {
                val id = repository.addCategory(trimmed, iconKey, colorHex)
                if (id == -1L) {
                    _events.emit(UiEvent.ShowMessage("Category \"$trimmed\" already exists"))
                } else {
                    _events.emit(UiEvent.ShowMessage("Added category \"$trimmed\""))
                }
            } else {
                repository.updateCategory(existing.copy(name = trimmed, iconKey = iconKey, colorHex = colorHex))
                _events.emit(UiEvent.ShowMessage("Updated category \"$trimmed\""))
            }
        }
    }

    fun toggleCategoryHidden(category: CustomCategoryEntity) {
        viewModelScope.launch {
            repository.setCategoryHidden(category.id, !category.isHidden)
        }
    }

    fun deleteCategory(category: CustomCategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category.id)
            _events.emit(UiEvent.ShowMessage("Removed category \"${category.name}\""))
        }
    }

    fun saveCustomField(
        existing: CustomInputFieldEntity?,
        label: String,
        fieldType: CustomFieldType,
        optionsCsv: String,
        isRequired: Boolean
    ) {
        val trimmed = label.trim()
        if (trimmed.isBlank()) {
            _events.tryEmit(UiEvent.ShowMessage("Field label cannot be empty"))
            return
        }
        val options = optionsCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        viewModelScope.launch {
            if (existing == null) {
                repository.addCustomField(trimmed, fieldType, options, isRequired)
                _events.emit(UiEvent.ShowMessage("Added custom field \"$trimmed\""))
            } else {
                repository.updateCustomField(
                    existing.copy(
                        label = trimmed,
                        fieldType = fieldType,
                        options = options,
                        isRequired = isRequired
                    )
                )
                _events.emit(UiEvent.ShowMessage("Updated field \"$trimmed\""))
            }
        }
    }

    fun toggleCustomFieldVisible(field: CustomInputFieldEntity) {
        viewModelScope.launch {
            repository.setCustomFieldVisible(field.id, !field.isVisible)
        }
    }

    fun deleteCustomField(field: CustomInputFieldEntity) {
        viewModelScope.launch {
            repository.deleteCustomField(field.id)
            _events.emit(UiEvent.ShowMessage("Removed field \"${field.label}\""))
        }
    }

    private data class CoreBundle(
        val prefs: UserPreferences,
        val expenses: List<ExpenseWithCategory>,
        val categories: List<CustomCategoryEntity>,
        val fields: List<CustomInputFieldEntity>
    )
}

object AppRoutes {
    const val DASHBOARD = "dashboard"
    const val ADD_EXPENSE = "add_expense"
    const val ANALYTICS = "analytics"
    const val CUSTOMIZE = "customize"
}
