package com.example.strechbreak.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.strechbreak.domain.model.MuscleGroup

@Entity(tableName = "strength_workouts")
data class StrengthWorkoutEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val muscleGroup: MuscleGroup,
    val timestampMillis: Long,
    val notes: String = ""
)

data class StrengthWorkoutWithExercises(
    @Embedded val workout: StrengthWorkoutEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "workoutId"
    )
    val exercises: List<StrengthExerciseEntity>
)
