package com.personalfinance.tracker.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personalfinance.tracker.domain.model.FavoriteTemplate
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.util.TagCodec

@Entity(tableName = "favorite_templates")
data class FavoriteTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val type: String,
    val amountMinorUnits: Long,
    val categoryKey: String,
    val walletId: Long,
    val note: String,
    @ColumnInfo(defaultValue = "")
    val tags: String = ""
)

fun FavoriteTemplateEntity.toDomain(): FavoriteTemplate = FavoriteTemplate(
    id = id,
    title = title,
    type = TransactionType.fromNameOrDefault(type),
    amountMinorUnits = amountMinorUnits,
    categoryKey = categoryKey,
    walletId = walletId,
    note = note,
    tags = TagCodec.decode(tags)
)

fun FavoriteTemplate.toEntity(): FavoriteTemplateEntity = FavoriteTemplateEntity(
    id = id,
    title = title.trim(),
    type = type.name,
    amountMinorUnits = amountMinorUnits,
    categoryKey = categoryKey,
    walletId = walletId,
    note = note.trim(),
    tags = TagCodec.encode(tags)
)
