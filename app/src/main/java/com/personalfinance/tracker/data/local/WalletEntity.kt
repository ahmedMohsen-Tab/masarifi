package com.personalfinance.tracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personalfinance.tracker.domain.model.Wallet

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val iconKey: String,
    val colorArgb: Long
)

fun WalletEntity.toDomain(): Wallet = Wallet(
    id = id,
    name = name,
    iconKey = iconKey,
    colorArgb = colorArgb
)

fun Wallet.toEntity(): WalletEntity = WalletEntity(
    id = id,
    name = name,
    iconKey = iconKey,
    colorArgb = colorArgb
)
