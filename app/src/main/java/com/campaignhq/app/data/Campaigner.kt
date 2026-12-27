package com.campaignhq.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Feature 1: Campaigner registration.
 * One row per campaigner using (or sharing) this device.
 */
@Entity(tableName = "campaigners")
data class Campaigner(
    @PrimaryKey(autoGenerate = true)
    val campaignerId: Long = 0,
    val firstName: String,
    val lastName: String,
    val phone: String,
    val district: String,
    val llg: String,
    val ward: String,
    val createdAt: Long = System.currentTimeMillis()
)
