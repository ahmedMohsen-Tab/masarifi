package com.personalfinance.tracker.domain.model

import androidx.compose.runtime.Immutable

enum class BudgetStatus {
    UNSET,
    NORMAL,
    WARNING,
    EXCEEDED
}

@Immutable
data class BudgetProgress(
    val budgetKey: String,
    val label: String,
    val category: CategoryItem?,
    val limitMinorUnits: Long,
    val spentMinorUnits: Long,
    val percentUsed: Int,
    val status: BudgetStatus
) {
    val remainingMinorUnits: Long
        get() = limitMinorUnits - spentMinorUnits

    companion object {
        const val OVERALL_KEY = "OVERALL"
    }
}
