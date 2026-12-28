package com.campaignhq.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class CampaignRepository(
    private val campaignerDao: CampaignerDao,
    private val supporterDao: SupporterDao
) {
    val campaigners: Flow<List<Campaigner>> = campaignerDao.getAll()
    val supporters: Flow<List<Supporter>> = supporterDao.getAll()
    val campaignerCount: Flow<Int> = campaignerDao.countAll()
    val supporterCount: Flow<Int> = supporterDao.countAll()

    /** Supporter rows flattened with their campaigner's details, ready for export. */
    val exportRows: Flow<List<SupporterExportRow>> = combine(supporters, campaigners) { supporterList, campaignerList ->
        val campaignerById = campaignerList.associateBy { it.campaignerId }
        supporterList.map { v ->
            val c = campaignerById[v.campaignerId]
            SupporterExportRow(
                infoId = v.infoId,
                supporterFirstName = v.firstName,
                supporterLastName = v.lastName,
                personalNeed = v.personalNeed,
                wardNeed = v.wardNeed,
                campaignerName = c?.let { "${it.firstName} ${it.lastName}" } ?: "Unknown",
                district = c?.district.orEmpty(),
                llg = c?.llg.orEmpty(),
                ward = c?.ward.orEmpty(),
                createdAt = v.createdAt
            )
        }
    }

    suspend fun addCampaigner(c: Campaigner): Long = campaignerDao.insert(c)

    suspend fun addSupporter(v: Supporter): Long = supporterDao.insert(v)

    fun supportersFor(campaignerId: Long): Flow<List<Supporter>> = supporterDao.getByCampaigner(campaignerId)
}
