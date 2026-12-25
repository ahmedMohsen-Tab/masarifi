package com.personalfinance.tracker.domain.util

import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.CategorySpending
import com.personalfinance.tracker.domain.model.MonthComparison
import com.personalfinance.tracker.domain.model.MonthlySummary
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import java.math.BigInteger

/**
 * Pure integer financial calculations (no Float or Double currency math, overflow-safe via BigInteger).
 */
object FinanceCalculator {

    private val BIG_100 = BigInteger.valueOf(100L)
    private val BIG_80 = BigInteger.valueOf(80L)
    private val BIG_2 = BigInteger.valueOf(2L)
    private val MAX_DISPLAY_PERCENT = BigInteger.valueOf(9999L)

    fun calculateMonthlySummary(transactions: List<Transaction>): MonthlySummary {
        var totalIncome = 0L
        var totalExpense = 0L
        val expensesByCategory = mutableMapOf<Category, Long>()

        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    totalIncome = saturatingAdd(totalIncome, tx.amountMinorUnits)
                }
                TransactionType.EXPENSE -> {
                    totalExpense = saturatingAdd(totalExpense, tx.amountMinorUnits)
                    val current = expensesByCategory[tx.category] ?: 0L
                    expensesByCategory[tx.category] = saturatingAdd(current, tx.amountMinorUnits)
                }
            }
        }

        val totalExpenseBig = BigInteger.valueOf(totalExpense)
        val halfTotalBig = totalExpenseBig.divide(BIG_2)

        val breakdowns = expensesByCategory.entries
            .sortedByDescending { it.value }
            .map { (category, amount) ->
                val pct = if (totalExpense > 0L) {
                    BigInteger.valueOf(amount)
                        .multiply(BIG_100)
                        .add(halfTotalBig)
                        .divide(totalExpenseBig)
                        .toInt()
                        .coerceIn(0, 100)
                } else {
                    0
                }
                CategorySpending(
                    category = category,
                    totalMinorUnits = amount,
                    percentageOfExpenses = pct
                )
            }

        return MonthlySummary(
            totalIncomeMinor = totalIncome,
            totalExpenseMinor = totalExpense,
            netBalanceMinor = saturatingSubtract(totalIncome, totalExpense),
            categoryBreakdowns = breakdowns
        )
    }

    fun calculateBudgetProgress(
        budgetKey: String,
        label: String,
        category: Category?,
        spentMinorUnits: Long,
        limitMinorUnits: Long
    ): BudgetProgress {
        if (limitMinorUnits <= 0L) {
            return BudgetProgress(
                budgetKey = budgetKey,
                label = label,
                category = category,
                limitMinorUnits = 0L,
                spentMinorUnits = spentMinorUnits,
                percentUsed = 0,
                status = BudgetStatus.UNSET
            )
        }

        val safeSpent = spentMinorUnits.coerceAtLeast(0L)
        val spentBig = BigInteger.valueOf(safeSpent)
        val limitBig = BigInteger.valueOf(limitMinorUnits)

        val percentBig = spentBig.multiply(BIG_100).divide(limitBig)
        val percentUsed = percentBig.min(MAX_DISPLAY_PERCENT).toInt().coerceAtLeast(0)

        val status = when {
            spentBig >= limitBig -> BudgetStatus.EXCEEDED
            spentBig.multiply(BIG_100) >= limitBig.multiply(BIG_80) -> BudgetStatus.WARNING
            else -> BudgetStatus.NORMAL
        }

        return BudgetProgress(
            budgetKey = budgetKey,
            label = label,
            category = category,
            limitMinorUnits = limitMinorUnits,
            spentMinorUnits = safeSpent,
            percentUsed = percentUsed,
            status = status
        )
    }

    /**
     * Compares current month's expenses to the previous month's expenses using exact BigInteger math.
     * Returns null when the previous month had no recorded expenses.
     */
    fun calculateMonthComparison(
        currentExpenseMinor: Long,
        previousExpenseMinor: Long
    ): MonthComparison? {
        if (previousExpenseMinor <= 0L) return null
        val safeCurrent = currentExpenseMinor.coerceAtLeast(0L)
        val delta = saturatingSubtract(safeCurrent, previousExpenseMinor)
        val absDeltaBig = BigInteger.valueOf(delta).abs()
        val prevBig = BigInteger.valueOf(previousExpenseMinor)
        val halfPrev = prevBig.divide(BIG_2)
        val pct = absDeltaBig
            .multiply(BIG_100)
            .add(halfPrev)
            .divide(prevBig)
            .min(MAX_DISPLAY_PERCENT)
            .toInt()
            .coerceAtLeast(0)

        return MonthComparison(
            previousMonthExpenseMinor = previousExpenseMinor,
            deltaMinor = delta,
            percentChange = pct
        )
    }

    private fun saturatingAdd(a: Long, b: Long): Long = try {
        Math.addExact(a, b)
    } catch (_: ArithmeticException) {
        if (b >= 0L) Long.MAX_VALUE else Long.MIN_VALUE
    }

    private fun saturatingSubtract(a: Long, b: Long): Long = try {
        Math.subtractExact(a, b)
    } catch (_: ArithmeticException) {
        if (b >= 0L) Long.MIN_VALUE else Long.MAX_VALUE
    }
}
