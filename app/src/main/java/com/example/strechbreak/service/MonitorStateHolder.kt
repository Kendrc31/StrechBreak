package com.example.strechbreak.service

import com.example.strechbreak.domain.model.DetectedPosture
import com.example.strechbreak.domain.model.MonitorActivityState
import com.example.strechbreak.domain.model.MonitorStatus
import com.example.strechbreak.domain.model.MotionState
import com.example.strechbreak.domain.model.PostureZone
import com.example.strechbreak.domain.model.SessionLaunchRequest
import com.example.strechbreak.domain.model.StretchTriggerOrigin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Contenedor reactivo de estado compartido entre ScreenTimerService,
 * ActivityTransitionReceiver, BudsPostureListenerService y la UI.
 */
class MonitorStateHolder {

    private val _status = MutableStateFlow(MonitorStatus())
    val status: StateFlow<MonitorStatus> = _status.asStateFlow()

    private val _motionState = MutableStateFlow(MotionState.STILL)
    val motionState: StateFlow<MotionState> = _motionState.asStateFlow()

    private val _pendingSessionLaunch = MutableStateFlow<SessionLaunchRequest?>(null)
    val pendingSessionLaunch: StateFlow<SessionLaunchRequest?> = _pendingSessionLaunch.asStateFlow()

    fun updateLimitSeconds(limitSeconds: Int) {
        _status.update { it.copy(limitSeconds = limitSeconds) }
    }

    fun updateFromService(
        isRunning: Boolean,
        elapsedSeconds: Int,
        limitSeconds: Int,
        activityState: MonitorActivityState,
        dominantPosture: DetectedPosture,
        postureOrigin: StretchTriggerOrigin
    ) {
        _status.update {
            MonitorStatus(
                isRunning = isRunning,
                elapsedSeconds = elapsedSeconds,
                limitSeconds = limitSeconds,
                activityState = activityState,
                dominantPosture = dominantPosture,
                postureOrigin = postureOrigin
            )
        }
    }

    fun onServiceStopped(limitSeconds: Int) {
        _motionState.value = MotionState.STILL
        _status.update {
            MonitorStatus(
                isRunning = false,
                elapsedSeconds = 0,
                limitSeconds = limitSeconds,
                activityState = MonitorActivityState.STOPPED,
                dominantPosture = DetectedPosture.NEUTRAL,
                postureOrigin = StretchTriggerOrigin.TIMER
            )
        }
    }

    fun updateMotionState(motion: MotionState) {
        _motionState.value = motion
    }

    fun onBudsNeckAlertDetected() {
        _status.update {
            it.copy(
                dominantPosture = DetectedPosture.HEAD_DOWN,
                postureOrigin = StretchTriggerOrigin.BUDS_ALERT
            )
        }
    }

    fun requestOpenSession(
        zone: PostureZone,
        origin: StretchTriggerOrigin,
        posture: DetectedPosture = DetectedPosture.NEUTRAL
    ) {
        _pendingSessionLaunch.value = SessionLaunchRequest(
            zone = zone,
            origin = origin,
            posture = posture
        )
    }

    fun consumeSessionLaunch(requestId: Long) {
        _pendingSessionLaunch.update { current ->
            if (current?.requestId == requestId) null else current
        }
    }
}
