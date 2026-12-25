package com.personalfinance.tracker.ui.viewmodel

import androidx.compose.runtime.Immutable
import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.MonthComparison
import com.personalfinance.tracker.domain.model.MonthlySummary
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class DateTransactionGroup(
    val date: LocalDate,
    val dailyNetMinor: Long,
    val transactions: List<Transaction>
)

@Immutable
data class FinanceUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val today: LocalDate = LocalDate.now(),
    val allTimeNetBalanceMinor: Long = 0L,
    val monthComparison: MonthComparison? = null,
    val monthlyTransactions: List<Transaction> = emptyList(),
    val recentTransactions: List<Transaction> = emptyList(),
    val groupedFilteredTransactions: List<DateTransactionGroup> = emptyList(),
    val summary: MonthlySummary = MonthlySummary(),
    val overallBudget: BudgetProgress = BudgetProgress(
        budgetKey = BudgetProgress.OVERALL_KEY,
        label = "Overall Monthly Budget",
        category = null,
        limitMinorUnits = 0L,
        spentMinorUnits = 0L,
        percentUsed = 0,
        status = BudgetStatus.UNSET
    ),
    val categoryBudgets: List<BudgetProgress> = emptyList(),
    val searchQuery: String = "",
    val typeFilter: TransactionType? = null,
    val categoryFilter: Category? = null
)
