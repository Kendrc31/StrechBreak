package com.example.strechbreak.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.strechbreak.domain.model.CardioType

@Entity(tableName = "cardio_activities")
data class CardioActivityEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: CardioType,
    val customTitle: String? = null,
    val durationMinutes: Int,
    val distanceKm: Double? = null,
    val steps: Int? = null,
    val caloriesKcal: Int? = null,
    val avgHeartRate: Int? = null,
    val source: String = "MANUAL",
    val timestampMillis: Long
)
