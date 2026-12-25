package com.personalfinance.tracker.domain

import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.util.CsvExporter
import com.personalfinance.tracker.domain.util.FinanceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FinanceCalculatorTest {

    @Test
    fun calculateMonthlySummary_computesExactIncomeExpenseNetAndBreakdown() {
        val today = LocalDate.of(2026, 12, 25)
        val transactions = listOf(
            Transaction(1L, TransactionType.INCOME, 1_500_000L, Category.SALARY, "Monthly salary", today),
            Transaction(2L, TransactionType.EXPENSE, 300_050L, Category.FOOD, "Groceries", today),
            Transaction(3L, TransactionType.EXPENSE, 100_025L, Category.FOOD, "Coffee", today),
            Transaction(4L, TransactionType.EXPENSE, 100_025L, Category.TRANSPORT, "Metro", today)
        )

        val summary = FinanceCalculator.calculateMonthlySummary(transactions)

        assertEquals(1_500_000L, summary.totalIncomeMinor)
        assertEquals(500_100L, summary.totalExpenseMinor)
        assertEquals(999_900L, summary.netBalanceMinor)
        assertEquals(2, summary.categoryBreakdowns.size)
        assertEquals(Category.FOOD, summary.categoryBreakdowns[0].category)
        assertEquals(400_075L, summary.categoryBreakdowns[0].totalMinorUnits)
        assertEquals(80, summary.categoryBreakdowns[0].percentageOfExpenses)
        assertEquals(Category.TRANSPORT, summary.categoryBreakdowns[1].category)
        assertEquals(20, summary.categoryBreakdowns[1].percentageOfExpenses)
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
        val txs = listOf(
            Transaction(1L, TransactionType.EXPENSE, 12_550L, Category.FOOD, "كشري, \"التحرير\"", today),
            Transaction(2L, TransactionType.EXPENSE, 5_000L, Category.OTHER, "=SUM(A1:A2)", today)
        )
        val csv = CsvExporter.buildCsv(txs)
        assertTrue(csv.startsWith(CsvExporter.UTF8_BOM))
        assertTrue(csv.contains("Date,Type,Category,Amount (EGP),Note"))
        assertTrue(csv.contains("2026-12-25,Expense,Food,125.50,\"كشري, \"\"التحرير\"\"\""))
        assertTrue(csv.contains("2026-12-25,Expense,Other,50.00,'=SUM(A1:A2)"))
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
}
