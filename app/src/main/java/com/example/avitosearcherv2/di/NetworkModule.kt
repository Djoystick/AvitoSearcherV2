package com.example.avitosearcherv2.di

import android.content.Context
import com.example.avitosearcherv2.data.remote.AvitoApi
import com.example.avitosearcherv2.data.remote.AvitoParser
import com.example.avitosearcherv2.utils.CookieBridgeManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

// Pool of realistic mobile User-Agents to rotate through
private val USER_AGENTS = listOf(
    "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.6478.71 Mobile Safari/537.36",
    "Mozilla/5.0 (Linux; Android 13; Samsung Galaxy S23) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.6422.165 Mobile Safari/537.36 SamsungBrowser/24.0",
    "Mozilla/5.0 (Linux; Android 14; Xiaomi 13T) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.6367.179 Mobile Safari/537.36",
    "Mozilla/5.0 (Linux; Android 12; POCO X5 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.6312.99 Mobile Safari/537.36",
    "Mozilla/5.0 (Linux; Android 13; OnePlus 11) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.6261.105 Mobile Safari/537.36",
    "Mozilla/5.0 (Linux; Android 14; Redmi Note 13 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.6478.71 Mobile Safari/537.36"
)

private fun randomUserAgent(): String = USER_AGENTS.random()

val networkModule = module {
    single {
        val context = androidContext()

        val logging = HttpLoggingInterceptor()
        logging.level = HttpLoggingInterceptor.Level.BASIC

        OkHttpClient.Builder()
            .cookieJar(CookieBridgeManager.AvitoCookieJar(context))
            .addInterceptor(logging)
            .addInterceptor { chain ->
                val originalRequest = chain.request()
                val isApiCall = originalRequest.url.encodedPath.contains("/web/1/main/items")

                if (isApiCall) {
                    // Do not override headers for internal API — Retrofit @Header annotations handle it
                    chain.proceed(originalRequest)
                } else {
                    val ua = randomUserAgent()
                    val request = originalRequest.newBuilder()
                        .header("User-Agent", ua)
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8")
                        .header("Accept-Language", "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7")
                        .header("Accept-Encoding", "gzip, deflate, br")
                        .header("Connection", "keep-alive")
                        .header("Upgrade-Insecure-Requests", "1")
                        .header("Sec-Fetch-Dest", "document")
                        .header("Sec-Fetch-Mode", "navigate")
                        .header("Sec-Fetch-Site", "none")
                        .header("Sec-Fetch-User", "?1")
                        .header("Cache-Control", "max-age=0")
                        .build()
                    chain.proceed(request)
                }
            }
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    single {
        Retrofit.Builder()
            .baseUrl("https://www.avito.ru/")
            .client(get())
            .build()
            .create(AvitoApi::class.java)
    }

    factory { AvitoParser() }
}
