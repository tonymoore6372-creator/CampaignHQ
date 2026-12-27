package com.campaignhq.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VoterDao {

    @Insert
    suspend fun insert(voter: Voter): Long

    @Query("SELECT * FROM voters ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Voter>>

    @Query("SELECT * FROM voters WHERE campaignerId = :campaignerId ORDER BY createdAt DESC")
    fun getByCampaigner(campaignerId: Long): Flow<List<Voter>>

    @Query("SELECT COUNT(*) FROM voters")
    fun countAll(): Flow<Int>
}
