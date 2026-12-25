package com.personalfinance.tracker.domain.util

import com.personalfinance.tracker.domain.model.Transaction
import java.time.format.DateTimeFormatter

object CsvExporter {
    const val UTF8_BOM = "\uFEFF"
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val FORMULA_PREFIXES = setOf('=', '+', '-', '@', '\t', '\r')

    fun buildCsv(transactions: List<Transaction>): String {
        val sb = StringBuilder()
        // Prepend UTF-8 BOM so Microsoft Excel displays Arabic and other Unicode notes cleanly.
        sb.append(UTF8_BOM)
        sb.appendLine("Date,Type,Category,Amount (${MoneyFormatter.CURRENCY_CODE}),Note")

        val sorted = transactions.sortedWith(
            compareByDescending<Transaction> { it.date }.thenByDescending { it.id }
        )

        for (tx in sorted) {
            val date = tx.date.format(DATE_FORMATTER)
            val type = tx.type.label
            val category = tx.category.displayName
            val amount = MoneyFormatter.formatPlainDecimal(tx.amountMinorUnits)
            val note = escapeCsvField(tx.note)
            sb.appendLine("$date,$type,$category,$amount,$note")
        }
        return sb.toString()
    }

    private fun escapeCsvField(value: String): String {
        val safeValue = if (value.isNotEmpty() && value[0] in FORMULA_PREFIXES) {
            "'$value"
        } else {
            value
        }

        val needsQuotes = safeValue.contains(',') ||
            safeValue.contains('"') ||
            safeValue.contains('\n') ||
            safeValue.contains('\r')
        if (!needsQuotes) return safeValue
        return "\"" + safeValue.replace("\"", "\"\"") + "\""
    }
}
