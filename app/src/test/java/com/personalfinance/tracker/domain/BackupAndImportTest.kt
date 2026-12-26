package com.personalfinance.tracker.domain

import com.personalfinance.tracker.domain.model.BackupSnapshot
import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.CategoryScope
import com.personalfinance.tracker.domain.model.FavoriteTemplate
import com.personalfinance.tracker.domain.model.RecurringItem
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.util.BackupCompression
import com.personalfinance.tracker.domain.util.BackupJsonCodec
import com.personalfinance.tracker.domain.util.CsvExporter
import com.personalfinance.tracker.domain.util.CsvImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupAndImportTest {

    @Test
    fun backupJsonCodec_roundTripsV2WalletsCustomCategoriesRecurringAndTransactions() {
        val gym = CategoryItem("CUSTOM_GYM", "Gym", 0xFF00838F, CategoryScope.EXPENSE, isCustom = true)
        val wallets = listOf(
            Wallet(1L, "Cash", Wallet.ICON_CASH, 0xFF2E7D32),
            Wallet(2L, "InstaPay", Wallet.ICON_EWALLET, 0xFF6A1B9A)
        )
        val recurring = listOf(
            RecurringItem(
                id = 1L,
                title = "Home Internet",
                type = TransactionType.EXPENSE,
                amountMinorUnits = 45_000L,
                categoryKey = Category.BILLS.name,
                walletId = 2L,
                dayOfMonth = 5,
                note = "WE Fiber",
                lastLoggedYearMonth = "2026-12"
            )
        )
        val original = BackupSnapshot(
            exportedAtIso = "2026-12-26T00:50:00Z",
            currencyCode = "EGP",
            transactions = listOf(
                Transaction(
                    id = 10L,
                    type = TransactionType.INCOME,
                    amountMinorUnits = 2_500_075L,
                    category = Category.SALARY,
                    categoryKey = Category.SALARY.name,
                    walletId = 2L,
                    toWalletId = null,
                    note = "راتب \"ديسمبر\" \\ صافي",
                    date = LocalDate.of(2026, 12, 1),
                    tags = listOf("work", "bonus")
                ),
                Transaction(
                    id = 11L,
                    type = TransactionType.EXPENSE,
                    amountMinorUnits = 60_000L,
                    category = Category.OTHER,
                    categoryKey = gym.key,
                    walletId = 1L,
                    toWalletId = null,
                    note = "Line 1\nLine 2, gym",
                    date = LocalDate.of(2026, 12, 25)
                ),
                Transaction(
                    id = 12L,
                    type = TransactionType.TRANSFER,
                    amountMinorUnits = 100_000L,
                    category = Category.OTHER,
                    categoryKey = CategoryItem.TRANSFER_CATEGORY.key,
                    walletId = 2L,
                    toWalletId = 1L,
                    note = "ATM",
                    date = LocalDate.of(2026, 12, 25)
                )
            ),
            budgets = mapOf(
                BudgetProgress.OVERALL_KEY to 1_000_000L,
                gym.key to 80_000L
            ),
            wallets = wallets,
            customCategories = listOf(gym),
            recurringItems = recurring,
            favoriteTemplates = listOf(
                FavoriteTemplate(
                    id = 1L,
                    title = "Morning Coffee",
                    type = TransactionType.EXPENSE,
                    amountMinorUnits = 4_500L,
                    categoryKey = Category.FOOD.name,
                    walletId = 1L,
                    note = "Morning Coffee",
                    tags = listOf("daily")
                )
            )
        )

        val encoded = BackupJsonCodec.encode(original)
        val decoded = BackupJsonCodec.decode(encoded)

        assertEquals(BackupSnapshot.CURRENT_SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals(original.budgets, decoded.budgets)
        assertEquals(2, decoded.wallets.size)
        assertEquals("InstaPay", decoded.wallets[1].name)
        assertEquals(1, decoded.customCategories.size)
        assertEquals("Gym", decoded.customCategories[0].displayName)
        assertEquals(1, decoded.recurringItems.size)
        assertEquals("Home Internet", decoded.recurringItems[0].title)
        assertEquals("2026-12", decoded.recurringItems[0].lastLoggedYearMonth)
        assertEquals(1, decoded.favoriteTemplates.size)
        assertEquals("Morning Coffee", decoded.favoriteTemplates[0].title)
        assertEquals(4_500L, decoded.favoriteTemplates[0].amountMinorUnits)
        assertEquals(listOf("daily"), decoded.favoriteTemplates[0].tags)
        assertEquals(3, decoded.transactions.size)
        assertEquals(2_500_075L, decoded.transactions[0].amountMinorUnits)
        assertEquals("راتب \"ديسمبر\" \\ صافي", decoded.transactions[0].note)
        assertEquals(listOf("work", "bonus"), decoded.transactions[0].tags)
        assertEquals(gym.key, decoded.transactions[1].categoryKey)
        assertEquals(TransactionType.TRANSFER, decoded.transactions[2].type)
        assertEquals(1L, decoded.transactions[2].toWalletId)
    }

    @Test
    fun backupJsonCodec_remainsBackwardsCompatibleWithV1Backups() {
        val v1Json = """
            {
              "schemaVersion": 1,
              "exportedAt": "2026-12-25T10:00:00Z",
              "currency": "EGP",
              "budgets": { "OVERALL": 500000 },
              "transactions": [
                {
                  "type": "EXPENSE",
                  "amountMinorUnits": 12550,
                  "category": "FOOD",
                  "note": "Lunch",
                  "dateEpochDay": 20447
                }
              ]
            }
        """.trimIndent()

        val decoded = BackupJsonCodec.decode(v1Json)
        assertEquals(1, decoded.schemaVersion)
        assertEquals(1, decoded.transactions.size)
        assertEquals(Wallet.DEFAULT_WALLET_ID, decoded.transactions[0].walletId)
        assertEquals(500_000L, decoded.budgets["OVERALL"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun backupJsonCodec_rejectsUnsupportedSchemaVersion() {
        val badJson = """{"schemaVersion":99,"budgets":{},"transactions":[]}"""
        BackupJsonCodec.decode(badJson)
    }

    @Test
    fun csvImporter_roundTripsExportedCsvIncludingWalletsAndTransfers() {
        val wallets = listOf(Wallet(1L, "Cash"), Wallet(2L, "Bank Card"))
        val txs = listOf(
            Transaction(1L, TransactionType.INCOME, 1_200_000L, Category.SALARY, Category.SALARY.name, 2L, null, "Monthly salary", LocalDate.of(2026, 12, 1)),
            Transaction(2L, TransactionType.EXPENSE, 12_550L, Category.FOOD, Category.FOOD.name, 1L, null, "كشري, \"التحرير\"", LocalDate.of(2026, 12, 25), tags = listOf("lunch", "team")),
            Transaction(3L, TransactionType.EXPENSE, 5_000L, Category.OTHER, Category.OTHER.name, 1L, null, "=SUM(A1:A2)", LocalDate.of(2026, 12, 24)),
            Transaction(4L, TransactionType.TRANSFER, 200_000L, Category.OTHER, CategoryItem.TRANSFER_CATEGORY.key, 2L, 1L, "ATM", LocalDate.of(2026, 12, 23))
        )

        val csv = CsvExporter.buildCsv(txs, CategoryItem.BUILT_IN, wallets)
        val imported = CsvImporter.parseCsv(csv, CategoryItem.BUILT_IN, wallets)

        assertEquals(0, imported.skippedRows)
        assertEquals(4, imported.transactions.size)
        val food = imported.transactions.first { it.categoryKey == Category.FOOD.name }
        assertEquals(12_550L, food.amountMinorUnits)
        assertEquals("كشري, \"التحرير\"", food.note)
        assertEquals(listOf("lunch", "team"), food.tags)
        val formulaTx = imported.transactions.first { it.categoryKey == Category.OTHER.name }
        assertEquals("=SUM(A1:A2)", formulaTx.note)
        val transfer = imported.transactions.first { it.type == TransactionType.TRANSFER }
        assertEquals(2L, transfer.walletId)
        assertEquals(1L, transfer.toWalletId)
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

    @Test
    fun backupCompression_shrinksPayloadAndRoundTripsUnicodeJsonLosslessly() {
        val sampleTxs = (1..80).map { i ->
            Transaction(
                id = i.toLong(),
                type = if (i % 5 == 0) TransactionType.INCOME else TransactionType.EXPENSE,
                amountMinorUnits = i * 1_250L,
                category = Category.FOOD,
                categoryKey = Category.FOOD.name,
                walletId = 1L,
                toWalletId = null,
                note = "مصروف رقم $i • Groceries & Coffee",
                date = LocalDate.of(2026, 12, 1).plusDays((i % 25).toLong()),
                tags = listOf("daily", "food")
            )
        }
        val snapshot = BackupSnapshot(
            exportedAtIso = "2026-12-26T18:30:00Z",
            currencyCode = "EGP",
            transactions = sampleTxs,
            budgets = mapOf(BudgetProgress.OVERALL_KEY to 1_500_000L)
        )
        val rawJson = BackupJsonCodec.encode(snapshot)
        val compressed = BackupCompression.compressToBase64(rawJson)
        val decompressed = BackupCompression.decompressFromBase64(compressed)

        assertTrue(compressed.length < rawJson.length / 2)
        assertEquals(rawJson, decompressed)
        assertEquals(80, BackupJsonCodec.decode(decompressed).transactions.size)
    }
}
