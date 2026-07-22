package com.example.avitosearcherv2.di

import com.example.avitosearcherv2.worker.AvitoSearchWorker
import com.example.avitosearcherv2.worker.HealthCheckWorker
import org.koin.androidx.workmanager.dsl.worker
import org.koin.dsl.module

val workerModule = module {
    worker {
        AvitoSearchWorker(
            appContext = get(),
            workerParams = get(),
            searchDao = get(),
            logDao = get(),
            avitoApi = get(),
            avitoParser = get()
        )
    }
    worker { HealthCheckWorker(appContext = get(), workerParams = get()) }
}
