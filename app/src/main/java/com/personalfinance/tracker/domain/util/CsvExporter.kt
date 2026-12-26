package com.personalfinance.tracker.domain.util

import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import java.time.format.DateTimeFormatter

object CsvExporter {
    const val UTF8_BOM = "\uFEFF"
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val FORMULA_PREFIXES = setOf('=', '+', '-', '@', '\t', '\r')

    fun buildCsv(
        transactions: List<Transaction>,
        allCategories: List<CategoryItem> = CategoryItem.BUILT_IN,
        wallets: List<Wallet> = emptyList(),
        currencyCode: String = MoneyFormatter.CURRENCY_CODE
    ): String {
        val walletMap = wallets.associateBy { it.id }
        val sb = StringBuilder()
        // Prepend UTF-8 BOM so Microsoft Excel displays Arabic and other Unicode notes cleanly.
        sb.append(UTF8_BOM)
        sb.appendLine("Date,Type,Category,Amount ($currencyCode),Note,Wallet,Tags")

        val sorted = transactions.sortedWith(
            compareByDescending<Transaction> { it.date }.thenByDescending { it.id }
        )

        for (tx in sorted) {
            val date = tx.date.format(DATE_FORMATTER)
            val type = tx.type.label
            val category = if (tx.type == TransactionType.TRANSFER) {
                "Transfer"
            } else {
                CategoryItem.resolve(tx.categoryKey, allCategories).displayName
            }
            val amount = MoneyFormatter.formatPlainDecimal(tx.amountMinorUnits)
            val note = escapeCsvField(tx.note)
            val fromWallet = walletMap[tx.walletId]?.name ?: "Cash"
            val walletCol = if (tx.type == TransactionType.TRANSFER) {
                val toWallet = walletMap[tx.toWalletId]?.name ?: "Wallet"
                escapeCsvField("$fromWallet -> $toWallet")
            } else {
                escapeCsvField(fromWallet)
            }
            val tagsCol = escapeCsvField(TagCodec.encode(tx.tags))
            sb.appendLine("$date,$type,$category,$amount,$note,$walletCol,$tagsCol")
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
