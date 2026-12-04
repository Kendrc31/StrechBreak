package com.example.strechbreak.domain.usecase

import com.example.strechbreak.data.local.entity.StrengthWorkoutEntity
import com.example.strechbreak.domain.model.MuscleGroup
import com.example.strechbreak.domain.model.MuscleRecoveryStatus
import com.example.strechbreak.domain.model.RecoveryStage
import com.example.strechbreak.domain.model.WeeklyStrengthStats
import java.time.Instant
import java.time.ZoneId
import kotlin.math.ceil

class CalculateMuscleRecoveryUseCase {

    companion object {
        const val COOLDOWN_HOURS = 48L
        private const val MILLIS_PER_HOUR = 3_600_000L
        private const val COOLDOWN_MILLIS = COOLDOWN_HOURS * MILLIS_PER_HOUR
        private const val WEEK_MILLIS = 7L * 24L * MILLIS_PER_HOUR
    }

    fun evaluateAll(
        workouts: List<StrengthWorkoutEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<MuscleRecoveryStatus> {
        val latestByGroup = workouts
            .groupBy { it.muscleGroup }
            .mapValues { (_, list) -> list.maxOf { it.timestampMillis } }

        val todayLocalDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()

        return MuscleGroup.entries.map { group ->
            val lastMillis = latestByGroup[group]
            if (lastMillis == null) {
                MuscleRecoveryStatus(
                    muscleGroup = group,
                    lastTrainedMillis = null,
                    hoursSinceLastTrained = null,
                    remainingCooldownHours = 0L,
                    stage = RecoveryStage.READY,
                    statusHeadline = "Listo para entrenar",
                    statusDetail = "Sin registro reciente",
                    recoveryProgress = 1f
                )
            } else {
                val elapsedMillis = (nowMillis - lastMillis).coerceAtLeast(0L)
                val elapsedHours = elapsedMillis / MILLIS_PER_HOUR
                val trainedDate = Instant.ofEpochMilli(lastMillis).atZone(zoneId).toLocalDate()
                val trainedToday = trainedDate == todayLocalDate

                if (elapsedMillis < COOLDOWN_MILLIS) {
                    val remainingMillis = COOLDOWN_MILLIS - elapsedMillis
                    val remainingHours = ceil(remainingMillis.toDouble() / MILLIS_PER_HOUR)
                        .toLong()
                        .coerceAtLeast(1L)

                    val stage = if (elapsedHours < 24L) {
                        RecoveryStage.COOLDOWN_RECENT
                    } else {
                        RecoveryStage.COOLDOWN_RECOVERING
                    }

                    val detail = when {
                        trainedToday -> "Entrenado hoy — Descansar mañana (${remainingHours} h rest.)"
                        elapsedHours < 24L -> "Hace ${elapsedHours} h — Descansar (${remainingHours} h rest.)"
                        else -> "Hace ${elapsedHours} h — Recuperando (${remainingHours} h rest.)"
                    }

                    MuscleRecoveryStatus(
                        muscleGroup = group,
                        lastTrainedMillis = lastMillis,
                        hoursSinceLastTrained = elapsedHours,
                        remainingCooldownHours = remainingHours,
                        stage = stage,
                        statusHeadline = "En recuperación",
                        statusDetail = detail,
                        recoveryProgress = (elapsedMillis.toFloat() / COOLDOWN_MILLIS).coerceIn(0.05f, 0.99f)
                    )
                } else {
                    val daysAgo = (elapsedHours / 24L).coerceAtLeast(2L)
                    MuscleRecoveryStatus(
                        muscleGroup = group,
                        lastTrainedMillis = lastMillis,
                        hoursSinceLastTrained = elapsedHours,
                        remainingCooldownHours = 0L,
                        stage = RecoveryStage.READY,
                        statusHeadline = "Listo para entrenar",
                        statusDetail = "Descansado — Última vez hace $daysAgo días",
                        recoveryProgress = 1f
                    )
                }
            }
        }
    }

    fun calculateWeeklyStats(
        workouts: List<StrengthWorkoutEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): WeeklyStrengthStats {
        val weekStartMillis = nowMillis - WEEK_MILLIS
        val recentWorkouts = workouts.filter { it.timestampMillis >= weekStartMillis }
        val distinctGroups = recentWorkouts.map { it.muscleGroup }.distinct().size
        val totalGroups = MuscleGroup.entries.size

        return WeeklyStrengthStats(
            distinctGroupsTrained = distinctGroups,
            totalGroups = totalGroups,
            totalSessionsThisWeek = recentWorkouts.size,
            hudProgress = (distinctGroups.toFloat() / totalGroups.toFloat()).coerceIn(0f, 1f)
        )
    }
}
