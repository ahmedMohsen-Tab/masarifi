package com.personalfinance.tracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personalfinance.tracker.domain.model.DebtDirection
import com.personalfinance.tracker.domain.model.DebtRecord
import java.time.LocalDate

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val personName: String,
    val direction: String,
    val totalMinorUnits: Long,
    val paidMinorUnits: Long,
    val walletId: Long,
    val dueDateEpochDay: Long?,
    val note: String,
    val isSettled: Boolean
)

fun DebtEntity.toDomain(): DebtRecord = DebtRecord(
    id = id,
    personName = personName,
    direction = DebtDirection.fromNameOrDefault(direction),
    totalMinorUnits = totalMinorUnits,
    paidMinorUnits = paidMinorUnits,
    walletId = walletId,
    dueDate = dueDateEpochDay?.let { LocalDate.ofEpochDay(it) },
    note = note,
    isSettled = isSettled
)

fun DebtRecord.toEntity(): DebtEntity = DebtEntity(
    id = id,
    personName = personName,
    direction = direction.name,
    totalMinorUnits = totalMinorUnits,
    paidMinorUnits = paidMinorUnits,
    walletId = walletId,
    dueDateEpochDay = dueDate?.toEpochDay(),
    note = note,
    isSettled = isSettled
)
