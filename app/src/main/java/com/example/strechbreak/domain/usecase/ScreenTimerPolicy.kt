package com.example.strechbreak.domain.usecase

import com.example.strechbreak.data.preferences.MonitorPreferences
import com.example.strechbreak.domain.model.DetectedPosture
import com.example.strechbreak.domain.model.MonitorActivityState
import com.example.strechbreak.domain.model.MotionState
import com.example.strechbreak.domain.model.PostureZone
import com.example.strechbreak.domain.model.StretchTriggerOrigin
import kotlin.math.abs

/**
 * Reglas puras y deterministas del monitor inteligente de pantalla y postura.
 * Desacopladas de Android Framework para permitir pruebas unitarias rápidas en JVM.
 */
object ScreenTimerPolicy {

    /**
     * Determina si el ciclo continuo debe reiniciarse al volver a encender/desbloquear la pantalla
     * tras haber permanecido apagada al menos [gracePeriodSeconds].
     */
    fun shouldResetAfterScreenOff(
        wasScreenInteractive: Boolean,
        screenOffElapsedRealtime: Long,
        nowElapsedRealtime: Long,
        gracePeriodSeconds: Int
    ): Boolean {
        if (wasScreenInteractive || screenOffElapsedRealtime <= 0L) return false
        val offDurationSeconds = ((nowElapsedRealtime - screenOffElapsedRealtime).coerceAtLeast(0L)) / 1000L
        return offDurationSeconds >= gracePeriodSeconds
    }

    /**
     * Evalúa el estado operativo del contador según pantalla, horario activo y actividad física.
     */
    fun evaluateActivityState(
        isScreenInteractive: Boolean,
        prefs: MonitorPreferences,
        hasActivityPermission: Boolean,
        motionState: MotionState,
        currentHour: Int
    ): MonitorActivityState {
        if (!isScreenInteractive) {
            return MonitorActivityState.PAUSED_SCREEN_OFF
        }

        if (prefs.activeHoursEnabled && !isWithinActiveSchedule(prefs.startHour, prefs.endHour, currentHour)) {
            return MonitorActivityState.PAUSED_OUTSIDE_HOURS
        }

        if (prefs.pauseOnMotion && hasActivityPermission) {
            return when (motionState) {
                MotionState.IN_VEHICLE -> MonitorActivityState.PAUSED_VEHICLE
                MotionState.MOVING -> MonitorActivityState.PAUSED_MOVING
                MotionState.STILL -> MonitorActivityState.COUNTING_STILL
            }
        }

        return MonitorActivityState.COUNTING_STILL
    }

    /**
     * Comprueba si [currentHour] (0..23) cae dentro de la ventana [startHour, endHour),
     * soportando tanto ventanas diurnas (07–22) como nocturnas que cruzan medianoche.
     */
    fun isWithinActiveSchedule(startHour: Int, endHour: Int, currentHour: Int): Boolean {
        return if (startHour <= endHour) {
            currentHour in startHour until endHour
        } else {
            currentHour >= startHour || currentHour < endHour
        }
    }

    /**
     * Clasifica una lectura de gravedad (ejes Y/Z en m/s²) en la postura instantánea del usuario.
     */
    fun classifyGravitySample(gy: Float, gz: Float): DetectedPosture {
        return when {
            // Teléfono casi horizontal o inclinado hacia el regazo (mirando hacia abajo)
            gz >= 7.1f -> DetectedPosture.HEAD_DOWN
            // Teléfono sostenido verticalmente frente al rostro/pecho
            gy >= 7.4f && abs(gz) < 6.2f -> DetectedPosture.ARMS_RAISED
            else -> DetectedPosture.NEUTRAL
        }
    }

    /**
     * Determina la postura dominante del ciclo actual, dando prioridad a alertas cervicales
     * emitidas por Galaxy Buds cuando estén presentes.
     */
    fun computeDominantPosture(
        postureOrigin: StretchTriggerOrigin,
        headDownSamples: Int,
        armsRaisedSamples: Int,
        neutralSamples: Int
    ): DetectedPosture {
        if (postureOrigin == StretchTriggerOrigin.BUDS_ALERT) {
            return DetectedPosture.HEAD_DOWN
        }

        val total = headDownSamples + armsRaisedSamples + neutralSamples
        if (total <= 0) return DetectedPosture.NEUTRAL

        return when {
            headDownSamples >= armsRaisedSamples && headDownSamples >= neutralSamples && headDownSamples > 0 ->
                DetectedPosture.HEAD_DOWN
            armsRaisedSamples > headDownSamples && armsRaisedSamples >= neutralSamples ->
                DetectedPosture.ARMS_RAISED
            else ->
                DetectedPosture.NEUTRAL
        }
    }

    /**
     * Resuelve la zona anatómica prioritaria para la sesión guiada de estiramiento.
     */
    fun resolveRecommendedZone(
        posture: DetectedPosture,
        origin: StretchTriggerOrigin
    ): PostureZone {
        return if (origin == StretchTriggerOrigin.BUDS_ALERT) {
            PostureZone.NECK
        } else {
            posture.recommendedZone
        }
    }

    /**
     * Calcula el nuevo valor de segundos acumulados tras posponer la alerta
     * (10 s en modo prueba de 15 s; 5 min en límites estándar).
     */
    fun computeSnoozedElapsedSeconds(limitSeconds: Int): Int {
        val snoozeSeconds = if (limitSeconds <= 15) 10 else 300
        return (limitSeconds - snoozeSeconds).coerceAtLeast(0)
    }
}
