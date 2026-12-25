package com.personalfinance.tracker.domain.model

import java.time.YearMonth

data class RecurringItem(
    val id: Long = 0L,
    val title: String,
    val type: TransactionType,
    val amountMinorUnits: Long,
    val categoryKey: String,
    val walletId: Long = Wallet.DEFAULT_WALLET_ID,
    val dayOfMonth: Int = 1,
    val note: String = "",
    val lastLoggedYearMonth: String? = null
) {
    fun isLoggedFor(yearMonth: YearMonth): Boolean = lastLoggedYearMonth == yearMonth.toString()
}
