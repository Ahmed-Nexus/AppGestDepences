package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.export.ExportFormat
import com.example.domain.DateTimeUtils
import com.example.domain.analytics.AnalyticsPeriodType
import com.example.domain.analytics.OptimizationTip
import com.example.domain.analytics.PeriodReportAnalytics
import com.example.domain.analytics.SummaryGroupBy
import com.example.domain.analytics.SummarySortColumn
import com.example.domain.analytics.SummaryTableRow
import com.example.domain.analytics.TipSeverity
import com.example.ui.AnalyticsViewMode
import com.example.ui.SpendPulseUiState
import com.example.ui.components.BarChartEntry
import com.example.ui.components.InteractiveBarChart
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.InteractiveTrendLineChart
import com.example.ui.components.NecessityRatioBar
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.SpendPulseMonoStyles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    state: SpendPulseUiState,
    onSelectPeriodType: (AnalyticsPeriodType) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onSetCustomRange: (Long, Long) -> Unit,
    onSelectViewMode: (AnalyticsViewMode) -> Unit,
    onSelectTableGroupBy: (SummaryGroupBy) -> Unit,
    onToggleTableSort: (SummarySortColumn) -> Unit,
    onShareExport: (ExportFormat) -> Unit,
    onSaveExportToDevice: (ExportFormat) -> Unit,
    modifier: Modifier = Modifier
) {
    val filter = state.analyticsFilter
    val report = state.periodReport ?: return
    val currency = state.preferences.currencySymbol

    var showRangePicker by remember { mutableStateOf(false) }
    var pendingExportFormat by remember { mutableStateOf<ExportFormat?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item(key = "analytics_header") {
                Column {
                    Text(
                        text = "Analytics & Reports",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Visual trends, sortable breakdowns & one-tap exports",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Period Selector (Week / Month / Range) + Date Stepper
            item(key = "period_selector") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AnalyticsPeriodType.entries.forEachIndexed { idx, type ->
                                SegmentedButton(
                                    selected = filter.periodType == type,
                                    onClick = {
                                        if (type == AnalyticsPeriodType.CUSTOM) {
                                            showRangePicker = true
                                        } else {
                                            onSelectPeriodType(type)
                                        }
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = AnalyticsPeriodType.entries.size
                                    ),
                                    modifier = Modifier.testTag("period_tab_${type.name.lowercase()}")
                                ) {
                                    Text(type.label)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onShiftPeriod(-1) },
                                modifier = Modifier.testTag("analytics_prev_period")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous period"
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (filter.periodType == AnalyticsPeriodType.CUSTOM) {
                                            showRangePicker = true
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                if (filter.periodType == AnalyticsPeriodType.CUSTOM) {
                                    Icon(
                                        imageVector = Icons.Rounded.DateRange,
                                        contentDescription = "Edit date range",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    text = report.periodLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = { onShiftPeriod(1) },
                                modifier = Modifier.testTag("analytics_next_period")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next period"
                                )
                            }
                        }
                    }
                }
            }

            // Exportable Reports Bar (CSV / JSON / PDF)
            item(key = "export_bar") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Export Report",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${report.transactionCount} records",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExportFormatButton(
                                label = "CSV",
                                icon = Icons.Rounded.Description,
                                enabled = !state.isExporting,
                                onClick = { pendingExportFormat = ExportFormat.CSV },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_csv_button")
                            )
                            ExportFormatButton(
                                label = "JSON",
                                icon = Icons.Rounded.Code,
                                enabled = !state.isExporting,
                                onClick = { pendingExportFormat = ExportFormat.JSON },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_json_button")
                            )
                            ExportFormatButton(
                                label = "PDF",
                                icon = Icons.Rounded.PictureAsPdf,
                                enabled = !state.isExporting,
                                onClick = { pendingExportFormat = ExportFormat.PDF },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_pdf_button")
                            )
                        }
                    }
                }
            }

            // KPI Summary Strip
            item(key = "report_kpis") {
                PeriodKpiSummaryRow(report = report, currencySymbol = currency)
            }

            // View Mode Toggle: Interactive Visual Dashboard vs Sortable Summary Table
            item(key = "view_mode_toggle") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AnalyticsViewMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = filter.viewMode == mode,
                            onClick = { onSelectViewMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = AnalyticsViewMode.entries.size
                            ),
                            icon = {
                                Icon(
                                    imageVector = if (mode == AnalyticsViewMode.VISUAL) Icons.Rounded.AutoGraph else Icons.Rounded.TableChart,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("view_mode_${mode.name.lowercase()}")
                        ) {
                            Text(mode.label)
                        }
                    }
                }
            }

            if (report.expenses.isEmpty()) {
                item(key = "empty_analytics") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No data in ${report.periodLabel}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Log expenses or switch to another week, month, or date range to view charts, optimization tips, and tables.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (filter.viewMode == AnalyticsViewMode.VISUAL) {
                // Automated Rule-Based Optimization Tips
                if (report.optimizationTips.isNotEmpty()) {
                    item(key = "tips_header") {
                        Text(
                            text = "Automated Optimization Tips",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(
                        items = report.optimizationTips,
                        key = { it.id }
                    ) { tip ->
                        OptimizationTipCard(tip = tip)
                    }
                }

                // Weekly / Period Bar Chart
                item(key = "period_bar_chart") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = when (report.periodType) {
                                    AnalyticsPeriodType.WEEK -> "Daily Breakdown"
                                    AnalyticsPeriodType.MONTH -> "Weekly Spend Across Month"
                                    AnalyticsPeriodType.CUSTOM -> "Period Distribution"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(10.dp))
                            val threshold = when (report.periodType) {
                                AnalyticsPeriodType.MONTH -> state.preferences.weeklyBudgetTarget
                                AnalyticsPeriodType.WEEK -> state.preferences.weeklyBudgetTarget / 7.0
                                AnalyticsPeriodType.CUSTOM -> null
                            }
                            InteractiveBarChart(
                                entries = report.trendBuckets.map {
                                    BarChartEntry(it.label, it.amount, it.count)
                                },
                                currencySymbol = currency,
                                thresholdValue = threshold,
                                thresholdLabel = threshold?.let {
                                    "Target ${DateTimeUtils.formatCompactCurrency(it, currency)}"
                                }
                            )
                        }
                    }
                }

                // Category Donut Chart
                item(key = "category_donut_chart") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Category Distribution",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(12.dp))
                            InteractiveDonutChart(
                                categories = report.categoryBreakdown,
                                currencySymbol = currency
                            )
                        }
                    }
                }

                // Trend Line Chart (when >= 2 buckets)
                if (report.trendBuckets.size >= 2) {
                    item(key = "trend_line_chart") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Spending Trajectory",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(10.dp))
                                InteractiveTrendLineChart(
                                    points = report.trendBuckets.map {
                                        BarChartEntry(it.label, it.amount, it.count)
                                    },
                                    currencySymbol = currency
                                )
                            }
                        }
                    }
                }

                // Essential vs Useful vs Impulse Card
                item(key = "necessity_analytics") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Essential vs. Useful vs. Impulse",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(12.dp))
                            NecessityRatioBar(
                                breakdown = report.necessityBreakdown,
                                currencySymbol = currency
                            )
                        }
                    }
                }
            } else {
                // Structured Sortable Summary Table View
                item(key = "summary_table_card") {
                    StructuredSummaryTableCard(
                        rows = state.summaryTableRows,
                        grandTotal = report.totalSpent,
                        totalItems = report.transactionCount,
                        groupBy = filter.tableGroupBy,
                        sortColumn = filter.tableSortColumn,
                        ascending = filter.tableAscending,
                        currencySymbol = currency,
                        onSelectGroupBy = onSelectTableGroupBy,
                        onToggleSort = onToggleTableSort
                    )
                }
            }
        }
    }

    // Material 3 DateRangePickerDialog for Custom Ranges
    if (showRangePicker) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = filter.customStartMillis,
            initialSelectedEndDateMillis = filter.customEndMillis
        )
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = pickerState.selectedStartDateMillis
                        val e = pickerState.selectedEndDateMillis ?: s
                        if (s != null && e != null) {
                            onSetCustomRange(s, e)
                        }
                        showRangePicker = false
                    }
                ) {
                    Text("Apply Range")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                modifier = Modifier.height(460.dp)
            )
        }
    }

    // Export Action Choice Dialog (Share via FileProvider OR Save via SAF CreateDocument)
    pendingExportFormat?.let { fmt ->
        AlertDialog(
            onDismissRequest = { pendingExportFormat = null },
            title = { Text("Export ${fmt.label} Report") },
            text = {
                Text(
                    "Choose how to export \"${report.periodLabel}\" (${report.transactionCount} expenses) as a ${fmt.label} file."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingExportFormat = null
                        onShareExport(fmt)
                    },
                    modifier = Modifier.testTag("export_confirm_share")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            pendingExportFormat = null
                            onSaveExportToDevice(fmt)
                        },
                        modifier = Modifier.testTag("export_confirm_save")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save File")
                    }
                    TextButton(onClick = { pendingExportFormat = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}

@Composable
private fun ExportFormatButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        modifier = modifier
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun PeriodKpiSummaryRow(
    report: PeriodReportAnalytics,
    currencySymbol: String
) {
    val financeColors = LocalFinanceColors.current
    val delta = report.deltaPercent
    val deltaColor = when {
        delta == null -> MaterialTheme.colorScheme.onSurfaceVariant
        delta > 0.0 -> financeColors.negative
        else -> financeColors.positive
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1.2f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Period Spend",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = DateTimeUtils.formatCurrency(report.totalSpent, currencySymbol),
                    style = SpendPulseMonoStyles.MediumFigure,
                    maxLines = 1
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Daily Avg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = DateTimeUtils.formatCompactCurrency(report.dailyAverage, currencySymbol),
                    style = SpendPulseMonoStyles.MediumFigure,
                    maxLines = 1
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(0.9f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Vs Prior",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when {
                        delta == null -> "—"
                        delta > 0 -> "+${delta.toInt()}%"
                        else -> "${delta.toInt()}%"
                    },
                    style = SpendPulseMonoStyles.MediumFigure,
                    color = deltaColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun OptimizationTipCard(tip: OptimizationTip) {
    val financeColors = LocalFinanceColors.current
    val (accent, icon) = when (tip.severity) {
        TipSeverity.ALERT -> financeColors.impulse to Icons.Rounded.WarningAmber
        TipSeverity.WARNING -> financeColors.useful to Icons.Rounded.WarningAmber
        TipSeverity.POSITIVE -> financeColors.essential to Icons.Rounded.CheckCircle
        TipSeverity.INFO -> MaterialTheme.colorScheme.primary to Icons.Rounded.Info
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tip.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = tip.impactLabel,
                            style = SpendPulseMonoStyles.SmallFigure,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tip.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StructuredSummaryTableCard(
    rows: List<SummaryTableRow>,
    grandTotal: Double,
    totalItems: Int,
    groupBy: SummaryGroupBy,
    sortColumn: SummarySortColumn,
    ascending: Boolean,
    currencySymbol: String,
    onSelectGroupBy: (SummaryGroupBy) -> Unit,
    onToggleSort: (SummarySortColumn) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Structured Summary Table",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(10.dp))

            // Group By Chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryGroupBy.entries.forEach { option ->
                    FilterChip(
                        selected = groupBy == option,
                        onClick = { onSelectGroupBy(option) },
                        label = { Text(option.label) },
                        modifier = Modifier.testTag("table_group_${option.name.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Sortable Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableSortHeaderCell(
                    label = groupBy.label,
                    active = sortColumn == SummarySortColumn.LABEL,
                    ascending = ascending,
                    alignEnd = false,
                    onClick = { onToggleSort(SummarySortColumn.LABEL) },
                    modifier = Modifier.weight(1.7f)
                )
                TableSortHeaderCell(
                    label = "Items",
                    active = sortColumn == SummarySortColumn.COUNT,
                    ascending = ascending,
                    alignEnd = true,
                    onClick = { onToggleSort(SummarySortColumn.COUNT) },
                    modifier = Modifier.weight(0.75f)
                )
                TableSortHeaderCell(
                    label = "Share",
                    active = sortColumn == SummarySortColumn.SHARE,
                    ascending = ascending,
                    alignEnd = true,
                    onClick = { onToggleSort(SummarySortColumn.SHARE) },
                    modifier = Modifier.weight(0.85f)
                )
                TableSortHeaderCell(
                    label = "Total",
                    active = sortColumn == SummarySortColumn.AMOUNT,
                    ascending = ascending,
                    alignEnd = true,
                    onClick = { onToggleSort(SummarySortColumn.AMOUNT) },
                    modifier = Modifier.weight(1.2f)
                )
            }

            Spacer(Modifier.height(6.dp))

            rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1.7f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(row.accentColorHex))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = row.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = row.count.toString(),
                        style = SpendPulseMonoStyles.SmallFigure,
                        textAlign = TextAlign.End,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.75f)
                    )
                    Text(
                        text = "${row.sharePercent.toInt()}%",
                        style = SpendPulseMonoStyles.SmallFigure,
                        textAlign = TextAlign.End,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(0.85f)
                    )
                    Text(
                        text = DateTimeUtils.formatCurrency(row.totalAmount, currencySymbol),
                        style = SpendPulseMonoStyles.SmallFigure,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.2f)
                    )
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 6.dp),
                thickness = 1.5.dp,
                color = MaterialTheme.colorScheme.outline
            )

            // Grand Total Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Grand Total",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1.7f)
                )
                Text(
                    text = totalItems.toString(),
                    style = SpendPulseMonoStyles.SmallFigure,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.75f)
                )
                Text(
                    text = "100%",
                    style = SpendPulseMonoStyles.SmallFigure,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.85f)
                )
                Text(
                    text = DateTimeUtils.formatCurrency(grandTotal, currencySymbol),
                    style = SpendPulseMonoStyles.SmallFigure,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }
}

@Composable
private fun TableSortHeaderCell(
    label: String,
    active: Boolean,
    ascending: Boolean,
    alignEnd: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(vertical = 2.dp),
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (active) {
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = if (ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
