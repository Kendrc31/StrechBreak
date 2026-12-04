package com.example.strechbreak.domain.usecase

import com.example.strechbreak.data.preferences.MonitorPreferences
import com.example.strechbreak.domain.model.DetectedPosture
import com.example.strechbreak.domain.model.MonitorActivityState
import com.example.strechbreak.domain.model.MotionState
import com.example.strechbreak.domain.model.PostureZone
import com.example.strechbreak.domain.model.StretchTriggerOrigin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTimerPolicyTest {

    @Test
    fun `shouldResetAfterScreenOff resets only when screen was off at least gracePeriodSeconds`() {
        val graceSeconds = 120 // 2 min
        val screenOffAt = 10_000L

        // 90 s apagada (< 120 s): NO reinicia
        assertFalse(
            ScreenTimerPolicy.shouldResetAfterScreenOff(
                wasScreenInteractive = false,
                screenOffElapsedRealtime = screenOffAt,
                nowElapsedRealtime = screenOffAt + 90_000L,
                gracePeriodSeconds = graceSeconds
            )
        )

        // Exactamente 120 s apagada: SÍ reinicia
        assertTrue(
            ScreenTimerPolicy.shouldResetAfterScreenOff(
                wasScreenInteractive = false,
                screenOffElapsedRealtime = screenOffAt,
                nowElapsedRealtime = screenOffAt + 120_000L,
                gracePeriodSeconds = graceSeconds
            )
        )

        // Si la pantalla ya estaba interactiva, nunca reinicia
        assertFalse(
            ScreenTimerPolicy.shouldResetAfterScreenOff(
                wasScreenInteractive = true,
                screenOffElapsedRealtime = screenOffAt,
                nowElapsedRealtime = screenOffAt + 300_000L,
                gracePeriodSeconds = graceSeconds
            )
        )
    }

    @Test
    fun `evaluateActivityState pauses on vehicle and walking when pauseOnMotion is enabled`() {
        val prefs = MonitorPreferences(
            limitSeconds = 1800,
            pauseOnMotion = true,
            activeHoursEnabled = false
        )

        assertEquals(
            MonitorActivityState.PAUSED_VEHICLE,
            ScreenTimerPolicy.evaluateActivityState(
                isScreenInteractive = true,
                prefs = prefs,
                hasActivityPermission = true,
                motionState = MotionState.IN_VEHICLE,
                currentHour = 14
            )
        )

        assertEquals(
            MonitorActivityState.PAUSED_MOVING,
            ScreenTimerPolicy.evaluateActivityState(
                isScreenInteractive = true,
                prefs = prefs,
                hasActivityPermission = true,
                motionState = MotionState.MOVING,
                currentHour = 14
            )
        )

        assertEquals(
            MonitorActivityState.COUNTING_STILL,
            ScreenTimerPolicy.evaluateActivityState(
                isScreenInteractive = true,
                prefs = prefs,
                hasActivityPermission = true,
                motionState = MotionState.STILL,
                currentHour = 14
            )
        )

        // Si el usuario desactiva pauseOnMotion o deniega el permiso, sigue contando sin bloquearse
        assertEquals(
            MonitorActivityState.COUNTING_STILL,
            ScreenTimerPolicy.evaluateActivityState(
                isScreenInteractive = true,
                prefs = prefs.copy(pauseOnMotion = false),
                hasActivityPermission = true,
                motionState = MotionState.MOVING,
                currentHour = 14
            )
        )
        assertEquals(
            MonitorActivityState.COUNTING_STILL,
            ScreenTimerPolicy.evaluateActivityState(
                isScreenInteractive = true,
                prefs = prefs,
                hasActivityPermission = false,
                motionState = MotionState.IN_VEHICLE,
                currentHour = 14
            )
        )
    }

    @Test
    fun `evaluateActivityState respects screen off and active schedule hours`() {
        val prefsWithSchedule = MonitorPreferences(
            activeHoursEnabled = true,
            startHour = 7,
            endHour = 22
        )

        assertEquals(
            MonitorActivityState.PAUSED_SCREEN_OFF,
            ScreenTimerPolicy.evaluateActivityState(
                isScreenInteractive = false,
                prefs = prefsWithSchedule,
                hasActivityPermission = true,
                motionState = MotionState.STILL,
                currentHour = 10
            )
        )

        assertEquals(
            MonitorActivityState.PAUSED_OUTSIDE_HOURS,
            ScreenTimerPolicy.evaluateActivityState(
                isScreenInteractive = true,
                prefs = prefsWithSchedule,
                hasActivityPermission = true,
                motionState = MotionState.STILL,
                currentHour = 23
            )
        )

        assertEquals(
            MonitorActivityState.COUNTING_STILL,
            ScreenTimerPolicy.evaluateActivityState(
                isScreenInteractive = true,
                prefs = prefsWithSchedule,
                hasActivityPermission = true,
                motionState = MotionState.STILL,
                currentHour = 9
            )
        )
    }

    @Test
    fun `gravity classification and dominant posture map to expected recommended stretch zones`() {
        // Mirando hacia abajo (teléfono casi horizontal) -> Cuello
        assertEquals(
            DetectedPosture.HEAD_DOWN,
            ScreenTimerPolicy.classifyGravitySample(gy = 3.2f, gz = 8.9f)
        )
        // Sosteniendo el teléfono verticalmente al frente -> Brazos y Hombros
        assertEquals(
            DetectedPosture.ARMS_RAISED,
            ScreenTimerPolicy.classifyGravitySample(gy = 8.8f, gz = 2.1f)
        )
        // Ángulo intermedio / neutro -> Espalda
        assertEquals(
            DetectedPosture.NEUTRAL,
            ScreenTimerPolicy.classifyGravitySample(gy = 5.5f, gz = 5.5f)
        )

        val dominantHeadDown = ScreenTimerPolicy.computeDominantPosture(
            postureOrigin = StretchTriggerOrigin.TIMER,
            headDownSamples = 5,
            armsRaisedSamples = 2,
            neutralSamples = 3
        )
        assertEquals(DetectedPosture.HEAD_DOWN, dominantHeadDown)
        assertEquals(
            PostureZone.NECK,
            ScreenTimerPolicy.resolveRecommendedZone(dominantHeadDown, StretchTriggerOrigin.TIMER)
        )

        val dominantArms = ScreenTimerPolicy.computeDominantPosture(
            postureOrigin = StretchTriggerOrigin.TIMER,
            headDownSamples = 1,
            armsRaisedSamples = 6,
            neutralSamples = 2
        )
        assertEquals(DetectedPosture.ARMS_RAISED, dominantArms)
        assertEquals(
            PostureZone.ARMS,
            ScreenTimerPolicy.resolveRecommendedZone(dominantArms, StretchTriggerOrigin.TIMER)
        )

        // Alerta de Galaxy Buds siempre prioriza Cuello aunque predominen muestras neutrales
        val budsPosture = ScreenTimerPolicy.computeDominantPosture(
            postureOrigin = StretchTriggerOrigin.BUDS_ALERT,
            headDownSamples = 0,
            armsRaisedSamples = 0,
            neutralSamples = 8
        )
        assertEquals(DetectedPosture.HEAD_DOWN, budsPosture)
        assertEquals(
            PostureZone.NECK,
            ScreenTimerPolicy.resolveRecommendedZone(DetectedPosture.NEUTRAL, StretchTriggerOrigin.BUDS_ALERT)
        )
    }

    @Test
    fun `computeSnoozedElapsedSeconds applies 10s snooze in test mode and 5m snooze otherwise`() {
        assertEquals(5, ScreenTimerPolicy.computeSnoozedElapsedSeconds(limitSeconds = 15))
        assertEquals(1500, ScreenTimerPolicy.computeSnoozedElapsedSeconds(limitSeconds = 1800))
    }
}
