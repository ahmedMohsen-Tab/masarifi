package com.personalfinance.tracker.domain.model

data class CategorySpending(
    val category: Category,
    val totalMinorUnits: Long,
    val percentageOfExpenses: Int
)
