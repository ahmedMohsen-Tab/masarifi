package com.personalfinance.tracker.domain.model

data class MonthComparison(
    val previousMonthExpenseMinor: Long,
    val deltaMinor: Long,
    val percentChange: Int
) {
    val isSpendingLower: Boolean get() = deltaMinor < 0L
    val isSpendingHigher: Boolean get() = deltaMinor > 0L
    val isSame: Boolean get() = deltaMinor == 0L
}
