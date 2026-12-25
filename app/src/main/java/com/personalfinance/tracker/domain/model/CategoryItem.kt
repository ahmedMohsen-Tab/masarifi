package com.personalfinance.tracker.domain.model

enum class CategoryScope(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    BOTH("Both");

    companion object {
        fun fromNameOrDefault(name: String): CategoryScope =
            entries.firstOrNull { it.name == name } ?: EXPENSE
    }
}

/**
 * Unified category descriptor covering both built-in categories and user-created custom categories.
 */
data class CategoryItem(
    val key: String,
    val displayName: String,
    val colorArgb: Long,
    val scope: CategoryScope,
    val isCustom: Boolean = false
) {
    fun matchesType(type: TransactionType): Boolean = when (type) {
        TransactionType.EXPENSE -> scope == CategoryScope.EXPENSE || scope == CategoryScope.BOTH
        TransactionType.INCOME -> scope == CategoryScope.INCOME || scope == CategoryScope.BOTH
        TransactionType.TRANSFER -> false
    }

    companion object {
        val TRANSFER_CATEGORY = CategoryItem(
            key = "TRANSFER",
            displayName = "Transfer",
            colorArgb = 0xFF00838F,
            scope = CategoryScope.BOTH,
            isCustom = false
        )

        val BUILT_IN: List<CategoryItem> = Category.entries.map { cat ->
            val scope = when (cat) {
                Category.SALARY -> CategoryScope.INCOME
                Category.OTHER -> CategoryScope.BOTH
                else -> CategoryScope.EXPENSE
            }
            CategoryItem(
                key = cat.name,
                displayName = cat.displayName,
                colorArgb = cat.colorArgb,
                scope = scope,
                isCustom = false
            )
        }

        val PALETTE_COLORS: List<Long> = listOf(
            0xFFE76F51,
            0xFF2A9D8F,
            0xFFE9C46A,
            0xFF8E6CEF,
            0xFFE63946,
            0xFF2E7D32,
            0xFF1565C0,
            0xFFAD1457,
            0xFF00838F,
            0xFF6D4C41
        )

        fun resolve(key: String, allCategories: List<CategoryItem>): CategoryItem {
            if (key == TRANSFER_CATEGORY.key) return TRANSFER_CATEGORY
            return allCategories.firstOrNull { it.key == key }
                ?: BUILT_IN.firstOrNull { it.key == key }
                ?: BUILT_IN.first { it.key == Category.OTHER.name }
        }
    }
}
