package com.personalfinance.tracker.domain.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate

enum class InsightRange {
    THIS_WEEK,
    LAST_30_DAYS,
    SELECTED_MONTH,
    THIS_YEAR,
    CUSTOM
}

@Immutable
data class NetWorthBreakdown(
    val walletsTotalMinor: Long = 0L,
    val savingsGoalsMinor: Long = 0L,
    val owedToMeMinor: Long = 0L,
    val iOweMinor: Long = 0L,
    val totalNetWorthMinor: Long = 0L
)

@Immutable
data class TagSpending(
    val tag: String,
    val totalExpenseMinor: Long,
    val transactionCount: Int
)

@Immutable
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
    val categoryBreakdowns: List<CategorySpending>,
    val tagBreakdowns: List<TagSpending> = emptyList(),
    val activeTagFilter: String? = null
)
