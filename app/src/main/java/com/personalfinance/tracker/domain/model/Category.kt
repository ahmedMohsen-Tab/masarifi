package com.personalfinance.tracker.domain.model

enum class Category(
    val displayName: String,
    val colorArgb: Long
) {
    FOOD("Food", 0xFFE76F51),
    TRANSPORT("Transport", 0xFF2A9D8F),
    BILLS("Bills", 0xFFE9C46A),
    SHOPPING("Shopping", 0xFF8E6CEF),
    HEALTH("Health", 0xFFE63946),
    SALARY("Salary", 0xFF2E7D32),
    OTHER("Other", 0xFF5C7AEA);

    companion object {
        fun fromNameOrDefault(name: String): Category =
            entries.firstOrNull { it.name == name } ?: OTHER

        val expenseBudgetCategories: List<Category> =
            listOf(FOOD, TRANSPORT, BILLS, SHOPPING, HEALTH, OTHER)

        val incomeCategories: List<Category> =
            listOf(SALARY, OTHER)

        fun forType(type: TransactionType): List<Category> = when (type) {
            TransactionType.EXPENSE -> expenseBudgetCategories
            TransactionType.INCOME -> incomeCategories
            TransactionType.TRANSFER -> emptyList()
        }

        fun defaultForType(type: TransactionType): Category = when (type) {
            TransactionType.EXPENSE -> FOOD
            TransactionType.INCOME -> SALARY
            TransactionType.TRANSFER -> OTHER
        }
    }
}
