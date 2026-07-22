package com.example.avitosearcherv2.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.avitosearcherv2.data.local.entity.SearchQueryEntity
import com.example.avitosearcherv2.data.local.entity.SearchResultEntity
import kotlinx.coroutines.flow.Flow

@Dao
@JvmSuppressWildcards
interface SearchDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuery(query: SearchQueryEntity): Long

    @Query("SELECT * FROM search_queries")
    fun getAllQueriesFlow(): Flow<List<SearchQueryEntity>>

    @Query("SELECT * FROM search_queries WHERE isActive = 1")
    suspend fun getActiveQueries(): List<SearchQueryEntity>

    @Query("UPDATE search_queries SET isActive = :isActive WHERE id = :queryId")
    suspend fun updateQueryActiveStatus(queryId: Int, isActive: Boolean): Int

    @Query("UPDATE search_queries SET isActive = :isActive")
    suspend fun updateAllQueriesActiveStatus(isActive: Boolean): Int

    @Query("DELETE FROM search_queries WHERE id = :queryId")
    suspend fun deleteQuery(queryId: Int): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertResults(results: List<SearchResultEntity>): List<Long>

    @Query("SELECT * FROM search_results WHERE queryId = :queryId ORDER BY timestamp DESC")
    fun getResultsForQueryFlow(queryId: Int): Flow<List<SearchResultEntity>>
}
