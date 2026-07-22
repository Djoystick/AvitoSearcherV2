package com.example.avitosearcherv2.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.avitosearcherv2.data.local.dao.LogDao
import com.example.avitosearcherv2.data.local.dao.SearchDao
import com.example.avitosearcherv2.data.local.entity.LogEntity
import com.example.avitosearcherv2.data.remote.AvitoApi
import com.example.avitosearcherv2.data.remote.AvitoParser
import com.example.avitosearcherv2.data.remote.AvitoUrlConverter
import com.example.avitosearcherv2.utils.AntiBlockManager
import com.example.avitosearcherv2.utils.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class AvitoSearchWorker(
    appContext: Context,
    workerParams: WorkerParameters,
    private val searchDao: SearchDao,
    private val logDao: LogDao,
    private val avitoApi: AvitoApi,
    private val avitoParser: AvitoParser
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val activeQueries = searchDao.getActiveQueries()
            Log.d(TAG, "Worker started, ${activeQueries.size} active queries")

            for (query in activeQueries) {
                try {
                    // Enforce rate limit before each request
                    AntiBlockManager.waitBeforeRequest(query.id)

                    // Convert user URL → API endpoint
                    val params = AvitoUrlConverter.parse(query.queryUrl)
                    val apiUrl = AvitoUrlConverter.buildApiUrl(params)

                    Log.d(TAG, "Fetching: $apiUrl")

                    val response = avitoApi.getItemsJson(apiUrl)
                    val json = response.string()

                    // Check if response is valid JSON (not a ban page)
                    if (!json.trimStart().startsWith("{")) {
                        val msg = "⚠️ '${query.title}': ответ не является JSON (возможна блокировка)"
                        logDao.insertLog(LogEntity(message = msg))
                        NotificationHelper.showBanNotification(
                            applicationContext,
                            "Авито: возможная блокировка",
                            "Поиск '${query.title}' вернул неожиданный ответ. Откройте встроенный браузер."
                        )
                        continue
                    }

                    val results = avitoParser.parseApiJson(query.id, json)

                    if (results.isNotEmpty()) {
                        val insertedIds = searchDao.insertResults(results)
                        val newCount = insertedIds.count { it > 0 }

                        if (newCount > 0) {
                            NotificationHelper.createChannel(applicationContext)
                            NotificationHelper.showNewItemsNotification(
                                applicationContext,
                                query.title,
                                newCount,
                                results.firstOrNull()?.url
                            )
                        }
                        logDao.insertLog(LogEntity(message = "✅ '${query.title}': ${results.size} товаров, $newCount новых"))
                        AntiBlockManager.onSuccess(query.id)
                    } else {
                        logDao.insertLog(LogEntity(message = "🔍 '${query.title}': объявлений не найдено"))
                    }

                    // Random delay between queries
                    delay(AntiBlockManager.getRandomDelay())

                } catch (e: HttpException) {
                    Log.e(TAG, "HTTP ${e.code()} for ${query.title}")
                    val retry = AntiBlockManager.handleHttpError(query.id, e.code(), applicationContext, logDao)
                    if (!retry) continue
                } catch (e: Exception) {
                    Log.e(TAG, "Error for ${query.title}: ${e.message}")
                    logDao.insertLog(LogEntity(message = "❌ Ошибка '${query.title}': ${e.message}"))
                }
            }
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Worker failed: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "AvitoSearchWorker"
    }
}
