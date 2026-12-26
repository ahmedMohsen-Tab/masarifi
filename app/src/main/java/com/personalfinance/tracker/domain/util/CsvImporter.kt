package com.personalfinance.tracker.domain.util

import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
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

    fun parseCsv(
        rawCsv: String,
        allCategories: List<CategoryItem> = CategoryItem.BUILT_IN,
        wallets: List<Wallet> = emptyList()
    ): CsvImportResult {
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
            val catItem = parseCategory(cols[2].trim(), allCategories)
            val rawAmountToken = cols[3].trim()
                .replace(Regex("^[A-Za-z]{3}\\s*"), "")
                .trim()
            val amountMinor = MoneyFormatter.parseToMinorUnits(rawAmountToken)
            val rawNote = cols.getOrElse(4) { "" }.trim()
            val note = unescapeFormulaPrefix(rawNote).take(120)
            val walletCol = cols.getOrElse(5) { "" }.trim()
            val tags = TagCodec.decode(cols.getOrElse(6) { "" })

            if (date == null || type == null || amountMinor == null || amountMinor <= 0L) {
                skipped++
                continue
            }

            var walletId = Wallet.DEFAULT_WALLET_ID
            var toWalletId: Long? = null

            if (type == TransactionType.TRANSFER && walletCol.contains("->")) {
                val parts = walletCol.split("->")
                val fromName = parts[0].trim()
                val toName = parts.getOrElse(1) { "" }.trim()
                walletId = wallets.firstOrNull { it.name.equals(fromName, ignoreCase = true) }?.id
                    ?: Wallet.DEFAULT_WALLET_ID
                toWalletId = wallets.firstOrNull { it.name.equals(toName, ignoreCase = true) }?.id
                if (toWalletId == null || toWalletId == walletId) {
                    skipped++
                    continue
                }
            } else if (walletCol.isNotBlank()) {
                walletId = wallets.firstOrNull { it.name.equals(walletCol, ignoreCase = true) }?.id
                    ?: Wallet.DEFAULT_WALLET_ID
            }

            val resolvedCategoryKey = if (type == TransactionType.TRANSFER) {
                CategoryItem.TRANSFER_CATEGORY.key
            } else {
                catItem.key
            }

            parsed.add(
                Transaction(
                    id = 0L,
                    type = type,
                    amountMinorUnits = amountMinor,
                    category = Category.fromNameOrDefault(resolvedCategoryKey),
                    categoryKey = resolvedCategoryKey,
                    walletId = walletId,
                    toWalletId = toWalletId,
                    note = note,
                    date = date,
                    tags = tags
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
        "transfer" -> TransactionType.TRANSFER
        else -> null
    }

    private fun parseCategory(text: String, allCategories: List<CategoryItem>): CategoryItem {
        return allCategories.firstOrNull {
            it.displayName.equals(text, ignoreCase = true) ||
                it.key.equals(text, ignoreCase = true)
        } ?: CategoryItem.BUILT_IN.first { it.key == Category.OTHER.name }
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
