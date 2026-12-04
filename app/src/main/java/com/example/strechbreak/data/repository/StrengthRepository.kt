package com.example.strechbreak.data.repository

import com.example.strechbreak.data.local.dao.StrengthDao
import com.example.strechbreak.data.local.entity.StrengthExerciseEntity
import com.example.strechbreak.data.local.entity.StrengthWorkoutEntity
import com.example.strechbreak.data.local.entity.StrengthWorkoutWithExercises
import com.example.strechbreak.domain.model.MuscleGroup
import kotlinx.coroutines.flow.Flow

data class ExerciseDraft(
    val name: String,
    val sets: Int,
    val reps: Int,
    val weightKg: Double?
)

class StrengthRepository(private val strengthDao: StrengthDao) {

    val allWorkoutsWithExercises: Flow<List<StrengthWorkoutWithExercises>> =
        strengthDao.observeAllWorkoutsWithExercises()

    val allWorkouts: Flow<List<StrengthWorkoutEntity>> =
        strengthDao.observeAllWorkouts()

    suspend fun recordWorkout(
        muscleGroup: MuscleGroup,
        exercises: List<ExerciseDraft>,
        notes: String = "",
        timestampMillis: Long = System.currentTimeMillis()
    ): Long {
        val workoutEntity = StrengthWorkoutEntity(
            muscleGroup = muscleGroup,
            timestampMillis = timestampMillis,
            notes = notes.trim()
        )
        val exerciseEntities = exercises.map { draft ->
            StrengthExerciseEntity(
                workoutId = 0L,
                name = draft.name.trim(),
                sets = draft.sets,
                reps = draft.reps,
                weightKg = draft.weightKg
            )
        }
        return strengthDao.insertWorkoutWithExercises(workoutEntity, exerciseEntities)
    }

    suspend fun deleteWorkout(workoutId: Long) {
        strengthDao.deleteWorkoutById(workoutId)
    }
}
