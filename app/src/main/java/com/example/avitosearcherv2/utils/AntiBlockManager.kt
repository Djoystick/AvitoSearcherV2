package com.example.avitosearcherv2.utils

import android.content.Context
import android.util.Log
import com.example.avitosearcherv2.data.local.dao.LogDao
import com.example.avitosearcherv2.data.local.entity.LogEntity
import kotlinx.coroutines.delay

/**
 * Anti-blocking manager. Handles HTTP 429, 403, and empty page detection.
 * Implements exponential backoff and user notifications.
 */
object AntiBlockManager {

    private const val TAG = "AntiBlockManager"

    // Track consecutive errors per query
    private val errorCounts = mutableMapOf<Int, Int>()
    private val lastRequestTime = mutableMapOf<Int, Long>()

    // Backoff delays in ms: 30s, 60s, 120s, 300s
    private val backoffDelays = listOf(30_000L, 60_000L, 120_000L, 300_000L)

    // Min interval between requests per query (30 seconds)
    private const val MIN_REQUEST_INTERVAL_MS = 30_000L

    /**
     * Call before making a network request. Enforces rate limits and backoff.
     */
    suspend fun waitBeforeRequest(queryId: Int) {
        val now = System.currentTimeMillis()
        val last = lastRequestTime[queryId] ?: 0L
        val elapsed = now - last
        if (elapsed < MIN_REQUEST_INTERVAL_MS) {
            val waitMs = MIN_REQUEST_INTERVAL_MS - elapsed
            Log.d(TAG, "Rate limiting query $queryId, waiting ${waitMs}ms")
            delay(waitMs)
        }
        // Add slight random jitter (0–5 seconds) to break robotic pattern
        delay((Math.random() * 5000).toLong())
        lastRequestTime[queryId] = System.currentTimeMillis()
    }

    /**
     * Handle HTTP error response.
     * @return true if caller should retry later, false if should abort
     */
    suspend fun handleHttpError(
        queryId: Int,
        statusCode: Int,
        context: Context,
        logDao: LogDao
    ): Boolean {
        val errorCount = (errorCounts[queryId] ?: 0) + 1
        errorCounts[queryId] = errorCount

        return when (statusCode) {
            429 -> {
                // Too Many Requests — back off exponentially
                val backoffIndex = (errorCount - 1).coerceAtMost(backoffDelays.size - 1)
                val waitMs = backoffDelays[backoffIndex]
                val waitSec = waitMs / 1000
                val msg = "⛔ Авито заблокировал запрос (429). Ожидание ${waitSec}с перед повтором."
                Log.w(TAG, msg)
                logDao.insertLog(LogEntity(message = msg))

                if (errorCount >= 3) {
                    NotificationHelper.showBanNotification(context,
                        "Авито: лимит запросов",
                        "Авито временно ограничил доступ. Откройте приложение и откройте сайт через браузер."
                    )
                }
                delay(waitMs)
                true
            }
            403 -> {
                val msg = "🚫 Авито вернул 403 (Forbidden). Требуется проверка в браузере."
                Log.w(TAG, msg)
                logDao.insertLog(LogEntity(message = msg))
                NotificationHelper.showBanNotification(context,
                    "Авито заблокировал доступ",
                    "Откройте встроенный браузер в приложении, чтобы пройти проверку."
                )
                errorCounts[queryId] = 0
                false
            }
            else -> {
                val msg = "⚠️ HTTP ошибка $statusCode от Авито."
                Log.w(TAG, msg)
                logDao.insertLog(LogEntity(message = msg))
                true
            }
        }
    }

    /**
     * Analyze HTML to detect ban/challenge pages.
     * Returns true if the page is valid (has real listings), false if it's a block page.
     */
    fun isValidPage(html: String): Boolean {
        // If page is too small — definitely not a search results page
        if (html.length < 10_000) {
            Log.w(TAG, "Page too small (${html.length} bytes) — likely a challenge page")
            return false
        }

        // Check for anti-bot challenge markers
        val blockSignals = listOf(
            "slowAES",
            "challenge-form",
            "captcha",
            "cf-browser-verification",
            "robot",
            "проверяем",
            "подождите"
        )
        val lowerHtml = html.lowercase()
        for (signal in blockSignals) {
            if (lowerHtml.contains(signal)) {
                Log.w(TAG, "Ban signal detected: '$signal'")
                return false
            }
        }

        // Confirm it's an Avito listings page
        val requiredSignals = listOf("avito.ru", "data-marker")
        for (signal in requiredSignals) {
            if (!lowerHtml.contains(signal)) {
                Log.w(TAG, "Missing Avito signal: '$signal'")
                return false
            }
        }

        return true
    }

    /**
     * Reset error counter after successful request.
     */
    fun onSuccess(queryId: Int) {
        errorCounts[queryId] = 0
    }

    /**
     * Get random delay between requests (1–4 seconds) for human-like behavior.
     */
    fun getRandomDelay(): Long = (1000L + (Math.random() * 3000).toLong())
}
