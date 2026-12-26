package com.personalfinance.tracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalfinance.tracker.data.repository.FinanceRepository
import com.personalfinance.tracker.data.repository.SettingsRepository
import com.personalfinance.tracker.domain.model.BackupSnapshot
import com.personalfinance.tracker.domain.model.BudgetProgress
import com.personalfinance.tracker.domain.model.BudgetStatus
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.CategoryScope
import com.personalfinance.tracker.domain.model.DebtDirection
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
import com.personalfinance.tracker.domain.model.SplitBillBreakdown
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import com.personalfinance.tracker.domain.model.WalletBalance
import com.personalfinance.tracker.domain.util.BackupJsonCodec
import com.personalfinance.tracker.domain.util.CsvExporter
import com.personalfinance.tracker.domain.util.CsvImportResult
import com.personalfinance.tracker.domain.util.CsvImporter
import com.personalfinance.tracker.domain.util.FinanceCalculator
import com.personalfinance.tracker.domain.util.MoneyFormatter
import com.personalfinance.tracker.report.PdfReportGenerator
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

private data class FilterState(
    val searchQuery: String = "",
    val typeFilter: TransactionType? = null,
    val categoryFilterKey: String? = null,
    val walletFilterId: Long? = null,
    val tagFilter: String? = null
)

private data class CoreDataBundle(
    val month: YearMonth,
    val allTransactions: List<Transaction>,
    val wallets: List<Wallet>,
    val customCategories: List<CategoryItem>,
    val recurringItems: List<RecurringItem>
)

private data class PlanningBundle(
    val budgets: Map<String, Long>,
    val allTimeBalance: Long,
    val goals: List<SavingsGoal>,
    val debts: List<DebtRecord>,
    val favoriteTemplates: List<FavoriteTemplate>
)

private data class BaseComputedState(
    val selectedMonth: YearMonth,
    val today: LocalDate,
    val allTimeNetBalanceMinor: Long,
    val monthComparison: MonthComparison?,
    val wallets: List<Wallet>,
    val walletById: Map<Long, Wallet>,
    val walletBalances: List<WalletBalance>,
    val allCategories: List<CategoryItem>,
    val categoryByKey: Map<String, CategoryItem>,
    val customCategories: List<CategoryItem>,
    val recurringItems: List<RecurringItem>,
    val pendingRecurringItems: List<RecurringItem>,
    val favoriteTemplates: List<FavoriteTemplate>,
    val savingsGoals: List<SavingsGoal>,
    val debts: List<DebtRecord>,
    val totalGoalsSavedMinor: Long,
    val totalOwedToMeMinor: Long,
    val totalIOweMinor: Long,
    val netWorth: NetWorthBreakdown,
    val sixMonthTrend: List<MonthlyTrendPoint>,
    val monthlyTransactions: List<Transaction>,
    val recentTransactions: List<Transaction>,
    val summary: MonthlySummary,
    val overallBudget: BudgetProgress,
    val categoryBudgets: List<BudgetProgress>,
    val availableTags: List<String>
)

private data class FilteredHistoryState(
    val filters: FilterState,
    val grouped: List<DateTransactionGroup>
)

private data class InsightQueryState(
    val range: InsightRange = InsightRange.LAST_30_DAYS,
    val customStart: LocalDate = LocalDate.now().minusDays(29),
    val customEnd: LocalDate = LocalDate.now(),
    val tagFilter: String? = null
)

private data class InsightsState(
    val query: InsightQueryState,
    val insights: PeriodInsights
)

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceViewModel(
    private val repository: FinanceRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow(YearMonth.now())
    private val filterStateFlow = MutableStateFlow(FilterState())
    private val insightQueryFlow = MutableStateFlow(InsightQueryState())

    private val _alerts = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val alerts: SharedFlow<String> = _alerts.asSharedFlow()

    private val coreDataFlow = combine(
        selectedMonthFlow,
        repository.observeAllTransactions(),
        repository.observeWallets(),
        repository.observeCustomCategories(),
        repository.observeRecurringItems()
    ) { month, allTxs, wallets, customCats, recurring ->
        CoreDataBundle(
            month = month,
            allTransactions = allTxs,
            wallets = wallets,
            customCategories = customCats,
            recurringItems = recurring
        )
    }

    private val planningDataFlow = combine(
        repository.observeBudgets(),
        repository.observeAllTimeNetBalance(),
        repository.observeSavingsGoals(),
        repository.observeDebts(),
        repository.observeFavoriteTemplates()
    ) { budgets, allTimeBalance, goals, debts, templates ->
        PlanningBundle(
            budgets = budgets,
            allTimeBalance = allTimeBalance,
            goals = goals,
            debts = debts,
            favoriteTemplates = templates
        )
    }

    private val baseComputedFlow = combine(
        coreDataFlow,
        planningDataFlow
    ) { core, planning ->
        val budgetsMap = planning.budgets
        val allTimeBalance = planning.allTimeBalance
        val month = core.month
        val allCategories = CategoryItem.BUILT_IN + core.customCategories
        val categoryByKey = allCategories.associateBy { it.key }
        val walletById = core.wallets.associateBy { it.id }

        val monthStart = month.atDay(1)
        val monthEnd = month.atEndOfMonth()
        val prevMonth = month.minusMonths(1)
        val prevStart = prevMonth.atDay(1)
        val prevEnd = prevMonth.atEndOfMonth()

        val monthlyTransactions = ArrayList<Transaction>()
        var prevMonthExpense = 0L

        for (tx in core.allTransactions) {
            if (!tx.date.isBefore(monthStart) && !tx.date.isAfter(monthEnd)) {
                monthlyTransactions.add(tx)
            } else if (
                tx.type == TransactionType.EXPENSE &&
                !tx.date.isBefore(prevStart) &&
                !tx.date.isAfter(prevEnd)
            ) {
                prevMonthExpense += tx.amountMinorUnits
            }
        }

        val summary = FinanceCalculator.calculateMonthlySummary(monthlyTransactions, allCategories)
        val expenseByCategoryKey = summary.categoryBreakdowns
            .associate { it.category.key to it.totalMinorUnits }

        val overallLimit = budgetsMap[BudgetProgress.OVERALL_KEY] ?: 0L
        val overallBudget = FinanceCalculator.calculateBudgetProgress(
            budgetKey = BudgetProgress.OVERALL_KEY,
            label = "Overall Monthly Budget",
            category = null,
            spentMinorUnits = summary.totalExpenseMinor,
            limitMinorUnits = overallLimit
        )

        val expenseCategories = allCategories.filter { it.matchesType(TransactionType.EXPENSE) }
        val categoryBudgets = expenseCategories.map { cat ->
            val limit = budgetsMap[cat.key] ?: 0L
            val spent = expenseByCategoryKey[cat.key] ?: 0L
            FinanceCalculator.calculateBudgetProgress(
                budgetKey = cat.key,
                label = cat.displayName,
                category = cat,
                spentMinorUnits = spent,
                limitMinorUnits = limit
            )
        }

        val walletBalances = FinanceCalculator.calculateWalletBalances(
            wallets = core.wallets,
            allTransactions = core.allTransactions
        )

        val sixMonthTrend = FinanceCalculator.calculateSixMonthTrend(
            transactions = core.allTransactions,
            endMonth = month
        )

        val monthComparison = FinanceCalculator.calculateMonthComparison(
            currentExpenseMinor = summary.totalExpenseMinor,
            previousExpenseMinor = prevMonthExpense
        )

        val pendingRecurring = core.recurringItems.filter { !it.isLoggedFor(month) }

        val availableTags = core.allTransactions
            .flatMap { it.tags }
            .distinct()
            .sorted()

        val totalGoalsSaved = planning.goals.fold(0L) { acc, g -> acc + g.savedMinorUnits }
        val totalOwedToMe = planning.debts
            .filter { !it.isFullyPaid && it.direction == DebtDirection.OWED_TO_ME }
            .fold(0L) { acc, d -> acc + d.remainingMinorUnits }
        val totalIOwe = planning.debts
            .filter { !it.isFullyPaid && it.direction == DebtDirection.I_OWE }
            .fold(0L) { acc, d -> acc + d.remainingMinorUnits }
        val netWorth = FinanceCalculator.calculateNetWorthBreakdown(
            walletBalances = walletBalances,
            savingsGoals = planning.goals,
            debts = planning.debts
        )

        BaseComputedState(
            selectedMonth = month,
            today = LocalDate.now(),
            allTimeNetBalanceMinor = allTimeBalance,
            monthComparison = monthComparison,
            wallets = core.wallets,
            walletById = walletById,
            walletBalances = walletBalances,
            allCategories = allCategories,
            categoryByKey = categoryByKey,
            customCategories = core.customCategories,
            recurringItems = core.recurringItems,
            pendingRecurringItems = pendingRecurring,
            favoriteTemplates = planning.favoriteTemplates,
            savingsGoals = planning.goals,
            debts = planning.debts,
            totalGoalsSavedMinor = totalGoalsSaved,
            totalOwedToMeMinor = totalOwedToMe,
            totalIOweMinor = totalIOwe,
            netWorth = netWorth,
            sixMonthTrend = sixMonthTrend,
            monthlyTransactions = monthlyTransactions,
            recentTransactions = monthlyTransactions.take(5),
            summary = summary,
            overallBudget = overallBudget,
            categoryBudgets = categoryBudgets,
            availableTags = availableTags
        )
    }
        .flowOn(Dispatchers.Default)
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            replay = 1
        )

    // Filtering runs independently so typing in Search never recomputes charts, budgets, or insights.
    private val filteredHistoryFlow = combine(
        baseComputedFlow,
        filterStateFlow
    ) { base, filters ->
        val query = filters.searchQuery.trim().lowercase().removePrefix("#")
        val filtered = base.monthlyTransactions.filter { tx ->
            val matchesType = filters.typeFilter == null || tx.type == filters.typeFilter
            val matchesCategory = filters.categoryFilterKey == null ||
                tx.categoryKey == filters.categoryFilterKey
            val matchesWallet = filters.walletFilterId == null ||
                tx.walletId == filters.walletFilterId ||
                tx.toWalletId == filters.walletFilterId
            val matchesTag = filters.tagFilter == null || filters.tagFilter in tx.tags
            val catDisplay = base.categoryByKey[tx.categoryKey]?.displayName
                ?: CategoryItem.resolve(tx.categoryKey, base.allCategories).displayName
            val walletDisplay = base.walletById[tx.walletId]?.name.orEmpty()
            val matchesQuery = query.isEmpty() ||
                tx.note.lowercase().contains(query) ||
                catDisplay.lowercase().contains(query) ||
                walletDisplay.lowercase().contains(query) ||
                tx.tags.any { it.contains(query) }
            matchesType && matchesCategory && matchesWallet && matchesTag && matchesQuery
        }

        val grouped = filtered
            .groupBy { it.date }
            .map { (date, dayTxs) ->
                val dailyNet = dayTxs.sumOf { tx ->
                    when (tx.type) {
                        TransactionType.INCOME -> tx.amountMinorUnits
                        TransactionType.EXPENSE -> -tx.amountMinorUnits
                        TransactionType.TRANSFER -> 0L
                    }
                }
                DateTransactionGroup(
                    date = date,
                    dailyNetMinor = dailyNet,
                    transactions = dayTxs
                )
            }

        FilteredHistoryState(filters = filters, grouped = grouped)
    }.flowOn(Dispatchers.Default)

    // Period insights compute independently of History search/filter changes.
    private val insightsStateFlow = combine(
        coreDataFlow,
        insightQueryFlow
    ) { core, query ->
        val todayDate = LocalDate.now()
        val allCategories = CategoryItem.BUILT_IN + core.customCategories
        val (insightStart, insightEnd) = when (query.range) {
            InsightRange.THIS_WEEK -> Pair(todayDate.minusDays(6), todayDate)
            InsightRange.LAST_30_DAYS -> Pair(todayDate.minusDays(29), todayDate)
            InsightRange.SELECTED_MONTH -> Pair(core.month.atDay(1), core.month.atEndOfMonth())
            InsightRange.THIS_YEAR -> Pair(LocalDate.of(todayDate.year, 1, 1), todayDate)
            InsightRange.CUSTOM -> Pair(query.customStart, query.customEnd)
        }
        val periodInsights = FinanceCalculator.calculatePeriodInsights(
            allTransactions = core.allTransactions,
            startDate = insightStart,
            endDate = insightEnd,
            allCategories = allCategories,
            tagFilter = query.tagFilter
        )
        InsightsState(query = query, insights = periodInsights)
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<FinanceUiState> = combine(
        baseComputedFlow,
        filteredHistoryFlow,
        insightsStateFlow
    ) { base, history, insights ->
        FinanceUiState(
            selectedMonth = base.selectedMonth,
            today = base.today,
            allTimeNetBalanceMinor = base.allTimeNetBalanceMinor,
            monthComparison = base.monthComparison,
            wallets = base.wallets,
            walletBalances = base.walletBalances,
            allCategories = base.allCategories,
            customCategories = base.customCategories,
            recurringItems = base.recurringItems,
            pendingRecurringItems = base.pendingRecurringItems,
            favoriteTemplates = base.favoriteTemplates,
            savingsGoals = base.savingsGoals,
            debts = base.debts,
            totalGoalsSavedMinor = base.totalGoalsSavedMinor,
            totalOwedToMeMinor = base.totalOwedToMeMinor,
            totalIOweMinor = base.totalIOweMinor,
            netWorth = base.netWorth,
            sixMonthTrend = base.sixMonthTrend,
            insightRange = insights.query.range,
            customInsightStart = insights.query.customStart,
            customInsightEnd = insights.query.customEnd,
            insightTagFilter = insights.query.tagFilter,
            periodInsights = insights.insights,
            monthlyTransactions = base.monthlyTransactions,
            recentTransactions = base.recentTransactions,
            groupedFilteredTransactions = history.grouped,
            summary = base.summary,
            overallBudget = base.overallBudget,
            categoryBudgets = base.categoryBudgets,
            searchQuery = history.filters.searchQuery,
            typeFilter = history.filters.typeFilter,
            categoryFilterKey = history.filters.categoryFilterKey,
            walletFilterId = history.filters.walletFilterId,
            tagFilter = history.filters.tagFilter,
            availableTags = base.availableTags,
            walletById = base.walletById,
            categoryByKey = base.categoryByKey
        )
    }
        .distinctUntilChanged()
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

    fun selectMonth(yearMonth: YearMonth) {
        selectedMonthFlow.value = yearMonth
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

    fun updateCategoryFilter(categoryKey: String?) {
        filterStateFlow.value = filterStateFlow.value.copy(categoryFilterKey = categoryKey)
    }

    fun updateWalletFilter(walletId: Long?) {
        filterStateFlow.value = filterStateFlow.value.copy(walletFilterId = walletId)
    }

    fun updateTagFilter(tag: String?) {
        filterStateFlow.value = filterStateFlow.value.copy(tagFilter = tag)
    }

    fun clearFilters() {
        filterStateFlow.value = FilterState()
    }

    fun updateInsightRange(range: InsightRange) {
        insightQueryFlow.value = insightQueryFlow.value.copy(range = range)
    }

    fun updateCustomInsightRange(start: LocalDate, end: LocalDate) {
        val safeEnd = if (end.isBefore(start)) start else end
        insightQueryFlow.value = insightQueryFlow.value.copy(
            range = InsightRange.CUSTOM,
            customStart = start,
            customEnd = safeEnd
        )
    }

    fun updateInsightTagFilter(tag: String?) {
        insightQueryFlow.value = insightQueryFlow.value.copy(tagFilter = tag)
    }

    fun saveFavoriteTemplate(template: FavoriteTemplate) {
        viewModelScope.launch {
            repository.saveFavoriteTemplate(template)
        }
    }

    fun deleteFavoriteTemplate(id: Long) {
        viewModelScope.launch {
            repository.deleteFavoriteTemplate(id)
        }
    }

    suspend fun logFavoriteTemplateForToday(template: FavoriteTemplate): Transaction {
        val created = repository.logFavoriteTemplateForToday(template)
        if (template.type == TransactionType.EXPENSE) {
            val targetMonth = YearMonth.from(created.date)
            val allCats = CategoryItem.BUILT_IN + repository.getCustomCategoriesOnce()
            val afterSummary = FinanceCalculator.calculateMonthlySummary(
                repository.getTransactionsForMonthOnce(targetMonth),
                allCats
            )
            // Re-use budget warning check safely against before-state approximation
            val beforeSummary = afterSummary.copy(
                totalExpenseMinor = (afterSummary.totalExpenseMinor - template.amountMinorUnits).coerceAtLeast(0L)
            )
            emitBudgetWarningIfTriggered(
                month = targetMonth,
                categoryKey = template.categoryKey,
                allCategories = allCats,
                beforeSummary = beforeSummary
            )
        }
        return created
    }

    suspend fun getTransactionById(id: Long): Transaction? {
        return repository.getTransactionById(id)
    }

    fun saveTransaction(
        id: Long,
        type: TransactionType,
        amountMinorUnits: Long,
        categoryKey: String,
        walletId: Long,
        toWalletId: Long?,
        note: String,
        date: LocalDate,
        receiptPath: String? = null,
        tags: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            val targetMonth = YearMonth.from(date)
            val allCats = CategoryItem.BUILT_IN + repository.getCustomCategoriesOnce()
            val beforeSummary = if (type == TransactionType.EXPENSE) {
                FinanceCalculator.calculateMonthlySummary(
                    repository.getTransactionsForMonthOnce(targetMonth),
                    allCats
                )
            } else {
                null
            }

            val resolvedCategoryKey = if (type == TransactionType.TRANSFER) {
                CategoryItem.TRANSFER_CATEGORY.key
            } else {
                categoryKey
            }

            repository.saveTransaction(
                Transaction(
                    id = id,
                    type = type,
                    amountMinorUnits = amountMinorUnits,
                    category = Category.fromNameOrDefault(resolvedCategoryKey),
                    categoryKey = resolvedCategoryKey,
                    walletId = walletId,
                    toWalletId = if (type == TransactionType.TRANSFER) toWalletId else null,
                    note = note.trim(),
                    date = date,
                    receiptPath = receiptPath,
                    tags = tags
                )
            )

            if (type == TransactionType.EXPENSE && beforeSummary != null) {
                emitBudgetWarningIfTriggered(
                    month = targetMonth,
                    categoryKey = resolvedCategoryKey,
                    allCategories = allCats,
                    beforeSummary = beforeSummary
                )
            }
        }
    }

    suspend fun duplicateTransactionForToday(source: Transaction): Transaction {
        val today = LocalDate.now()
        val targetMonth = YearMonth.from(today)
        val allCats = CategoryItem.BUILT_IN + repository.getCustomCategoriesOnce()
        val beforeSummary = if (source.type == TransactionType.EXPENSE) {
            FinanceCalculator.calculateMonthlySummary(
                repository.getTransactionsForMonthOnce(targetMonth),
                allCats
            )
        } else {
            null
        }

        val copy = source.copy(id = 0L, date = today)
        val newId = repository.saveTransaction(copy)

        if (source.type == TransactionType.EXPENSE && beforeSummary != null) {
            emitBudgetWarningIfTriggered(
                month = targetMonth,
                categoryKey = source.categoryKey,
                allCategories = allCats,
                beforeSummary = beforeSummary
            )
        }

        return copy.copy(id = newId)
    }

    private suspend fun emitBudgetWarningIfTriggered(
        month: YearMonth,
        categoryKey: String,
        allCategories: List<CategoryItem>,
        beforeSummary: MonthlySummary
    ) {
        val budgets = repository.getBudgetsOnce()
        if (budgets.isEmpty()) return

        val afterSummary = FinanceCalculator.calculateMonthlySummary(
            repository.getTransactionsForMonthOnce(month),
            allCategories
        )

        val overallLimit = budgets[BudgetProgress.OVERALL_KEY] ?: 0L
        val currencyCode = settingsRepository.current().currency.code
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
                        (afterOverall.spentMinorUnits - afterOverall.limitMinorUnits).coerceAtLeast(0L),
                        currencyCode = currencyCode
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

        val catLimit = budgets[categoryKey] ?: 0L
        if (catLimit > 0L) {
            val catItem = CategoryItem.resolve(categoryKey, allCategories)
            val beforeCatSpent = beforeSummary.categoryBreakdowns
                .firstOrNull { it.category.key == categoryKey }?.totalMinorUnits ?: 0L
            val afterCatSpent = afterSummary.categoryBreakdowns
                .firstOrNull { it.category.key == categoryKey }?.totalMinorUnits ?: 0L

            if (afterCatSpent > beforeCatSpent) {
                val afterCat = FinanceCalculator.calculateBudgetProgress(
                    budgetKey = categoryKey,
                    label = catItem.displayName,
                    category = catItem,
                    spentMinorUnits = afterCatSpent,
                    limitMinorUnits = catLimit
                )
                when (afterCat.status) {
                    BudgetStatus.EXCEEDED -> {
                        _alerts.tryEmit(
                            "Over ${catItem.displayName} budget (${afterCat.percentUsed}% used)"
                        )
                    }
                    BudgetStatus.WARNING -> {
                        _alerts.tryEmit(
                            "Warning: ${catItem.displayName} budget reached ${afterCat.percentUsed}%"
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

    fun saveWallet(id: Long, name: String, iconKey: String, colorArgb: Long) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.saveWallet(
                Wallet(
                    id = id,
                    name = trimmed,
                    iconKey = iconKey,
                    colorArgb = colorArgb
                )
            )
        }
    }

    fun deleteWallet(id: Long) {
        viewModelScope.launch {
            repository.deleteWallet(id)
        }
    }

    fun saveCustomCategory(
        existingKey: String?,
        displayName: String,
        colorArgb: Long,
        scope: CategoryScope
    ): String {
        val key = existingKey ?: "CUSTOM_${UUID.randomUUID().toString().take(8).uppercase()}"
        val trimmed = displayName.trim()
        if (trimmed.isEmpty()) return key
        viewModelScope.launch {
            repository.saveCustomCategory(
                CategoryItem(
                    key = key,
                    displayName = trimmed,
                    colorArgb = colorArgb,
                    scope = scope,
                    isCustom = true
                )
            )
        }
        return key
    }

    fun deleteCustomCategory(categoryKey: String) {
        viewModelScope.launch {
            repository.deleteCustomCategory(categoryKey)
        }
    }

    fun saveRecurringItem(item: RecurringItem) {
        viewModelScope.launch {
            repository.saveRecurringItem(item)
        }
    }

    fun deleteRecurringItem(id: Long) {
        viewModelScope.launch {
            repository.deleteRecurringItem(id)
        }
    }

    fun saveSavingsGoal(goal: SavingsGoal) {
        viewModelScope.launch {
            repository.saveSavingsGoal(goal)
        }
    }

    fun deleteSavingsGoal(id: Long) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(id)
        }
    }

    fun contributeToSavingsGoal(
        goal: SavingsGoal,
        amountMinorUnits: Long,
        walletId: Long,
        deductFromWallet: Boolean
    ) {
        viewModelScope.launch {
            val updated = repository.contributeToSavingsGoal(
                goalId = goal.id,
                amountMinorUnits = amountMinorUnits,
                walletId = walletId,
                deductFromWallet = deductFromWallet
            )
            if (updated != null) {
                val currency = settingsRepository.current().currency.code
                val formatted = MoneyFormatter.format(amountMinorUnits, currencyCode = currency)
                val msg = if (updated.isCompleted) {
                    "Goal reached: ${updated.name} (+$formatted)!"
                } else {
                    "Added $formatted to ${updated.name}"
                }
                _alerts.tryEmit(msg)
            }
        }
    }

    fun saveDebt(debt: DebtRecord) {
        viewModelScope.launch {
            repository.saveDebt(debt)
        }
    }

    fun deleteDebt(id: Long) {
        viewModelScope.launch {
            repository.deleteDebt(id)
        }
    }

    fun recordDebtPayment(debt: DebtRecord, paymentMinorUnits: Long, walletId: Long) {
        viewModelScope.launch {
            val updated = repository.recordDebtPayment(
                debtId = debt.id,
                paymentMinorUnits = paymentMinorUnits,
                walletId = walletId
            )
            if (updated != null) {
                val currency = settingsRepository.current().currency.code
                val formatted = MoneyFormatter.format(paymentMinorUnits, currencyCode = currency)
                val msg = if (updated.isFullyPaid) {
                    "Settled debt with ${updated.personName} ($formatted)"
                } else {
                    "Recorded $formatted payment with ${updated.personName}"
                }
                _alerts.tryEmit(msg)
            }
        }
    }

    fun markDebtPaid(debt: DebtRecord) {
        if (debt.remainingMinorUnits <= 0L) return
        recordDebtPayment(debt, debt.remainingMinorUnits, debt.walletId)
    }

    fun saveSplitBill(
        title: String,
        breakdown: SplitBillBreakdown,
        categoryKey: String,
        walletId: Long,
        iPaidFullBill: Boolean
    ) {
        viewModelScope.launch {
            repository.saveSplitBill(
                title = title,
                breakdown = breakdown,
                categoryKey = categoryKey,
                walletId = walletId,
                iPaidFullBill = iPaidFullBill
            )
            val currency = settingsRepository.current().currency.code
            val formattedTotal = MoneyFormatter.format(breakdown.totalMinorUnits, currencyCode = currency)
            val msg = if (iPaidFullBill && breakdown.friendShares.isNotEmpty()) {
                "Split $formattedTotal + added ${breakdown.friendShares.size} debts"
            } else {
                "Logged your share (${MoneyFormatter.format(breakdown.myShareMinorUnits, currencyCode = currency)})"
            }
            _alerts.tryEmit(msg)
        }
    }

    fun logRecurringForSelectedMonth(item: RecurringItem) {
        viewModelScope.launch {
            val month = selectedMonthFlow.value
            val allCats = CategoryItem.BUILT_IN + repository.getCustomCategoriesOnce()
            val beforeSummary = if (item.type == TransactionType.EXPENSE) {
                FinanceCalculator.calculateMonthlySummary(
                    repository.getTransactionsForMonthOnce(month),
                    allCats
                )
            } else {
                null
            }

            repository.logRecurringForMonth(item, month)
            val currencyCode = settingsRepository.current().currency.code
            _alerts.tryEmit(
                "Logged \"${item.title}\" (${MoneyFormatter.format(item.amountMinorUnits, currencyCode = currencyCode)})"
            )

            if (item.type == TransactionType.EXPENSE && beforeSummary != null) {
                emitBudgetWarningIfTriggered(
                    month = month,
                    categoryKey = item.categoryKey,
                    allCategories = allCats,
                    beforeSummary = beforeSummary
                )
            }
        }
    }

    suspend fun buildCsvExport(allTime: Boolean): String {
        val transactions = if (allTime) {
            repository.getAllTransactionsOnce()
        } else {
            repository.getTransactionsForMonthOnce(selectedMonthFlow.value)
        }
        val allCats = CategoryItem.BUILT_IN + repository.getCustomCategoriesOnce()
        val wallets = repository.getWalletsOnce()
        val currencyCode = settingsRepository.current().currency.code
        return CsvExporter.buildCsv(transactions, allCats, wallets, currencyCode)
    }

    suspend fun writeMonthlyPdfReport(outputStream: OutputStream) {
        val month = selectedMonthFlow.value
        val transactions = repository.getTransactionsForMonthOnce(month)
        val allCats = CategoryItem.BUILT_IN + repository.getCustomCategoriesOnce()
        val wallets = repository.getWalletsOnce()
        val currencyCode = settingsRepository.current().currency.code
        val summary = FinanceCalculator.calculateMonthlySummary(transactions, allCats)
        PdfReportGenerator.writeMonthlyReport(
            outputStream = outputStream,
            month = month,
            summary = summary,
            transactions = transactions,
            allCategories = allCats,
            wallets = wallets,
            currencyCode = currencyCode
        )
    }

    suspend fun buildJsonBackup(): Pair<String, BackupSnapshot> {
        val snapshot = BackupSnapshot(
            exportedAtIso = Instant.now().toString(),
            currencyCode = settingsRepository.current().currency.code,
            transactions = repository.getAllTransactionsOnce(),
            budgets = repository.getBudgetsOnce(),
            wallets = repository.getWalletsOnce(),
            customCategories = repository.getCustomCategoriesOnce(),
            recurringItems = repository.getRecurringItemsOnce(),
            savingsGoals = repository.getSavingsGoalsOnce(),
            debts = repository.getDebtsOnce(),
            favoriteTemplates = repository.getFavoriteTemplatesOnce()
        )
        return Pair(BackupJsonCodec.encode(snapshot), snapshot)
    }

    suspend fun restoreJsonBackup(snapshot: BackupSnapshot, replaceExisting: Boolean) {
        repository.restoreBackup(snapshot, replaceExisting)
    }

    suspend fun getReferencedReceiptPaths(): Set<String> {
        return repository.getAllTransactionsOnce()
            .mapNotNull { it.receiptPath?.takeIf { p -> p.isNotBlank() } }
            .toSet()
    }

    suspend fun importCsvTransactions(rawCsv: String): CsvImportResult {
        val allCats = CategoryItem.BUILT_IN + repository.getCustomCategoriesOnce()
        val wallets = repository.getWalletsOnce()
        val result = CsvImporter.parseCsv(rawCsv, allCats, wallets)
        if (result.transactions.isNotEmpty()) {
            repository.importTransactions(result.transactions)
        }
        return result
    }

    companion object {
        fun factory(
            repository: FinanceRepository,
            settingsRepository: SettingsRepository
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) {
                        return FinanceViewModel(repository, settingsRepository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
