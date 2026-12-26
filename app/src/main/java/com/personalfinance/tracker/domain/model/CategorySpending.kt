package com.personalfinance.tracker.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class CategorySpending(
    val category: CategoryItem,
    val totalMinorUnits: Long,
    val percentageOfExpenses: Int
)
