package com.example.avitosearcherv2.di

import androidx.room.Room
import com.example.avitosearcherv2.data.local.AppDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single {
        Room.databaseBuilder(
            get(),
            AppDatabase::class.java,
            "avito_database"
        )
        .addMigrations(AppDatabase.MIGRATION_1_2)
        .fallbackToDestructiveMigration()
        .build()
    }
    
    single { get<AppDatabase>().searchDao() }
    single { get<AppDatabase>().logDao() }
}
