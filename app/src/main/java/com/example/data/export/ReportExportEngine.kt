package com.example.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.CustomCategoryEntity
import com.example.data.local.CustomInputFieldEntity
import com.example.domain.DateTimeUtils
import com.example.domain.analytics.PeriodReportAnalytics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String
) {
    CSV("CSV", "csv", "text/csv"),
    JSON("JSON", "json", "application/json"),
    PDF("PDF", "pdf", "application/pdf")
}

data class ExportArtifact(
    val format: ExportFormat,
    val fileName: String,
    val file: File,
    val contentUri: Uri,
    val mimeType: String
)

class ReportExportEngine(private val context: Context) {

    fun buildFileName(format: ExportFormat, periodLabel: String): String {
        val safePeriod = periodLabel.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "report" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "spendpulse_${safePeriod}_${stamp}.${format.extension}"
    }

    suspend fun generateToCache(
        format: ExportFormat,
        report: PeriodReportAnalytics,
        categories: List<CustomCategoryEntity>,
        customFields: List<CustomInputFieldEntity>,
        currencySymbol: String,
        weeklyBudget: Double
    ): ExportArtifact = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = buildFileName(format, report.periodLabel)
        val file = File(dir, fileName)
        val bytes = generateBytes(format, report, categories, customFields, currencySymbol, weeklyBudget)
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        ExportArtifact(
            format = format,
            fileName = fileName,
            file = file,
            contentUri = uri,
            mimeType = format.mimeType
        )
    }

    suspend fun writeToUri(
        uri: Uri,
        format: ExportFormat,
        report: PeriodReportAnalytics,
        categories: List<CustomCategoryEntity>,
        customFields: List<CustomInputFieldEntity>,
        currencySymbol: String,
        weeklyBudget: Double
    ) = withContext(Dispatchers.IO) {
        val bytes = generateBytes(format, report, categories, customFields, currencySymbol, weeklyBudget)
        context.contentResolver.openOutputStream(uri)?.use { out: OutputStream ->
            out.write(bytes)
            out.flush()
        } ?: error("Unable to open destination file stream")
    }

    fun generateBytes(
        format: ExportFormat,
        report: PeriodReportAnalytics,
        categories: List<CustomCategoryEntity>,
        customFields: List<CustomInputFieldEntity>,
        currencySymbol: String,
        weeklyBudget: Double
    ): ByteArray = when (format) {
        ExportFormat.CSV -> generateCsv(report, customFields).toByteArray(Charsets.UTF_8)
        ExportFormat.JSON -> generateJson(report, categories, customFields, currencySymbol, weeklyBudget)
            .toByteArray(Charsets.UTF_8)
        ExportFormat.PDF -> generatePdf(report, currencySymbol, weeklyBudget)
    }

    fun generateCsv(
        report: PeriodReportAnalytics,
        customFields: List<CustomInputFieldEntity>
    ): String {
        val sb = StringBuilder()
        val fieldColumns = customFields.sortedBy { it.sortOrder }
        val headers = mutableListOf(
            "ID", "Date", "Year", "Month", "ISOWeek", "DayOfWeek",
            "Amount", "Category", "PaymentMethod", "Necessity", "Tags", "Notes"
        )
        fieldColumns.forEach { headers.add(it.label) }
        sb.appendLine(headers.joinToString(",") { csvEscape(it) })

        for (item in report.expenses) {
            val e = item.expense
            val row = mutableListOf(
                e.id.toString(),
                DateTimeUtils.formatIsoDate(e.timestamp),
                e.year.toString(),
                e.month.toString(),
                "${e.isoWeekYear}-W${e.weekOfYear}",
                DateTimeUtils.dayOfWeekShort(e.dayOfWeek),
                String.format(Locale.US, "%.2f", e.amount),
                item.resolvedCategoryName,
                e.paymentMethod,
                e.necessityLevel.displayName,
                e.tags.joinToString("; "),
                e.notes
            )
            fieldColumns.forEach { field ->
                row.add(e.customFieldValues[field.fieldKey].orEmpty())
            }
            sb.appendLine(row.joinToString(",") { csvEscape(it) })
        }

        sb.appendLine()
        sb.appendLine("SUMMARY,${csvEscape(report.periodLabel)},,,,Total,${String.format(Locale.US, "%.2f", report.totalSpent)}")
        return sb.toString()
    }

    fun generateJson(
        report: PeriodReportAnalytics,
        categories: List<CustomCategoryEntity>,
        customFields: List<CustomInputFieldEntity>,
        currencySymbol: String,
        weeklyBudget: Double
    ): String {
        val root = JSONObject()
        val meta = JSONObject().apply {
            put("app", "SpendPulse")
            put("exportedAt", DateTimeUtils.formatDateTime(System.currentTimeMillis()))
            put("periodType", report.periodType.name)
            put("periodLabel", report.periodLabel)
            put("startMillis", report.startMillis)
            put("endMillis", report.endMillis)
            put("currencySymbol", currencySymbol)
            put("weeklyBudgetTarget", weeklyBudget)
        }
        val summary = JSONObject().apply {
            put("totalSpent", report.totalSpent)
            put("previousPeriodTotal", report.previousPeriodTotal)
            put("dailyAverage", report.dailyAverage)
            put("transactionCount", report.transactionCount)
            put("essentialTotal", report.necessityBreakdown.essentialAmount)
            put("usefulTotal", report.necessityBreakdown.usefulAmount)
            put("impulseTotal", report.necessityBreakdown.impulseAmount)
        }
        val categoriesArr = JSONArray().apply {
            categories.forEach { cat ->
                put(JSONObject().apply {
                    put("id", cat.id)
                    put("name", cat.name)
                    put("iconKey", cat.iconKey)
                    put("colorHex", String.format("#%08X", cat.colorHex))
                    put("isHidden", cat.isHidden)
                })
            }
        }
        val fieldsArr = JSONArray().apply {
            customFields.forEach { field ->
                put(JSONObject().apply {
                    put("id", field.id)
                    put("fieldKey", field.fieldKey)
                    put("label", field.label)
                    put("fieldType", field.fieldType.name)
                    put("options", JSONArray(field.options))
                    put("isVisible", field.isVisible)
                    put("isRequired", field.isRequired)
                })
            }
        }
        val expensesArr = JSONArray().apply {
            report.expenses.forEach { item ->
                val e = item.expense
                put(JSONObject().apply {
                    put("id", e.id)
                    put("timestamp", e.timestamp)
                    put("date", DateTimeUtils.formatIsoDate(e.timestamp))
                    put("year", e.year)
                    put("month", e.month)
                    put("isoWeekYear", e.isoWeekYear)
                    put("weekOfYear", e.weekOfYear)
                    put("dayOfWeek", e.dayOfWeek)
                    put("amount", e.amount)
                    put("category", item.resolvedCategoryName)
                    put("paymentMethod", e.paymentMethod)
                    put("necessityLevel", e.necessityLevel.name)
                    put("tags", JSONArray(e.tags))
                    put("notes", e.notes)
                    put("customFields", JSONObject(e.customFieldValues))
                })
            }
        }
        root.put("metadata", meta)
        root.put("summary", summary)
        root.put("categories", categoriesArr)
        root.put("customInputFields", fieldsArr)
        root.put("expenses", expensesArr)
        return root.toString(2)
    }

    fun generatePdf(
        report: PeriodReportAnalytics,
        currencySymbol: String,
        weeklyBudget: Double
    ): ByteArray {
        val document = PdfDocument()
        val pageWidth = 595 // A4 pt
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val headerBgPaint = Paint().apply { color = Color.parseColor("#0D3B2A") }
        val cardBgPaint = Paint().apply { color = Color.parseColor("#F3F6F4") }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#DCE4DF")
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C6E6D7")
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D3B2A")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9f
        }
        val kpiValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.MONOSPACE
        }

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        fun nextPage(): Float {
            document.finishPage(page)
            pageNum++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            canvas.drawText("SpendPulse Financial Report · ${report.periodLabel} (Page $pageNum)", margin, 32f, mutedPaint)
            canvas.drawLine(margin, 40f, pageWidth - margin, 40f, dividerPaint)
            return 58f
        }

        // Top Banner
        canvas.drawRoundRect(RectF(margin, margin, pageWidth - margin, margin + 74f), 12f, 12f, headerBgPaint)
        canvas.drawText("SpendPulse Financial Summary", margin + 18f, margin + 32f, titlePaint)
        canvas.drawText(
            "${report.periodLabel}  ·  Generated ${DateTimeUtils.formatDateTime(System.currentTimeMillis())}",
            margin + 18f,
            margin + 54f,
            subtitlePaint
        )

        var y = margin + 94f

        // 4 KPI Cards
        val gap = 10f
        val boxW = (contentWidth - gap * 3) / 4f
        val kpis = listOf(
            "Total Spent" to DateTimeUtils.formatCurrency(report.totalSpent, currencySymbol),
            "Daily Avg" to DateTimeUtils.formatCurrency(report.dailyAverage, currencySymbol),
            "Transactions" to report.transactionCount.toString(),
            "Weekly Target" to DateTimeUtils.formatCurrency(weeklyBudget, currencySymbol)
        )
        kpis.forEachIndexed { i, (label, value) ->
            val left = margin + i * (boxW + gap)
            canvas.drawRoundRect(RectF(left, y, left + boxW, y + 54f), 8f, 8f, cardBgPaint)
            canvas.drawText(label, left + 10f, y + 18f, mutedPaint)
            canvas.drawText(value, left + 10f, y + 40f, kpiValuePaint)
        }
        y += 76f

        // Necessity Distribution
        canvas.drawText("Spending Quality Breakdown", margin, y, sectionPaint)
        y += 16f
        val nec = report.necessityBreakdown
        canvas.drawText(
            "Essential: ${DateTimeUtils.formatCurrency(nec.essentialAmount, currencySymbol)} (${nec.essentialPercent.toInt()}%)   |   " +
                "Useful: ${DateTimeUtils.formatCurrency(nec.usefulAmount, currencySymbol)} (${nec.usefulPercent.toInt()}%)   |   " +
                "Impulse: ${DateTimeUtils.formatCurrency(nec.impulseAmount, currencySymbol)} (${nec.impulsePercent.toInt()}%)",
            margin,
            y,
            bodyPaint
        )
        y += 24f

        // Category Breakdown Table
        canvas.drawText("Category Breakdown", margin, y, sectionPaint)
        y += 16f
        canvas.drawText("Category", margin, y, mutedPaint)
        canvas.drawText("Items", margin + 210f, y, mutedPaint)
        canvas.drawText("Share", margin + 280f, y, mutedPaint)
        canvas.drawText("Total", margin + 360f, y, mutedPaint)
        y += 6f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 14f

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (cat in report.categoryBreakdown) {
            if (y > pageHeight - 60f) y = nextPage()
            canvas.drawText(cat.name.take(26), margin, y, bodyPaint)
            canvas.drawText(cat.count.toString(), margin + 210f, y, monoPaint)
            canvas.drawText("${cat.sharePercent.toInt()}%", margin + 280f, y, monoPaint)
            canvas.drawText(DateTimeUtils.formatCurrency(cat.amount, currencySymbol), margin + 360f, y, monoPaint)
            barPaint.color = cat.colorHex.toInt()
            val barWidth = ((cat.sharePercent / 100.0) * 75.0).toFloat().coerceAtLeast(3f)
            canvas.drawRoundRect(
                RectF(pageWidth - margin - 78f, y - 8f, pageWidth - margin - 78f + barWidth, y),
                3f,
                3f,
                barPaint
            )
            y += 18f
        }

        // Optimization Tips
        if (report.optimizationTips.isNotEmpty()) {
            y += 12f
            if (y > pageHeight - 100f) y = nextPage()
            canvas.drawText("Optimization Insights", margin, y, sectionPaint)
            y += 16f
            for (tip in report.optimizationTips) {
                if (y > pageHeight - 60f) y = nextPage()
                canvas.drawText("• ${tip.title} (${tip.impactLabel})", margin, y, bodyPaint)
                y += 13f
                val chunks = tip.message.chunked(92)
                for (line in chunks) {
                    if (y > pageHeight - 50f) y = nextPage()
                    canvas.drawText("   $line", margin, y, mutedPaint)
                    y += 12f
                }
                y += 4f
            }
        }

        // Itemized Expenses
        y += 14f
        if (y > pageHeight - 90f) y = nextPage()
        canvas.drawText("Itemized Expenses (${report.expenses.size})", margin, y, sectionPaint)
        y += 16f
        canvas.drawText("Date", margin, y, mutedPaint)
        canvas.drawText("Category", margin + 74f, y, mutedPaint)
        canvas.drawText("Necessity", margin + 190f, y, mutedPaint)
        canvas.drawText("Payment", margin + 260f, y, mutedPaint)
        canvas.drawText("Notes", margin + 330f, y, mutedPaint)
        canvas.drawText("Amount", pageWidth - margin - 72f, y, mutedPaint)
        y += 6f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 14f

        for (item in report.expenses) {
            if (y > pageHeight - 44f) y = nextPage()
            val e = item.expense
            canvas.drawText(DateTimeUtils.formatIsoDate(e.timestamp), margin, y, monoPaint)
            canvas.drawText(item.resolvedCategoryName.take(18), margin + 74f, y, bodyPaint)
            canvas.drawText(e.necessityLevel.displayName, margin + 190f, y, bodyPaint)
            canvas.drawText(e.paymentMethod.take(11), margin + 260f, y, bodyPaint)
            val noteText = e.notes.ifBlank { e.customFieldValues.values.firstOrNull().orEmpty() }
            canvas.drawText(noteText.take(20), margin + 330f, y, mutedPaint)
            canvas.drawText(
                DateTimeUtils.formatCurrency(e.amount, currencySymbol),
                pageWidth - margin - 72f,
                y,
                monoPaint
            )
            y += 16f
        }

        document.finishPage(page)
        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
