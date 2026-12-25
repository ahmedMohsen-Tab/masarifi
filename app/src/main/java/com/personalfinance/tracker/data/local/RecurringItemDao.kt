package com.personalfinance.tracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringItemDao {
    @Query("SELECT * FROM recurring_items ORDER BY dayOfMonth ASC, title ASC")
    fun observeAll(): Flow<List<RecurringItemEntity>>

    @Query("SELECT * FROM recurring_items ORDER BY dayOfMonth ASC, title ASC")
    suspend fun getAllOnce(): List<RecurringItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecurringItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<RecurringItemEntity>)

    @Query("UPDATE recurring_items SET lastLoggedYearMonth = :yearMonth WHERE id = :id")
    suspend fun markLoggedForMonth(id: Long, yearMonth: String)

    @Query("DELETE FROM recurring_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM recurring_items")
    suspend fun deleteAll()
}
