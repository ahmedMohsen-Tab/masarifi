package com.personalfinance.tracker.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class FavoriteTemplate(
    val id: Long = 0L,
    val title: String,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountMinorUnits: Long,
    val categoryKey: String = Category.FOOD.name,
    val walletId: Long = Wallet.DEFAULT_WALLET_ID,
    val note: String = "",
    val tags: List<String> = emptyList()
)
