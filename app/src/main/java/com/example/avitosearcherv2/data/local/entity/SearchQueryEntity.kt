package com.example.avitosearcherv2.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "search_queries")
data class SearchQueryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val queryUrl: String, // The actual Avito URL being parsed
    val title: String, // User-defined name for this search
    val isActive: Boolean = true,
    val intervalMinutes: Int = 15, // How often to check for updates
    val lastCheckTime: Long = 0L // Timestamp of the last background check
)
