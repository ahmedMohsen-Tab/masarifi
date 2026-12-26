package com.personalfinance.tracker.domain.model

import androidx.compose.runtime.Immutable
import java.math.BigInteger
import java.time.LocalDate

@Immutable
data class SavingsGoal(
    val id: Long = 0L,
    val name: String,
    val targetMinorUnits: Long,
    val savedMinorUnits: Long = 0L,
    val colorArgb: Long = 0xFF0D6E6E,
    val targetDate: LocalDate? = null
) {
    val remainingMinorUnits: Long
        get() = (targetMinorUnits - savedMinorUnits).coerceAtLeast(0L)

    val isCompleted: Boolean
        get() = targetMinorUnits > 0L && savedMinorUnits >= targetMinorUnits

    val percentComplete: Int
        get() {
            if (targetMinorUnits <= 0L) return 0
            val savedBig = BigInteger.valueOf(savedMinorUnits.coerceAtLeast(0L))
            val targetBig = BigInteger.valueOf(targetMinorUnits)
            return savedBig.multiply(BigInteger.valueOf(100L))
                .divide(targetBig)
                .min(BigInteger.valueOf(100L))
                .toInt()
                .coerceIn(0, 100)
        }
}
