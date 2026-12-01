package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomFieldType
import com.example.data.local.CustomInputFieldEntity
import com.example.data.local.NecessityLevel
import com.example.domain.DateTimeUtils
import com.example.ui.ExpenseFormState
import com.example.ui.SpendPulseUiState
import com.example.ui.components.necessityColor
import com.example.ui.icons.CategoryIconCatalog
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.SpendPulseMonoStyles
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddExpenseScreen(
    state: SpendPulseUiState,
    form: ExpenseFormState,
    onAmountChange: (String) -> Unit,
    onQuickAmountClick: (Double) -> Unit,
    onSelectCategory: (Long) -> Unit,
    onSelectNecessity: (NecessityLevel) -> Unit,
    onSelectPaymentMethod: (String) -> Unit,
    onDateChange: (Long) -> Unit,
    onNotesChange: (String) -> Unit,
    onTagsChange: (String) -> Unit,
    onCustomFieldChange: (String, String) -> Unit,
    onOpenCustomize: () -> Unit,
    onCancelEdit: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = state.preferences.currencySymbol
    val visibleCategories = state.visibleCategories
    val visibleFields = state.visibleCustomFields
    var showDatePicker by remember { mutableStateOf(false) }

    // Ensure a valid default category is preselected once Room loads defaults
    LaunchedEffect(visibleCategories, form.selectedCategoryId) {
        if (form.selectedCategoryId == null && visibleCategories.isNotEmpty()) {
            onSelectCategory(visibleCategories.first().id)
        }
    }

    val enteredAmount = form.amountInput.toDoubleOrNull() ?: 0.0
    val currentWeekSpent = state.weeklyAnalytics?.totalSpent ?: 0.0
    val projectedRemaining = state.preferences.weeklyBudgetTarget - (currentWeekSpent + enteredAmount)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item(key = "add_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (form.editingId != 0L) "Edit Expense" else "Fast Expense Log",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Tap amount, category, and save in seconds",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (form.editingId != 0L) {
                        TextButton(onClick = onCancelEdit) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cancel Edit")
                        }
                    } else {
                        TextButton(onClick = onOpenCustomize) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Fields")
                        }
                    }
                }
            }

            // Hero Amount Input Card + Quick Select Chips + Live Budget Feedback
            item(key = "amount_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "AMOUNT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = currency,
                                style = SpendPulseMonoStyles.HeroAmount,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            BasicTextField(
                                value = form.amountInput,
                                onValueChange = onAmountChange,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = SpendPulseMonoStyles.HeroAmount.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("expense_amount_input"),
                                decorationBox = { inner ->
                                    if (form.amountInput.isEmpty()) {
                                        Text(
                                            text = "0.00",
                                            style = SpendPulseMonoStyles.HeroAmount,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        )
                                    }
                                    inner()
                                }
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Customizable Quick-Select Amount Chips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.preferences.quickAmounts) { amt ->
                                val label = DateTimeUtils.formatCompactCurrency(amt, currency)
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onQuickAmountClick(amt) }
                                        .testTag("quick_amount_${amt.toInt()}")
                                ) {
                                    Text(
                                        text = label,
                                        style = SpendPulseMonoStyles.SmallFigure,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Live Remaining Weekly Budget Pill
                        val isOver = projectedRemaining < 0.0
                        val badgeAccent = if (isOver) LocalFinanceColors.current.negative else LocalFinanceColors.current.positive
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = badgeAccent.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isOver) "Projected over weekly budget" else "Weekly budget after entry",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeAccent
                                )
                                Text(
                                    text = DateTimeUtils.formatCurrency(abs(projectedRemaining), currency),
                                    style = SpendPulseMonoStyles.SmallFigure,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeAccent
                                )
                            }
                        }
                    }
                }
            }

            // Category Picker
            item(key = "category_picker") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleCategories.forEach { cat ->
                            val selected = cat.id == form.selectedCategoryId
                            val catColor = Color(cat.colorHex)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) catColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.8.dp else 1.dp,
                                    color = if (selected) catColor else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectCategory(cat.id) }
                                    .testTag("category_chip_${cat.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(catColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = CategoryIconCatalog.resolve(cat.iconKey),
                                            contentDescription = null,
                                            tint = catColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) catColor else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Necessity Level 3-Segment Selector
            item(key = "necessity_selector") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Necessity Level",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NecessityLevel.entries.forEach { level ->
                            val selected = form.necessityLevel == level
                            val accent = necessityColor(level)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) accent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.8.dp else 1.dp,
                                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectNecessity(level) }
                                    .testTag("necessity_${level.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = level.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = level.shortHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Payment Method + Date Row
            item(key = "payment_and_date") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Payment & Date",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showDatePicker = true }
                                    .testTag("expense_date_picker_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarToday,
                                        contentDescription = "Choose date",
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = DateTimeUtils.formatShortDate(form.timestamp),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.preferences.paymentMethods.forEach { method ->
                                val selected = form.paymentMethod == method
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectPaymentMethod(method) },
                                    label = { Text(method) }
                                )
                            }
                        }
                    }
                }
            }

            // Dynamic Custom Input Fields (loaded live from Room CustomInputFieldEntity)
            if (visibleFields.isNotEmpty()) {
                item(key = "dynamic_fields") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Custom Fields",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${visibleFields.size} active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            visibleFields.forEach { field ->
                                DynamicCustomFieldInput(
                                    field = field,
                                    currentValue = form.customFieldValues[field.fieldKey].orEmpty(),
                                    onValueChange = { onCustomFieldChange(field.fieldKey, it) }
                                )
                            }
                        }
                    }
                }
            }

            // Notes & Tags
            item(key = "notes_and_tags") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = form.notes,
                            onValueChange = onNotesChange,
                            label = { Text("Notes (optional)") },
                            placeholder = { Text("Coffee with team, weekly restock...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_notes_input"),
                            maxLines = 2
                        )
                        OutlinedTextField(
                            value = form.tagsInput,
                            onValueChange = onTagsChange,
                            label = { Text("Custom Tags (comma separated)") },
                            placeholder = { Text("work, travel, deductible") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_tags_input")
                        )
                    }
                }
            }

            // Validation Error Banner
            if (form.validationError != null) {
                item(key = "validation_error") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = form.validationError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Submit CTA
            item(key = "submit_cta") {
                Button(
                    onClick = onSubmit,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("save_expense_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (form.editingId != 0L) "Update Expense" else "Save Expense",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = form.timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onDateChange(it) }
                        showDatePicker = false
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DynamicCustomFieldInput(
    field: CustomInputFieldEntity,
    currentValue: String,
    onValueChange: (String) -> Unit
) {
    val labelText = if (field.isRequired) "${field.label} *" else field.label
    when (field.fieldType) {
        CustomFieldType.TEXT -> {
            OutlinedTextField(
                value = currentValue,
                onValueChange = onValueChange,
                label = { Text(labelText) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_field_${field.fieldKey}")
            )
        }

        CustomFieldType.NUMBER -> {
            OutlinedTextField(
                value = currentValue,
                onValueChange = { raw ->
                    val cleaned = raw.filter { it.isDigit() || it == '.' || it == '-' }
                    onValueChange(cleaned)
                },
                label = { Text(labelText) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_field_${field.fieldKey}")
            )
        }

        CustomFieldType.BOOLEAN -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(
                    checked = currentValue == "true",
                    onCheckedChange = { checked -> onValueChange(if (checked) "true" else "") },
                    modifier = Modifier.testTag("custom_field_${field.fieldKey}")
                )
            }
        }

        CustomFieldType.CHOICE -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    field.options.forEach { option ->
                        val selected = currentValue == option
                        FilterChip(
                            selected = selected,
                            onClick = { onValueChange(if (selected) "" else option) },
                            label = { Text(option) }
                        )
                    }
                }
            }
        }
    }
}
