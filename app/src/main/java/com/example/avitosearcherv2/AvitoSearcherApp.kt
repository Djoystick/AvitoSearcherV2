package com.example.avitosearcherv2

import android.app.Application
import com.example.avitosearcherv2.di.databaseModule
import com.example.avitosearcherv2.di.networkModule
import com.example.avitosearcherv2.di.workerModule
import com.example.avitosearcherv2.utils.NotificationHelper
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin
import android.content.Context
import com.google.firebase.FirebaseApp

class AvitoSearcherApp : Application() {
    override fun onCreate() {
        super.onCreate()
        
        // Init Firebase
        FirebaseApp.initializeApp(this)

        NotificationHelper.createChannel(this)
        startKoin {
            androidLogger()
            androidContext(this@AvitoSearcherApp)
            workManagerFactory()
            modules(databaseModule, networkModule, workerModule)
        }
        
        // Schedule standard background work
        val sharedPrefs = getSharedPreferences("settings", Context.MODE_PRIVATE)
        val wifiOnly = sharedPrefs.getBoolean("wifi_only", false)
        com.example.avitosearcherv2.utils.WorkManagerHelper.schedulePeriodicSearch(this, wifiOnly)

        // Schedule periodic health diagnostics (every 6 hours)
        com.example.avitosearcherv2.worker.HealthCheckWorker.schedule(this)
    }
}
