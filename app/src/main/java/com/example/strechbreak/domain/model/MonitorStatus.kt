package com.example.strechbreak.domain.model

enum class MonitorActivityState(val label: String) {
    STOPPED("Detenido"),
    COUNTING_STILL("Contando • Quieto"),
    PAUSED_VEHICLE("Pausado • En vehículo"),
    PAUSED_MOVING("Pausado • En movimiento"),
    PAUSED_SCREEN_OFF("Pausado • Pantalla apagada"),
    PAUSED_OUTSIDE_HOURS("Pausado • Fuera de horario")
}

enum class DetectedPosture(
    val label: String,
    val recommendedZone: PostureZone
) {
    NEUTRAL("Postura neutral • Espalda", PostureZone.BACK),
    HEAD_DOWN("Mirando abajo • Cuello", PostureZone.NECK),
    ARMS_RAISED("Teléfono al frente • Brazos", PostureZone.ARMS)
}

enum class MotionState {
    STILL,
    IN_VEHICLE,
    MOVING
}

enum class StretchTriggerOrigin(val dbValue: String) {
    MANUAL("MANUAL"),
    TIMER("TIMER"),
    BUDS_ALERT("BUDS_ALERT")
}

data class SessionLaunchRequest(
    val requestId: Long = System.currentTimeMillis(),
    val zone: PostureZone,
    val origin: StretchTriggerOrigin,
    val posture: DetectedPosture
)

data class MonitorStatus(
    val isRunning: Boolean = false,
    val elapsedSeconds: Int = 0,
    val limitSeconds: Int = 1800,
    val activityState: MonitorActivityState = MonitorActivityState.STOPPED,
    val dominantPosture: DetectedPosture = DetectedPosture.NEUTRAL,
    val postureOrigin: StretchTriggerOrigin = StretchTriggerOrigin.TIMER
)
