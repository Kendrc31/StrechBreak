package com.example.strechbreak.domain.usecase

import com.example.strechbreak.data.health.HealthSyncSnapshot
import com.example.strechbreak.data.local.entity.CardioActivityEntity
import com.example.strechbreak.domain.model.CardioDataSource
import com.example.strechbreak.domain.model.CardioSessionItem
import com.example.strechbreak.domain.model.CardioType
import java.text.NumberFormat
import java.util.Locale

data class DailyCardioSummary(
    val phrases: List<String>,
    val headlinePhrase: String,
    val emptyInviteMessage: String,
    val hudValueText: String,
    val totalMinutes: Int,
    val totalDistanceKm: Double,
    val totalSteps: Int,
    val totalCalories: Int,
    val hudProgress: Float,
    /** Subtítulo corto para la fila de Cardio del HUD (ej. "138 pasos • 0.10 km"). */
    val hudSubtitle: String = "Sin actividad hoy"
)

class GenerateCardioSummaryUseCase {

    companion object {
        private const val DAILY_MINUTES_GOAL = 30f
        private const val DAILY_STEPS_GOAL = 8000f
        private const val DAILY_DISTANCE_GOAL_KM = 5.0f
    }

    fun generate(
        manualTodayActivities: List<CardioActivityEntity>,
        healthSnapshot: HealthSyncSnapshot = HealthSyncSnapshot()
    ): DailyCardioSummary {
        val manualItems = manualTodayActivities.map { entity ->
            val title = if (entity.type == CardioType.OTHER && !entity.customTitle.isNullOrBlank()) {
                entity.customTitle
            } else {
                entity.type.displayName
            }
            CardioSessionItem(
                uniqueKey = "manual_${entity.id}",
                manualId = entity.id,
                type = entity.type,
                title = title,
                durationMinutes = entity.durationMinutes,
                distanceKm = entity.distanceKm,
                steps = entity.steps,
                caloriesKcal = entity.caloriesKcal,
                avgHeartRateBpm = entity.avgHeartRate,
                source = CardioDataSource.MANUAL,
                timestampMillis = entity.timestampMillis
            )
        }

        val combinedSessions = (healthSnapshot.todaySessions + manualItems)
            .sortedByDescending { it.timestampMillis }

        val manualSteps = manualTodayActivities.sumOf { it.steps ?: 0 }
        val totalSteps = maxOf(healthSnapshot.todaySteps, manualSteps)

        val totalMinutes = combinedSessions.sumOf { it.durationMinutes }

        val manualDistance = manualTodayActivities.sumOf { it.distanceKm ?: 0.0 }
        val hcSessionsDistance = healthSnapshot.todaySessions.sumOf { it.distanceKm ?: 0.0 }
        val hcDistance = maxOf(healthSnapshot.todayDistanceKm, hcSessionsDistance)
        val totalDistanceKm = hcDistance + manualDistance

        val manualCalories = manualTodayActivities.sumOf { it.caloriesKcal ?: 0 }
        val hcSessionsCalories = healthSnapshot.todaySessions.sumOf { it.caloriesKcal ?: 0 }
        val totalCalories = maxOf(healthSnapshot.todayCaloriesKcal, hcSessionsCalories) + manualCalories

        val phrases = mutableListOf<String>()
        val byType = combinedSessions.groupBy { it.type }

        // Bicicleta
        byType[CardioType.BIKE]?.let { rides ->
            val mins = rides.sumOf { it.durationMinutes }
            val dist = rides.sumOf { it.distanceKm ?: 0.0 }
            if (mins > 0) {
                val base = "Hoy hiciste ${formatDuration(mins)} de bicicleta"
                phrases.add(if (dist >= 0.1) "$base (${formatDistance(dist)} km)" else base)
            } else if (dist >= 0.1) {
                phrases.add("Hoy recorriste ${formatDistance(dist)} km en bicicleta")
            }
        }

        // Caminata / Senderismo
        byType[CardioType.WALK]?.let { walks ->
            val dist = walks.sumOf { it.distanceKm ?: 0.0 }
            val mins = walks.sumOf { it.durationMinutes }
            if (dist >= 0.1) {
                phrases.add("Hoy caminaste ${formatDistance(dist)} km")
            } else if (mins > 0) {
                phrases.add("Hoy caminaste ${formatDuration(mins)}")
            }
        }

        // Carrera
        byType[CardioType.RUN]?.let { runs ->
            val dist = runs.sumOf { it.distanceKm ?: 0.0 }
            val mins = runs.sumOf { it.durationMinutes }
            if (dist >= 0.1) {
                phrases.add("Hoy corriste ${formatDistance(dist)} km")
            } else if (mins > 0) {
                phrases.add("Hoy corriste ${formatDuration(mins)}")
            }
        }

        // Otros ejercicios
        byType[CardioType.OTHER]?.let { others ->
            val groupedByTitle = others.groupBy {
                it.title.trim().ifEmpty { "actividad física" }.lowercase(Locale.forLanguageTag("es"))
            }
            groupedByTitle.forEach { (label, items) ->
                val mins = items.sumOf { it.durationMinutes }
                val dist = items.sumOf { it.distanceKm ?: 0.0 }
                if (mins > 0) {
                    val base = "Hoy hiciste ${formatDuration(mins)} de $label"
                    phrases.add(if (dist >= 0.1) "$base (${formatDistance(dist)} km)" else base)
                }
            }
        }

        if (phrases.isNotEmpty()) {
            if (totalSteps > 0) {
                phrases.add("${formatSteps(totalSteps)} pasos registrados hoy")
            }
        } else {
            // Sin sesiones explícitas, pero con pasos o distancia pasiva del reloj
            when {
                totalSteps > 0 && totalDistanceKm >= 0.1 ->
                    phrases.add(
                        "Hoy llevas ${formatSteps(totalSteps)} pasos (${formatDistance(totalDistanceKm)} km caminados)"
                    )

                totalSteps > 0 ->
                    phrases.add("Hoy llevas ${formatSteps(totalSteps)} pasos registrados")

                totalDistanceKm >= 0.1 ->
                    phrases.add("Hoy llevas ${formatDistance(totalDistanceKm)} km caminados")
            }
        }

        val emptyInviteMessage = if (healthSnapshot.isConnected) {
            "Sincronizado con Health Connect • Aún no hay pasos ni sesiones hoy."
        } else {
            "Conecta Health Connect para leer tu Galaxy Fit o registra cardio manual."
        }

        val progress = maxOf(
            totalSteps / DAILY_STEPS_GOAL,
            totalMinutes / DAILY_MINUTES_GOAL,
            totalDistanceKm.toFloat() / DAILY_DISTANCE_GOAL_KM
        ).coerceIn(0f, 1f)

        val hudValueText = when {
            totalMinutes > 0 -> "$totalMinutes min"
            totalSteps > 0 -> "${formatSteps(totalSteps)} pasos"
            else -> "0 min"
        }

        val hudSubtitle = buildList {
            if (totalSteps > 0) add("${formatSteps(totalSteps)} pasos")
            if (totalDistanceKm > 0.0) add("${formatDistance(totalDistanceKm)} km")
        }.joinToString(" • ").ifEmpty {
            when (val sessionCount = combinedSessions.size) {
                0 -> "Sin actividad hoy"
                1 -> "1 sesión hoy"
                else -> "$sessionCount sesiones hoy"
            }
        }

        return DailyCardioSummary(
            phrases = phrases,
            headlinePhrase = phrases.firstOrNull() ?: emptyInviteMessage,
            emptyInviteMessage = emptyInviteMessage,
            hudValueText = hudValueText,
            totalMinutes = totalMinutes,
            totalDistanceKm = totalDistanceKm,
            totalSteps = totalSteps,
            totalCalories = totalCalories,
            hudProgress = progress,
            hudSubtitle = hudSubtitle
        )
    }

    fun formatDuration(totalMinutes: Int): String {
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "$hours h $minutes min"
            hours > 0 -> "$hours h"
            else -> "$minutes min"
        }
    }

    /**
     * Distancias cortas (> 0 y < 1 km) con 2 decimales (ej. "0.07") para no redondear a "0.0";
     * desde 1 km en adelante, 1 decimal (ej. "3.4").
     */
    fun formatDistance(km: Double): String {
        val pattern = if (km > 0.0 && km < 1.0) "%.2f" else "%.1f"
        return String.format(Locale.US, pattern, km)
    }

    fun formatSteps(steps: Int): String {
        return NumberFormat.getIntegerInstance(Locale.US).format(steps)
    }
}
