package com.sovit.pixsweep.analyze

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.sovit.pixsweep.data.MediaScanner
import com.sovit.pixsweep.data.PixSweepDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.concurrent.TimeUnit

class AnalysisWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = PixSweepDatabase.get(applicationContext)
        val dao = db.photoDao()

        // 1. Refresh MediaStore metadata
        MediaScanner(applicationContext, dao).scan()

        // 2. Hash + blur every unanalyzed photo, 4-way parallel
        val resolver = applicationContext.contentResolver
        while (true) {
            val ids = dao.unanalyzedIds(BATCH)
            if (ids.isEmpty()) break
            val total = dao.totalCount()
            coroutineScope {
                ids.map { id ->
                    async(Dispatchers.Default) {
                        val row = dao.byId(id) ?: return@async
                        val result = ThumbDecode.analyze(resolver, row.contentUri)
                        if (result != null) {
                            dao.upsertAll(
                                listOf(row.copy(dHash = result.first, blurScore = result.second, qualityScore = result.third))
                            )
                        } else {
                            // Mark undecodable so the loop terminates
                            dao.upsertAll(listOf(row.copy(dHash = 0L, blurScore = 1000f, qualityScore = 0f)))
                        }
                    }
                }.awaitAll()
            }
            setProgress(
                workDataOf(
                    "done" to (total - dao.unanalyzedCount()), "total" to total
                )
            )
        }
        return Result.success()
    }

    companion object {
        private const val BATCH = 64
        private const val INITIAL = "pixsweep-initial"
        private const val PERIODIC = "pixsweep-periodic"

        fun enqueueInitial(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                INITIAL, ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<AnalysisWorker>().build()
            )
        }

        fun enqueuePeriodic(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<AnalysisWorker>(12, TimeUnit.HOURS).build()
            )
        }
    }
}
