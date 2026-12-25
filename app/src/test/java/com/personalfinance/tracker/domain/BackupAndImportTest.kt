package com.personalfinance.tracker.domain

import com.personalfinance.tracker.domain.model.BackupSnapshot
import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.util.BackupJsonCodec
import com.personalfinance.tracker.domain.util.CsvExporter
import com.personalfinance.tracker.domain.util.CsvImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupAndImportTest {

    @Test
    fun backupJsonCodec_roundTripsTransactionsBudgetsAndUnicodeExactly() {
        val original = BackupSnapshot(
            exportedAtIso = "2026-12-26T00:50:00Z",
            currencyCode = "EGP",
            transactions = listOf(
                Transaction(
                    id = 10L,
                    type = TransactionType.INCOME,
                    amountMinorUnits = 2_500_075L,
                    category = Category.SALARY,
                    note = "راتب \"ديسمبر\" \\ صافي",
                    date = LocalDate.of(2026, 12, 1)
                ),
                Transaction(
                    id = 11L,
                    type = TransactionType.EXPENSE,
                    amountMinorUnits = 12_550L,
                    category = Category.FOOD,
                    note = "Line 1\nLine 2, groceries",
                    date = LocalDate.of(2026, 12, 25)
                )
            ),
            budgets = mapOf(
                BudgetProgress.OVERALL_KEY to 1_000_000L,
                Category.FOOD.name to 350_000L
            )
        )

        val encoded = BackupJsonCodec.encode(original)
        val decoded = BackupJsonCodec.decode(encoded)

        assertEquals(original.schemaVersion, decoded.schemaVersion)
        assertEquals(original.currencyCode, decoded.currencyCode)
        assertEquals(original.budgets, decoded.budgets)
        assertEquals(2, decoded.transactions.size)
        assertEquals(2_500_075L, decoded.transactions[0].amountMinorUnits)
        assertEquals("راتب \"ديسمبر\" \\ صافي", decoded.transactions[0].note)
        assertEquals("Line 1\nLine 2, groceries", decoded.transactions[1].note)
        assertEquals(LocalDate.of(2026, 12, 25), decoded.transactions[1].date)
    }

    @Test(expected = IllegalArgumentException::class)
    fun backupJsonCodec_rejectsUnsupportedSchemaVersion() {
        val badJson = """{"schemaVersion":99,"budgets":{},"transactions":[]}"""
        BackupJsonCodec.decode(badJson)
    }

    @Test
    fun csvImporter_roundTripsExportedCsvIncludingArabicAndFormulaNotes() {
        val txs = listOf(
            Transaction(
                id = 1L,
                type = TransactionType.INCOME,
                amountMinorUnits = 1_200_000L,
                category = Category.SALARY,
                note = "Monthly salary",
                date = LocalDate.of(2026, 12, 1)
            ),
            Transaction(
                id = 2L,
                type = TransactionType.EXPENSE,
                amountMinorUnits = 12_550L,
                category = Category.FOOD,
                note = "كشري, \"التحرير\"",
                date = LocalDate.of(2026, 12, 25)
            ),
            Transaction(
                id = 3L,
                type = TransactionType.EXPENSE,
                amountMinorUnits = 5_000L,
                category = Category.OTHER,
                note = "=SUM(A1:A2)",
                date = LocalDate.of(2026, 12, 24)
            )
        )

        val csv = CsvExporter.buildCsv(txs)
        val imported = CsvImporter.parseCsv(csv)

        assertEquals(0, imported.skippedRows)
        assertEquals(3, imported.transactions.size)
        val food = imported.transactions.first { it.category == Category.FOOD }
        assertEquals(12_550L, food.amountMinorUnits)
        assertEquals("كشري, \"التحرير\"", food.note)
        val formulaTx = imported.transactions.first { it.category == Category.OTHER }
        assertEquals("=SUM(A1:A2)", formulaTx.note)
    }

    @Test
    fun csvImporter_skipsMalformedRowsGracefully() {
        val raw = """
            Date,Type,Category,Amount (EGP),Note
            2026-12-25,Expense,Food,75.50,Lunch
            not-a-date,Expense,Food,50.00,Bad date
            2026-12-25,Expense,Food,0.00,Zero amount
            2026-12-25,Income,Salary,EGP 5000.00,Bonus
        """.trimIndent()

        val result = CsvImporter.parseCsv(raw)
        assertEquals(2, result.transactions.size)
        assertEquals(2, result.skippedRows)
        assertTrue(result.transactions.any { it.amountMinorUnits == 7_550L })
        assertTrue(result.transactions.any { it.amountMinorUnits == 500_000L })
    }
}
