package com.saimway.superlearning

import android.app.Application
import com.saimway.superlearning.data.repository.SuperLearningRepository
import com.saimway.superlearning.worker.MissionReminderWorker

class SuperLearningApplication : Application() {
    val repository: SuperLearningRepository by lazy {
        SuperLearningRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        MissionReminderWorker.createChannel(this)
        MissionReminderWorker.schedule(this)
    }
}
