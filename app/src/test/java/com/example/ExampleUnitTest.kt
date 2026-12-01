package com.example

import com.example.data.local.CustomCategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.ExpenseWithCategory
import com.example.data.local.NecessityLevel
import com.example.domain.DateTimeUtils
import com.example.domain.analytics.AnalyticsPeriodType
import com.example.domain.analytics.SpendingAnalyticsEngine
import com.example.domain.analytics.SummaryGroupBy
import com.example.domain.analytics.SummarySortColumn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun analyticsEngine_calculatesWeeklyTotalsAndOptimizationTips() {
        val now = System.currentTimeMillis()
        val parts = DateTimeUtils.extractCalendarParts(now)
        val week = DateTimeUtils.currentIsoWeek()
        val month = DateTimeUtils.currentYearMonth()
        val diningCat = CustomCategoryEntity(
            id = 1L,
            name = "Dining",
            iconKey = "dining",
            colorHex = 0xFFD97706L
        )

        val expenses = listOf(15.0, 12.0, 18.0).mapIndexed { index, amt ->
            ExpenseWithCategory(
                expense = ExpenseEntity(
                    id = index + 1L,
                    amount = amt,
                    categoryId = 1L,
                    categoryNameSnapshot = "Dining",
                    paymentMethod = "Card",
                    necessityLevel = NecessityLevel.IMPULSE,
                    timestamp = now,
                    year = parts.year,
                    month = parts.month,
                    isoWeekYear = parts.isoWeekYear,
                    weekOfYear = parts.weekOfYear,
                    dayOfWeek = parts.dayOfWeek,
                    dayOfMonth = parts.dayOfMonth
                ),
                category = diningCat
            )
        }

        val weekly = SpendingAnalyticsEngine.computeWeeklyAnalytics(
            allExpenses = expenses,
            weekKey = week,
            weeklyBudget = 200.0
        )
        assertEquals(45.0, weekly.totalSpent, 0.01)
        assertEquals(155.0, weekly.remainingBudget, 0.01)

        val report = SpendingAnalyticsEngine.computePeriodReport(
            allExpenses = expenses,
            periodType = AnalyticsPeriodType.MONTH,
            selectedWeek = week,
            selectedMonth = month,
            customStartMillis = now - 86_400_000L,
            customEndMillis = now,
            weeklyBudget = 200.0,
            currencySymbol = "$"
        )
        assertTrue(report.optimizationTips.any { it.id == "micro_impulse_leak" })

        val table = SpendingAnalyticsEngine.buildSummaryTable(
            expenses = expenses,
            groupBy = SummaryGroupBy.CATEGORY,
            sortColumn = SummarySortColumn.AMOUNT,
            ascending = false
        )
        assertEquals(1, table.size)
        assertEquals("Dining", table.first().label)
    }
}
