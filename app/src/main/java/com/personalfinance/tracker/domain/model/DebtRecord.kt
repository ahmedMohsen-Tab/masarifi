package com.personalfinance.tracker.domain.model

import androidx.compose.runtime.Immutable
import java.math.BigInteger
import java.time.LocalDate

enum class DebtDirection(val label: String) {
    OWED_TO_ME("Owed to me"),
    I_OWE("I owe");

    companion object {
        fun fromNameOrDefault(name: String): DebtDirection =
            entries.firstOrNull { it.name == name } ?: I_OWE
    }
}

@Immutable
data class DebtRecord(
    val id: Long = 0L,
    val personName: String,
    val direction: DebtDirection,
    val totalMinorUnits: Long,
    val paidMinorUnits: Long = 0L,
    val walletId: Long = Wallet.DEFAULT_WALLET_ID,
    val dueDate: LocalDate? = null,
    val note: String = "",
    val isSettled: Boolean = false
) {
    val remainingMinorUnits: Long
        get() = if (isSettled) 0L else (totalMinorUnits - paidMinorUnits).coerceAtLeast(0L)

    val isFullyPaid: Boolean
        get() = isSettled || (totalMinorUnits > 0L && paidMinorUnits >= totalMinorUnits)

    val percentPaid: Int
        get() {
            if (totalMinorUnits <= 0L) return 0
            if (isSettled) return 100
            val paidBig = BigInteger.valueOf(paidMinorUnits.coerceAtLeast(0L))
            val totalBig = BigInteger.valueOf(totalMinorUnits)
            return paidBig.multiply(BigInteger.valueOf(100L))
                .divide(totalBig)
                .min(BigInteger.valueOf(100L))
                .toInt()
                .coerceIn(0, 100)
        }
}
