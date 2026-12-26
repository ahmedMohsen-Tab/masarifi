package com.personalfinance.tracker.domain

import com.personalfinance.tracker.domain.model.BackupSnapshot
import com.personalfinance.tracker.domain.model.DebtDirection
import com.personalfinance.tracker.domain.model.DebtRecord
import com.personalfinance.tracker.domain.model.SavingsGoal
import com.personalfinance.tracker.domain.util.BackupJsonCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MoneyPlanningTest {

    @Test
    fun savingsGoal_computesExactRemainingAndPercentWithoutOverflow() {
        val inProgress = SavingsGoal(
            id = 1L,
            name = "Emergency Fund",
            targetMinorUnits = 5_000_000L,
            savedMinorUnits = 1_250_000L
        )
        assertEquals(3_750_000L, inProgress.remainingMinorUnits)
        assertEquals(25, inProgress.percentComplete)
        assertFalse(inProgress.isCompleted)

        val completed = inProgress.copy(savedMinorUnits = 5_500_000L)
        assertEquals(0L, completed.remainingMinorUnits)
        assertEquals(100, completed.percentComplete)
        assertTrue(completed.isCompleted)
    }

    @Test
    fun debtRecord_tracksPartialAndSettledRemainingAccurately() {
        val debt = DebtRecord(
            id = 1L,
            personName = "Ahmed",
            direction = DebtDirection.OWED_TO_ME,
            totalMinorUnits = 200_000L,
            paidMinorUnits = 50_000L
        )
        assertEquals(150_000L, debt.remainingMinorUnits)
        assertEquals(25, debt.percentPaid)
        assertFalse(debt.isFullyPaid)

        val settled = debt.copy(paidMinorUnits = 200_000L, isSettled = true)
        assertEquals(0L, settled.remainingMinorUnits)
        assertEquals(100, settled.percentPaid)
        assertTrue(settled.isFullyPaid)
    }

    @Test
    fun backupJsonCodec_v3RoundTripsSavingsGoalsAndDebts() {
        val goal = SavingsGoal(
            id = 1L,
            name = "New Laptop",
            targetMinorUnits = 3_500_000L,
            savedMinorUnits = 1_000_000L,
            colorArgb = 0xFF1565C0,
            targetDate = LocalDate.of(2027, 6, 1)
        )
        val debt = DebtRecord(
            id = 2L,
            personName = "كريم",
            direction = DebtDirection.I_OWE,
            totalMinorUnits = 150_000L,
            paidMinorUnits = 50_000L,
            walletId = 2L,
            dueDate = LocalDate.of(2027, 1, 15),
            note = "Dinner split",
            isSettled = false
        )

        val snapshot = BackupSnapshot(
            exportedAtIso = "2026-12-26T12:20:00Z",
            currencyCode = "EGP",
            transactions = emptyList(),
            budgets = emptyMap(),
            savingsGoals = listOf(goal),
            debts = listOf(debt)
        )

        val decoded = BackupJsonCodec.decode(BackupJsonCodec.encode(snapshot))
        assertEquals(BackupSnapshot.CURRENT_SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals(1, decoded.savingsGoals.size)
        assertEquals("New Laptop", decoded.savingsGoals[0].name)
        assertEquals(1_000_000L, decoded.savingsGoals[0].savedMinorUnits)
        assertEquals(LocalDate.of(2027, 6, 1), decoded.savingsGoals[0].targetDate)

        assertEquals(1, decoded.debts.size)
        assertEquals("كريم", decoded.debts[0].personName)
        assertEquals(DebtDirection.I_OWE, decoded.debts[0].direction)
        assertEquals(100_000L, decoded.debts[0].remainingMinorUnits)
        assertEquals(LocalDate.of(2027, 1, 15), decoded.debts[0].dueDate)
    }
}
