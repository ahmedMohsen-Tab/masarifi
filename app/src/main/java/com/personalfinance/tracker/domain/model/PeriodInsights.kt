package com.personalfinance.tracker.domain.model

import java.time.LocalDate

enum class InsightRange {
    THIS_WEEK,
    LAST_30_DAYS,
    SELECTED_MONTH,
    THIS_YEAR
}

data class PeriodInsights(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val dayCount: Long,
    val totalIncomeMinor: Long,
    val totalExpenseMinor: Long,
    val netBalanceMinor: Long,
    val averageDailySpendMinor: Long,
    val transactionCount: Int,
    val biggestExpense: Transaction?,
    val highestSpendingDay: LocalDate?,
    val highestSpendingDayMinor: Long,
    val categoryBreakdowns: List<CategorySpending>
)
