package com.personalfinance.tracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteTemplateDao {
    @Query("SELECT * FROM favorite_templates ORDER BY id ASC")
    fun observeAll(): Flow<List<FavoriteTemplateEntity>>

    @Query("SELECT * FROM favorite_templates ORDER BY id ASC")
    suspend fun getAllOnce(): List<FavoriteTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FavoriteTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FavoriteTemplateEntity>)

    @Query("DELETE FROM favorite_templates WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM favorite_templates")
    suspend fun deleteAll()
}
