package com.personalfinance.tracker.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Wallet(
    val id: Long = 0L,
    val name: String,
    val iconKey: String = ICON_CASH,
    val colorArgb: Long = 0xFF2E7D32
) {
    companion object {
        const val DEFAULT_WALLET_ID = 1L
        const val ICON_CASH = "CASH"
        const val ICON_CARD = "CARD"
        const val ICON_EWALLET = "EWALLET"
        const val ICON_BANK = "BANK"

        val ICON_KEYS = listOf(ICON_CASH, ICON_CARD, ICON_EWALLET, ICON_BANK)
    }
}

@Immutable
data class WalletBalance(
    val wallet: Wallet,
    val balanceMinorUnits: Long
)
