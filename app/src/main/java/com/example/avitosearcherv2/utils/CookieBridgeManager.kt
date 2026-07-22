package com.example.avitosearcherv2.utils

import android.content.Context
import android.webkit.CookieManager
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/**
 * Bridges cookies between the embedded WebView (where the user browses Avito like a human)
 * and the background OkHttp parser (so it benefits from established sessions).
 *
 * Flow:
 * 1. User opens the built-in browser → browses Avito → passes any challenges
 * 2. [saveCookiesFromWebView] is called → saves WebView cookies to SharedPreferences
 * 3. OkHttp uses [AvitoCookieJar] which reads those saved cookies
 * 4. Avito sees the parser as the same "human" session → doesn't block
 */
object CookieBridgeManager {

    private const val PREFS_NAME = "avito_cookies"
    private const val KEY_COOKIES = "raw_cookies"
    private const val AVITO_DOMAIN = "avito.ru"

    /**
     * Call this after the user visits Avito in WebView.
     * Reads all cookies from CookieManager and saves them.
     */
    fun saveCookiesFromWebView(context: Context) {
        val cookieManager = CookieManager.getInstance()
        val cookies = cookieManager.getCookie("https://www.avito.ru") ?: return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_COOKIES, cookies)
            .apply()
    }

    /**
     * Returns saved cookie string (for use in OkHttp interceptor).
     */
    fun getSavedCookies(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_COOKIES, "") ?: ""
    }

    /**
     * OkHttp CookieJar that serves Avito cookies saved from WebView.
     */
    class AvitoCookieJar(private val context: Context) : CookieJar {

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            if (!url.host.contains(AVITO_DOMAIN)) return emptyList()
            val raw = getSavedCookies(context)
            if (raw.isBlank()) return emptyList()

            return raw.split(";").mapNotNull { part ->
                val trimmed = part.trim()
                val eqIdx = trimmed.indexOf('=')
                if (eqIdx <= 0) return@mapNotNull null
                val name = trimmed.substring(0, eqIdx).trim()
                val value = trimmed.substring(eqIdx + 1).trim()
                Cookie.Builder()
                    .domain(AVITO_DOMAIN)
                    .path("/")
                    .name(name)
                    .value(value)
                    .build()
            }
        }

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            if (!url.host.contains(AVITO_DOMAIN)) return
            // Merge new cookies with existing ones
            val existing = getSavedCookies(context)
            val existingMap = existing.split(";").associate {
                val p = it.trim().split("=", limit = 2)
                (p.getOrNull(0)?.trim() ?: "") to (p.getOrNull(1)?.trim() ?: "")
            }.toMutableMap()

            for (cookie in cookies) {
                existingMap[cookie.name] = cookie.value
            }

            val merged = existingMap.entries
                .filter { it.key.isNotBlank() }
                .joinToString("; ") { "${it.key}=${it.value}" }

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_COOKIES, merged)
                .apply()
        }
    }
}
