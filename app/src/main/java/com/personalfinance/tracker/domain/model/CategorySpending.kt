package com.personalfinance.tracker.domain.model

data class CategorySpending(
    val category: CategoryItem,
    val totalMinorUnits: Long,
    val percentageOfExpenses: Int
)
