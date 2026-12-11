package com.sovit.pixsweep

import android.app.Application
import com.sovit.pixsweep.ads.AdsManager
import com.sovit.pixsweep.analyze.AnalysisWorker
import com.sovit.pixsweep.notify.ReminderWorker

class PixSweepApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AnalysisWorker.enqueuePeriodic(this)
        ReminderWorker.schedule(this)
        AdsManager.get(this) // warm up MobileAds init so banner/reward fill fast
    }
}
