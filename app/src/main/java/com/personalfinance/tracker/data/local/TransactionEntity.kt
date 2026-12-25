package com.personalfinance.tracker.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import java.time.LocalDate

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["dateEpochDay"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val type: String,
    val amountMinorUnits: Long,
    val category: String,
    val note: String,
    val dateEpochDay: Long
)

fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    type = TransactionType.fromNameOrDefault(type),
    amountMinorUnits = amountMinorUnits,
    category = Category.fromNameOrDefault(category),
    note = note,
    date = LocalDate.ofEpochDay(dateEpochDay)
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    type = type.name,
    amountMinorUnits = amountMinorUnits,
    category = category.name,
    note = note,
    dateEpochDay = date.toEpochDay()
)
