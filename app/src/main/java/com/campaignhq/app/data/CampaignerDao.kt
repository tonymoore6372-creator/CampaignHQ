package com.campaignhq.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CampaignerDao {

    @Insert
    suspend fun insert(campaigner: Campaigner): Long

    @Query("SELECT * FROM campaigners ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Campaigner>>

    @Query("SELECT * FROM campaigners WHERE campaignerId = :id")
    suspend fun getById(id: Long): Campaigner?

    @Query("SELECT COUNT(*) FROM campaigners")
    fun countAll(): Flow<Int>
}
