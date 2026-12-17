package dev.nischal.datawatch.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.nischal.datawatch.AppGraph
import java.util.concurrent.TimeUnit

/**
 * Hourly, constraint-free refresh: reads the local NetworkStats files (no radio wake-up, no
 * network), updates the notification, evaluates 50/80/100% alerts and keeps our 30-day history
 * current. Deliberately not a foreground service: the app never polls.
 */
class RefreshWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        AppGraph.init(applicationContext)
        return try {
            AppGraph.repo.refreshNow()
            Result.success()
        } catch (t: Throwable) {
            Result.retry()
        }
    }
}

object WorkScheduler {
    private const val WORK_NAME = "usage-refresh"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<RefreshWorker>(1, TimeUnit.HOURS)
            .setInitialDelay(1, TimeUnit.HOURS)
            .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
