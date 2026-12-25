package com.personalfinance.tracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey
    val budgetKey: String,
    val limitMinorUnits: Long
)
