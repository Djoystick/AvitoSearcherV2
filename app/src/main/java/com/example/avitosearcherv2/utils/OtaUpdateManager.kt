package com.example.avitosearcherv2.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.example.avitosearcherv2.BuildConfig

object OtaUpdateManager {
    fun checkForUpdates(context: Context, isManualCheck: Boolean = false) {
        val remoteConfig = FirebaseRemoteConfig.getInstance()
        val configSettings = FirebaseRemoteConfigSettings.Builder()
            .setMinimumFetchIntervalInSeconds(if (isManualCheck) 0 else 3600) // Force fetch on manual check
            .build()
        remoteConfig.setConfigSettingsAsync(configSettings)

        // Default values
        remoteConfig.setDefaultsAsync(mapOf(
            "latest_app_version_code" to 1L,
            "latest_app_version_name" to "1.0",
            "update_url" to "https://github.com"
        ))

        remoteConfig.fetchAndActivate()
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val latestVersionCode = remoteConfig.getLong("latest_app_version_code").toInt()
                    val latestVersionName = remoteConfig.getString("latest_app_version_name")
                    val updateUrl = remoteConfig.getString("update_url")
                    
                    val currentVersionCode = BuildConfig.VERSION_CODE

                    Log.d("OtaUpdateManager", "Current code: $currentVersionCode, Latest code: $latestVersionCode")

                    if (latestVersionCode > currentVersionCode) {
                        showUpdateDialog(context, latestVersionName, updateUrl)
                    } else if (isManualCheck) {
                        showUpToDateDialog(context)
                    }
                } else if (isManualCheck) {
                    Toast.makeText(context, "Ошибка проверки обновлений", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun showUpToDateDialog(context: Context) {
        AlertDialog.Builder(context)
            .setTitle("Обновление не требуется")
            .setMessage("У вас установлена самая актуальная версия приложения.")
            .setPositiveButton("ОК", null)
            .show()
    }

    private fun showUpdateDialog(context: Context, version: String, url: String) {
        AlertDialog.Builder(context)
            .setTitle("Доступно обновление!")
            .setMessage("Вышла новая версия приложения ($version). Рекомендуем обновиться.")
            .setPositiveButton("Обновить") { _, _ ->
                startDownload(context, url)
            }
            .setNegativeButton("Позже", null)
            .show()
    }

    private fun startDownload(context: Context, url: String) {
        try {
            val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
            val uri = Uri.parse(url)
            val request = android.app.DownloadManager.Request(uri)
                .setTitle("Обновление Avito Searcher V2")
                .setDescription("Скачивание новой версии...")
                .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(context, android.os.Environment.DIRECTORY_DOWNLOADS, "update.apk")
                .setMimeType("application/vnd.android.package-archive")

            val downloadId = downloadManager.enqueue(request)
            Toast.makeText(context, "Началось скачивание обновления...", Toast.LENGTH_LONG).show()
            
            // Register receiver to listen for download completion
            val onComplete = object : android.content.BroadcastReceiver() {
                override fun onReceive(ctxt: Context, intent: Intent) {
                    val id = intent.getLongExtra(android.app.DownloadManager.EXTRA_DOWNLOAD_ID, -1)
                    if (id == downloadId) {
                        installApk(ctxt)
                        ctxt.unregisterReceiver(this)
                    }
                }
            }
            
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(onComplete, android.content.IntentFilter(android.app.DownloadManager.ACTION_DOWNLOAD_COMPLETE), Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(onComplete, android.content.IntentFilter(android.app.DownloadManager.ACTION_DOWNLOAD_COMPLETE))
            }
        } catch (e: Exception) {
            Log.e("OtaUpdateManager", "Ошибка скачивания: ${e.message}")
            Toast.makeText(context, "Не удалось начать скачивание. Открываем в браузере.", Toast.LENGTH_SHORT).show()
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }
    }

    private fun installApk(context: Context) {
        try {
            val file = java.io.File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS), "update.apk")
            if (!file.exists()) return

            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            context.startActivity(installIntent)
        } catch (e: Exception) {
            Log.e("OtaUpdateManager", "Ошибка установки: ${e.message}")
            Toast.makeText(context, "Не удалось запустить установку. Найдите файл update.apk в загрузках.", Toast.LENGTH_LONG).show()
        }
    }
}
