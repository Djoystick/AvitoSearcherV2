package com.example.avitosearcherv2.data.remote

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Url

interface AvitoApi {
    // Raw HTML fetcher (kept for WebView cookie sync)
    @GET
    suspend fun getPageHtml(@Url url: String): ResponseBody

    // Internal API — returns JSON with real listings, bypasses JS rendering
    @GET
    suspend fun getItemsJson(
        @Url url: String,
        @Header("User-Agent") userAgent: String = "com.avito.android/25.1.1 (Android 14; Pixel 8 Pro; ru_RU)",
        @Header("Accept") accept: String = "application/json",
        @Header("X-Source") xSource: String = "mobile-avito",
        @Header("avito-app-version") appVersion: String = "25.1.1"
    ): ResponseBody
}
