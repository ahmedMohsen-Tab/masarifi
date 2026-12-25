package com.personalfinance.tracker.domain.model

import java.time.LocalDate

data class Transaction(
    val id: Long = 0L,
    val type: TransactionType,
    val amountMinorUnits: Long,
    val category: Category,
    val note: String,
    val date: LocalDate
)
