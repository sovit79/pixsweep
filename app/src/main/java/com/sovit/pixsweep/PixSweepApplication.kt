package com.sovit.pixsweep

import android.app.Application
import com.sovit.pixsweep.analyze.AnalysisWorker

class PixSweepApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AnalysisWorker.enqueuePeriodic(this)
    }
}
