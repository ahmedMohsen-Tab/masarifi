package com.personalfinance.tracker.domain.model

data class BackupSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtIso: String,
    val currencyCode: String,
    val transactions: List<Transaction>,
    val budgets: Map<String, Long>,
    val wallets: List<Wallet> = emptyList(),
    val customCategories: List<CategoryItem> = emptyList(),
    val recurringItems: List<RecurringItem> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}
