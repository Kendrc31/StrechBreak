package com.example.strechbreak.domain.usecase

import com.example.strechbreak.data.local.entity.StrengthWorkoutEntity
import com.example.strechbreak.domain.model.MuscleGroup
import com.example.strechbreak.domain.model.RecoveryStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class CalculateMuscleRecoveryUseCaseTest {

    private val useCase = CalculateMuscleRecoveryUseCase()
    private val testZone: ZoneId = ZoneId.of("UTC")
    private val hourMillis = 3_600_000L

    private val baseNowMillis: Long = LocalDateTime.of(2026, 12, 4, 15, 0)
        .atZone(testZone)
        .toInstant()
        .toEpochMilli()

    @Test
    fun `evaluateAll marks all muscle groups as READY when workout history is empty`() {
        val statuses = useCase.evaluateAll(
            workouts = emptyList(),
            nowMillis = baseNowMillis,
            zoneId = testZone
        )

        assertEquals(MuscleGroup.entries.size, statuses.size)
        statuses.forEach { status ->
            assertEquals(RecoveryStage.READY, status.stage)
            assertFalse(status.isInRecovery)
            assertNull(status.lastTrainedMillis)
            assertEquals(0L, status.remainingCooldownHours)
            assertEquals(1f, status.recoveryProgress, 0.001f)
        }
    }

    @Test
    fun `muscle group trained less than 24 hours ago is in COOLDOWN_RECENT`() {
        val sixHoursAgo = baseNowMillis - (6L * hourMillis)
        val workouts = listOf(
            StrengthWorkoutEntity(
                id = 1L,
                muscleGroup = MuscleGroup.LEGS,
                timestampMillis = sixHoursAgo
            )
        )

        val statuses = useCase.evaluateAll(workouts, nowMillis = baseNowMillis, zoneId = testZone)
        val legs = statuses.first { it.muscleGroup == MuscleGroup.LEGS }
        val chest = statuses.first { it.muscleGroup == MuscleGroup.CHEST }

        assertEquals(RecoveryStage.COOLDOWN_RECENT, legs.stage)
        assertTrue(legs.isInRecovery)
        assertEquals(6L, legs.hoursSinceLastTrained)
        assertEquals(42L, legs.remainingCooldownHours)
        assertTrue(legs.statusDetail.contains("Entrenado hoy"))

        assertEquals(RecoveryStage.READY, chest.stage)
        assertFalse(chest.isInRecovery)
    }

    @Test
    fun `muscle group trained between 24 and 47 hours ago is in COOLDOWN_RECOVERING`() {
        val thirtyHoursAgo = baseNowMillis - (30L * hourMillis)
        val workouts = listOf(
            StrengthWorkoutEntity(
                id = 2L,
                muscleGroup = MuscleGroup.BACK,
                timestampMillis = thirtyHoursAgo
            )
        )

        val back = useCase.evaluateAll(workouts, nowMillis = baseNowMillis, zoneId = testZone)
            .first { it.muscleGroup == MuscleGroup.BACK }

        assertEquals(RecoveryStage.COOLDOWN_RECOVERING, back.stage)
        assertTrue(back.isInRecovery)
        assertEquals(30L, back.hoursSinceLastTrained)
        assertEquals(18L, back.remainingCooldownHours)
        assertTrue(back.recoveryProgress in 0.60f..0.65f)
    }

    @Test
    fun `muscle group becomes READY exactly at 48 hours and beyond`() {
        val fortySevenHours59MinAgo = baseNowMillis - (48L * hourMillis - 60_000L)
        val exactFortyEightHoursAgo = baseNowMillis - (48L * hourMillis)
        val seventyTwoHoursAgo = baseNowMillis - (72L * hourMillis)

        val workouts = listOf(
            StrengthWorkoutEntity(id = 1L, muscleGroup = MuscleGroup.ARMS, timestampMillis = fortySevenHours59MinAgo),
            StrengthWorkoutEntity(id = 2L, muscleGroup = MuscleGroup.CHEST, timestampMillis = exactFortyEightHoursAgo),
            StrengthWorkoutEntity(id = 3L, muscleGroup = MuscleGroup.SHOULDERS, timestampMillis = seventyTwoHoursAgo)
        )

        val statuses = useCase.evaluateAll(workouts, nowMillis = baseNowMillis, zoneId = testZone)
        val arms = statuses.first { it.muscleGroup == MuscleGroup.ARMS }
        val chest = statuses.first { it.muscleGroup == MuscleGroup.CHEST }
        val shoulders = statuses.first { it.muscleGroup == MuscleGroup.SHOULDERS }

        assertTrue(arms.isInRecovery)
        assertEquals(1L, arms.remainingCooldownHours)

        assertEquals(RecoveryStage.READY, chest.stage)
        assertFalse(chest.isInRecovery)
        assertEquals(0L, chest.remainingCooldownHours)
        assertEquals(1f, chest.recoveryProgress, 0.001f)

        assertEquals(RecoveryStage.READY, shoulders.stage)
        assertFalse(shoulders.isInRecovery)
        assertTrue(shoulders.statusDetail.contains("3 días"))
    }

    @Test
    fun `evaluateAll uses latest session when multiple workouts exist for the same muscle`() {
        val workouts = listOf(
            StrengthWorkoutEntity(
                id = 1L,
                muscleGroup = MuscleGroup.CORE,
                timestampMillis = baseNowMillis - (96L * hourMillis)
            ),
            StrengthWorkoutEntity(
                id = 2L,
                muscleGroup = MuscleGroup.CORE,
                timestampMillis = baseNowMillis - (10L * hourMillis)
            )
        )

        val core = useCase.evaluateAll(workouts, nowMillis = baseNowMillis, zoneId = testZone)
            .first { it.muscleGroup == MuscleGroup.CORE }

        assertTrue(core.isInRecovery)
        assertEquals(38L, core.remainingCooldownHours)
    }

    @Test
    fun `calculateWeeklyStats counts distinct groups within last 7 days only`() {
        val dayMillis = 24L * hourMillis
        val workouts = listOf(
            StrengthWorkoutEntity(id = 1L, muscleGroup = MuscleGroup.LEGS, timestampMillis = baseNowMillis - 1 * dayMillis),
            StrengthWorkoutEntity(id = 2L, muscleGroup = MuscleGroup.LEGS, timestampMillis = baseNowMillis - 4 * dayMillis),
            StrengthWorkoutEntity(id = 3L, muscleGroup = MuscleGroup.CHEST, timestampMillis = baseNowMillis - 2 * dayMillis),
            StrengthWorkoutEntity(id = 4L, muscleGroup = MuscleGroup.BACK, timestampMillis = baseNowMillis - 5 * dayMillis),
            // Fuera de la ventana de 7 días: debe ignorarse
            StrengthWorkoutEntity(id = 5L, muscleGroup = MuscleGroup.SHOULDERS, timestampMillis = baseNowMillis - 9 * dayMillis)
        )

        val stats = useCase.calculateWeeklyStats(workouts, nowMillis = baseNowMillis)

        assertEquals(3, stats.distinctGroupsTrained)
        assertEquals(6, stats.totalGroups)
        assertEquals(4, stats.totalSessionsThisWeek)
        assertEquals(0.5f, stats.hudProgress, 0.001f)
    }
}
