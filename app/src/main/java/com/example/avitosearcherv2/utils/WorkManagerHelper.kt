package com.example.avitosearcherv2.utils

import android.content.Context
import androidx.work.*
import com.example.avitosearcherv2.worker.AvitoSearchWorker
import java.util.concurrent.TimeUnit

object WorkManagerHelper {
    private const val WORK_NAME = "AvitoSearchWork"

    fun schedulePeriodicSearch(context: Context, wifiOnly: Boolean) {
        val constraintsBuilder = Constraints.Builder()
        
        if (wifiOnly) {
            constraintsBuilder.setRequiredNetworkType(NetworkType.UNMETERED)
        } else {
            constraintsBuilder.setRequiredNetworkType(NetworkType.CONNECTED)
        }

        val constraints = constraintsBuilder.build()

        val workRequest = PeriodicWorkRequestBuilder<AvitoSearchWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    fun stopPeriodicSearch(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}
