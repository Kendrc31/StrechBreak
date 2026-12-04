package com.example.strechbreak.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.strechbreak.domain.model.PostureZone

@Entity(tableName = "stretch_logs")
data class StretchLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val zone: PostureZone,
    val routineTitle: String,
    val durationSeconds: Int,
    val triggerSource: String = "MANUAL",
    val timestampMillis: Long
)
