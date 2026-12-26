package com.personalfinance.tracker.report

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.MonthlySummary
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.util.MoneyFormatter
import java.io.OutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Generates a clean, multi-page A4 monthly PDF financial statement using Android's
 * built-in PdfDocument API (zero third-party PDF libraries).
 */
object PdfReportGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private val MONTH_FORMATTER = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE

    fun writeMonthlyReport(
        outputStream: OutputStream,
        month: YearMonth,
        summary: MonthlySummary,
        transactions: List<Transaction>,
        allCategories: List<CategoryItem>,
        wallets: List<Wallet>,
        currencyCode: String
    ) {
        val document = PdfDocument()
        val walletMap = wallets.associateBy { it.id }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 255, 255)
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(13, 110, 110)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 35, 35)
            textSize = 10f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 35, 35)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 110, 110)
            textSize = 9f
        }
        val incomePaint = Paint(boldBodyPaint).apply { color = Color.rgb(27, 138, 90) }
        val expensePaint = Paint(boldBodyPaint).apply { color = Color.rgb(198, 40, 40) }
        val bannerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(13, 110, 110) }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(240, 246, 246) }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(215, 225, 225)
            strokeWidth = 1f
        }
        val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(228, 236, 236) }
        val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        fun finishPageAndStartNext() {
            drawPageFooter(canvas, pageNumber, mutedPaint)
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = MARGIN + 16f
        }

        // Top Header Banner
        val bannerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f)
        canvas.drawRoundRect(bannerRect, 12f, 12f, bannerBgPaint)
        canvas.drawText("Masarifi — Monthly Financial Statement", MARGIN + 16f, y + 28f, titlePaint)
        canvas.drawText(
            "${month.format(MONTH_FORMATTER)}  •  Generated ${LocalDate.now().format(DATE_FORMATTER)}",
            MARGIN + 16f,
            y + 49f,
            subtitlePaint
        )
        y += 84f

        // 3 Summary Cards
        val gap = 10f
        val cardWidth = (PAGE_WIDTH - 2f * MARGIN - 2f * gap) / 3f
        val cards = listOf(
            Triple("Net Balance", MoneyFormatter.format(summary.netBalanceMinor, currencyCode = currencyCode), boldBodyPaint),
            Triple("Total Income", MoneyFormatter.format(summary.totalIncomeMinor, currencyCode = currencyCode), incomePaint),
            Triple("Total Expenses", MoneyFormatter.format(summary.totalExpenseMinor, currencyCode = currencyCode), expensePaint)
        )
        cards.forEachIndexed { idx, (label, value, valuePaint) ->
            val left = MARGIN + idx * (cardWidth + gap)
            canvas.drawRoundRect(RectF(left, y, left + cardWidth, y + 54f), 8f, 8f, cardBgPaint)
            canvas.drawText(label, left + 12f, y + 20f, mutedPaint)
            val bigValuePaint = Paint(valuePaint).apply { textSize = 13f }
            canvas.drawText(truncate(value, 22), left + 12f, y + 40f, bigValuePaint)
        }
        y += 74f

        // Spending Breakdown Section
        canvas.drawText("Spending Breakdown", MARGIN, y, sectionPaint)
        y += 16f
        if (summary.categoryBreakdowns.isEmpty()) {
            canvas.drawText("No expenses recorded in this month.", MARGIN, y, mutedPaint)
            y += 22f
        } else {
            val barMaxWidth = PAGE_WIDTH - 2f * MARGIN
            for (item in summary.categoryBreakdowns) {
                if (y > PAGE_HEIGHT - 80f) finishPageAndStartNext()
                val label = "${item.category.displayName} (${item.percentageOfExpenses}%)"
                val amount = MoneyFormatter.format(item.totalMinorUnits, currencyCode = currencyCode)
                canvas.drawText(label, MARGIN, y, bodyPaint)
                val amtWidth = boldBodyPaint.measureText(amount)
                canvas.drawText(amount, PAGE_WIDTH - MARGIN - amtWidth, y, boldBodyPaint)
                y += 6f

                canvas.drawRoundRect(RectF(MARGIN, y, MARGIN + barMaxWidth, y + 6f), 3f, 3f, barTrackPaint)
                val ratio = if (summary.totalExpenseMinor > 0L) {
                    (item.totalMinorUnits.toFloat() / summary.totalExpenseMinor.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                barFillPaint.color = item.category.colorArgb.toInt()
                canvas.drawRoundRect(
                    RectF(MARGIN, y, MARGIN + (barMaxWidth * ratio).coerceAtLeast(3f), y + 6f),
                    3f,
                    3f,
                    barFillPaint
                )
                y += 18f
            }
            y += 8f
        }

        // Transactions Table Section
        if (y > PAGE_HEIGHT - 120f) finishPageAndStartNext()
        canvas.drawText("Transactions (${transactions.size})", MARGIN, y, sectionPaint)
        y += 16f

        fun drawTableHeader() {
            canvas.drawRect(MARGIN, y - 11f, PAGE_WIDTH - MARGIN, y + 6f, cardBgPaint)
            canvas.drawText("Date", MARGIN + 4f, y, boldBodyPaint)
            canvas.drawText("Type", MARGIN + 72f, y, boldBodyPaint)
            canvas.drawText("Category", MARGIN + 128f, y, boldBodyPaint)
            canvas.drawText("Wallet", MARGIN + 216f, y, boldBodyPaint)
            canvas.drawText("Note", MARGIN + 292f, y, boldBodyPaint)
            val amtHdr = "Amount"
            canvas.drawText(amtHdr, PAGE_WIDTH - MARGIN - boldBodyPaint.measureText(amtHdr) - 4f, y, boldBodyPaint)
            y += 14f
            canvas.drawLine(MARGIN, y - 6f, PAGE_WIDTH - MARGIN, y - 6f, dividerPaint)
        }

        if (transactions.isEmpty()) {
            canvas.drawText("No transactions recorded in this month.", MARGIN, y, mutedPaint)
        } else {
            drawTableHeader()
            val sorted = transactions.sortedWith(
                compareByDescending<Transaction> { it.date }.thenByDescending { it.id }
            )
            for (tx in sorted) {
                if (y > PAGE_HEIGHT - 54f) {
                    finishPageAndStartNext()
                    drawTableHeader()
                }
                val dateStr = tx.date.format(DATE_FORMATTER)
                val typeStr = tx.type.label
                val catStr = if (tx.type == TransactionType.TRANSFER) {
                    "Transfer"
                } else {
                    CategoryItem.resolve(tx.categoryKey, allCategories).displayName
                }
                val walletStr = if (tx.type == TransactionType.TRANSFER) {
                    val fromW = walletMap[tx.walletId]?.name ?: "Cash"
                    val toW = walletMap[tx.toWalletId]?.name ?: "Wallet"
                    "$fromW->$toW"
                } else {
                    walletMap[tx.walletId]?.name ?: "Cash"
                }
                val amtStr = when (tx.type) {
                    TransactionType.INCOME -> MoneyFormatter.format(tx.amountMinorUnits, showPlusSign = true, currencyCode = currencyCode)
                    TransactionType.EXPENSE -> MoneyFormatter.format(-tx.amountMinorUnits, currencyCode = currencyCode)
                    TransactionType.TRANSFER -> MoneyFormatter.format(tx.amountMinorUnits, currencyCode = currencyCode)
                }
                val amtPaint = when (tx.type) {
                    TransactionType.INCOME -> incomePaint
                    TransactionType.EXPENSE -> expensePaint
                    TransactionType.TRANSFER -> boldBodyPaint
                }

                canvas.drawText(dateStr, MARGIN + 4f, y, bodyPaint)
                canvas.drawText(truncate(typeStr, 9), MARGIN + 72f, y, bodyPaint)
                canvas.drawText(truncate(catStr, 14), MARGIN + 128f, y, bodyPaint)
                canvas.drawText(truncate(walletStr, 13), MARGIN + 216f, y, bodyPaint)
                canvas.drawText(truncate(tx.note.ifBlank { "-" }, 24), MARGIN + 292f, y, mutedPaint)
                canvas.drawText(
                    amtStr,
                    PAGE_WIDTH - MARGIN - amtPaint.measureText(amtStr) - 4f,
                    y,
                    amtPaint
                )

                y += 16f
                canvas.drawLine(MARGIN, y - 5f, PAGE_WIDTH - MARGIN, y - 5f, dividerPaint)
            }
        }

        drawPageFooter(canvas, pageNumber, mutedPaint)
        document.finishPage(page)

        try {
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    private fun drawPageFooter(canvas: Canvas, pageNumber: Int, paint: Paint) {
        val text = "Masarifi Offline Statement  •  Page $pageNumber"
        val width = paint.measureText(text)
        canvas.drawText(text, (PAGE_WIDTH - width) / 2f, PAGE_HEIGHT - 20f, paint)
    }

    private fun truncate(text: String, maxChars: Int): String {
        val singleLine = text.replace('\n', ' ').replace('\r', ' ').trim()
        return if (singleLine.length <= maxChars) singleLine else singleLine.take(maxChars - 1) + "…"
    }
}
