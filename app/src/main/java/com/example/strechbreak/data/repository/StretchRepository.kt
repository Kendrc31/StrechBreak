package com.example.strechbreak.data.repository

import com.example.strechbreak.data.local.dao.StretchDao
import com.example.strechbreak.data.local.entity.StretchLogEntity
import com.example.strechbreak.domain.model.PostureZone
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

data class StretchExerciseStep(
    val title: String,
    val instruction: String,
    val durationSeconds: Int
)

data class StretchRoutineTemplate(
    val id: String,
    val zone: PostureZone,
    val title: String,
    val exercises: List<StretchExerciseStep>
) {
    val durationSeconds: Int
        get() = exercises.sumOf { it.durationSeconds }

    val steps: List<String>
        get() = exercises.map { "${it.title} — ${it.durationSeconds} s" }
}

class StretchRepository(private val stretchDao: StretchDao) {

    companion object {
        const val DAILY_STRETCH_GOAL = 4
    }

    val allLogs: Flow<List<StretchLogEntity>> = stretchDao.observeAllLogs()

    fun observeTodayLogs(zoneId: ZoneId = ZoneId.systemDefault()): Flow<List<StretchLogEntity>> {
        val today = LocalDate.now(zoneId)
        val startMillis = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return stretchDao.observeLogsForRange(startMillis, endMillis)
    }

    suspend fun logCompletedStretch(
        zone: PostureZone,
        routineTitle: String,
        durationSeconds: Int,
        triggerSource: String = "MANUAL",
        timestampMillis: Long = System.currentTimeMillis()
    ): Long {
        return stretchDao.insertLog(
            StretchLogEntity(
                zone = zone,
                routineTitle = routineTitle,
                durationSeconds = durationSeconds,
                triggerSource = triggerSource,
                timestampMillis = timestampMillis
            )
        )
    }

    fun getRoutineByZone(zone: PostureZone): StretchRoutineTemplate {
        return getRoutineCatalog().firstOrNull { it.zone == zone }
            ?: getRoutineCatalog().first()
    }

    fun getRoutineCatalog(): List<StretchRoutineTemplate> = listOf(
        StretchRoutineTemplate(
            id = "neck_relief",
            zone = PostureZone.NECK,
            title = "Alivio Cervical y Postura",
            exercises = listOf(
                StretchExerciseStep(
                    title = "Retracción de mentón (Chin Tucks)",
                    instruction = "Lleva suavemente la barbilla hacia atrás alineando las orejas con los hombros sin bajar la mirada.",
                    durationSeconds = 25
                ),
                StretchExerciseStep(
                    title = "Inclinación lateral suave",
                    instruction = "Acerca la oreja derecha al hombro relajando el brazo contrario; cambia de lado a mitad del tiempo.",
                    durationSeconds = 30
                ),
                StretchExerciseStep(
                    title = "Rotación cervical controlada",
                    instruction = "Gira la cabeza lentamente mirando hacia cada hombro acompañando con respiración profunda.",
                    durationSeconds = 30
                ),
                StretchExerciseStep(
                    title = "Mirada al horizonte",
                    instruction = "Enfoca un punto lejano al frente, relaja la mandíbula y suelta la tensión de los trapecios.",
                    durationSeconds = 25
                )
            )
        ),
        StretchRoutineTemplate(
            id = "back_decompression",
            zone = PostureZone.BACK,
            title = "Descompresión de Espalda",
            exercises = listOf(
                StretchExerciseStep(
                    title = "Extensión lumbar de pie",
                    instruction = "Ponte de pie, apoya las manos en la zona baja de la espalda y abre ligeramente el pecho hacia arriba.",
                    durationSeconds = 30
                ),
                StretchExerciseStep(
                    title = "Rotación torácica suave",
                    instruction = "Con los pies firmes al ancho de hombros, gira el torso de forma fluida a izquierda y derecha.",
                    durationSeconds = 30
                ),
                StretchExerciseStep(
                    title = "Alargamiento axial completo",
                    instruction = "Entrelaza las manos sobre la cabeza, estira la columna hacia arriba e inhala profundamente.",
                    durationSeconds = 30
                )
            )
        ),
        StretchRoutineTemplate(
            id = "arms_shoulders",
            zone = PostureZone.ARMS,
            title = "Descarga de Brazos y Hombros",
            exercises = listOf(
                StretchExerciseStep(
                    title = "Círculos amplios de hombros",
                    instruction = "Realiza giros lentos y amplios hacia atrás juntando suavemente las escápulas.",
                    durationSeconds = 25
                ),
                StretchExerciseStep(
                    title = "Estiramiento de antebrazos y muñecas",
                    instruction = "Extiende un brazo al frente con la palma hacia adelante y lleva suavemente los dedos atrás; alterna.",
                    durationSeconds = 30
                ),
                StretchExerciseStep(
                    title = "Apertura de pecho tras la espalda",
                    instruction = "Entrelaza las manos detrás de la espalda, extiende los codos y abre el pecho.",
                    durationSeconds = 30
                ),
                StretchExerciseStep(
                    title = "Sacudida y relajación activa",
                    instruction = "Deja caer los brazos a los costados y sacude suavemente muñecas y manos para liberar tensión.",
                    durationSeconds = 20
                )
            )
        ),
        StretchRoutineTemplate(
            id = "quick_mobility",
            zone = PostureZone.GENERAL,
            title = "Básica Rápida (Levantarse y Activar)",
            exercises = listOf(
                StretchExerciseStep(
                    title = "Ponerse de pie y alinear postura",
                    instruction = "Levántate de la silla o cama, distribuye el peso en ambos pies y relaja los hombros.",
                    durationSeconds = 25
                ),
                StretchExerciseStep(
                    title = "Estiramiento lateral de cuerpo completo",
                    instruction = "Eleva ambos brazos e inclina suavemente el tronco hacia cada lado alargando las costillas.",
                    durationSeconds = 30
                ),
                StretchExerciseStep(
                    title = "Caminata ligera activa",
                    instruction = "Camina suavemente durante medio minuto para reactivar la circulación en piernas y espalda.",
                    durationSeconds = 30
                )
            )
        )
    )
}
