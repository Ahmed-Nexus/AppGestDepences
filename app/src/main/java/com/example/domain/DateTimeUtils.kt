package com.example.domain

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class CalendarParts(
    val timestamp: Long,
    val year: Int,
    val month: Int,
    val isoWeekYear: Int,
    val weekOfYear: Int,
    val dayOfWeek: Int,
    val dayOfMonth: Int
)

data class IsoWeekKey(val isoWeekYear: Int, val weekOfYear: Int)
data class YearMonthKey(val year: Int, val month: Int)
data class DateRange(val startMillis: Long, val endMillis: Long)

object DateTimeUtils {

    private fun isoCalendar(timeMillis: Long = System.currentTimeMillis()): Calendar {
        return Calendar.getInstance(Locale.US).apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            timeInMillis = timeMillis
        }
    }

    fun extractCalendarParts(timestamp: Long): CalendarParts {
        val cal = isoCalendar(timestamp)
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val rawDow = cal.get(Calendar.DAY_OF_WEEK)
        val dayOfWeek = if (rawDow == Calendar.SUNDAY) 7 else rawDow - 1 // 1=Mon..7=Sun
        val weekOfYear = cal.get(Calendar.WEEK_OF_YEAR)
        val isoWeekYear = when {
            month == 1 && weekOfYear >= 52 -> year - 1
            month == 12 && weekOfYear == 1 -> year + 1
            else -> year
        }
        return CalendarParts(
            timestamp = timestamp,
            year = year,
            month = month,
            isoWeekYear = isoWeekYear,
            weekOfYear = weekOfYear,
            dayOfWeek = dayOfWeek,
            dayOfMonth = dayOfMonth
        )
    }

    fun currentIsoWeek(): IsoWeekKey {
        val parts = extractCalendarParts(System.currentTimeMillis())
        return IsoWeekKey(parts.isoWeekYear, parts.weekOfYear)
    }

    fun currentYearMonth(): YearMonthKey {
        val parts = extractCalendarParts(System.currentTimeMillis())
        return YearMonthKey(parts.year, parts.month)
    }

    fun weekDateRange(week: IsoWeekKey): DateRange {
        val cal = isoCalendar()
        cal.clear()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.minimalDaysInFirstWeek = 4
        cal.set(Calendar.YEAR, week.isoWeekYear)
        cal.set(Calendar.WEEK_OF_YEAR, week.weekOfYear)
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 6)
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return DateRange(start, cal.timeInMillis)
    }

    fun shiftIsoWeek(week: IsoWeekKey, deltaWeeks: Int): IsoWeekKey {
        val range = weekDateRange(week)
        val cal = isoCalendar(range.startMillis)
        cal.add(Calendar.WEEK_OF_YEAR, deltaWeeks)
        val parts = extractCalendarParts(cal.timeInMillis)
        return IsoWeekKey(parts.isoWeekYear, parts.weekOfYear)
    }

    fun monthDateRange(yearMonth: YearMonthKey): DateRange {
        val cal = isoCalendar()
        cal.clear()
        cal.set(Calendar.YEAR, yearMonth.year)
        cal.set(Calendar.MONTH, yearMonth.month - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return DateRange(start, cal.timeInMillis)
    }

    fun shiftYearMonth(ym: YearMonthKey, deltaMonths: Int): YearMonthKey {
        val cal = isoCalendar()
        cal.clear()
        cal.set(Calendar.YEAR, ym.year)
        cal.set(Calendar.MONTH, ym.month - 1)
        cal.set(Calendar.DAY_OF_MONTH, 15)
        cal.add(Calendar.MONTH, deltaMonths)
        return YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun weeksCoveringMonth(yearMonth: YearMonthKey): List<IsoWeekKey> {
        val range = monthDateRange(yearMonth)
        val cal = isoCalendar(range.startMillis)
        val result = LinkedHashSet<IsoWeekKey>()
        while (cal.timeInMillis <= range.endMillis) {
            val parts = extractCalendarParts(cal.timeInMillis)
            result.add(IsoWeekKey(parts.isoWeekYear, parts.weekOfYear))
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return result.toList()
    }

    fun elapsedDaysInWeek(week: IsoWeekKey): Int {
        val current = currentIsoWeek()
        if (week == current) {
            return extractCalendarParts(System.currentTimeMillis()).dayOfWeek.coerceIn(1, 7)
        }
        return 7
    }

    fun daysInRange(startMillis: Long, endMillis: Long): Int {
        val diff = abs(endMillis - startMillis)
        return ((diff / 86_400_000L) + 1L).toInt().coerceAtLeast(1)
    }

    fun startOfDay(millis: Long): Long {
        val cal = isoCalendar(millis)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun endOfDay(millis: Long): Long {
        val cal = isoCalendar(millis)
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    fun formatWeekLabel(week: IsoWeekKey): String {
        val range = weekDateRange(week)
        val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
        return "W${week.weekOfYear} · ${fmt.format(Date(range.startMillis))} – ${fmt.format(Date(range.endMillis))}"
    }

    fun formatMonthLabel(ym: YearMonthKey): String {
        val range = monthDateRange(ym)
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return fmt.format(Date(range.startMillis))
    }

    fun formatRangeLabel(startMillis: Long, endMillis: Long): String {
        val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return "${fmt.format(Date(startMillis))} – ${fmt.format(Date(endMillis))}"
    }

    fun formatShortDate(timestamp: Long): String {
        val fmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        return fmt.format(Date(timestamp))
    }

    fun formatDateTime(timestamp: Long): String {
        val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        return fmt.format(Date(timestamp))
    }

    fun formatIsoDate(timestamp: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(timestamp))
    }

    fun dayOfWeekShort(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Mon"
        2 -> "Tue"
        3 -> "Wed"
        4 -> "Thu"
        5 -> "Fri"
        6 -> "Sat"
        else -> "Sun"
    }

    fun formatCurrency(amount: Double, symbol: String): String {
        val nf = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val sign = if (amount < 0) "-" else ""
        val spacer = if (symbol.length > 1) " " else ""
        return "$sign$symbol$spacer${nf.format(abs(amount))}"
    }

    fun formatCompactCurrency(amount: Double, symbol: String): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        val spacer = if (symbol.length > 1) " " else ""
        return when {
            absVal >= 1000.0 -> String.format(Locale.US, "%s%s%s%.1fk", sign, symbol, spacer, absVal / 1000.0)
            absVal % 1.0 == 0.0 -> String.format(Locale.US, "%s%s%s%.0f", sign, symbol, spacer, absVal)
            else -> String.format(Locale.US, "%s%s%s%.0f", sign, symbol, spacer, absVal)
        }
    }
}
