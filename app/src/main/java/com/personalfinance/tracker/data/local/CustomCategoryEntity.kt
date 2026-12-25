package com.personalfinance.tracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.CategoryScope

@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
    @PrimaryKey
    val categoryKey: String,
    val displayName: String,
    val colorArgb: Long,
    val scope: String
)

fun CustomCategoryEntity.toDomain(): CategoryItem = CategoryItem(
    key = categoryKey,
    displayName = displayName,
    colorArgb = colorArgb,
    scope = CategoryScope.fromNameOrDefault(scope),
    isCustom = true
)

fun CategoryItem.toCustomEntity(): CustomCategoryEntity = CustomCategoryEntity(
    categoryKey = key,
    displayName = displayName,
    colorArgb = colorArgb,
    scope = scope.name
)
