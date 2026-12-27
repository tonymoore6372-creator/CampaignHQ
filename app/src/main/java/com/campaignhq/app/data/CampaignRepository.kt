package com.campaignhq.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class CampaignRepository(
    private val campaignerDao: CampaignerDao,
    private val voterDao: VoterDao
) {
    val campaigners: Flow<List<Campaigner>> = campaignerDao.getAll()
    val voters: Flow<List<Voter>> = voterDao.getAll()
    val campaignerCount: Flow<Int> = campaignerDao.countAll()
    val voterCount: Flow<Int> = voterDao.countAll()

    /** Voter rows flattened with their campaigner's details, ready for export. */
    val exportRows: Flow<List<VoterExportRow>> = combine(voters, campaigners) { voterList, campaignerList ->
        val campaignerById = campaignerList.associateBy { it.campaignerId }
        voterList.map { v ->
            val c = campaignerById[v.campaignerId]
            VoterExportRow(
                infoId = v.infoId,
                voterFirstName = v.firstName,
                voterLastName = v.lastName,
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

    suspend fun addVoter(v: Voter): Long = voterDao.insert(v)

    fun votersFor(campaignerId: Long): Flow<List<Voter>> = voterDao.getByCampaigner(campaignerId)
}
