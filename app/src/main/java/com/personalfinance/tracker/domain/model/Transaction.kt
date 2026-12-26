package com.personalfinance.tracker.domain.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate

@Immutable
data class Transaction(
    val id: Long = 0L,
    val type: TransactionType,
    val amountMinorUnits: Long,
    val category: Category,
    val categoryKey: String = category.name,
    val walletId: Long = Wallet.DEFAULT_WALLET_ID,
    val toWalletId: Long? = null,
    val note: String,
    val date: LocalDate,
    val receiptPath: String? = null,
    val tags: List<String> = emptyList()
)
