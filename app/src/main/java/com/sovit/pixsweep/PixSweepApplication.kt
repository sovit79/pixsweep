package com.sovit.pixsweep

import android.app.Application
import com.sovit.pixsweep.ads.AdsManager
import com.sovit.pixsweep.analyze.AnalysisWorker

class PixSweepApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AnalysisWorker.enqueuePeriodic(this)
        AdsManager.get(this) // warm up MobileAds init so banner/reward fill fast
    }
}
