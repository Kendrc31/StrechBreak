package com.example.strechbreak.domain.usecase

import com.example.strechbreak.data.health.HealthConnectAvailability
import com.example.strechbreak.data.health.HealthSyncSnapshot
import com.example.strechbreak.data.local.entity.CardioActivityEntity
import com.example.strechbreak.domain.model.CardioDataSource
import com.example.strechbreak.domain.model.CardioSessionItem
import com.example.strechbreak.domain.model.CardioType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenerateCardioSummaryUseCaseTest {

    private val useCase = GenerateCardioSummaryUseCase()
    private val sampleTimestamp = 1_765_000_000_000L

    @Test
    fun `generate returns empty summary and clear HUD subtitle when there is no activity`() {
        val disconnectedSummary = useCase.generate(
            manualTodayActivities = emptyList(),
            healthSnapshot = HealthSyncSnapshot(isConnected = false)
        )

        assertTrue(disconnectedSummary.phrases.isEmpty())
        assertEquals("0 min", disconnectedSummary.hudValueText)
        assertEquals("Sin actividad hoy", disconnectedSummary.hudSubtitle)
        assertEquals(0f, disconnectedSummary.hudProgress, 0.001f)
        assertTrue(disconnectedSummary.emptyInviteMessage.contains("Conecta Health Connect"))

        val connectedEmptySummary = useCase.generate(
            manualTodayActivities = emptyList(),
            healthSnapshot = HealthSyncSnapshot(
                availability = HealthConnectAvailability.AVAILABLE,
                isConnected = true
            )
        )
        assertTrue(connectedEmptySummary.phrases.isEmpty())
        assertEquals("Sin actividad hoy", connectedEmptySummary.hudSubtitle)
        assertTrue(connectedEmptySummary.emptyInviteMessage.contains("Sincronizado con Health Connect"))
    }

    @Test
    fun `generate produces natural-language step phrase when only passive steps are recorded`() {
        val snapshot = HealthSyncSnapshot(
            availability = HealthConnectAvailability.AVAILABLE,
            isConnected = true,
            todaySteps = 5420,
            todayDistanceKm = 0.0
        )

        val summary = useCase.generate(
            manualTodayActivities = emptyList(),
            healthSnapshot = snapshot
        )

        assertEquals(listOf("Hoy llevas 5,420 pasos registrados"), summary.phrases)
        assertEquals("5,420 pasos", summary.hudValueText)
        assertEquals("5,420 pasos", summary.hudSubtitle)
        assertEquals(5420f / 8000f, summary.hudProgress, 0.001f)
    }

    @Test
    fun `generate formats cycling duration in hours and minutes with distance`() {
        val manualBike = listOf(
            CardioActivityEntity(
                id = 10L,
                type = CardioType.BIKE,
                durationMinutes = 75,
                distanceKm = 22.4,
                timestampMillis = sampleTimestamp
            )
        )

        val summary = useCase.generate(
            manualTodayActivities = manualBike,
            healthSnapshot = HealthSyncSnapshot()
        )

        assertEquals(listOf("Hoy hiciste 1 h 15 min de bicicleta (22.4 km)"), summary.phrases)
        assertEquals("75 min", summary.hudValueText)
        assertEquals("22.4 km", summary.hudSubtitle)
        assertEquals(1f, summary.hudProgress, 0.001f)
    }

    @Test
    fun `generate combines walk, run and step sessions into ordered natural phrases`() {
        val hcSessions = listOf(
            CardioSessionItem(
                uniqueKey = "hc_walk_1",
                manualId = null,
                type = CardioType.WALK,
                title = "Caminata",
                durationMinutes = 35,
                distanceKm = 3.2,
                steps = 4100,
                caloriesKcal = 180,
                avgHeartRateBpm = 112,
                source = CardioDataSource.HEALTH_CONNECT,
                timestampMillis = sampleTimestamp
            )
        )
        val manualRun = listOf(
            CardioActivityEntity(
                id = 2L,
                type = CardioType.RUN,
                durationMinutes = 28,
                distanceKm = 5.0,
                caloriesKcal = 340,
                timestampMillis = sampleTimestamp + 3_600_000L
            )
        )
        val snapshot = HealthSyncSnapshot(
            availability = HealthConnectAvailability.AVAILABLE,
            isConnected = true,
            todaySteps = 8500,
            todayDistanceKm = 3.2,
            todayCaloriesKcal = 1450,
            todaySessions = hcSessions
        )

        val summary = useCase.generate(
            manualTodayActivities = manualRun,
            healthSnapshot = snapshot
        )

        assertEquals(
            listOf(
                "Hoy caminaste 3.2 km",
                "Hoy corriste 5.0 km",
                "8,500 pasos registrados hoy"
            ),
            summary.phrases
        )
        assertEquals(63, summary.totalMinutes)
        assertEquals(8.2, summary.totalDistanceKm, 0.001)
        assertEquals(1790, summary.totalCalories)
        assertEquals(1f, summary.hudProgress, 0.001f)
    }

    @Test
    fun `short distances under 1 km format with 2 decimals while 1 km and above use 1 decimal`() {
        assertEquals("0.07", useCase.formatDistance(0.07))
        assertEquals("0.10", useCase.formatDistance(0.1))
        assertEquals("0.0", useCase.formatDistance(0.0))
        assertEquals("1.0", useCase.formatDistance(1.0))
        assertEquals("3.4", useCase.formatDistance(3.42))

        val earlyMorningSnapshot = HealthSyncSnapshot(
            availability = HealthConnectAvailability.AVAILABLE,
            isConnected = true,
            todaySteps = 138,
            todayDistanceKm = 0.07,
            todayCaloriesKcal = 95
        )
        val summary = useCase.generate(
            manualTodayActivities = emptyList(),
            healthSnapshot = earlyMorningSnapshot
        )

        assertEquals("138 pasos • 0.07 km", summary.hudSubtitle)
        assertEquals(listOf("Hoy llevas 138 pasos registrados"), summary.phrases)
    }
}
