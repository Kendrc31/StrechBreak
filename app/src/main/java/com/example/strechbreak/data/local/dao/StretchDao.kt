package com.example.strechbreak.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.strechbreak.data.local.entity.StretchLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StretchDao {

    @Query("SELECT * FROM stretch_logs ORDER BY timestampMillis DESC")
    fun observeAllLogs(): Flow<List<StretchLogEntity>>

    @Query(
        "SELECT * FROM stretch_logs " +
            "WHERE timestampMillis >= :startMillis AND timestampMillis < :endMillis " +
            "ORDER BY timestampMillis DESC"
    )
    fun observeLogsForRange(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<StretchLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: StretchLogEntity): Long
}
