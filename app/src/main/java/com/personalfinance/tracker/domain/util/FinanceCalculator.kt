package com.personalfinance.tracker.domain.util

import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.CategorySpending
import com.personalfinance.tracker.domain.model.DebtDirection
import com.personalfinance.tracker.domain.model.DebtRecord
import com.personalfinance.tracker.domain.model.MonthComparison
import com.personalfinance.tracker.domain.model.MonthlySummary
import com.personalfinance.tracker.domain.model.MonthlyTrendPoint
import com.personalfinance.tracker.domain.model.NetWorthBreakdown
import com.personalfinance.tracker.domain.model.PeriodInsights
import com.personalfinance.tracker.domain.model.SavingsGoal
import com.personalfinance.tracker.domain.model.SplitBillBreakdown
import com.personalfinance.tracker.domain.model.SplitBillShare
import com.personalfinance.tracker.domain.model.TagSpending
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.model.WalletBalance
import java.math.BigInteger
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Pure integer financial calculations (no Float or Double currency math, overflow-safe via BigInteger).
 */
object FinanceCalculator {

    private val BIG_100 = BigInteger.valueOf(100L)
    private val BIG_80 = BigInteger.valueOf(80L)
    private val BIG_2 = BigInteger.valueOf(2L)
    private val MAX_DISPLAY_PERCENT = BigInteger.valueOf(9999L)

    fun calculateMonthlySummary(
        transactions: List<Transaction>,
        allCategories: List<CategoryItem> = CategoryItem.BUILT_IN
    ): MonthlySummary {
        var totalIncome = 0L
        var totalExpense = 0L
        val expensesByCategoryKey = mutableMapOf<String, Long>()

        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    totalIncome = saturatingAdd(totalIncome, tx.amountMinorUnits)
                }
                TransactionType.EXPENSE -> {
                    totalExpense = saturatingAdd(totalExpense, tx.amountMinorUnits)
                    val key = tx.categoryKey
                    val current = expensesByCategoryKey[key] ?: 0L
                    expensesByCategoryKey[key] = saturatingAdd(current, tx.amountMinorUnits)
                }
                TransactionType.TRANSFER -> {
                    // Internal transfers move money between wallets without changing income/expense totals.
                }
            }
        }

        val totalExpenseBig = BigInteger.valueOf(totalExpense)
        val halfTotalBig = totalExpenseBig.divide(BIG_2)

        val breakdowns = expensesByCategoryKey.entries
            .sortedByDescending { it.value }
            .map { (key, amount) ->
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
                    category = CategoryItem.resolve(key, allCategories),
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
        category: CategoryItem?,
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

    /**
     * Computes exact wallet balances across all recorded transactions (including transfers).
     */
    fun calculateWalletBalances(
        wallets: List<Wallet>,
        allTransactions: List<Transaction>
    ): List<WalletBalance> {
        val totals = LinkedHashMap<Long, Long>(wallets.size)
        for (w in wallets) {
            totals[w.id] = 0L
        }

        for (tx in allTransactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    val cur = totals[tx.walletId] ?: 0L
                    totals[tx.walletId] = saturatingAdd(cur, tx.amountMinorUnits)
                }
                TransactionType.EXPENSE -> {
                    val cur = totals[tx.walletId] ?: 0L
                    totals[tx.walletId] = saturatingSubtract(cur, tx.amountMinorUnits)
                }
                TransactionType.TRANSFER -> {
                    val fromCur = totals[tx.walletId] ?: 0L
                    totals[tx.walletId] = saturatingSubtract(fromCur, tx.amountMinorUnits)
                    val destId = tx.toWalletId
                    if (destId != null && destId != tx.walletId) {
                        val toCur = totals[destId] ?: 0L
                        totals[destId] = saturatingAdd(toCur, tx.amountMinorUnits)
                    }
                }
            }
        }

        return wallets.map { wallet ->
            WalletBalance(
                wallet = wallet,
                balanceMinorUnits = totals[wallet.id] ?: 0L
            )
        }
    }

    /**
     * Aggregates exact monthly income and expenses for the 6-month window ending at [endMonth].
     */
    fun calculateSixMonthTrend(
        transactions: List<Transaction>,
        endMonth: YearMonth
    ): List<MonthlyTrendPoint> {
        val months = (5 downTo 0).map { offset -> endMonth.minusMonths(offset.toLong()) }
        val incomeMap = HashMap<YearMonth, Long>(6)
        val expenseMap = HashMap<YearMonth, Long>(6)
        val monthSet = months.toHashSet()

        for (tx in transactions) {
            val ym = YearMonth.from(tx.date)
            if (ym !in monthSet) continue
            when (tx.type) {
                TransactionType.INCOME -> {
                    incomeMap[ym] = saturatingAdd(incomeMap[ym] ?: 0L, tx.amountMinorUnits)
                }
                TransactionType.EXPENSE -> {
                    expenseMap[ym] = saturatingAdd(expenseMap[ym] ?: 0L, tx.amountMinorUnits)
                }
                TransactionType.TRANSFER -> Unit
            }
        }

        return months.map { ym ->
            MonthlyTrendPoint(
                yearMonth = ym,
                incomeMinor = incomeMap[ym] ?: 0L,
                expenseMinor = expenseMap[ym] ?: 0L
            )
        }
    }

    /**
     * Computes exact integer financial insights over an inclusive date range from startDate to endDate.
     */
    fun calculatePeriodInsights(
        allTransactions: List<Transaction>,
        startDate: LocalDate,
        endDate: LocalDate,
        allCategories: List<CategoryItem> = CategoryItem.BUILT_IN,
        tagFilter: String? = null
    ): PeriodInsights {
        val safeEnd = if (endDate.isBefore(startDate)) startDate else endDate
        val normalizedTag = tagFilter?.trim()?.removePrefix("#")?.lowercase()?.takeIf { it.isNotEmpty() }
        val inDateRange = allTransactions.filter { tx ->
            !tx.date.isBefore(startDate) && !tx.date.isAfter(safeEnd)
        }
        val inRange = if (normalizedTag == null) {
            inDateRange
        } else {
            inDateRange.filter { normalizedTag in it.tags }
        }
        val summary = calculateMonthlySummary(inRange, allCategories)
        val dayCount = (ChronoUnit.DAYS.between(startDate, safeEnd) + 1L).coerceAtLeast(1L)
        val avgDailySpend = summary.totalExpenseMinor / dayCount

        var biggestExpense: Transaction? = null
        val spentByDay = mutableMapOf<LocalDate, Long>()

        for (tx in inRange) {
            if (tx.type == TransactionType.EXPENSE) {
                if (biggestExpense == null || tx.amountMinorUnits > biggestExpense.amountMinorUnits) {
                    biggestExpense = tx
                }
                val cur = spentByDay[tx.date] ?: 0L
                spentByDay[tx.date] = saturatingAdd(cur, tx.amountMinorUnits)
            }
        }

        // Compute per-tag expense breakdown across the full selected date range so users can compare #tags.
        val tagTotals = mutableMapOf<String, Long>()
        val tagCounts = mutableMapOf<String, Int>()
        for (tx in inDateRange) {
            if (tx.type == TransactionType.EXPENSE && tx.tags.isNotEmpty()) {
                for (tag in tx.tags) {
                    tagTotals[tag] = saturatingAdd(tagTotals[tag] ?: 0L, tx.amountMinorUnits)
                    tagCounts[tag] = (tagCounts[tag] ?: 0) + 1
                }
            }
        }
        val tagBreakdowns = tagTotals.entries
            .map { (tag, total) ->
                TagSpending(
                    tag = tag,
                    totalExpenseMinor = total,
                    transactionCount = tagCounts[tag] ?: 0
                )
            }
            .sortedByDescending { it.totalExpenseMinor }

        val topDayEntry = spentByDay.entries.maxByOrNull { it.value }

        return PeriodInsights(
            startDate = startDate,
            endDate = safeEnd,
            dayCount = dayCount,
            totalIncomeMinor = summary.totalIncomeMinor,
            totalExpenseMinor = summary.totalExpenseMinor,
            netBalanceMinor = summary.netBalanceMinor,
            averageDailySpendMinor = avgDailySpend,
            transactionCount = inRange.size,
            biggestExpense = biggestExpense,
            highestSpendingDay = topDayEntry?.key,
            highestSpendingDayMinor = topDayEntry?.value ?: 0L,
            categoryBreakdowns = summary.categoryBreakdowns,
            tagBreakdowns = tagBreakdowns,
            activeTagFilter = normalizedTag
        )
    }

    /**
     * Calculates exact Net Worth = Wallets + Savings Goals + Owed to me - I owe.
     */
    fun calculateNetWorthBreakdown(
        walletBalances: List<WalletBalance>,
        savingsGoals: List<SavingsGoal>,
        debts: List<DebtRecord>
    ): NetWorthBreakdown {
        var walletsTotal = 0L
        for (wb in walletBalances) {
            walletsTotal = saturatingAdd(walletsTotal, wb.balanceMinorUnits)
        }
        var goalsTotal = 0L
        for (goal in savingsGoals) {
            goalsTotal = saturatingAdd(goalsTotal, goal.savedMinorUnits.coerceAtLeast(0L))
        }
        var owedToMe = 0L
        var iOwe = 0L
        for (debt in debts) {
            if (debt.isFullyPaid) continue
            when (debt.direction) {
                DebtDirection.OWED_TO_ME -> owedToMe = saturatingAdd(owedToMe, debt.remainingMinorUnits)
                DebtDirection.I_OWE -> iOwe = saturatingAdd(iOwe, debt.remainingMinorUnits)
            }
        }
        val assets = saturatingAdd(saturatingAdd(walletsTotal, goalsTotal), owedToMe)
        val total = saturatingSubtract(assets, iOwe)
        return NetWorthBreakdown(
            walletsTotalMinor = walletsTotal,
            savingsGoalsMinor = goalsTotal,
            owedToMeMinor = owedToMe,
            iOweMinor = iOwe,
            totalNetWorthMinor = total
        )
    }

    /**
     * Splits a bill equally using exact integer minor units so zero piasters are ever lost.
     * Any remainder piasters are assigned to the payer's share (or first friend if payer excluded).
     */
    fun calculateEqualSplit(
        totalMinorUnits: Long,
        friendNames: List<String>,
        includeSelf: Boolean = true
    ): SplitBillBreakdown? {
        val cleanedFriends = friendNames.map { it.trim() }.filter { it.isNotEmpty() }
        val totalPeople = cleanedFriends.size + if (includeSelf) 1 else 0
        if (totalMinorUnits <= 0L || totalPeople <= 0) return null

        val baseShare = totalMinorUnits / totalPeople.toLong()
        val remainder = totalMinorUnits % totalPeople.toLong()

        val myShare = if (includeSelf) baseShare + remainder else 0L
        val friendShares = cleanedFriends.mapIndexed { idx, name ->
            val extra = if (!includeSelf && idx == 0) remainder else 0L
            SplitBillShare(personName = name, amountMinorUnits = baseShare + extra)
        }

        return SplitBillBreakdown(
            totalMinorUnits = totalMinorUnits,
            myShareMinorUnits = myShare,
            friendShares = friendShares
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
