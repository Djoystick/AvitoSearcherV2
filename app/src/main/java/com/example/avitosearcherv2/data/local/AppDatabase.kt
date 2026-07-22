package com.example.avitosearcherv2.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.avitosearcherv2.data.local.dao.LogDao
import com.example.avitosearcherv2.data.local.dao.SearchDao
import com.example.avitosearcherv2.data.local.entity.LogEntity
import com.example.avitosearcherv2.data.local.entity.SearchResultEntity
import com.example.avitosearcherv2.data.local.entity.SearchQueryEntity

@Database(
    entities = [SearchQueryEntity::class, SearchResultEntity::class, LogEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun searchDao(): SearchDao
    abstract fun logDao(): LogDao

    companion object {
        // Migration 1→2: add imageUrl column to search_results
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE search_results ADD COLUMN imageUrl TEXT")
            }
        }
    }
}
