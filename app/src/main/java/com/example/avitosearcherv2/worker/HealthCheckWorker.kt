package com.example.avitosearcherv2.worker

import android.content.Context
import android.util.Log
import androidx.work.*
import com.example.avitosearcherv2.data.local.dao.LogDao
import com.example.avitosearcherv2.data.remote.AvitoApi
import com.example.avitosearcherv2.data.remote.AvitoParser
import com.example.avitosearcherv2.utils.AvitoHealthChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager job that runs the canary health check every 6 hours.
 * Completely independent of the main search worker — runs even if no searches are configured.
 */
class HealthCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams), KoinComponent {

    private val avitoApi: AvitoApi by inject()
    private val avitoParser: AvitoParser by inject()
    private val logDao: LogDao by inject()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Running scheduled health check...")
            val report = AvitoHealthChecker.runCheck(applicationContext, avitoApi, avitoParser, logDao)
            Log.d(TAG, "Health check result: ${report.status} — ${report.message}")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Health check worker failed: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "HealthCheckWorker"
        private const val WORK_NAME = "avito_health_check"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<HealthCheckWorker>(6, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        /** Run an immediate one-shot check (e.g. from Settings "Проверить сейчас") */
        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<HealthCheckWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
