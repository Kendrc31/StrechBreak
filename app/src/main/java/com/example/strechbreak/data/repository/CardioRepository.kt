package com.example.strechbreak.data.repository

import com.example.strechbreak.data.local.dao.CardioDao
import com.example.strechbreak.data.local.entity.CardioActivityEntity
import com.example.strechbreak.domain.model.CardioDataSource
import com.example.strechbreak.domain.model.CardioSessionItem
import com.example.strechbreak.domain.model.CardioType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

class CardioRepository(private val cardioDao: CardioDao) {

    val allActivities: Flow<List<CardioActivityEntity>> =
        cardioDao.observeAllActivities()

    fun observeTodayActivities(zoneId: ZoneId = ZoneId.systemDefault()): Flow<List<CardioActivityEntity>> {
        val today = LocalDate.now(zoneId)
        val startMillis = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return cardioDao.observeActivitiesForRange(startMillis, endMillis)
    }

    suspend fun addManualActivity(
        type: CardioType,
        durationMinutes: Int,
        distanceKm: Double? = null,
        customTitle: String? = null,
        steps: Int? = null,
        timestampMillis: Long = System.currentTimeMillis()
    ): Long {
        val estimatedCalories = estimateCalories(type, durationMinutes)
        return cardioDao.insertActivity(
            CardioActivityEntity(
                type = type,
                customTitle = customTitle?.trim()?.takeIf { it.isNotEmpty() },
                durationMinutes = durationMinutes,
                distanceKm = distanceKm?.takeIf { it > 0.0 },
                steps = steps?.takeIf { it > 0 },
                caloriesKcal = estimatedCalories,
                source = "MANUAL",
                timestampMillis = timestampMillis
            )
        )
    }

    suspend fun deleteActivity(activityId: Long) {
        cardioDao.deleteActivityById(activityId)
    }

    fun mapEntityToSessionItem(entity: CardioActivityEntity): CardioSessionItem {
        val displayTitle = if (entity.type == CardioType.OTHER && !entity.customTitle.isNullOrBlank()) {
            entity.customTitle
        } else {
            entity.type.displayName
        }

        return CardioSessionItem(
            uniqueKey = "manual_${entity.id}",
            manualId = entity.id,
            type = entity.type,
            title = displayTitle,
            durationMinutes = entity.durationMinutes,
            distanceKm = entity.distanceKm,
            steps = entity.steps,
            caloriesKcal = entity.caloriesKcal,
            avgHeartRateBpm = entity.avgHeartRate,
            source = CardioDataSource.MANUAL,
            timestampMillis = entity.timestampMillis
        )
    }

    private fun estimateCalories(type: CardioType, durationMinutes: Int): Int {
        val kcalPerMinute = when (type) {
            CardioType.WALK -> 4.5
            CardioType.RUN -> 10.5
            CardioType.BIKE -> 7.5
            CardioType.OTHER -> 6.0
        }
        return (durationMinutes * kcalPerMinute).toInt()
    }
}
