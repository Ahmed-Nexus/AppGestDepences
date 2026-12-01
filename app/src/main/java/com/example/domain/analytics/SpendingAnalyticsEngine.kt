package com.example.domain.analytics

import com.example.data.local.ExpenseWithCategory
import com.example.data.local.NecessityLevel
import com.example.domain.DateTimeUtils
import com.example.domain.IsoWeekKey
import com.example.domain.YearMonthKey
import kotlin.math.abs

enum class AnalyticsPeriodType(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    CUSTOM("Range")
}

enum class SummaryGroupBy(val label: String) {
    CATEGORY("Category"),
    WEEK("Week"),
    NECESSITY("Necessity")
}

enum class SummarySortColumn(val label: String) {
    LABEL("Group"),
    AMOUNT("Total"),
    COUNT("Items"),
    SHARE("Share")
}

enum class TipSeverity {
    POSITIVE,
    INFO,
    WARNING,
    ALERT
}

data class CategoryBreakdown(
    val categoryId: Long?,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val amount: Double,
    val sharePercent: Double,
    val count: Int,
    val previousAmount: Double = 0.0,
    val growthPercent: Double? = null
)

data class DailyPoint(
    val dayOfWeek: Int,
    val label: String,
    val amount: Double,
    val count: Int
)

data class TrendBucketPoint(
    val key: String,
    val label: String,
    val amount: Double,
    val count: Int,
    val essentialAmount: Double,
    val usefulAmount: Double,
    val impulseAmount: Double
)

data class NecessityBreakdown(
    val essentialAmount: Double,
    val usefulAmount: Double,
    val impulseAmount: Double,
    val essentialPercent: Double,
    val usefulPercent: Double,
    val impulsePercent: Double,
    val essentialCount: Int,
    val usefulCount: Int,
    val impulseCount: Int
) {
    val total: Double get() = essentialAmount + usefulAmount + impulseAmount
}

data class OptimizationTip(
    val id: String,
    val title: String,
    val message: String,
    val impactLabel: String,
    val severity: TipSeverity
)

data class SummaryTableRow(
    val id: String,
    val label: String,
    val accentColorHex: Long,
    val totalAmount: Double,
    val count: Int,
    val sharePercent: Double,
    val averagePerItem: Double
)

data class WeeklyAnalytics(
    val weekKey: IsoWeekKey,
    val weekLabel: String,
    val totalSpent: Double,
    val weeklyBudget: Double,
    val remainingBudget: Double,
    val budgetUsageFraction: Float,
    val isOverBudget: Boolean,
    val dailyAverage: Double,
    val previousWeekTotal: Double,
    val deltaAmount: Double,
    val deltaPercent: Double?,
    val topCategory: CategoryBreakdown?,
    val dailyPoints: List<DailyPoint>,
    val categoryBreakdown: List<CategoryBreakdown>,
    val necessityBreakdown: NecessityBreakdown,
    val expenses: List<ExpenseWithCategory>
)

data class PeriodReportAnalytics(
    val periodType: AnalyticsPeriodType,
    val periodLabel: String,
    val startMillis: Long,
    val endMillis: Long,
    val totalSpent: Double,
    val previousPeriodTotal: Double,
    val deltaAmount: Double,
    val deltaPercent: Double?,
    val dailyAverage: Double,
    val transactionCount: Int,
    val topCategory: CategoryBreakdown?,
    val categoryBreakdown: List<CategoryBreakdown>,
    val trendBuckets: List<TrendBucketPoint>,
    val necessityBreakdown: NecessityBreakdown,
    val optimizationTips: List<OptimizationTip>,
    val expenses: List<ExpenseWithCategory>
)

object SpendingAnalyticsEngine {

    fun computeWeeklyAnalytics(
        allExpenses: List<ExpenseWithCategory>,
        weekKey: IsoWeekKey,
        weeklyBudget: Double
    ): WeeklyAnalytics {
        val currentWeekExpenses = allExpenses.filter {
            it.expense.isoWeekYear == weekKey.isoWeekYear &&
                it.expense.weekOfYear == weekKey.weekOfYear
        }
        val prevWeek = DateTimeUtils.shiftIsoWeek(weekKey, -1)
        val prevWeekExpenses = allExpenses.filter {
            it.expense.isoWeekYear == prevWeek.isoWeekYear &&
                it.expense.weekOfYear == prevWeek.weekOfYear
        }

        val totalSpent = currentWeekExpenses.sumOf { it.expense.amount }
        val prevTotal = prevWeekExpenses.sumOf { it.expense.amount }
        val deltaAmount = totalSpent - prevTotal
        val deltaPercent = if (prevTotal > 0.0) ((deltaAmount / prevTotal) * 100.0) else null
        val elapsedDays = DateTimeUtils.elapsedDaysInWeek(weekKey)
        val dailyAverage = if (elapsedDays > 0) totalSpent / elapsedDays else 0.0
        val remaining = weeklyBudget - totalSpent
        val usageFraction = if (weeklyBudget > 0.0) (totalSpent / weeklyBudget).toFloat() else 0f

        val dailyPoints = (1..7).map { dow ->
            val dayItems = currentWeekExpenses.filter { it.expense.dayOfWeek == dow }
            DailyPoint(
                dayOfWeek = dow,
                label = DateTimeUtils.dayOfWeekShort(dow),
                amount = dayItems.sumOf { it.expense.amount },
                count = dayItems.size
            )
        }

        val categories = buildCategoryBreakdown(currentWeekExpenses, prevWeekExpenses)
        val necessity = buildNecessityBreakdown(currentWeekExpenses)

        return WeeklyAnalytics(
            weekKey = weekKey,
            weekLabel = DateTimeUtils.formatWeekLabel(weekKey),
            totalSpent = totalSpent,
            weeklyBudget = weeklyBudget,
            remainingBudget = remaining,
            budgetUsageFraction = usageFraction,
            isOverBudget = totalSpent > weeklyBudget,
            dailyAverage = dailyAverage,
            previousWeekTotal = prevTotal,
            deltaAmount = deltaAmount,
            deltaPercent = deltaPercent,
            topCategory = categories.firstOrNull(),
            dailyPoints = dailyPoints,
            categoryBreakdown = categories,
            necessityBreakdown = necessity,
            expenses = currentWeekExpenses
        )
    }

    fun computePeriodReport(
        allExpenses: List<ExpenseWithCategory>,
        periodType: AnalyticsPeriodType,
        selectedWeek: IsoWeekKey,
        selectedMonth: YearMonthKey,
        customStartMillis: Long,
        customEndMillis: Long,
        weeklyBudget: Double,
        currencySymbol: String
    ): PeriodReportAnalytics {
        val currentRange: Pair<Long, Long>
        val previousRange: Pair<Long, Long>
        val periodLabel: String
        val currentExpenses: List<ExpenseWithCategory>
        val previousExpenses: List<ExpenseWithCategory>
        val trendBuckets: List<TrendBucketPoint>

        when (periodType) {
            AnalyticsPeriodType.WEEK -> {
                val range = DateTimeUtils.weekDateRange(selectedWeek)
                val prevWeek = DateTimeUtils.shiftIsoWeek(selectedWeek, -1)
                val prevRange = DateTimeUtils.weekDateRange(prevWeek)
                currentRange = range.startMillis to range.endMillis
                previousRange = prevRange.startMillis to prevRange.endMillis
                periodLabel = DateTimeUtils.formatWeekLabel(selectedWeek)
                currentExpenses = allExpenses.filter {
                    it.expense.isoWeekYear == selectedWeek.isoWeekYear &&
                        it.expense.weekOfYear == selectedWeek.weekOfYear
                }
                previousExpenses = allExpenses.filter {
                    it.expense.isoWeekYear == prevWeek.isoWeekYear &&
                        it.expense.weekOfYear == prevWeek.weekOfYear
                }
                trendBuckets = (1..7).map { dow ->
                    val items = currentExpenses.filter { it.expense.dayOfWeek == dow }
                    bucketFromItems(
                        key = "D$dow",
                        label = DateTimeUtils.dayOfWeekShort(dow),
                        items = items
                    )
                }
            }

            AnalyticsPeriodType.MONTH -> {
                val range = DateTimeUtils.monthDateRange(selectedMonth)
                val prevMonth = DateTimeUtils.shiftYearMonth(selectedMonth, -1)
                val prevRange = DateTimeUtils.monthDateRange(prevMonth)
                currentRange = range.startMillis to range.endMillis
                previousRange = prevRange.startMillis to prevRange.endMillis
                periodLabel = DateTimeUtils.formatMonthLabel(selectedMonth)
                currentExpenses = allExpenses.filter {
                    it.expense.year == selectedMonth.year && it.expense.month == selectedMonth.month
                }
                previousExpenses = allExpenses.filter {
                    it.expense.year == prevMonth.year && it.expense.month == prevMonth.month
                }
                val weeksInMonth = DateTimeUtils.weeksCoveringMonth(selectedMonth)
                trendBuckets = weeksInMonth.mapIndexed { idx, wk ->
                    val items = currentExpenses.filter {
                        it.expense.isoWeekYear == wk.isoWeekYear && it.expense.weekOfYear == wk.weekOfYear
                    }
                    bucketFromItems(
                        key = "${wk.isoWeekYear}-W${wk.weekOfYear}",
                        label = "Wk ${idx + 1}",
                        items = items
                    )
                }
            }

            AnalyticsPeriodType.CUSTOM -> {
                val start = minOf(customStartMillis, customEndMillis)
                val end = maxOf(customStartMillis, customEndMillis)
                val span = (end - start).coerceAtLeast(86_400_000L)
                currentRange = start to end
                previousRange = (start - span - 1L) to (start - 1L)
                periodLabel = DateTimeUtils.formatRangeLabel(start, end)
                currentExpenses = allExpenses.filter { it.expense.timestamp in start..end }
                previousExpenses = allExpenses.filter {
                    it.expense.timestamp in previousRange.first..previousRange.second
                }
                trendBuckets = buildCustomRangeBuckets(currentExpenses, start, end)
            }
        }

        val totalSpent = currentExpenses.sumOf { it.expense.amount }
        val prevTotal = previousExpenses.sumOf { it.expense.amount }
        val deltaAmount = totalSpent - prevTotal
        val deltaPercent = if (prevTotal > 0.0) ((deltaAmount / prevTotal) * 100.0) else null
        val daysCount = when (periodType) {
            AnalyticsPeriodType.WEEK -> DateTimeUtils.elapsedDaysInWeek(selectedWeek)
            else -> DateTimeUtils.daysInRange(currentRange.first, currentRange.second)
        }
        val dailyAverage = if (daysCount > 0) totalSpent / daysCount else 0.0
        val categories = buildCategoryBreakdown(currentExpenses, previousExpenses)
        val necessity = buildNecessityBreakdown(currentExpenses)
        val tips = generateOptimizationTips(
            periodType = periodType,
            currentExpenses = currentExpenses,
            categories = categories,
            necessity = necessity,
            totalSpent = totalSpent,
            prevTotal = prevTotal,
            weeklyBudget = weeklyBudget,
            daysCount = daysCount,
            currencySymbol = currencySymbol
        )

        return PeriodReportAnalytics(
            periodType = periodType,
            periodLabel = periodLabel,
            startMillis = currentRange.first,
            endMillis = currentRange.second,
            totalSpent = totalSpent,
            previousPeriodTotal = prevTotal,
            deltaAmount = deltaAmount,
            deltaPercent = deltaPercent,
            dailyAverage = dailyAverage,
            transactionCount = currentExpenses.size,
            topCategory = categories.firstOrNull(),
            categoryBreakdown = categories,
            trendBuckets = trendBuckets,
            necessityBreakdown = necessity,
            optimizationTips = tips,
            expenses = currentExpenses
        )
    }

    fun buildSummaryTable(
        expenses: List<ExpenseWithCategory>,
        groupBy: SummaryGroupBy,
        sortColumn: SummarySortColumn,
        ascending: Boolean
    ): List<SummaryTableRow> {
        val grandTotal = expenses.sumOf { it.expense.amount }
        val rows = when (groupBy) {
            SummaryGroupBy.CATEGORY -> {
                expenses.groupBy { it.resolvedCategoryName }.map { (name, items) ->
                    val sum = items.sumOf { it.expense.amount }
                    val color = items.firstOrNull()?.resolvedColorHex ?: 0xFF0F766EL
                    SummaryTableRow(
                        id = "cat_$name",
                        label = name,
                        accentColorHex = color,
                        totalAmount = sum,
                        count = items.size,
                        sharePercent = if (grandTotal > 0.0) (sum / grandTotal) * 100.0 else 0.0,
                        averagePerItem = if (items.isNotEmpty()) sum / items.size else 0.0
                    )
                }
            }

            SummaryGroupBy.WEEK -> {
                expenses.groupBy { IsoWeekKey(it.expense.isoWeekYear, it.expense.weekOfYear) }
                    .map { (weekKey, items) ->
                        val sum = items.sumOf { it.expense.amount }
                        SummaryTableRow(
                            id = "wk_${weekKey.isoWeekYear}_${weekKey.weekOfYear}",
                            label = DateTimeUtils.formatWeekLabel(weekKey),
                            accentColorHex = 0xFF0E6245L,
                            totalAmount = sum,
                            count = items.size,
                            sharePercent = if (grandTotal > 0.0) (sum / grandTotal) * 100.0 else 0.0,
                            averagePerItem = if (items.isNotEmpty()) sum / items.size else 0.0
                        )
                    }
            }

            SummaryGroupBy.NECESSITY -> {
                NecessityLevel.entries.mapNotNull { level ->
                    val items = expenses.filter { it.expense.necessityLevel == level }
                    if (items.isEmpty()) return@mapNotNull null
                    val sum = items.sumOf { it.expense.amount }
                    val color = when (level) {
                        NecessityLevel.ESSENTIAL -> 0xFF059669L
                        NecessityLevel.USEFUL -> 0xFFD97706L
                        NecessityLevel.IMPULSE -> 0xFFE11D48L
                    }
                    SummaryTableRow(
                        id = "nec_${level.name}",
                        label = level.displayName,
                        accentColorHex = color,
                        totalAmount = sum,
                        count = items.size,
                        sharePercent = if (grandTotal > 0.0) (sum / grandTotal) * 100.0 else 0.0,
                        averagePerItem = sum / items.size
                    )
                }
            }
        }

        val comparator: Comparator<SummaryTableRow> = when (sortColumn) {
            SummarySortColumn.LABEL -> compareBy { it.label.lowercase() }
            SummarySortColumn.AMOUNT -> compareBy { it.totalAmount }
            SummarySortColumn.COUNT -> compareBy { it.count }
            SummarySortColumn.SHARE -> compareBy { it.sharePercent }
        }
        return if (ascending) rows.sortedWith(comparator) else rows.sortedWith(comparator.reversed())
    }

    private fun buildCategoryBreakdown(
        current: List<ExpenseWithCategory>,
        previous: List<ExpenseWithCategory>
    ): List<CategoryBreakdown> {
        val total = current.sumOf { it.expense.amount }
        val prevByName = previous.groupBy { it.resolvedCategoryName }
            .mapValues { (_, list) -> list.sumOf { it.expense.amount } }

        return current.groupBy { it.resolvedCategoryName }.map { (name, items) ->
            val first = items.first()
            val sum = items.sumOf { it.expense.amount }
            val prev = prevByName[name] ?: 0.0
            val growth = if (prev > 0.0) ((sum - prev) / prev) * 100.0 else null
            CategoryBreakdown(
                categoryId = first.expense.categoryId,
                name = name,
                iconKey = first.resolvedIconKey,
                colorHex = first.resolvedColorHex,
                amount = sum,
                sharePercent = if (total > 0.0) (sum / total) * 100.0 else 0.0,
                count = items.size,
                previousAmount = prev,
                growthPercent = growth
            )
        }.sortedByDescending { it.amount }
    }

    private fun buildNecessityBreakdown(items: List<ExpenseWithCategory>): NecessityBreakdown {
        val essential = items.filter { it.expense.necessityLevel == NecessityLevel.ESSENTIAL }
        val useful = items.filter { it.expense.necessityLevel == NecessityLevel.USEFUL }
        val impulse = items.filter { it.expense.necessityLevel == NecessityLevel.IMPULSE }

        val essAmt = essential.sumOf { it.expense.amount }
        val useAmt = useful.sumOf { it.expense.amount }
        val impAmt = impulse.sumOf { it.expense.amount }
        val total = essAmt + useAmt + impAmt

        return NecessityBreakdown(
            essentialAmount = essAmt,
            usefulAmount = useAmt,
            impulseAmount = impAmt,
            essentialPercent = if (total > 0.0) (essAmt / total) * 100.0 else 0.0,
            usefulPercent = if (total > 0.0) (useAmt / total) * 100.0 else 0.0,
            impulsePercent = if (total > 0.0) (impAmt / total) * 100.0 else 0.0,
            essentialCount = essential.size,
            usefulCount = useful.size,
            impulseCount = impulse.size
        )
    }

    private fun bucketFromItems(
        key: String,
        label: String,
        items: List<ExpenseWithCategory>
    ): TrendBucketPoint {
        return TrendBucketPoint(
            key = key,
            label = label,
            amount = items.sumOf { it.expense.amount },
            count = items.size,
            essentialAmount = items.filter { it.expense.necessityLevel == NecessityLevel.ESSENTIAL }
                .sumOf { it.expense.amount },
            usefulAmount = items.filter { it.expense.necessityLevel == NecessityLevel.USEFUL }
                .sumOf { it.expense.amount },
            impulseAmount = items.filter { it.expense.necessityLevel == NecessityLevel.IMPULSE }
                .sumOf { it.expense.amount }
        )
    }

    private fun buildCustomRangeBuckets(
        expenses: List<ExpenseWithCategory>,
        startMillis: Long,
        endMillis: Long
    ): List<TrendBucketPoint> {
        val days = DateTimeUtils.daysInRange(startMillis, endMillis)
        return if (days <= 10) {
            expenses.groupBy { DateTimeUtils.formatIsoDate(it.expense.timestamp) }
                .toSortedMap()
                .map { (isoDate, items) ->
                    bucketFromItems(
                        key = isoDate,
                        label = isoDate.takeLast(5),
                        items = items
                    )
                }
        } else {
            expenses.groupBy { IsoWeekKey(it.expense.isoWeekYear, it.expense.weekOfYear) }
                .entries
                .sortedWith(compareBy({ it.key.isoWeekYear }, { it.key.weekOfYear }))
                .map { (wk, items) ->
                    bucketFromItems(
                        key = "${wk.isoWeekYear}-W${wk.weekOfYear}",
                        label = "W${wk.weekOfYear}",
                        items = items
                    )
                }
        }
    }

    private fun generateOptimizationTips(
        periodType: AnalyticsPeriodType,
        currentExpenses: List<ExpenseWithCategory>,
        categories: List<CategoryBreakdown>,
        necessity: NecessityBreakdown,
        totalSpent: Double,
        prevTotal: Double,
        weeklyBudget: Double,
        daysCount: Int,
        currencySymbol: String
    ): List<OptimizationTip> {
        if (currentExpenses.isEmpty()) return emptyList()

        val tips = mutableListOf<OptimizationTip>()

        // Rule 1: Category surge > 15% vs previous period
        val surgedCategory = categories
            .filter { (it.growthPercent ?: 0.0) > 15.0 && (it.amount - it.previousAmount) >= 10.0 }
            .maxByOrNull { it.growthPercent ?: 0.0 }

        if (surgedCategory != null) {
            val pct = surgedCategory.growthPercent ?: 0.0
            val diff = surgedCategory.amount - surgedCategory.previousAmount
            tips.add(
                OptimizationTip(
                    id = "surge_${surgedCategory.name}",
                    title = "${surgedCategory.name} jumped +${pct.toInt()}%",
                    message = "You spent ${DateTimeUtils.formatCurrency(diff, currencySymbol)} more on ${surgedCategory.name} than the previous ${periodType.label.lowercase()}. Setting a soft cap here is your fastest win.",
                    impactLabel = "+${DateTimeUtils.formatCurrency(diff, currencySymbol)}",
                    severity = TipSeverity.ALERT
                )
            )
        }

        // Rule 2: Frequent small impulse purchases (micro-leaks <= 25 currency units)
        val microImpulses = currentExpenses.filter {
            it.expense.necessityLevel == NecessityLevel.IMPULSE && it.expense.amount <= 25.0
        }
        if (microImpulses.size >= 3) {
            val microSum = microImpulses.sumOf { it.expense.amount }
            val annualized = (microSum / daysCount.coerceAtLeast(1)) * 365.0
            tips.add(
                OptimizationTip(
                    id = "micro_impulse_leak",
                    title = "${microImpulses.size} small impulse buys detected",
                    message = "Small spontaneous buys under ${currencySymbol}25 added up to ${DateTimeUtils.formatCurrency(microSum, currencySymbol)} (~${DateTimeUtils.formatCompactCurrency(annualized, currencySymbol)}/yr at this pace). Try a 24-hour pause rule.",
                    impactLabel = DateTimeUtils.formatCurrency(microSum, currencySymbol),
                    severity = TipSeverity.WARNING
                )
            )
        }

        // Rule 3: Impulse share > 20%
        if (necessity.impulsePercent >= 20.0) {
            tips.add(
                OptimizationTip(
                    id = "high_impulse_ratio",
                    title = "Impulse share is ${necessity.impulsePercent.toInt()}% of spend",
                    message = "Impulse purchases totaled ${DateTimeUtils.formatCurrency(necessity.impulseAmount, currencySymbol)}. Trimming impulse spend in half frees up ${DateTimeUtils.formatCurrency(necessity.impulseAmount / 2.0, currencySymbol)} right away.",
                    impactLabel = "${necessity.impulsePercent.toInt()}% Impulse",
                    severity = TipSeverity.ALERT
                )
            )
        }

        // Rule 4: Weekend spike vs weekdays (Fri-Sun vs Mon-Thu)
        val weekdayItems = currentExpenses.filter { it.expense.dayOfWeek in 1..4 }
        val weekendItems = currentExpenses.filter { it.expense.dayOfWeek in 5..7 }
        if (weekdayItems.isNotEmpty() && weekendItems.isNotEmpty()) {
            val weekdayAvg = weekdayItems.sumOf { it.expense.amount } / 4.0
            val weekendAvg = weekendItems.sumOf { it.expense.amount } / 3.0
            if (weekdayAvg > 0.0 && weekendAvg > weekdayAvg * 1.4) {
                val ratio = ((weekendAvg - weekdayAvg) / weekdayAvg * 100.0).toInt()
                tips.add(
                    OptimizationTip(
                        id = "weekend_spike",
                        title = "Weekend spending runs +$ratio% higher",
                        message = "Fri–Sun averages ${DateTimeUtils.formatCurrency(weekendAvg, currencySymbol)}/day vs ${DateTimeUtils.formatCurrency(weekdayAvg, currencySymbol)}/day on Mon–Thu. Pre-allocating a weekend envelope helps smooth the curve.",
                        impactLabel = "+$ratio% Fri–Sun",
                        severity = TipSeverity.INFO
                    )
                )
            }
        }

        // Rule 5: Weekly budget pacing check
        val periodBudget = weeklyBudget * (daysCount / 7.0)
        if (periodBudget > 0.0 && totalSpent > periodBudget * 1.05) {
            val over = totalSpent - periodBudget
            tips.add(
                OptimizationTip(
                    id = "budget_pacing",
                    title = "Spending ahead of target pace",
                    message = "Total spend is ${DateTimeUtils.formatCurrency(over, currencySymbol)} above your pro-rated weekly target (${DateTimeUtils.formatCurrency(weeklyBudget, currencySymbol)}/wk).",
                    impactLabel = "+${DateTimeUtils.formatCurrency(over, currencySymbol)}",
                    severity = TipSeverity.WARNING
                )
            )
        }

        // Rule 6: Positive reinforcement
        if (prevTotal > 0.0 && totalSpent < prevTotal * 0.92) {
            val saved = prevTotal - totalSpent
            val pctSaved = abs((totalSpent - prevTotal) / prevTotal * 100.0).toInt()
            tips.add(
                OptimizationTip(
                    id = "spend_reduced",
                    title = "Spending dropped $pctSaved% vs last ${periodType.label.lowercase()}",
                    message = "Great discipline — you kept ${DateTimeUtils.formatCurrency(saved, currencySymbol)} more in your pocket compared to the prior period.",
                    impactLabel = "-$pctSaved%",
                    severity = TipSeverity.POSITIVE
                )
            )
        } else if (necessity.impulsePercent <= 10.0 && currentExpenses.size >= 3) {
            tips.add(
                OptimizationTip(
                    id = "high_discipline",
                    title = "Strong Essential & Useful discipline",
                    message = "${(necessity.essentialPercent + necessity.usefulPercent).toInt()}% of your spending went to planned Essential or Useful expenses.",
                    impactLabel = "${(necessity.essentialPercent + necessity.usefulPercent).toInt()}% Planned",
                    severity = TipSeverity.POSITIVE
                )
            )
        }

        return tips.take(5)
    }
}
