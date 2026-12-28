package com.campaignhq.app

import android.app.Application
import com.campaignhq.app.data.AppDatabase
import com.campaignhq.app.data.CampaignRepository

class CampaignHQApp : Application() {

    lateinit var repository: CampaignRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        repository = CampaignRepository(db.campaignerDao(), db.supporterDao())
    }
}
