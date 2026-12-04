package com.example.strechbreak.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.strechbreak.data.local.entity.CardioActivityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CardioDao {

    @Query("SELECT * FROM cardio_activities ORDER BY timestampMillis DESC")
    fun observeAllActivities(): Flow<List<CardioActivityEntity>>

    @Query(
        "SELECT * FROM cardio_activities " +
            "WHERE timestampMillis >= :startMillis AND timestampMillis < :endMillis " +
            "ORDER BY timestampMillis DESC"
    )
    fun observeActivitiesForRange(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<CardioActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: CardioActivityEntity): Long

    @Query("DELETE FROM cardio_activities WHERE id = :activityId")
    suspend fun deleteActivityById(activityId: Long)
}
