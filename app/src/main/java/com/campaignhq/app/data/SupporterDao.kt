package com.campaignhq.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SupporterDao {

    @Insert
    suspend fun insert(supporter: Supporter): Long

    @Query("SELECT * FROM supporters ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Supporter>>

    @Query("SELECT * FROM supporters WHERE syncedAt IS NULL ORDER BY createdAt DESC")
    fun getPending(): Flow<List<Supporter>>

    @Query("SELECT * FROM supporters WHERE syncedAt IS NOT NULL ORDER BY syncedAt DESC")
    fun getSynced(): Flow<List<Supporter>>

    @Query("SELECT * FROM supporters WHERE campaignerId = :campaignerId ORDER BY createdAt DESC")
    fun getByCampaigner(campaignerId: Long): Flow<List<Supporter>>

    @Query("SELECT COUNT(*) FROM supporters")
    fun countAll(): Flow<Int>

    @Query("SELECT COUNT(*) FROM supporters WHERE syncedAt IS NULL")
    fun countPending(): Flow<Int>

    @Query("UPDATE supporters SET syncedAt = :timestamp WHERE infoId IN (:ids)")
    suspend fun markSynced(ids: List<Long>, timestamp: Long)
}
