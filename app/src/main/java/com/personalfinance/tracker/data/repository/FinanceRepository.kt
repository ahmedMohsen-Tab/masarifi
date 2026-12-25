package com.personalfinance.tracker.data.repository

import com.personalfinance.tracker.data.local.BudgetDao
import com.personalfinance.tracker.data.local.BudgetEntity
import com.personalfinance.tracker.data.local.TransactionDao
import com.personalfinance.tracker.data.local.toDomain
import com.personalfinance.tracker.data.local.toEntity
import com.personalfinance.tracker.domain.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.YearMonth

class FinanceRepository(
    private val transactionDao: TransactionDao,
    private val budgetDao: BudgetDao
) {
    fun observeTransactionsForMonth(yearMonth: YearMonth): Flow<List<Transaction>> {
        val startDay = yearMonth.atDay(1).toEpochDay()
        val endDay = yearMonth.atEndOfMonth().toEpochDay()
        return transactionDao.observeByDateRange(startDay, endDay)
            .map { entities -> entities.map { it.toDomain() } }
    }

    fun observeBudgets(): Flow<Map<String, Long>> {
        return budgetDao.observeAll().map { entities ->
            entities.associate { it.budgetKey to it.limitMinorUnits }
        }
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

    suspend fun getTransactionsForMonthOnce(yearMonth: YearMonth): List<Transaction> {
        val startDay = yearMonth.atDay(1).toEpochDay()
        val endDay = yearMonth.atEndOfMonth().toEpochDay()
        return transactionDao.getByDateRangeOnce(startDay, endDay).map { it.toDomain() }
    }

    suspend fun getAllTransactionsOnce(): List<Transaction> {
        return transactionDao.getAllOnce().map { it.toDomain() }
    }
}
