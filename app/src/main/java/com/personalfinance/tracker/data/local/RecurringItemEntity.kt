package com.personalfinance.tracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personalfinance.tracker.domain.model.RecurringItem
import com.personalfinance.tracker.domain.model.TransactionType

@Entity(tableName = "recurring_items")
data class RecurringItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val type: String,
    val amountMinorUnits: Long,
    val categoryKey: String,
    val walletId: Long,
    val dayOfMonth: Int,
    val note: String,
    val lastLoggedYearMonth: String?
)

fun RecurringItemEntity.toDomain(): RecurringItem = RecurringItem(
    id = id,
    title = title,
    type = TransactionType.fromNameOrDefault(type),
    amountMinorUnits = amountMinorUnits,
    categoryKey = categoryKey,
    walletId = walletId,
    dayOfMonth = dayOfMonth,
    note = note,
    lastLoggedYearMonth = lastLoggedYearMonth
)

fun RecurringItem.toEntity(): RecurringItemEntity = RecurringItemEntity(
    id = id,
    title = title,
    type = type.name,
    amountMinorUnits = amountMinorUnits,
    categoryKey = categoryKey,
    walletId = walletId,
    dayOfMonth = dayOfMonth,
    note = note,
    lastLoggedYearMonth = lastLoggedYearMonth
)
