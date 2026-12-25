package com.personalfinance.tracker.domain.model

import java.time.YearMonth

data class MonthlyTrendPoint(
    val yearMonth: YearMonth,
    val incomeMinor: Long,
    val expenseMinor: Long
)
