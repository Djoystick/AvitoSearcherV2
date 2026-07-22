package com.example.avitosearcherv2.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.avitosearcherv2.data.local.entity.LogEntity
import kotlinx.coroutines.flow.Flow

@Dao
@JvmSuppressWildcards
interface LogDao {
    @Insert
    suspend fun insertLog(log: LogEntity): Long

    @Query("SELECT * FROM logs ORDER BY timestamp DESC LIMIT 100")
    fun getRecentLogsFlow(): Flow<List<LogEntity>>
    
    @Query("DELETE FROM logs")
    suspend fun clearLogs(): Int
}
