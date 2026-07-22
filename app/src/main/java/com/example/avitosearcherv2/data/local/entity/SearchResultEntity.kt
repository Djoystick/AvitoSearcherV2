package com.example.avitosearcherv2.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "search_results",
    foreignKeys = [
        ForeignKey(
            entity = SearchQueryEntity::class,
            parentColumns = ["id"],
            childColumns = ["queryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["queryId"]), Index(value = ["itemId"], unique = true)]
)
data class SearchResultEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val queryId: Int,
    val itemId: String,
    val title: String,
    val price: String,
    val url: String,
    val imageUrl: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
