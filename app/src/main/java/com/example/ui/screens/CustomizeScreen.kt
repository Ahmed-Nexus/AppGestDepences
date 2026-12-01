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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomCategoryEntity
import com.example.data.local.CustomFieldType
import com.example.data.local.CustomInputFieldEntity
import com.example.data.local.ThemeMode
import com.example.domain.DateTimeUtils
import com.example.ui.SpendPulseUiState
import com.example.ui.components.WeeklyBudgetDialog
import com.example.ui.icons.CategoryIconCatalog
import com.example.ui.theme.SpendPulseMonoStyles

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeScreen(
    state: SpendPulseUiState,
    onUpdateBudget: (Double) -> Unit,
    onSelectCurrency: (String) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onUpdateQuickAmounts: (String) -> Unit,
    onUpdatePaymentMethods: (String) -> Unit,
    onSaveCategory: (CustomCategoryEntity?, String, String, Long) -> Unit,
    onToggleCategoryHidden: (CustomCategoryEntity) -> Unit,
    onDeleteCategory: (CustomCategoryEntity) -> Unit,
    onSaveCustomField: (CustomInputFieldEntity?, String, CustomFieldType, String, Boolean) -> Unit,
    onToggleFieldVisible: (CustomInputFieldEntity) -> Unit,
    onDeleteField: (CustomInputFieldEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showQuickChipsDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CustomCategoryEntity?>(null) }
    var showCategoryEditor by remember { mutableStateOf(false) }
    var editingField by remember { mutableStateOf<CustomInputFieldEntity?>(null) }
    var showFieldEditor by remember { mutableStateOf(false) }

    val currencies = listOf("$", "€", "£", "¥", "MAD", "CAD", "AUD")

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
            item(key = "customize_header") {
                Column {
                    Text(
                        text = "Customize Ledger",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Configure categories, custom input fields, budgets & quick chips",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Budget, Currency & Theme Card
            item(key = "budget_and_theme") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showBudgetDialog = true }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Weekly Budget Target", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Powers dashboard gauge & pacing tips",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = DateTimeUtils.formatCurrency(prefs.weeklyBudgetTarget, prefs.currencySymbol),
                                style = SpendPulseMonoStyles.MediumFigure,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Currency Symbol", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                currencies.forEach { sym ->
                                    FilterChip(
                                        selected = prefs.currencySymbol == sym,
                                        onClick = { onSelectCurrency(sym) },
                                        label = { Text(sym) }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Appearance", style = MaterialTheme.typography.titleSmall)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                ThemeMode.entries.forEachIndexed { idx, mode ->
                                    SegmentedButton(
                                        selected = prefs.themeMode == mode,
                                        onClick = { onSelectTheme(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = ThemeMode.entries.size
                                        )
                                    ) {
                                        Text(mode.displayName)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showQuickChipsDialog = true }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Quick-Select Chips & Payment Methods", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${prefs.quickAmounts.joinToString(", ") { DateTimeUtils.formatCompactCurrency(it, prefs.currencySymbol) }}  ·  ${prefs.paymentMethods.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit quick chips",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Dynamic Custom Input Fields Section
            item(key = "fields_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Dynamic Input Fields", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Add, edit, or hide fields in the Add Expense form",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = {
                            editingField = null
                            showFieldEditor = true
                        },
                        modifier = Modifier.testTag("add_custom_field_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Field")
                    }
                }
            }

            items(
                items = state.allCustomFields,
                key = { "field_${it.id}" }
            ) { field ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (field.isVisible) 1f else 0.58f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = field.label,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (field.isRequired) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Required",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            val detail = buildString {
                                append(field.fieldType.displayName)
                                if (field.options.isNotEmpty()) {
                                    append(" · ")
                                    append(field.options.joinToString(", "))
                                }
                            }
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = field.isVisible,
                            onCheckedChange = { onToggleFieldVisible(field) },
                            modifier = Modifier.testTag("toggle_field_${field.fieldKey}")
                        )
                        IconButton(
                            onClick = {
                                editingField = field
                                showFieldEditor = true
                            }
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit ${field.label}", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteField(field) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete ${field.label}",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Custom Categories Section
            item(key = "categories_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Custom Categories", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Hide unused categories without losing past records",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = {
                            editingCategory = null
                            showCategoryEditor = true
                        },
                        modifier = Modifier.testTag("add_category_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            items(
                items = state.allCategories,
                key = { "cat_${it.id}" }
            ) { cat ->
                val catColor = Color(cat.colorHex)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (cat.isHidden) 0.55f else 1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(catColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIconCatalog.resolve(cat.iconKey),
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (cat.isHidden) "Hidden from quick entry" else "Visible in quick entry",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onToggleCategoryHidden(cat) }) {
                            Icon(
                                imageVector = if (cat.isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (cat.isHidden) "Show category" else "Hide category",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                editingCategory = cat
                                showCategoryEditor = true
                            }
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit ${cat.name}", modifier = Modifier.size(18.dp))
                        }
                        if (!cat.isDefault) {
                            IconButton(onClick = { onDeleteCategory(cat) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${cat.name}",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        WeeklyBudgetDialog(
            currentBudget = prefs.weeklyBudgetTarget,
            currencySymbol = prefs.currencySymbol,
            onDismiss = { showBudgetDialog = false },
            onConfirm = onUpdateBudget
        )
    }

    if (showQuickChipsDialog) {
        QuickChipsEditorDialog(
            currentAmounts = prefs.quickAmounts,
            currentPayments = prefs.paymentMethods,
            onDismiss = { showQuickChipsDialog = false },
            onSave = { amtCsv, payCsv ->
                onUpdateQuickAmounts(amtCsv)
                onUpdatePaymentMethods(payCsv)
                showQuickChipsDialog = false
            }
        )
    }

    if (showCategoryEditor) {
        CategoryEditorDialog(
            existing = editingCategory,
            onDismiss = { showCategoryEditor = false },
            onSave = { name, iconKey, colorHex ->
                onSaveCategory(editingCategory, name, iconKey, colorHex)
                showCategoryEditor = false
            }
        )
    }

    if (showFieldEditor) {
        CustomFieldEditorDialog(
            existing = editingField,
            onDismiss = { showFieldEditor = false },
            onSave = { label, type, optionsCsv, required ->
                onSaveCustomField(editingField, label, type, optionsCsv, required)
                showFieldEditor = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorDialog(
    existing: CustomCategoryEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, Long) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "groceries") }
    var colorHex by remember(existing) { mutableLongStateOf(existing?.colorHex ?: CategoryIconCatalog.colorSwatches.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )

                Text("Color", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIconCatalog.colorSwatches.forEach { swatch ->
                        val selected = swatch == colorHex
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .clickable { colorHex = swatch },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }

                Text("Icon", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CategoryIconCatalog.allIcons.forEach { option ->
                        val selected = option.key == iconKey
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(colorHex).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(1.5.dp, Color(colorHex)) else null,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { iconKey = option.key }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = option.label,
                                    tint = if (selected) Color(colorHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, iconKey, colorHex) },
                modifier = Modifier.testTag("save_category_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomFieldEditorDialog(
    existing: CustomInputFieldEntity?,
    onDismiss: () -> Unit,
    onSave: (String, CustomFieldType, String, Boolean) -> Unit
) {
    var label by remember(existing) { mutableStateOf(existing?.label.orEmpty()) }
    var fieldType by remember(existing) { mutableStateOf(existing?.fieldType ?: CustomFieldType.TEXT) }
    var optionsCsv by remember(existing) { mutableStateOf(existing?.options?.joinToString(", ").orEmpty()) }
    var isRequired by remember(existing) { mutableStateOf(existing?.isRequired ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Custom Field" else "Edit Custom Field") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Field label (e.g. Merchant, Project)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_field_label_input")
                )

                Text("Input Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomFieldType.entries.forEach { type ->
                        FilterChip(
                            selected = fieldType == type,
                            onClick = { fieldType = type },
                            label = { Text(type.displayName) }
                        )
                    }
                }

                if (fieldType == CustomFieldType.CHOICE) {
                    OutlinedTextField(
                        value = optionsCsv,
                        onValueChange = { optionsCsv = it },
                        label = { Text("Choice options (comma separated)") },
                        placeholder = { Text("Calm, Rushed, Planned, Treat") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isRequired = !isRequired }
                ) {
                    Checkbox(
                        checked = isRequired,
                        onCheckedChange = { isRequired = it }
                    )
                    Text("Mark field as required when logging")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(label, fieldType, optionsCsv, isRequired) },
                modifier = Modifier.testTag("save_custom_field_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun QuickChipsEditorDialog(
    currentAmounts: List<Double>,
    currentPayments: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var amountsText by remember {
        mutableStateOf(
            currentAmounts.joinToString(", ") {
                if (it % 1.0 == 0.0) it.toLong().toString() else String.format("%.2f", it)
            }
        )
    }
    var paymentsText by remember { mutableStateOf(currentPayments.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick-Select Presets") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountsText,
                    onValueChange = { amountsText = it },
                    label = { Text("Quick amounts (comma separated)") },
                    placeholder = { Text("5, 12, 25, 50, 100") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = paymentsText,
                    onValueChange = { paymentsText = it },
                    label = { Text("Payment methods (comma separated)") },
                    placeholder = { Text("Card, Cash, Mobile Pay, Transfer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(amountsText, paymentsText) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
