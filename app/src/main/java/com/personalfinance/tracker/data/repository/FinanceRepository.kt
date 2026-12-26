package com.personalfinance.tracker.data.repository

import androidx.room.withTransaction
import com.personalfinance.tracker.data.local.AppDatabase
import com.personalfinance.tracker.data.local.BudgetDao
import com.personalfinance.tracker.data.local.BudgetEntity
import com.personalfinance.tracker.data.local.CustomCategoryDao
import com.personalfinance.tracker.data.local.DebtDao
import com.personalfinance.tracker.data.local.FavoriteTemplateDao
import com.personalfinance.tracker.data.local.RecurringItemDao
import com.personalfinance.tracker.data.local.SavingsGoalDao
import com.personalfinance.tracker.data.local.TransactionDao
import com.personalfinance.tracker.data.local.WalletDao
import com.personalfinance.tracker.data.local.toCustomEntity
import com.personalfinance.tracker.data.local.toDomain
import com.personalfinance.tracker.data.local.toEntity
import com.personalfinance.tracker.domain.model.BackupSnapshot
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.DebtDirection
import com.personalfinance.tracker.domain.model.DebtRecord
import com.personalfinance.tracker.domain.model.FavoriteTemplate
import com.personalfinance.tracker.domain.model.RecurringItem
import com.personalfinance.tracker.domain.model.SavingsGoal
import com.personalfinance.tracker.domain.model.SplitBillBreakdown
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

class FinanceRepository(
    private val database: AppDatabase,
    private val transactionDao: TransactionDao,
    private val budgetDao: BudgetDao,
    private val walletDao: WalletDao,
    private val customCategoryDao: CustomCategoryDao,
    private val recurringItemDao: RecurringItemDao,
    private val savingsGoalDao: SavingsGoalDao,
    private val debtDao: DebtDao,
    private val favoriteTemplateDao: FavoriteTemplateDao
) {
    fun observeTransactionsForMonth(yearMonth: YearMonth): Flow<List<Transaction>> {
        val startDay = yearMonth.atDay(1).toEpochDay()
        val endDay = yearMonth.atEndOfMonth().toEpochDay()
        return transactionDao.observeByDateRange(startDay, endDay)
            .map { entities -> entities.map { it.toDomain() } }
    }

    fun observeTransactionsForMonthRange(startMonth: YearMonth, endMonth: YearMonth): Flow<List<Transaction>> {
        val startDay = startMonth.atDay(1).toEpochDay()
        val endDay = endMonth.atEndOfMonth().toEpochDay()
        return transactionDao.observeByDateRange(startDay, endDay)
            .map { entities -> entities.map { it.toDomain() } }
    }

    fun observeAllTransactions(): Flow<List<Transaction>> {
        return transactionDao.observeAll().map { list -> list.map { it.toDomain() } }
    }

    fun observeFavoriteTemplates(): Flow<List<FavoriteTemplate>> {
        return favoriteTemplateDao.observeAll().map { entities -> entities.map { it.toDomain() } }
    }

    suspend fun getFavoriteTemplatesOnce(): List<FavoriteTemplate> {
        return favoriteTemplateDao.getAllOnce().map { it.toDomain() }
    }

    suspend fun saveFavoriteTemplate(template: FavoriteTemplate): Long {
        return favoriteTemplateDao.upsert(template.toEntity())
    }

    suspend fun deleteFavoriteTemplate(id: Long) {
        favoriteTemplateDao.deleteById(id)
    }

    suspend fun logFavoriteTemplateForToday(template: FavoriteTemplate): Transaction {
        val noteText = template.note.ifBlank { template.title }
        val newTx = Transaction(
            id = 0L,
            type = template.type,
            amountMinorUnits = template.amountMinorUnits,
            category = Category.fromNameOrDefault(template.categoryKey),
            categoryKey = template.categoryKey,
            walletId = template.walletId,
            toWalletId = null,
            note = noteText.take(120),
            date = LocalDate.now(),
            tags = template.tags
        )
        val savedId = transactionDao.upsert(newTx.toEntity())
        return newTx.copy(id = savedId)
    }

    fun observeBudgets(): Flow<Map<String, Long>> {
        return budgetDao.observeAll().map { entities ->
            entities.associate { it.budgetKey to it.limitMinorUnits }
        }
    }

    fun observeWallets(): Flow<List<Wallet>> {
        return walletDao.observeAll().map { entities -> entities.map { it.toDomain() } }
    }

    fun observeCustomCategories(): Flow<List<CategoryItem>> {
        return customCategoryDao.observeAll().map { entities -> entities.map { it.toDomain() } }
    }

    fun observeRecurringItems(): Flow<List<RecurringItem>> {
        return recurringItemDao.observeAll().map { entities -> entities.map { it.toDomain() } }
    }

    fun observeSavingsGoals(): Flow<List<SavingsGoal>> {
        return savingsGoalDao.observeAll().map { entities -> entities.map { it.toDomain() } }
    }

    fun observeDebts(): Flow<List<DebtRecord>> {
        return debtDao.observeAll().map { entities -> entities.map { it.toDomain() } }
    }

    fun observeAllTimeNetBalance(): Flow<Long> {
        return transactionDao.observeAllTimeNetBalance()
    }

    fun observeExpenseTotalForMonth(yearMonth: YearMonth): Flow<Long> {
        val startDay = yearMonth.atDay(1).toEpochDay()
        val endDay = yearMonth.atEndOfMonth().toEpochDay()
        return transactionDao.observeExpenseTotalByDateRange(startDay, endDay)
    }

    suspend fun getBudgetsOnce(): Map<String, Long> {
        return budgetDao.getAllOnce().associate { it.budgetKey to it.limitMinorUnits }
    }

    suspend fun getWalletsOnce(): List<Wallet> {
        return walletDao.getAllOnce().map { it.toDomain() }
    }

    suspend fun getCustomCategoriesOnce(): List<CategoryItem> {
        return customCategoryDao.getAllOnce().map { it.toDomain() }
    }

    suspend fun getRecurringItemsOnce(): List<RecurringItem> {
        return recurringItemDao.getAllOnce().map { it.toDomain() }
    }

    suspend fun getSavingsGoalsOnce(): List<SavingsGoal> {
        return savingsGoalDao.getAllOnce().map { it.toDomain() }
    }

    suspend fun getDebtsOnce(): List<DebtRecord> {
        return debtDao.getAllOnce().map { it.toDomain() }
    }

    suspend fun getTransactionById(id: Long): Transaction? {
        return transactionDao.getById(id)?.toDomain()
    }

    suspend fun saveTransaction(transaction: Transaction): Long {
        return transactionDao.upsert(transaction.toEntity())
    }

    suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteById(id)
    }

    suspend fun setBudgetLimit(budgetKey: String, limitMinorUnits: Long) {
        if (limitMinorUnits <= 0L) {
            budgetDao.deleteByKey(budgetKey)
        } else {
            budgetDao.upsert(BudgetEntity(budgetKey = budgetKey, limitMinorUnits = limitMinorUnits))
        }
    }

    suspend fun clearBudgetLimit(budgetKey: String) {
        budgetDao.deleteByKey(budgetKey)
    }

    suspend fun saveWallet(wallet: Wallet): Long {
        return walletDao.upsert(wallet.toEntity())
    }

    suspend fun deleteWallet(id: Long) {
        if (id == Wallet.DEFAULT_WALLET_ID) return
        walletDao.deleteById(id)
    }

    suspend fun saveCustomCategory(category: CategoryItem) {
        customCategoryDao.upsert(category.toCustomEntity())
    }

    suspend fun deleteCustomCategory(categoryKey: String) {
        database.withTransaction {
            customCategoryDao.deleteByKey(categoryKey)
            budgetDao.deleteByKey(categoryKey)
        }
    }

    suspend fun saveRecurringItem(item: RecurringItem): Long {
        return recurringItemDao.upsert(item.toEntity())
    }

    suspend fun deleteRecurringItem(id: Long) {
        recurringItemDao.deleteById(id)
    }

    suspend fun saveSavingsGoal(goal: SavingsGoal): Long {
        return savingsGoalDao.upsert(goal.toEntity())
    }

    suspend fun deleteSavingsGoal(id: Long) {
        savingsGoalDao.deleteById(id)
    }

    suspend fun contributeToSavingsGoal(
        goalId: Long,
        amountMinorUnits: Long,
        walletId: Long,
        deductFromWallet: Boolean
    ): SavingsGoal? {
        if (amountMinorUnits <= 0L) return null
        var updatedGoal: SavingsGoal? = null
        database.withTransaction {
            val current = savingsGoalDao.getById(goalId)?.toDomain() ?: return@withTransaction
            val newSaved = try {
                Math.addExact(current.savedMinorUnits, amountMinorUnits)
            } catch (_: ArithmeticException) {
                Long.MAX_VALUE
            }
            val next = current.copy(savedMinorUnits = newSaved)
            savingsGoalDao.upsert(next.toEntity())
            if (deductFromWallet) {
                val tx = Transaction(
                    id = 0L,
                    type = TransactionType.EXPENSE,
                    amountMinorUnits = amountMinorUnits,
                    category = Category.OTHER,
                    categoryKey = Category.OTHER.name,
                    walletId = walletId,
                    toWalletId = null,
                    note = "Savings: ${current.name}".take(120),
                    date = LocalDate.now()
                )
                transactionDao.upsert(tx.toEntity())
            }
            updatedGoal = next
        }
        return updatedGoal
    }

    suspend fun saveDebt(debt: DebtRecord): Long {
        val settled = debt.isSettled || (debt.totalMinorUnits > 0L && debt.paidMinorUnits >= debt.totalMinorUnits)
        return debtDao.upsert(debt.copy(isSettled = settled).toEntity())
    }

    suspend fun deleteDebt(id: Long) {
        debtDao.deleteById(id)
    }

    suspend fun recordDebtPayment(
        debtId: Long,
        paymentMinorUnits: Long,
        walletId: Long
    ): DebtRecord? {
        if (paymentMinorUnits <= 0L) return null
        var updatedDebt: DebtRecord? = null
        database.withTransaction {
            val current = debtDao.getById(debtId)?.toDomain() ?: return@withTransaction
            val actualPayment = paymentMinorUnits.coerceAtMost(current.remainingMinorUnits)
            if (actualPayment <= 0L) return@withTransaction

            val newPaid = (current.paidMinorUnits + actualPayment).coerceAtMost(current.totalMinorUnits)
            val settled = newPaid >= current.totalMinorUnits
            val next = current.copy(
                paidMinorUnits = newPaid,
                isSettled = settled
            )
            debtDao.upsert(next.toEntity())

            val txType = when (current.direction) {
                DebtDirection.OWED_TO_ME -> TransactionType.INCOME
                DebtDirection.I_OWE -> TransactionType.EXPENSE
            }
            val notePrefix = when (current.direction) {
                DebtDirection.OWED_TO_ME -> "Debt collected"
                DebtDirection.I_OWE -> "Debt paid"
            }
            val tx = Transaction(
                id = 0L,
                type = txType,
                amountMinorUnits = actualPayment,
                category = Category.OTHER,
                categoryKey = Category.OTHER.name,
                walletId = walletId,
                toWalletId = null,
                note = "$notePrefix: ${current.personName}".take(120),
                date = LocalDate.now()
            )
            transactionDao.upsert(tx.toEntity())
            updatedDebt = next
        }
        return updatedDebt
    }

    suspend fun saveSplitBill(
        title: String,
        breakdown: SplitBillBreakdown,
        categoryKey: String,
        walletId: Long,
        iPaidFullBill: Boolean
    ) {
        val today = LocalDate.now()
        val expenseAmount = if (iPaidFullBill) breakdown.totalMinorUnits else breakdown.myShareMinorUnits
        val cleanTitle = title.trim().ifBlank { "Shared bill" }

        database.withTransaction {
            if (expenseAmount > 0L) {
                val tx = Transaction(
                    id = 0L,
                    type = TransactionType.EXPENSE,
                    amountMinorUnits = expenseAmount,
                    category = Category.fromNameOrDefault(categoryKey),
                    categoryKey = categoryKey,
                    walletId = walletId,
                    toWalletId = null,
                    note = cleanTitle.take(120),
                    date = today,
                    tags = listOf("split")
                )
                transactionDao.upsert(tx.toEntity())
            }

            if (iPaidFullBill) {
                for (share in breakdown.friendShares) {
                    if (share.amountMinorUnits <= 0L) continue
                    val debt = DebtRecord(
                        id = 0L,
                        personName = share.personName,
                        direction = DebtDirection.OWED_TO_ME,
                        totalMinorUnits = share.amountMinorUnits,
                        paidMinorUnits = 0L,
                        walletId = walletId,
                        dueDate = null,
                        note = cleanTitle.take(100),
                        isSettled = false
                    )
                    debtDao.upsert(debt.toEntity())
                }
            }
        }
    }

    suspend fun logRecurringForMonth(item: RecurringItem, yearMonth: YearMonth): Transaction {
        val clampedDay = item.dayOfMonth.coerceIn(1, yearMonth.lengthOfMonth())
        val txDate = yearMonth.atDay(clampedDay)
        val noteText = item.note.ifBlank { item.title }
        val newTx = Transaction(
            id = 0L,
            type = item.type,
            amountMinorUnits = item.amountMinorUnits,
            category = Category.fromNameOrDefault(item.categoryKey),
            categoryKey = item.categoryKey,
            walletId = item.walletId,
            toWalletId = null,
            note = noteText,
            date = txDate
        )
        var savedId = 0L
        database.withTransaction {
            savedId = transactionDao.upsert(newTx.toEntity())
            recurringItemDao.markLoggedForMonth(item.id, yearMonth.toString())
        }
        return newTx.copy(id = savedId)
    }

    suspend fun getTransactionsForMonthOnce(yearMonth: YearMonth): List<Transaction> {
        val startDay = yearMonth.atDay(1).toEpochDay()
        val endDay = yearMonth.atEndOfMonth().toEpochDay()
        return transactionDao.getByDateRangeOnce(startDay, endDay).map { it.toDomain() }
    }

    suspend fun getAllTransactionsOnce(): List<Transaction> {
        return transactionDao.getAllOnce().map { it.toDomain() }
    }

    suspend fun importTransactions(transactions: List<Transaction>) {
        if (transactions.isEmpty()) return
        database.withTransaction {
            transactionDao.insertAll(transactions.map { it.copy(id = 0L).toEntity() })
        }
    }

    suspend fun restoreBackup(snapshot: BackupSnapshot, replaceExisting: Boolean) {
        database.withTransaction {
            if (replaceExisting) {
                transactionDao.deleteAll()
                budgetDao.deleteAll()
                customCategoryDao.deleteAll()
                recurringItemDao.deleteAll()
                savingsGoalDao.deleteAll()
                debtDao.deleteAll()
                favoriteTemplateDao.deleteAll()
                if (snapshot.wallets.isNotEmpty()) {
                    walletDao.deleteAll()
                }
            }
            if (snapshot.wallets.isNotEmpty()) {
                walletDao.upsertAll(snapshot.wallets.map { it.toEntity() })
            }
            if (snapshot.customCategories.isNotEmpty()) {
                customCategoryDao.upsertAll(snapshot.customCategories.map { it.toCustomEntity() })
            }
            if (snapshot.recurringItems.isNotEmpty()) {
                recurringItemDao.insertAll(snapshot.recurringItems.map { it.copy(id = 0L).toEntity() })
            }
            if (snapshot.savingsGoals.isNotEmpty()) {
                savingsGoalDao.insertAll(snapshot.savingsGoals.map { it.copy(id = 0L).toEntity() })
            }
            if (snapshot.debts.isNotEmpty()) {
                debtDao.insertAll(snapshot.debts.map { it.copy(id = 0L).toEntity() })
            }
            if (snapshot.favoriteTemplates.isNotEmpty()) {
                favoriteTemplateDao.insertAll(snapshot.favoriteTemplates.map { it.copy(id = 0L).toEntity() })
            }
            if (snapshot.transactions.isNotEmpty()) {
                transactionDao.insertAll(snapshot.transactions.map { it.copy(id = 0L).toEntity() })
            }
            if (snapshot.budgets.isNotEmpty()) {
                val budgetEntities = snapshot.budgets.entries
                    .filter { it.value > 0L }
                    .map { BudgetEntity(budgetKey = it.key, limitMinorUnits = it.value) }
                if (budgetEntities.isNotEmpty()) {
                    budgetDao.upsertAll(budgetEntities)
                }
            }
        }
    }
}
