package com.example.strechbreak.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.strechbreak.data.local.entity.StrengthExerciseEntity
import com.example.strechbreak.data.local.entity.StrengthWorkoutEntity
import com.example.strechbreak.data.local.entity.StrengthWorkoutWithExercises
import kotlinx.coroutines.flow.Flow

@Dao
interface StrengthDao {

    @Transaction
    @Query("SELECT * FROM strength_workouts ORDER BY timestampMillis DESC")
    fun observeAllWorkoutsWithExercises(): Flow<List<StrengthWorkoutWithExercises>>

    @Query("SELECT * FROM strength_workouts ORDER BY timestampMillis DESC")
    fun observeAllWorkouts(): Flow<List<StrengthWorkoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: StrengthWorkoutEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<StrengthExerciseEntity>)

    @Transaction
    suspend fun insertWorkoutWithExercises(
        workout: StrengthWorkoutEntity,
        exercises: List<StrengthExerciseEntity>
    ): Long {
        val workoutId = insertWorkout(workout)
        if (exercises.isNotEmpty()) {
            insertExercises(exercises.map { it.copy(workoutId = workoutId) })
        }
        return workoutId
    }

    @Query("DELETE FROM strength_workouts WHERE id = :workoutId")
    suspend fun deleteWorkoutById(workoutId: Long)
}
