package com.personalfinance.tracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalfinance.tracker.data.repository.FinanceRepository
import com.personalfinance.tracker.domain.model.BackupSnapshot
import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.util.BackupJsonCodec
import com.personalfinance.tracker.domain.util.CsvExporter
import com.personalfinance.tracker.domain.util.CsvImportResult
import com.personalfinance.tracker.domain.util.CsvImporter
import com.personalfinance.tracker.domain.util.FinanceCalculator
import com.personalfinance.tracker.domain.util.MoneyFormatter
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private data class FilterState(
    val searchQuery: String = "",
    val typeFilter: TransactionType? = null,
    val categoryFilter: Category? = null
)

private data class MonthlyInputBundle(
    val month: YearMonth,
    val transactions: List<Transaction>,
    val previousMonthExpenseMinor: Long,
    val allTimeNetBalanceMinor: Long
)

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow(YearMonth.now())
    private val filterStateFlow = MutableStateFlow(FilterState())

    private val _alerts = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val alerts: SharedFlow<String> = _alerts.asSharedFlow()

    private val monthlyTransactionsFlow = selectedMonthFlow.flatMapLatest { month ->
        repository.observeTransactionsForMonth(month)
    }

    private val previousMonthExpenseFlow = selectedMonthFlow.flatMapLatest { month ->
        repository.observeExpenseTotalForMonth(month.minusMonths(1))
    }

    private val monthlyInputFlow = combine(
        selectedMonthFlow,
        monthlyTransactionsFlow,
        previousMonthExpenseFlow,
        repository.observeAllTimeNetBalance()
    ) { month, transactions, prevExpense, allTimeBalance ->
        MonthlyInputBundle(
            month = month,
            transactions = transactions,
            previousMonthExpenseMinor = prevExpense,
            allTimeNetBalanceMinor = allTimeBalance
        )
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        monthlyInputFlow,
        repository.observeBudgets(),
        filterStateFlow
    ) { bundle, budgetsMap, filters ->
        val summary = FinanceCalculator.calculateMonthlySummary(bundle.transactions)
        val expenseByCategory = summary.categoryBreakdowns
            .associate { it.category to it.totalMinorUnits }

        val overallLimit = budgetsMap[BudgetProgress.OVERALL_KEY] ?: 0L
        val overallBudget = FinanceCalculator.calculateBudgetProgress(
            budgetKey = BudgetProgress.OVERALL_KEY,
            label = "Overall Monthly Budget",
            category = null,
            spentMinorUnits = summary.totalExpenseMinor,
            limitMinorUnits = overallLimit
        )

        val categoryBudgets = Category.expenseBudgetCategories.map { category ->
            val limit = budgetsMap[category.name] ?: 0L
            val spent = expenseByCategory[category] ?: 0L
            FinanceCalculator.calculateBudgetProgress(
                budgetKey = category.name,
                label = category.displayName,
                category = category,
                spentMinorUnits = spent,
                limitMinorUnits = limit
            )
        }

        val monthComparison = FinanceCalculator.calculateMonthComparison(
            currentExpenseMinor = summary.totalExpenseMinor,
            previousExpenseMinor = bundle.previousMonthExpenseMinor
        )

        val query = filters.searchQuery.trim().lowercase()
        val filtered = bundle.transactions.filter { tx ->
            val matchesType = filters.typeFilter == null || tx.type == filters.typeFilter
            val matchesCategory = filters.categoryFilter == null || tx.category == filters.categoryFilter
            val matchesQuery = query.isEmpty() ||
                tx.note.lowercase().contains(query) ||
                tx.category.displayName.lowercase().contains(query)
            matchesType && matchesCategory && matchesQuery
        }

        val grouped = filtered
            .groupBy { it.date }
            .map { (date, dayTxs) ->
                val dailyNet = dayTxs.sumOf { tx ->
                    if (tx.type == TransactionType.INCOME) tx.amountMinorUnits else -tx.amountMinorUnits
                }
                DateTransactionGroup(
                    date = date,
                    dailyNetMinor = dailyNet,
                    transactions = dayTxs
                )
            }

        FinanceUiState(
            selectedMonth = bundle.month,
            today = LocalDate.now(),
            allTimeNetBalanceMinor = bundle.allTimeNetBalanceMinor,
            monthComparison = monthComparison,
            monthlyTransactions = bundle.transactions,
            recentTransactions = bundle.transactions.take(5),
            groupedFilteredTransactions = grouped,
            summary = summary,
            overallBudget = overallBudget,
            categoryBudgets = categoryBudgets,
            searchQuery = filters.searchQuery,
            typeFilter = filters.typeFilter,
            categoryFilter = filters.categoryFilter
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = FinanceUiState()
        )

    fun previousMonth() {
        selectedMonthFlow.value = selectedMonthFlow.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonthFlow.value = selectedMonthFlow.value.plusMonths(1)
    }

    fun resetToCurrentMonth() {
        selectedMonthFlow.value = YearMonth.now()
    }

    fun updateSearchQuery(query: String) {
        filterStateFlow.value = filterStateFlow.value.copy(searchQuery = query)
    }

    fun updateTypeFilter(type: TransactionType?) {
        filterStateFlow.value = filterStateFlow.value.copy(typeFilter = type)
    }

    fun updateCategoryFilter(category: Category?) {
        filterStateFlow.value = filterStateFlow.value.copy(categoryFilter = category)
    }

    fun clearFilters() {
        filterStateFlow.value = FilterState()
    }

    suspend fun getTransactionById(id: Long): Transaction? {
        return repository.getTransactionById(id)
    }

    fun saveTransaction(
        id: Long,
        type: TransactionType,
        amountMinorUnits: Long,
        category: Category,
        note: String,
        date: LocalDate
    ) {
        viewModelScope.launch {
            val targetMonth = YearMonth.from(date)
            val beforeSummary = if (type == TransactionType.EXPENSE) {
                FinanceCalculator.calculateMonthlySummary(
                    repository.getTransactionsForMonthOnce(targetMonth)
                )
            } else {
                null
            }

            repository.saveTransaction(
                Transaction(
                    id = id,
                    type = type,
                    amountMinorUnits = amountMinorUnits,
                    category = category,
                    note = note.trim(),
                    date = date
                )
            )

            if (type == TransactionType.EXPENSE && beforeSummary != null) {
                emitBudgetWarningIfTriggered(
                    month = targetMonth,
                    category = category,
                    beforeSummary = beforeSummary
                )
            }
        }
    }

    suspend fun duplicateTransactionForToday(source: Transaction): Transaction {
        val today = LocalDate.now()
        val targetMonth = YearMonth.from(today)
        val beforeSummary = if (source.type == TransactionType.EXPENSE) {
            FinanceCalculator.calculateMonthlySummary(
                repository.getTransactionsForMonthOnce(targetMonth)
            )
        } else {
            null
        }

        val copy = source.copy(id = 0L, date = today)
        val newId = repository.saveTransaction(copy)

        if (source.type == TransactionType.EXPENSE && beforeSummary != null) {
            emitBudgetWarningIfTriggered(
                month = targetMonth,
                category = source.category,
                beforeSummary = beforeSummary
            )
        }

        return copy.copy(id = newId)
    }

    private suspend fun emitBudgetWarningIfTriggered(
        month: YearMonth,
        category: Category,
        beforeSummary: com.personalfinance.tracker.domain.model.MonthlySummary
    ) {
        val budgets = repository.getBudgetsOnce()
        if (budgets.isEmpty()) return

        val afterSummary = FinanceCalculator.calculateMonthlySummary(
            repository.getTransactionsForMonthOnce(month)
        )

        val overallLimit = budgets[BudgetProgress.OVERALL_KEY] ?: 0L
        if (overallLimit > 0L && afterSummary.totalExpenseMinor > beforeSummary.totalExpenseMinor) {
            val afterOverall = FinanceCalculator.calculateBudgetProgress(
                budgetKey = BudgetProgress.OVERALL_KEY,
                label = "Monthly budget",
                category = null,
                spentMinorUnits = afterSummary.totalExpenseMinor,
                limitMinorUnits = overallLimit
            )
            when (afterOverall.status) {
                BudgetStatus.EXCEEDED -> {
                    val overAmount = MoneyFormatter.format(
                        (afterOverall.spentMinorUnits - afterOverall.limitMinorUnits).coerceAtLeast(0L)
                    )
                    _alerts.tryEmit(
                        "Over monthly budget (${afterOverall.percentUsed}% used, $overAmount over)"
                    )
                    return
                }
                BudgetStatus.WARNING -> {
                    _alerts.tryEmit(
                        "Warning: Monthly budget reached ${afterOverall.percentUsed}%"
                    )
                    return
                }
                else -> Unit
            }
        }

        val catLimit = budgets[category.name] ?: 0L
        if (catLimit > 0L) {
            val beforeCatSpent = beforeSummary.categoryBreakdowns
                .firstOrNull { it.category == category }?.totalMinorUnits ?: 0L
            val afterCatSpent = afterSummary.categoryBreakdowns
                .firstOrNull { it.category == category }?.totalMinorUnits ?: 0L

            if (afterCatSpent > beforeCatSpent) {
                val afterCat = FinanceCalculator.calculateBudgetProgress(
                    budgetKey = category.name,
                    label = category.displayName,
                    category = category,
                    spentMinorUnits = afterCatSpent,
                    limitMinorUnits = catLimit
                )
                when (afterCat.status) {
                    BudgetStatus.EXCEEDED -> {
                        _alerts.tryEmit(
                            "Over ${category.displayName} budget (${afterCat.percentUsed}% used)"
                        )
                    }
                    BudgetStatus.WARNING -> {
                        _alerts.tryEmit(
                            "Warning: ${category.displayName} budget reached ${afterCat.percentUsed}%"
                        )
                    }
                    else -> Unit
                }
            }
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction.id)
        }
    }

    fun restoreTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.saveTransaction(transaction)
        }
    }

    fun saveBudgetLimit(budgetKey: String, limitMinorUnits: Long) {
        viewModelScope.launch {
            repository.setBudgetLimit(budgetKey, limitMinorUnits)
        }
    }

    fun clearBudgetLimit(budgetKey: String) {
        viewModelScope.launch {
            repository.clearBudgetLimit(budgetKey)
        }
    }

    suspend fun buildCsvExport(allTime: Boolean): String {
        val transactions = if (allTime) {
            repository.getAllTransactionsOnce()
        } else {
            repository.getTransactionsForMonthOnce(selectedMonthFlow.value)
        }
        return CsvExporter.buildCsv(transactions)
    }

    suspend fun buildJsonBackup(): Pair<String, BackupSnapshot> {
        val snapshot = BackupSnapshot(
            exportedAtIso = Instant.now().toString(),
            currencyCode = MoneyFormatter.CURRENCY_CODE,
            transactions = repository.getAllTransactionsOnce(),
            budgets = repository.getBudgetsOnce()
        )
        return Pair(BackupJsonCodec.encode(snapshot), snapshot)
    }

    suspend fun restoreJsonBackup(snapshot: BackupSnapshot, replaceExisting: Boolean) {
        repository.restoreBackup(snapshot, replaceExisting)
    }

    suspend fun importCsvTransactions(rawCsv: String): CsvImportResult {
        val result = CsvImporter.parseCsv(rawCsv)
        if (result.transactions.isNotEmpty()) {
            repository.importTransactions(result.transactions)
        }
        return result
    }

    companion object {
        fun factory(repository: FinanceRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) {
                        return FinanceViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
