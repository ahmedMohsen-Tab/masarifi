package com.personalfinance.tracker.domain.util

import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import java.time.LocalDate
import java.time.format.DateTimeParseException

data class CsvImportResult(
    val transactions: List<Transaction>,
    val skippedRows: Int
)

/**
 * Pure-Kotlin RFC-4180 CSV parser compatible with Masarifi's CsvExporter output
 * (UTF-8 BOM, quoted notes with commas/newlines/escaped quotes, and formula-prefix stripping).
 */
object CsvImporter {
    private val FORMULA_PREFIXES = setOf('=', '+', '-', '@', '\t', '\r')

    fun parseCsv(rawCsv: String): CsvImportResult {
        val cleaned = rawCsv.removePrefix(CsvExporter.UTF8_BOM)
        val rows = parseRows(cleaned)
        if (rows.isEmpty()) {
            throw IllegalArgumentException("CSV file is empty")
        }

        val startIndex = if (isHeaderRow(rows[0])) 1 else 0
        if (startIndex >= rows.size) {
            return CsvImportResult(emptyList(), skippedRows = 0)
        }

        val parsed = mutableListOf<Transaction>()
        var skipped = 0

        for (i in startIndex until rows.size) {
            val cols = rows[i]
            if (cols.all { it.isBlank() }) continue
            if (cols.size < 4) {
                skipped++
                continue
            }

            val date = parseDate(cols[0].trim())
            val type = parseType(cols[1].trim())
            val category = parseCategory(cols[2].trim())
            val amountMinor = MoneyFormatter.parseToMinorUnits(
                cols[3].trim().removePrefix(MoneyFormatter.CURRENCY_CODE).trim()
            )
            val rawNote = cols.getOrElse(4) { "" }.trim()
            val note = unescapeFormulaPrefix(rawNote).take(120)

            if (date == null || type == null || amountMinor == null || amountMinor <= 0L) {
                skipped++
                continue
            }

            parsed.add(
                Transaction(
                    id = 0L,
                    type = type,
                    amountMinorUnits = amountMinor,
                    category = category,
                    note = note,
                    date = date
                )
            )
        }

        return CsvImportResult(transactions = parsed, skippedRows = skipped)
    }

    private fun isHeaderRow(cols: List<String>): Boolean {
        if (cols.size < 4) return false
        return cols[0].trim().equals("date", ignoreCase = true) &&
            cols[1].trim().equals("type", ignoreCase = true)
    }

    private fun parseDate(text: String): LocalDate? = try {
        LocalDate.parse(text)
    } catch (_: DateTimeParseException) {
        null
    }

    private fun parseType(text: String): TransactionType? = when (text.lowercase()) {
        "income" -> TransactionType.INCOME
        "expense" -> TransactionType.EXPENSE
        else -> null
    }

    private fun parseCategory(text: String): Category {
        return Category.entries.firstOrNull {
            it.displayName.equals(text, ignoreCase = true) ||
                it.name.equals(text, ignoreCase = true)
        } ?: Category.OTHER
    }

    private fun unescapeFormulaPrefix(note: String): String {
        return if (note.length >= 2 && note[0] == '\'' && note[1] in FORMULA_PREFIXES) {
            note.substring(1)
        } else {
            note
        }
    }

    private fun parseRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i += 2
                    } else {
                        inQuotes = false
                        i++
                    }
                } else {
                    field.append(ch)
                    i++
                }
            } else {
                when (ch) {
                    '"' -> {
                        inQuotes = true
                        i++
                    }
                    ',' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        i++
                    }
                    '\r' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                        i += if (i + 1 < text.length && text[i + 1] == '\n') 2 else 1
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                        i++
                    }
                    else -> {
                        field.append(ch)
                        i++
                    }
                }
            }
        }

        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow)
        }
        return rows
    }
}
