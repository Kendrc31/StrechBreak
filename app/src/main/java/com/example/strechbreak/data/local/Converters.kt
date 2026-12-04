package com.example.strechbreak.data.local

import androidx.room.TypeConverter
import com.example.strechbreak.domain.model.CardioType
import com.example.strechbreak.domain.model.MuscleGroup
import com.example.strechbreak.domain.model.PostureZone

class Converters {

    @TypeConverter
    fun fromMuscleGroup(value: MuscleGroup): String = value.name

    @TypeConverter
    fun toMuscleGroup(value: String): MuscleGroup =
        runCatching { MuscleGroup.valueOf(value) }.getOrDefault(MuscleGroup.LEGS)

    @TypeConverter
    fun fromCardioType(value: CardioType): String = value.name

    @TypeConverter
    fun toCardioType(value: String): CardioType =
        runCatching { CardioType.valueOf(value) }.getOrDefault(CardioType.OTHER)

    @TypeConverter
    fun fromPostureZone(value: PostureZone): String = value.name

    @TypeConverter
    fun toPostureZone(value: String): PostureZone =
        runCatching { PostureZone.valueOf(value) }.getOrDefault(PostureZone.GENERAL)
}
