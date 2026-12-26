package com.personalfinance.tracker.ui.viewmodel

import androidx.compose.runtime.Immutable
import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.DebtRecord
import com.personalfinance.tracker.domain.model.FavoriteTemplate
import com.personalfinance.tracker.domain.model.InsightRange
import com.personalfinance.tracker.domain.model.MonthComparison
import com.personalfinance.tracker.domain.model.MonthlySummary
import com.personalfinance.tracker.domain.model.MonthlyTrendPoint
import com.personalfinance.tracker.domain.model.NetWorthBreakdown
import com.personalfinance.tracker.domain.model.PeriodInsights
import com.personalfinance.tracker.domain.model.RecurringItem
import com.personalfinance.tracker.domain.model.SavingsGoal
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.model.WalletBalance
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
    val wallets: List<Wallet> = emptyList(),
    val walletBalances: List<WalletBalance> = emptyList(),
    val allCategories: List<CategoryItem> = CategoryItem.BUILT_IN,
    val customCategories: List<CategoryItem> = emptyList(),
    val recurringItems: List<RecurringItem> = emptyList(),
    val pendingRecurringItems: List<RecurringItem> = emptyList(),
    val favoriteTemplates: List<FavoriteTemplate> = emptyList(),
    val savingsGoals: List<SavingsGoal> = emptyList(),
    val debts: List<DebtRecord> = emptyList(),
    val totalGoalsSavedMinor: Long = 0L,
    val totalOwedToMeMinor: Long = 0L,
    val totalIOweMinor: Long = 0L,
    val netWorth: NetWorthBreakdown = NetWorthBreakdown(),
    val sixMonthTrend: List<MonthlyTrendPoint> = emptyList(),
    val insightRange: InsightRange = InsightRange.LAST_30_DAYS,
    val customInsightStart: LocalDate = LocalDate.now().minusDays(29),
    val customInsightEnd: LocalDate = LocalDate.now(),
    val insightTagFilter: String? = null,
    val periodInsights: PeriodInsights = PeriodInsights(
        startDate = LocalDate.now().minusDays(29),
        endDate = LocalDate.now(),
        dayCount = 30L,
        totalIncomeMinor = 0L,
        totalExpenseMinor = 0L,
        netBalanceMinor = 0L,
        averageDailySpendMinor = 0L,
        transactionCount = 0,
        biggestExpense = null,
        highestSpendingDay = null,
        highestSpendingDayMinor = 0L,
        categoryBreakdowns = emptyList()
    ),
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
    val categoryFilterKey: String? = null,
    val walletFilterId: Long? = null,
    val tagFilter: String? = null,
    val availableTags: List<String> = emptyList(),
    private val walletById: Map<Long, Wallet> = emptyMap(),
    private val categoryByKey: Map<String, CategoryItem> = CategoryItem.BUILT_IN.associateBy { it.key }
) {
    fun walletByIdOrNull(walletId: Long): Wallet? = walletById[walletId]

    fun walletName(walletId: Long): String =
        walletById[walletId]?.name ?: wallets.firstOrNull { it.id == walletId }?.name ?: "Cash"

    fun resolveCategory(key: String): CategoryItem =
        categoryByKey[key] ?: CategoryItem.resolve(key, allCategories)
}
