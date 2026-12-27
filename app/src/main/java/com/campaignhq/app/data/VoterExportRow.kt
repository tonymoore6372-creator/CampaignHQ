package com.campaignhq.app.data

/**
 * Flattened voter + campaigner row, used only for generating
 * human-readable export files (CSV / TXT / PDF) — never for sync of raw DB data.
 */
data class VoterExportRow(
    val infoId: Long,
    val voterFirstName: String,
    val voterLastName: String,
    val personalNeed: String,
    val wardNeed: String,
    val campaignerName: String,
    val district: String,
    val llg: String,
    val ward: String,
    val createdAt: Long
)
