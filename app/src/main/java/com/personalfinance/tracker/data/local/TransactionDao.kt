package com.personalfinance.tracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query(
        """
        SELECT * FROM transactions
        WHERE dateEpochDay >= :startEpochDay AND dateEpochDay <= :endEpochDay
        ORDER BY dateEpochDay DESC, id DESC
        """
    )
    fun observeByDateRange(startEpochDay: Long, endEpochDay: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT COALESCE(
            SUM(
                CASE
                    WHEN type = 'INCOME' THEN amountMinorUnits
                    WHEN type = 'EXPENSE' THEN -amountMinorUnits
                    ELSE 0
                END
            ),
            0
        )
        FROM transactions
        """
    )
    fun observeAllTimeNetBalance(): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(amountMinorUnits), 0)
        FROM transactions
        WHERE type = 'EXPENSE' AND dateEpochDay >= :startEpochDay AND dateEpochDay <= :endEpochDay
        """
    )
    fun observeExpenseTotalByDateRange(startEpochDay: Long, endEpochDay: Long): Flow<Long>

    @Query(
        """
        SELECT * FROM transactions
        WHERE dateEpochDay >= :startEpochDay AND dateEpochDay <= :endEpochDay
        ORDER BY dateEpochDay DESC, id DESC
        """
    )
    suspend fun getByDateRangeOnce(startEpochDay: Long, endEpochDay: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, id DESC")
    suspend fun getAllOnce(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
