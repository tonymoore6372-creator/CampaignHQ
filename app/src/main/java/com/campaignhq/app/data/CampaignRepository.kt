package com.campaignhq.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class CampaignRepository(
    private val campaignerDao: CampaignerDao,
    private val supporterDao: SupporterDao
) {
    val campaigners: Flow<List<Campaigner>> = campaignerDao.getAll()
    val supporters: Flow<List<Supporter>> = supporterDao.getAll()
    val pendingSupporters: Flow<List<Supporter>> = supporterDao.getPending()
    val syncedSupporters: Flow<List<Supporter>> = supporterDao.getSynced()
    val campaignerCount: Flow<Int> = campaignerDao.countAll()
    val supporterCount: Flow<Int> = supporterDao.countAll()
    val pendingSupporterCount: Flow<Int> = supporterDao.countPending()

    val pendingExportRows: Flow<List<SupporterExportRow>> = combine(pendingSupporters, campaigners) { supporterList, campaignerList ->
        toExportRows(supporterList, campaignerList)
    }

    val allExportRows: Flow<List<SupporterExportRow>> = combine(supporters, campaigners) { supporterList, campaignerList ->
        toExportRows(supporterList, campaignerList)
    }

    private fun toExportRows(supporterList: List<Supporter>, campaignerList: List<Campaigner>): List<SupporterExportRow> {
        val campaignerById = campaignerList.associateBy { it.campaignerId }
        return supporterList.map { s ->
            val c = campaignerById[s.campaignerId]
            SupporterExportRow(
                infoId = s.infoId,
                supporterFirstName = s.firstName,
                supporterLastName = s.lastName,
                personalNeed = s.personalNeed,
                wardNeed = s.wardNeed,
                campaignerName = c?.let { "${it.firstName} ${it.lastName}" } ?: "Unknown",
                district = c?.district.orEmpty(),
                llg = c?.llg.orEmpty(),
                ward = c?.ward.orEmpty(),
                createdAt = s.createdAt
            )
        }
    }

    suspend fun addCampaigner(c: Campaigner): Long = campaignerDao.insert(c)

    suspend fun addSupporter(s: Supporter): Long = supporterDao.insert(s)

    fun supportersFor(campaignerId: Long): Flow<List<Supporter>> = supporterDao.getByCampaigner(campaignerId)

    suspend fun markSupportersSynced(ids: List<Long>, timestamp: Long = System.currentTimeMillis()) {
        if (ids.isNotEmpty()) supporterDao.markSynced(ids, timestamp)
    }
}
