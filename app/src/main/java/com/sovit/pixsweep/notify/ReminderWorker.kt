package com.sovit.pixsweep.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sovit.pixsweep.MainActivity
import com.sovit.pixsweep.R
import com.sovit.pixsweep.data.PixSweepDatabase
import com.sovit.pixsweep.util.formatBytes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Weekly nudge: "you can reclaim X MB right now".
 * Only fires when there is meaningful stuff to clean, so it never feels like spam.
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext
        val dao = PixSweepDatabase.get(app).photoDao()
        val count = dao.countUnreviewed()
        val bytes = dao.sumUnreviewedBytes()
        if (count < MIN_PHOTOS || bytes < MIN_BYTES) return Result.success()
        if (!notificationsAllowed(app)) return Result.success()
        show(app, count, bytes)
        return Result.success()
    }

    private fun notificationsAllowed(app: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED

    companion object {
        private const val WORK = "pixsweep-reminder"
        private const val CHANNEL = "cleanup_reminders"
        const val MIN_BYTES = 150L * 1024 * 1024
        const val MIN_PHOTOS = 15

        fun ensureChannel(app: Context) {
            if (Build.VERSION.SDK_INT < 26) return
            val nm = app.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL) != null) return
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL,
                    app.getString(R.string.notify_channel),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        fun schedule(app: Context) {
            ensureChannel(app)
            WorkManager.getInstance(app).enqueueUniquePeriodicWork(
                WORK, ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<ReminderWorker>(7, TimeUnit.DAYS).build()
            )
        }

        /** Debug/test path: fire once right now with current numbers, ignoring thresholds. */
        fun fireNow(app: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                val dao = PixSweepDatabase.get(app).photoDao()
                val nm = androidx.core.app.NotificationManagerCompat.from(app)
                ensureChannel(app)
                val intent = Intent(app, MainActivity::class.java)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                val pi = PendingIntent.getActivity(app, 0, intent,
                    PendingIntent.FLAG_IMMUTABLE)
                val count = dao.countUnreviewed()
                val bytes = dao.sumUnreviewedBytes()
                val n = NotificationCompat.Builder(app, CHANNEL)
                    .setSmallIcon(R.drawable.ic_notify)
                    .setContentTitle(app.getString(R.string.notify_title))
                    .setContentText(app.getString(R.string.notify_body, count, formatBytes(bytes)))
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build()
                if (ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED || Build.VERSION.SDK_INT < 33
                ) nm.notify(4201, n)
            }
        }

        private fun show(app: Context, count: Int, bytes: Long) {
            ensureChannel(app)
            val nm = androidx.core.app.NotificationManagerCompat.from(app)
            val intent = Intent(app, MainActivity::class.java)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pi = PendingIntent.getActivity(app, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            val n = NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(app.getString(R.string.notify_title))
                .setContentText(app.getString(R.string.notify_body, count, formatBytes(bytes)))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            try { nm.notify(4200, n) } catch (_: SecurityException) { }
        }
    }
}
