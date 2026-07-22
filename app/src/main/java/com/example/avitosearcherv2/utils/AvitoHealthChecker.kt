package com.example.avitosearcherv2.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.avitosearcherv2.data.local.dao.LogDao
import com.example.avitosearcherv2.data.local.entity.LogEntity
import com.example.avitosearcherv2.data.remote.AvitoApi
import com.example.avitosearcherv2.data.remote.AvitoParser
import com.example.avitosearcherv2.data.remote.AvitoUrlConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Autonomous health checker for the Avito parser.
 *
 * Runs a "canary" test against a known stable Avito category (/rossiya/elektronika)
 * and compares results against historical baselines to detect:
 *   - API structure changes (JSON schema drift)
 *   - Endpoint becoming unavailable
 *   - Zero-items anomaly (silent block or DOM/API change)
 *   - Sudden drop in item count compared to historical average
 *
 * Signals problems via Push notification + LogCat entry.
 */
object AvitoHealthChecker {

    private const val TAG = "AvitoHealthChecker"
    private const val PREFS_NAME = "health_checker"

    // Canary endpoint — stable Avito category always having items
    private const val CANARY_URL = "https://www.avito.ru/rossiya/elektronika"

    // Keys for SharedPreferences
    private const val KEY_LAST_CHECK_TIME = "last_check_time"
    private const val KEY_CONSECUTIVE_FAILURES = "consecutive_failures"
    private const val KEY_AVG_ITEMS_BASELINE = "avg_items_baseline"
    private const val KEY_HEALTH_STATUS = "health_status"
    private const val KEY_LAST_ISSUE_DESC = "last_issue_desc"

    // How often to run health check (6 hours)
    private const val CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L

    // Alert threshold: if item count drops below X% of baseline → anomaly
    private const val DROP_THRESHOLD_PERCENT = 50

    // After N consecutive failures → escalate to high-priority alert
    private const val FAILURE_ESCALATION_THRESHOLD = 2

    enum class HealthStatus { OK, WARNING, CRITICAL, UNKNOWN }

    data class HealthReport(
        val status: HealthStatus,
        val message: String,
        val itemsFound: Int,
        val baseline: Int,
        val consecutiveFailures: Int
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastStatus(context: Context): HealthStatus {
        val str = prefs(context).getString(KEY_HEALTH_STATUS, "UNKNOWN") ?: "UNKNOWN"
        return try { HealthStatus.valueOf(str) } catch (e: Exception) { HealthStatus.UNKNOWN }
    }

    fun getLastIssueDescription(context: Context): String =
        prefs(context).getString(KEY_LAST_ISSUE_DESC, "Проверка ещё не выполнялась") ?: ""

    fun getConsecutiveFailures(context: Context): Int =
        prefs(context).getInt(KEY_CONSECUTIVE_FAILURES, 0)

    fun shouldRunCheck(context: Context): Boolean {
        val lastCheck = prefs(context).getLong(KEY_LAST_CHECK_TIME, 0L)
        return (System.currentTimeMillis() - lastCheck) >= CHECK_INTERVAL_MS
    }

    /**
     * Run the canary health check.
     * Call this from a coroutine (worker or service).
     */
    suspend fun runCheck(
        context: Context,
        avitoApi: AvitoApi,
        avitoParser: AvitoParser,
        logDao: LogDao
    ): HealthReport = withContext(Dispatchers.IO) {

        val p = prefs(context)
        val baseline = p.getInt(KEY_AVG_ITEMS_BASELINE, 0)
        val prevFailures = p.getInt(KEY_CONSECUTIVE_FAILURES, 0)

        Log.d(TAG, "Running health check... baseline=$baseline, prevFailures=$prevFailures")

        try {
            // Build canary API URL
            val params = AvitoUrlConverter.parse(CANARY_URL)
            val apiUrl = AvitoUrlConverter.buildApiUrl(params)

            val response = avitoApi.getItemsJson(apiUrl)
            val json = response.string()

            // ── Check 1: Is the response valid JSON? ──────────────────────────────
            if (!json.trimStart().startsWith("{")) {
                return@withContext reportFailure(
                    context, logDao, prevFailures,
                    status = HealthStatus.CRITICAL,
                    desc = "🚨 API вернул не JSON. Возможна блокировка или смена эндпоинта.",
                    itemsFound = 0, baseline = baseline
                )
            }

            // ── Check 2: Parse items ──────────────────────────────────────────────
            val items = avitoParser.parseApiJson(-1, json)

            // ── Check 3: Zero items (silent block or schema change) ───────────────
            if (items.isEmpty()) {
                return@withContext reportFailure(
                    context, logDao, prevFailures,
                    status = HealthStatus.CRITICAL,
                    desc = "🚨 Канарейка: 0 объявлений в категории 'Электроника'. " +
                           "Авито изменил API или заблокировал запрос.",
                    itemsFound = 0, baseline = baseline
                )
            }

            // ── Check 4: Validate item structure (schema drift) ───────────────────
            val sampleItem = items.first()
            val structureOk = sampleItem.itemId.isNotBlank() &&
                              sampleItem.title.isNotBlank() &&
                              sampleItem.url.startsWith("https://")
            if (!structureOk) {
                return@withContext reportFailure(
                    context, logDao, prevFailures,
                    status = HealthStatus.WARNING,
                    desc = "⚠️ Структура ответа изменилась: поля id/title/url имеют неожиданные значения.",
                    itemsFound = items.size, baseline = baseline
                )
            }

            // ── Check 5: Compare against baseline ────────────────────────────────
            val newBaseline = if (baseline == 0) {
                items.size // First ever check — set baseline
            } else {
                ((baseline * 3 + items.size) / 4) // Rolling avg (weighted)
            }

            if (baseline > 0) {
                val dropPercent = ((baseline - items.size) * 100) / baseline
                if (dropPercent >= DROP_THRESHOLD_PERCENT) {
                    return@withContext reportFailure(
                        context, logDao, prevFailures,
                        status = HealthStatus.WARNING,
                        desc = "⚠️ Канарейка: найдено ${items.size} объявлений (обычно ~$baseline). " +
                               "Падение на $dropPercent%. Возможна частичная блокировка.",
                        itemsFound = items.size, baseline = baseline
                    )
                }
            }

            // ── All checks passed ─────────────────────────────────────────────────
            val wasCritical = prevFailures >= FAILURE_ESCALATION_THRESHOLD
            p.edit()
                .putLong(KEY_LAST_CHECK_TIME, System.currentTimeMillis())
                .putInt(KEY_CONSECUTIVE_FAILURES, 0)
                .putInt(KEY_AVG_ITEMS_BASELINE, newBaseline)
                .putString(KEY_HEALTH_STATUS, HealthStatus.OK.name)
                .putString(KEY_LAST_ISSUE_DESC, "✅ Всё работает нормально. Найдено ${items.size} объявлений.")
                .apply()

            logDao.insertLog(LogEntity(message = "🩺 Диагностика: OK — ${items.size} объявлений в канарейке (baseline=$newBaseline)"))

            // If we recovered from a critical state — notify user
            if (wasCritical) {
                NotificationHelper.showBanNotification(
                    context,
                    "✅ Авито снова работает!",
                    "Парсер восстановлен. Найдено ${items.size} объявлений в тестовой категории."
                )
            }

            HealthReport(HealthStatus.OK, "Работает нормально (${items.size} объявлений)", items.size, newBaseline, 0)

        } catch (e: retrofit2.HttpException) {
            reportFailure(
                context, logDao, prevFailures,
                status = if (e.code() == 429) HealthStatus.WARNING else HealthStatus.CRITICAL,
                desc = "🚨 HTTP ${e.code()} при диагностике. ${if (e.code() == 429) "Лимит запросов." else "Сервер недоступен."}",
                itemsFound = 0, baseline = baseline
            )
        } catch (e: Exception) {
            reportFailure(
                context, logDao, prevFailures,
                status = HealthStatus.CRITICAL,
                desc = "🚨 Ошибка диагностики: ${e.message}",
                itemsFound = 0, baseline = baseline
            )
        }
    }

    private suspend fun reportFailure(
        context: Context,
        logDao: LogDao,
        prevFailures: Int,
        status: HealthStatus,
        desc: String,
        itemsFound: Int,
        baseline: Int
    ): HealthReport {
        val newFailures = prevFailures + 1
        prefs(context).edit()
            .putLong(KEY_LAST_CHECK_TIME, System.currentTimeMillis())
            .putInt(KEY_CONSECUTIVE_FAILURES, newFailures)
            .putString(KEY_HEALTH_STATUS, status.name)
            .putString(KEY_LAST_ISSUE_DESC, desc)
            .apply()

        logDao.insertLog(LogEntity(message = "🩺 Диагностика: $desc (сбой №$newFailures)"))
        Log.w(TAG, "Health check FAILED: $desc")

        // Send notification on first failure and every escalation
        if (newFailures == 1 || newFailures == FAILURE_ESCALATION_THRESHOLD) {
            val title = if (status == HealthStatus.CRITICAL) "🚨 Парсер Авито не работает!" else "⚠️ Предупреждение парсера"
            NotificationHelper.showBanNotification(context, title, desc)
        }

        return HealthReport(status, desc, itemsFound, baseline, newFailures)
    }
}
