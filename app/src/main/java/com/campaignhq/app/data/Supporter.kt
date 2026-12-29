package com.campaignhq.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "supporters",
    foreignKeys = [
        ForeignKey(
            entity = Campaigner::class,
            parentColumns = ["campaignerId"],
            childColumns = ["campaignerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("campaignerId")]
)
data class Supporter(
    @PrimaryKey(autoGenerate = true)
    val infoId: Long = 0,
    val campaignerId: Long,
    val firstName: String,
    val lastName: String,
    val personalNeed: String,
    val wardNeed: String,
    val createdAt: Long = System.currentTimeMillis(),
    val syncedAt: Long? = null
)
