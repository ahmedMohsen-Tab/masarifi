package com.personalfinance.tracker.domain.model

data class MonthlySummary(
    val totalIncomeMinor: Long = 0L,
    val totalExpenseMinor: Long = 0L,
    val netBalanceMinor: Long = 0L,
    val categoryBreakdowns: List<CategorySpending> = emptyList()
)
