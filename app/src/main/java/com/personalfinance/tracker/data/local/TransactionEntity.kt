package com.personalfinance.tracker.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.util.TagCodec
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
    val dateEpochDay: Long,
    @ColumnInfo(defaultValue = "1")
    val walletId: Long = Wallet.DEFAULT_WALLET_ID,
    val toWalletId: Long? = null,
    val receiptPath: String? = null,
    @ColumnInfo(defaultValue = "")
    val tags: String = ""
)

fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    type = TransactionType.fromNameOrDefault(type),
    amountMinorUnits = amountMinorUnits,
    category = Category.fromNameOrDefault(category),
    categoryKey = category,
    walletId = walletId,
    toWalletId = toWalletId,
    note = note,
    date = LocalDate.ofEpochDay(dateEpochDay),
    receiptPath = receiptPath,
    tags = TagCodec.decode(tags)
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    type = type.name,
    amountMinorUnits = amountMinorUnits,
    category = categoryKey,
    note = note,
    dateEpochDay = date.toEpochDay(),
    walletId = walletId,
    toWalletId = toWalletId,
    receiptPath = receiptPath,
    tags = TagCodec.encode(tags)
)
