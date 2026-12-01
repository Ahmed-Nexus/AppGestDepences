package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ExpenseWithCategory
import com.example.domain.DateTimeUtils
import com.example.domain.analytics.WeeklyAnalytics
import com.example.ui.SpendPulseUiState
import com.example.ui.components.BarChartEntry
import com.example.ui.components.ExpenseListCard
import com.example.ui.components.InteractiveBarChart
import com.example.ui.components.NecessityRatioBar
import com.example.ui.components.WeeklyBudgetDialog
import com.example.ui.icons.CategoryIconCatalog
import com.example.ui.theme.HeroPineEnd
import com.example.ui.theme.HeroPineMid
import com.example.ui.theme.HeroPineStart
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.SpendPulseMonoStyles
import kotlin.math.abs

@Composable
fun DashboardScreen(
    state: SpendPulseUiState,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onResetCurrentWeek: () -> Unit,
    onUpdateBudget: (Double) -> Unit,
    onQuickAddClick: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onEditExpense: (ExpenseWithCategory) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val weekly = state.weeklyAnalytics ?: return
    val currency = state.preferences.currencySymbol
    val isCurrentWeek = state.dashboardWeek == DateTimeUtils.currentIsoWeek()
    var showBudgetDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Brand & Week Selector Bar
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "100% Offline Financial Ledger",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = onPreviousWeek,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("dashboard_prev_week")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous week"
                                )
                            }
                            Text(
                                text = "W${weekly.weekKey.weekOfYear}",
                                style = SpendPulseMonoStyles.SmallFigure,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { if (!isCurrentWeek) onResetCurrentWeek() }
                                    .padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = onNextWeek,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("dashboard_next_week")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next week"
                                )
                            }
                        }
                    }
                }
            }

            // Hero Weekly Budget Card
            item(key = "hero_budget") {
                WeeklyBudgetHeroCard(
                    weekly = weekly,
                    currencySymbol = currency,
                    isCurrentWeek = isCurrentWeek,
                    onEditBudget = { showBudgetDialog = true },
                    onResetWeek = onResetCurrentWeek
                )
            }

            // 3 KPI Summary Tiles
            item(key = "kpi_row") {
                WeeklyKpiRow(
                    weekly = weekly,
                    currencySymbol = currency,
                    onOpenAnalytics = onOpenAnalytics
                )
            }

            // 7-Day Interactive Spend Bar Chart
            item(key = "daily_chart") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daily Spend Rhythm",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap bars to inspect",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        val dailyLimit = weekly.weeklyBudget / 7.0
                        InteractiveBarChart(
                            entries = weekly.dailyPoints.map {
                                BarChartEntry(label = it.label, value = it.amount, count = it.count)
                            },
                            currencySymbol = currency,
                            thresholdValue = dailyLimit,
                            thresholdLabel = "Target ${DateTimeUtils.formatCompactCurrency(dailyLimit, currency)}/d"
                        )
                    }
                }
            }

            // Essential vs Useful vs Impulse Split (when expenses exist)
            if (weekly.expenses.isNotEmpty()) {
                item(key = "necessity_split") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Spending Quality",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                TextButton(onClick = onOpenAnalytics) {
                                    Text("Optimization Tips")
                                }
                            }
                            NecessityRatioBar(
                                breakdown = weekly.necessityBreakdown,
                                currencySymbol = currency
                            )
                        }
                    }
                }
            }

            // Recent Expenses Section Header
            item(key = "expenses_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (weekly.expenses.isNotEmpty()) {
                            "Week ${weekly.weekKey.weekOfYear} Expenses (${weekly.expenses.size})"
                        } else {
                            stringResource(R.string.recent_expenses_title)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (weekly.expenses.isNotEmpty()) {
                        TextButton(onClick = onOpenAnalytics) {
                            Icon(
                                imageVector = Icons.Rounded.Insights,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Reports")
                        }
                    }
                }
            }

            if (weekly.expenses.isEmpty()) {
                item(key = "empty_state") {
                    EmptyLedgerCard(
                        hasAnyHistory = state.allExpenses.isNotEmpty(),
                        weekLabel = weekly.weekLabel,
                        onLogFirstExpense = onQuickAddClick
                    )
                }
            } else {
                items(
                    items = weekly.expenses,
                    key = { it.expense.id }
                ) { item ->
                    ExpenseListCard(
                        item = item,
                        currencySymbol = currency,
                        onEdit = { onEditExpense(item) },
                        onDelete = { onDeleteExpense(item.expense.id) }
                    )
                }
            }
        }
    }

    if (showBudgetDialog) {
        WeeklyBudgetDialog(
            currentBudget = state.preferences.weeklyBudgetTarget,
            currencySymbol = currency,
            onDismiss = { showBudgetDialog = false },
            onConfirm = onUpdateBudget
        )
    }
}

@Composable
private fun WeeklyBudgetHeroCard(
    weekly: WeeklyAnalytics,
    currencySymbol: String,
    isCurrentWeek: Boolean,
    onEditBudget: () -> Unit,
    onResetWeek: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = weekly.budgetUsageFraction.coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "budget_progress"
    )
    val barFillColor = when {
        weekly.isOverBudget -> Color(0xFFFB7185)
        weekly.budgetUsageFraction >= 0.85f -> Color(0xFFFBBF24)
        else -> Color(0xFF6EE7B7)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(HeroPineStart, HeroPineMid, HeroPineEnd)
                )
            )
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = weekly.weekLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFB8E6D3)
                    )
                    if (!isCurrentWeek) {
                        Text(
                            text = "Tap to return to current week",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF86EFAC),
                            modifier = Modifier.clickable { onResetWeek() }
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onEditBudget() }
                        .testTag("edit_weekly_budget_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit weekly budget",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Target ${DateTimeUtils.formatCompactCurrency(weekly.weeklyBudget, currencySymbol)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = DateTimeUtils.formatCurrency(weekly.totalSpent, currencySymbol),
                style = SpendPulseMonoStyles.HeroAmount,
                color = Color.White
            )

            Spacer(Modifier.height(6.dp))

            val statusText = if (weekly.isOverBudget) {
                "${DateTimeUtils.formatCurrency(abs(weekly.remainingBudget), currencySymbol)} over weekly target"
            } else {
                "${DateTimeUtils.formatCurrency(weekly.remainingBudget, currencySymbol)} remaining this week"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (weekly.isOverBudget) Color(0xFFFECDD3) else Color(0xFFD1FAE5),
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(16.dp))

            // Crisp progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(barFillColor)
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${(weekly.budgetUsageFraction * 100f).toInt()}% of weekly ceiling",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFC8EBD9)
                )
                Text(
                    text = "${weekly.expenses.size} entries",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFC8EBD9)
                )
            }
        }
    }
}

@Composable
private fun WeeklyKpiRow(
    weekly: WeeklyAnalytics,
    currencySymbol: String,
    onOpenAnalytics: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Daily Avg
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = stringResource(R.string.daily_average_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = DateTimeUtils.formatCompactCurrency(weekly.dailyAverage, currencySymbol),
                    style = SpendPulseMonoStyles.MediumFigure,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "per day",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Vs Last Week
        val deltaPct = weekly.deltaPercent
        val deltaUp = (deltaPct ?: 0.0) > 0.0
        val deltaColor = when {
            deltaPct == null -> MaterialTheme.colorScheme.onSurfaceVariant
            deltaUp -> financeColors.negative
            else -> financeColors.positive
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .clickable { onOpenAnalytics() }
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = stringResource(R.string.vs_last_week_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (deltaPct != null) {
                        Icon(
                            imageVector = if (deltaUp) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                            contentDescription = null,
                            tint = deltaColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    Text(
                        text = when {
                            deltaPct == null -> "—"
                            deltaPct > 0 -> "+${deltaPct.toInt()}%"
                            else -> "${deltaPct.toInt()}%"
                        },
                        style = SpendPulseMonoStyles.MediumFigure,
                        color = deltaColor,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (weekly.previousWeekTotal > 0.0) {
                        "prev ${DateTimeUtils.formatCompactCurrency(weekly.previousWeekTotal, currencySymbol)}"
                    } else {
                        "no prior wk"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Top Category
        val topCat = weekly.topCategory
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .clickable { onOpenAnalytics() }
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = stringResource(R.string.top_category_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (topCat != null) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(topCat.colorHex).copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIconCatalog.resolve(topCat.iconKey),
                                contentDescription = null,
                                tint = Color(topCat.colorHex),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = topCat?.name ?: "None",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = topCat?.let { "${it.sharePercent.toInt()}% share" } ?: "0% share",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyLedgerCard(
    hasAnyHistory: Boolean,
    weekLabel: String,
    onLogFirstExpense: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_ledger_1796154325449),
                contentDescription = "Empty financial ledger illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (hasAnyHistory) "No expenses in $weekLabel" else stringResource(R.string.empty_ledger_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (hasAnyHistory) {
                    "Zero spending logged for this week. Tap below to record an entry."
                } else {
                    stringResource(R.string.empty_ledger_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onLogFirstExpense,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("empty_log_first_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (hasAnyHistory) "Log Expense" else stringResource(R.string.log_first_expense_cta)
                )
            }
        }
    }
}
