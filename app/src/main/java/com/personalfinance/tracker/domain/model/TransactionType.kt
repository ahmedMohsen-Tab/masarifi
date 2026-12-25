package com.personalfinance.tracker.domain.model

enum class TransactionType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense");

    companion object {
        fun fromNameOrDefault(name: String): TransactionType =
            entries.firstOrNull { it.name == name } ?: EXPENSE
    }
}
