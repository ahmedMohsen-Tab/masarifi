package com.personalfinance.tracker.domain

import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.CategoryScope
import com.personalfinance.tracker.domain.model.DebtDirection
import com.personalfinance.tracker.domain.model.DebtRecord
import com.personalfinance.tracker.domain.model.SavingsGoal
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.model.WalletBalance
import com.personalfinance.tracker.domain.util.CsvExporter
import com.personalfinance.tracker.domain.util.FinanceCalculator
import com.personalfinance.tracker.domain.util.TagCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class FinanceCalculatorTest {

    @Test
    fun calculateMonthlySummary_computesExactIncomeExpenseNetAndCustomCategories_ignoringTransfers() {
        val today = LocalDate.of(2026, 12, 25)
        val gym = CategoryItem("CUSTOM_GYM", "Gym", 0xFF00838F, CategoryScope.EXPENSE, isCustom = true)
        val allCats = CategoryItem.BUILT_IN + gym
        val transactions = listOf(
            Transaction(1L, TransactionType.INCOME, 1_500_000L, Category.SALARY, Category.SALARY.name, 1L, null, "Monthly salary", today),
            Transaction(2L, TransactionType.EXPENSE, 300_050L, Category.FOOD, Category.FOOD.name, 1L, null, "Groceries", today),
            Transaction(3L, TransactionType.EXPENSE, 100_025L, Category.FOOD, Category.FOOD.name, 1L, null, "Coffee", today),
            Transaction(4L, TransactionType.EXPENSE, 100_025L, Category.OTHER, gym.key, 1L, null, "Monthly gym", today),
            Transaction(5L, TransactionType.TRANSFER, 250_000L, Category.OTHER, CategoryItem.TRANSFER_CATEGORY.key, 1L, 2L, "ATM", today)
        )

        val summary = FinanceCalculator.calculateMonthlySummary(transactions, allCats)

        assertEquals(1_500_000L, summary.totalIncomeMinor)
        assertEquals(500_100L, summary.totalExpenseMinor)
        assertEquals(999_900L, summary.netBalanceMinor)
        assertEquals(2, summary.categoryBreakdowns.size)
        assertEquals(Category.FOOD.name, summary.categoryBreakdowns[0].category.key)
        assertEquals(400_075L, summary.categoryBreakdowns[0].totalMinorUnits)
        assertEquals(80, summary.categoryBreakdowns[0].percentageOfExpenses)
        assertEquals("Gym", summary.categoryBreakdowns[1].category.displayName)
        assertEquals(20, summary.categoryBreakdowns[1].percentageOfExpenses)
    }

    @Test
    fun calculateWalletBalances_tracksIncomeExpenseAndTransfersExactly() {
        val wallets = listOf(
            Wallet(1L, "Cash", Wallet.ICON_CASH),
            Wallet(2L, "Bank Card", Wallet.ICON_CARD),
            Wallet(3L, "E-Wallet", Wallet.ICON_EWALLET)
        )
        val today = LocalDate.of(2026, 12, 25)
        val txs = listOf(
            Transaction(1L, TransactionType.INCOME, 1_000_000L, Category.SALARY, Category.SALARY.name, 2L, null, "Salary", today),
            Transaction(2L, TransactionType.TRANSFER, 300_000L, Category.OTHER, CategoryItem.TRANSFER_CATEGORY.key, 2L, 1L, "ATM", today),
            Transaction(3L, TransactionType.TRANSFER, 150_000L, Category.OTHER, CategoryItem.TRANSFER_CATEGORY.key, 2L, 3L, "InstaPay", today),
            Transaction(4L, TransactionType.EXPENSE, 50_000L, Category.FOOD, Category.FOOD.name, 1L, null, "Lunch", today)
        )

        val balances = FinanceCalculator.calculateWalletBalances(wallets, txs)
        assertEquals(250_000L, balances[0].balanceMinorUnits) // Cash: +300k - 50k
        assertEquals(550_000L, balances[1].balanceMinorUnits) // Bank: +1M - 300k - 150k
        assertEquals(150_000L, balances[2].balanceMinorUnits) // E-Wallet: +150k
        assertEquals(950_000L, balances.sumOf { it.balanceMinorUnits }) // Net total conserved
    }

    @Test
    fun calculateSixMonthTrend_returnsSixOrderedMonthsExcludingTransfers() {
        val endMonth = YearMonth.of(2026, 12)
        val txs = listOf(
            Transaction(1L, TransactionType.INCOME, 500_000L, Category.SALARY, Category.SALARY.name, 1L, null, "", LocalDate.of(2026, 7, 1)),
            Transaction(2L, TransactionType.EXPENSE, 200_000L, Category.FOOD, Category.FOOD.name, 1L, null, "", LocalDate.of(2026, 12, 10)),
            Transaction(3L, TransactionType.TRANSFER, 100_000L, Category.OTHER, CategoryItem.TRANSFER_CATEGORY.key, 1L, 2L, "", LocalDate.of(2026, 12, 11)),
            Transaction(4L, TransactionType.EXPENSE, 999_999L, Category.FOOD, Category.FOOD.name, 1L, null, "", LocalDate.of(2026, 6, 15))
        )

        val points = FinanceCalculator.calculateSixMonthTrend(txs, endMonth)
        assertEquals(6, points.size)
        assertEquals(YearMonth.of(2026, 7), points.first().yearMonth)
        assertEquals(500_000L, points.first().incomeMinor)
        assertEquals(YearMonth.of(2026, 12), points.last().yearMonth)
        assertEquals(200_000L, points.last().expenseMinor)
    }

    @Test
    fun calculateBudgetProgress_triggersWarningAt80AndExceededAt100_withoutOverflow() {
        val normal = FinanceCalculator.calculateBudgetProgress(
            BudgetProgress.OVERALL_KEY, "Overall", null,
            spentMinorUnits = 79_999L,
            limitMinorUnits = 100_000L
        )
        assertEquals(BudgetStatus.NORMAL, normal.status)

        val warningExact = FinanceCalculator.calculateBudgetProgress(
            BudgetProgress.OVERALL_KEY, "Overall", null,
            spentMinorUnits = 80_000L,
            limitMinorUnits = 100_000L
        )
        assertEquals(BudgetStatus.WARNING, warningExact.status)
        assertEquals(80, warningExact.percentUsed)

        val exceededExact = FinanceCalculator.calculateBudgetProgress(
            BudgetProgress.OVERALL_KEY, "Overall", null,
            spentMinorUnits = 100_000L,
            limitMinorUnits = 100_000L
        )
        assertEquals(BudgetStatus.EXCEEDED, exceededExact.status)
        assertEquals(100, exceededExact.percentUsed)

        val extremeHuge = FinanceCalculator.calculateBudgetProgress(
            BudgetProgress.OVERALL_KEY, "Overall", null,
            spentMinorUnits = Long.MAX_VALUE / 2L,
            limitMinorUnits = 1L
        )
        assertEquals(BudgetStatus.EXCEEDED, extremeHuge.status)
        assertEquals(9999, extremeHuge.percentUsed)

        val unset = FinanceCalculator.calculateBudgetProgress(
            BudgetProgress.OVERALL_KEY, "Overall", null,
            spentMinorUnits = 50_000L,
            limitMinorUnits = 0L
        )
        assertEquals(BudgetStatus.UNSET, unset.status)
    }

    @Test
    fun csvExporter_includesUtf8Bom_escapesQuotesAndFormulaPrefixes() {
        val today = LocalDate.of(2026, 12, 25)
        val wallets = listOf(Wallet(1L, "Cash"), Wallet(2L, "Bank Card"))
        val txs = listOf(
            Transaction(1L, TransactionType.EXPENSE, 12_550L, Category.FOOD, Category.FOOD.name, 1L, null, "كشري, \"التحرير\"", today, tags = listOf("travel", "urgent")),
            Transaction(2L, TransactionType.EXPENSE, 5_000L, Category.OTHER, Category.OTHER.name, 2L, null, "=SUM(A1:A2)", today)
        )
        val csv = CsvExporter.buildCsv(txs, CategoryItem.BUILT_IN, wallets)
        assertTrue(csv.startsWith(CsvExporter.UTF8_BOM))
        assertTrue(csv.contains("Date,Type,Category,Amount (EGP),Note,Wallet,Tags"))
        assertTrue(csv.contains("2026-12-25,Expense,Food,125.50,\"كشري, \"\"التحرير\"\"\",Cash,\"travel,urgent\""))
        assertTrue(csv.contains("2026-12-25,Expense,Other,50.00,'=SUM(A1:A2),Bank Card,"))
    }

    @Test
    fun calculateMonthComparison_computesExactPercentageDelta() {
        assertNull(FinanceCalculator.calculateMonthComparison(50_000L, 0L))

        val lower = FinanceCalculator.calculateMonthComparison(88_000L, 100_000L)
        assertNotNull(lower)
        assertTrue(lower!!.isSpendingLower)
        assertFalse(lower.isSpendingHigher)
        assertEquals(12, lower.percentChange)

        val higher = FinanceCalculator.calculateMonthComparison(125_000L, 100_000L)
        assertNotNull(higher)
        assertTrue(higher!!.isSpendingHigher)
        assertEquals(25, higher.percentChange)

        val same = FinanceCalculator.calculateMonthComparison(100_000L, 100_000L)
        assertNotNull(same)
        assertTrue(same!!.isSame)
        assertEquals(0, same.percentChange)
    }

    @Test
    fun calculatePeriodInsights_computesAvgDailyBiggestExpenseAndTopDay() {
        val start = LocalDate.of(2026, 12, 1)
        val end = LocalDate.of(2026, 12, 10) // 10 days inclusive
        val txs = listOf(
            Transaction(1L, TransactionType.INCOME, 500_000L, Category.SALARY, Category.SALARY.name, 1L, null, "Salary", LocalDate.of(2026, 12, 1)),
            Transaction(2L, TransactionType.EXPENSE, 40_000L, Category.FOOD, Category.FOOD.name, 1L, null, "Lunch", LocalDate.of(2026, 12, 2)),
            Transaction(3L, TransactionType.EXPENSE, 60_000L, Category.TRANSPORT, Category.TRANSPORT.name, 1L, null, "Fuel", LocalDate.of(2026, 12, 2)),
            Transaction(4L, TransactionType.EXPENSE, 80_000L, Category.BILLS, Category.BILLS.name, 1L, null, "Electricity", LocalDate.of(2026, 12, 5)),
            Transaction(5L, TransactionType.TRANSFER, 200_000L, Category.OTHER, CategoryItem.TRANSFER_CATEGORY.key, 1L, 2L, "ATM", LocalDate.of(2026, 12, 6)),
            Transaction(6L, TransactionType.EXPENSE, 900_000L, Category.SHOPPING, Category.SHOPPING.name, 1L, null, "Outside range", LocalDate.of(2026, 11, 20))
        )

        val insights = FinanceCalculator.calculatePeriodInsights(txs, start, end)
        assertEquals(10L, insights.dayCount)
        assertEquals(500_000L, insights.totalIncomeMinor)
        assertEquals(180_000L, insights.totalExpenseMinor)
        assertEquals(320_000L, insights.netBalanceMinor)
        assertEquals(18_000L, insights.averageDailySpendMinor)
        assertEquals(5, insights.transactionCount)
        assertEquals(4L, insights.biggestExpense?.id)
        assertEquals(LocalDate.of(2026, 12, 2), insights.highestSpendingDay)
        assertEquals(100_000L, insights.highestSpendingDayMinor)
    }

    @Test
    fun calculateEqualSplit_preservesExactMinorUnitsWithoutLostPiasters() {
        val splitWithSelf = FinanceCalculator.calculateEqualSplit(
            totalMinorUnits = 10_000L, // EGP 100.00
            friendNames = listOf("Ahmed", "Mona"),
            includeSelf = true
        )
        assertNotNull(splitWithSelf)
        val s1 = splitWithSelf!!
        assertEquals(10_000L, s1.totalMinorUnits)
        assertEquals(3_334L, s1.myShareMinorUnits)
        assertEquals(2, s1.friendShares.size)
        assertEquals(3_333L, s1.friendShares[0].amountMinorUnits)
        assertEquals(3_333L, s1.friendShares[1].amountMinorUnits)
        assertEquals(
            10_000L,
            s1.myShareMinorUnits + s1.friendShares.sumOf { it.amountMinorUnits }
        )

        val splitFriendsOnly = FinanceCalculator.calculateEqualSplit(
            totalMinorUnits = 10_000L,
            friendNames = listOf("Ahmed", "Mona", "Sara"),
            includeSelf = false
        )
        assertNotNull(splitFriendsOnly)
        val s2 = splitFriendsOnly!!
        assertEquals(0L, s2.myShareMinorUnits)
        assertEquals(3_334L, s2.friendShares[0].amountMinorUnits)
        assertEquals(3_333L, s2.friendShares[1].amountMinorUnits)
        assertEquals(3_333L, s2.friendShares[2].amountMinorUnits)
        assertEquals(10_000L, s2.friendShares.sumOf { it.amountMinorUnits })
    }

    @Test
    fun tagCodec_normalizesEncodesAndDecodesCleanly() {
        assertEquals("work", TagCodec.normalizeSingle("  #Work!! "))
        assertEquals("travel,urgent_1", TagCodec.encode(listOf("#Travel", "travel", " ", "#Urgent_1")))
        assertEquals(listOf("work", "travel"), TagCodec.decode("work, #travel, work"))
        assertTrue(TagCodec.decode("").isEmpty())
    }

    @Test
    fun calculateNetWorthBreakdown_combinesWalletsGoalsAndOpenDebtsExactly() {
        val wallets = listOf(
            WalletBalance(Wallet(1L, "Cash"), 500_000L),
            WalletBalance(Wallet(2L, "Bank"), 1_000_000L)
        )
        val goals = listOf(
            SavingsGoal(1L, "Emergency", targetMinorUnits = 500_000L, savedMinorUnits = 250_000L)
        )
        val debts = listOf(
            DebtRecord(1L, "Ali", DebtDirection.OWED_TO_ME, totalMinorUnits = 100_000L, paidMinorUnits = 20_000L),
            DebtRecord(2L, "Mona", DebtDirection.I_OWE, totalMinorUnits = 150_000L, paidMinorUnits = 50_000L),
            DebtRecord(3L, "Old", DebtDirection.I_OWE, totalMinorUnits = 999_999L, paidMinorUnits = 999_999L, isSettled = true)
        )

        val nw = FinanceCalculator.calculateNetWorthBreakdown(wallets, goals, debts)
        assertEquals(1_500_000L, nw.walletsTotalMinor)
        assertEquals(250_000L, nw.savingsGoalsMinor)
        assertEquals(80_000L, nw.owedToMeMinor)
        assertEquals(100_000L, nw.iOweMinor)
        // 1,500,000 + 250,000 + 80,000 - 100,000 = 1,730,000
        assertEquals(1_730_000L, nw.totalNetWorthMinor)
    }

    @Test
    fun calculatePeriodInsights_filtersByTagAndComputesTagBreakdowns() {
        val start = LocalDate.of(2026, 12, 1)
        val end = LocalDate.of(2026, 12, 10)
        val txs = listOf(
            Transaction(1L, TransactionType.EXPENSE, 120_000L, Category.TRANSPORT, Category.TRANSPORT.name, 1L, null, "Flight", LocalDate.of(2026, 12, 2), tags = listOf("travel", "work")),
            Transaction(2L, TransactionType.EXPENSE, 80_000L, Category.FOOD, Category.FOOD.name, 1L, null, "Hotel dinner", LocalDate.of(2026, 12, 3), tags = listOf("travel")),
            Transaction(3L, TransactionType.EXPENSE, 30_000L, Category.FOOD, Category.FOOD.name, 1L, null, "Office coffee", LocalDate.of(2026, 12, 4), tags = listOf("work"))
        )

        val allInsights = FinanceCalculator.calculatePeriodInsights(txs, start, end)
        assertEquals(2, allInsights.tagBreakdowns.size)
        assertEquals("travel", allInsights.tagBreakdowns[0].tag)
        assertEquals(200_000L, allInsights.tagBreakdowns[0].totalExpenseMinor)
        assertEquals(2, allInsights.tagBreakdowns[0].transactionCount)
        assertEquals("work", allInsights.tagBreakdowns[1].tag)
        assertEquals(150_000L, allInsights.tagBreakdowns[1].totalExpenseMinor)

        val travelOnly = FinanceCalculator.calculatePeriodInsights(txs, start, end, tagFilter = "#travel")
        assertEquals("travel", travelOnly.activeTagFilter)
        assertEquals(200_000L, travelOnly.totalExpenseMinor)
        assertEquals(2, travelOnly.transactionCount)
    }
}
