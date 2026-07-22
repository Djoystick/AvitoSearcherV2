package com.example.avitosearcherv2.worker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.avitosearcherv2.data.local.dao.LogDao
import com.example.avitosearcherv2.data.local.dao.SearchDao
import com.example.avitosearcherv2.data.local.entity.LogEntity
import com.example.avitosearcherv2.data.remote.AvitoApi
import com.example.avitosearcherv2.data.remote.AvitoParser
import com.example.avitosearcherv2.data.remote.AvitoUrlConverter
import com.example.avitosearcherv2.utils.AntiBlockManager
import com.example.avitosearcherv2.utils.AvitoHealthChecker
import com.example.avitosearcherv2.utils.NotificationHelper
import com.example.avitosearcherv2.R
import kotlinx.coroutines.*
import org.koin.android.ext.android.inject
import retrofit2.HttpException

class AvitoForegroundService : Service() {

    private val searchDao: SearchDao by inject()
    private val logDao: LogDao by inject()
    private val avitoApi: AvitoApi by inject()
    private val avitoParser: AvitoParser by inject()

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(1, createNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopSelf()
            return START_NOT_STICKY
        }

        serviceScope.launch {
            // Run health check on turbo start if overdue
            if (AvitoHealthChecker.shouldRunCheck(applicationContext)) {
                AvitoHealthChecker.runCheck(applicationContext, avitoApi, avitoParser, logDao)
            }

            while (isActive) {
                try {
                    val activeQueries = searchDao.getActiveQueries()
                    for (query in activeQueries) {
                        try {
                            AntiBlockManager.waitBeforeRequest(query.id)

                            // Use internal API
                            val params = AvitoUrlConverter.parse(query.queryUrl)
                            val apiUrl = AvitoUrlConverter.buildApiUrl(params)
                            val response = avitoApi.getItemsJson(apiUrl)
                            val json = response.string()

                            if (!json.trimStart().startsWith("{")) {
                                logDao.insertLog(LogEntity(message = "⚠️ '${query.title}': Турбо — ответ не JSON"))
                                continue
                            }

                            val results = avitoParser.parseApiJson(query.id, json)
                            if (results.isNotEmpty()) {
                                val insertedIds = searchDao.insertResults(results)
                                val newCount = insertedIds.count { it > 0 }
                                if (newCount > 0) {
                                    NotificationHelper.showNewItemsNotification(
                                        this@AvitoForegroundService,
                                        query.title, newCount,
                                        results.firstOrNull()?.url
                                    )
                                }
                                logDao.insertLog(LogEntity(message = "✅ Турбо '${query.title}': ${results.size} товаров, $newCount новых"))
                                AntiBlockManager.onSuccess(query.id)
                            }
                            delay(AntiBlockManager.getRandomDelay())

                        } catch (e: HttpException) {
                            AntiBlockManager.handleHttpError(query.id, e.code(), applicationContext, logDao)
                        } catch (e: Exception) {
                            logDao.insertLog(LogEntity(message = "❌ Турбо '${query.title}': ${e.message}"))
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Turbo loop error: ${e.message}")
                }
                delay(60_000)
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Турбо Режим", NotificationManager.IMPORTANCE_LOW
            )
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Avito Searcher — Турбо")
            .setContentText("Мониторинг активен (каждую минуту)")
            .setSmallIcon(R.drawable.ic_icon)
            .build()

    companion object {
        private const val TAG = "AvitoForegroundService"
        private const val CHANNEL_ID = "turbo_mode_channel"
    }
}
