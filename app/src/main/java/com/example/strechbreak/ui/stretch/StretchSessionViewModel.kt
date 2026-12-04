package com.example.strechbreak.ui.stretch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.strechbreak.AppContainer
import com.example.strechbreak.data.repository.StretchExerciseStep
import com.example.strechbreak.data.repository.StretchRoutineTemplate
import com.example.strechbreak.domain.model.DetectedPosture
import com.example.strechbreak.domain.model.PostureZone
import com.example.strechbreak.domain.model.StretchTriggerOrigin
import com.example.strechbreak.service.ScreenTimerService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class StretchSessionUiState(
    val selectedZone: PostureZone,
    val origin: StretchTriggerOrigin,
    val detectedPosture: DetectedPosture,
    val contextHeadline: String,
    val contextSubtitle: String,
    val routine: StretchRoutineTemplate,
    val currentStepIndex: Int = 0,
    val remainingSeconds: Int = 25,
    val currentStepTotalSeconds: Int = 25,
    val isTimerRunning: Boolean = false,
    val completedSteps: Set<Int> = emptySet(),
    val isSaving: Boolean = false
) {
    val currentExercise: StretchExerciseStep?
        get() = routine.exercises.getOrNull(currentStepIndex)

    val ringProgress: Float
        get() = if (currentStepTotalSeconds <= 0) {
            0f
        } else {
            (remainingSeconds.toFloat() / currentStepTotalSeconds.toFloat()).coerceIn(0f, 1f)
        }
}

class StretchSessionViewModel(
    private val container: AppContainer,
    initialZone: PostureZone,
    private val origin: StretchTriggerOrigin,
    private val detectedPosture: DetectedPosture
) : ViewModel() {

    private var countdownJob: Job? = null

    private val _uiState: MutableStateFlow<StretchSessionUiState>
    val uiState: StateFlow<StretchSessionUiState>

    init {
        val initialRoutine = container.stretchRepository.getRoutineByZone(initialZone)
        val firstStepSeconds = initialRoutine.exercises.firstOrNull()?.durationSeconds ?: 25
        val (headline, subtitle) = buildContextualCopy(origin, detectedPosture)

        _uiState = MutableStateFlow(
            StretchSessionUiState(
                selectedZone = initialZone,
                origin = origin,
                detectedPosture = detectedPosture,
                contextHeadline = headline,
                contextSubtitle = subtitle,
                routine = initialRoutine,
                currentStepIndex = 0,
                remainingSeconds = firstStepSeconds,
                currentStepTotalSeconds = firstStepSeconds,
                isTimerRunning = false
            )
        )
        uiState = _uiState.asStateFlow()
    }

    fun selectZone(zone: PostureZone) {
        pauseTimer()
        val newRoutine = container.stretchRepository.getRoutineByZone(zone)
        val firstDuration = newRoutine.exercises.firstOrNull()?.durationSeconds ?: 25
        _uiState.update {
            it.copy(
                selectedZone = zone,
                routine = newRoutine,
                currentStepIndex = 0,
                remainingSeconds = firstDuration,
                currentStepTotalSeconds = firstDuration,
                isTimerRunning = false,
                completedSteps = emptySet()
            )
        }
    }

    fun selectStep(index: Int) {
        val step = _uiState.value.routine.exercises.getOrNull(index) ?: return
        pauseTimer()
        _uiState.update {
            it.copy(
                currentStepIndex = index,
                remainingSeconds = step.durationSeconds,
                currentStepTotalSeconds = step.durationSeconds,
                isTimerRunning = false
            )
        }
    }

    fun toggleTimer() {
        if (_uiState.value.isTimerRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    fun resetCurrentStep() {
        pauseTimer()
        val duration = _uiState.value.currentExercise?.durationSeconds ?: 25
        _uiState.update {
            it.copy(
                remainingSeconds = duration,
                currentStepTotalSeconds = duration,
                isTimerRunning = false
            )
        }
    }

    fun nextStep() {
        val current = _uiState.value
        val nextIdx = current.currentStepIndex + 1
        if (nextIdx < current.routine.exercises.size) {
            val nextEx = current.routine.exercises[nextIdx]
            val wasRunning = current.isTimerRunning
            pauseTimer()
            _uiState.update {
                it.copy(
                    completedSteps = it.completedSteps + current.currentStepIndex,
                    currentStepIndex = nextIdx,
                    remainingSeconds = nextEx.durationSeconds,
                    currentStepTotalSeconds = nextEx.durationSeconds,
                    isTimerRunning = false
                )
            }
            if (wasRunning) {
                startTimer()
            }
        } else {
            pauseTimer()
            _uiState.update {
                it.copy(
                    completedSteps = it.completedSteps + current.currentStepIndex,
                    remainingSeconds = 0,
                    isTimerRunning = false
                )
            }
        }
    }

    private fun startTimer() {
        if (_uiState.value.remainingSeconds <= 0) {
            val duration = _uiState.value.currentExercise?.durationSeconds ?: 25
            _uiState.update { it.copy(remainingSeconds = duration, currentStepTotalSeconds = duration) }
        }
        _uiState.update { it.copy(isTimerRunning = true) }
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (isActive && _uiState.value.isTimerRunning) {
                delay(1000L)
                val current = _uiState.value
                if (!current.isTimerRunning) break
                val nextSec = current.remainingSeconds - 1
                if (nextSec > 0) {
                    _uiState.update { it.copy(remainingSeconds = nextSec) }
                } else {
                    val nextIndex = current.currentStepIndex + 1
                    if (nextIndex < current.routine.exercises.size) {
                        val nextExercise = current.routine.exercises[nextIndex]
                        _uiState.update {
                            it.copy(
                                completedSteps = it.completedSteps + current.currentStepIndex,
                                currentStepIndex = nextIndex,
                                remainingSeconds = nextExercise.durationSeconds,
                                currentStepTotalSeconds = nextExercise.durationSeconds
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                completedSteps = it.completedSteps + current.currentStepIndex,
                                remainingSeconds = 0,
                                isTimerRunning = false
                            )
                        }
                        break
                    }
                }
            }
        }
    }

    private fun pauseTimer() {
        countdownJob?.cancel()
        countdownJob = null
        _uiState.update { it.copy(isTimerRunning = false) }
    }

    fun completeBreak(onCompleted: () -> Unit) {
        if (_uiState.value.isSaving) return
        pauseTimer()
        _uiState.update { it.copy(isSaving = true) }
        val snapshot = _uiState.value
        viewModelScope.launch {
            container.stretchRepository.logCompletedStretch(
                zone = snapshot.selectedZone,
                routineTitle = snapshot.routine.title,
                durationSeconds = snapshot.routine.durationSeconds,
                triggerSource = snapshot.origin.dbValue
            )
            ScreenTimerService.notifyStretchDone(container.application)
            onCompleted()
        }
    }

    private fun buildContextualCopy(
        origin: StretchTriggerOrigin,
        posture: DetectedPosture
    ): Pair<String, String> {
        return when {
            origin == StretchTriggerOrigin.BUDS_ALERT ->
                "Alerta de Galaxy Buds — Estira el cuello" to
                    "Tus auriculares detectaron inclinación cervical prolongada. Realiza estos movimientos suaves."

            origin == StretchTriggerOrigin.TIMER && posture == DetectedPosture.HEAD_DOWN ->
                "Postura mirando abajo detectada" to
                    "Inclinaste la cabeza hacia la pantalla. Priorizamos ejercicios para liberar el cuello."

            origin == StretchTriggerOrigin.TIMER && posture == DetectedPosture.ARMS_RAISED ->
                "Teléfono sostenido al frente" to
                    "Descarga la tensión acumulada en hombros, antebrazos y muñecas."

            origin == StretchTriggerOrigin.TIMER ->
                "Llevas tiempo continuo sin moverte" to
                    "Levántate un momento, cambia de posición y descomprime la espalda."

            else ->
                "Tiempo de moverse o estirarse" to
                    "Sigue el temporizador espacial paso a paso respirando con calma."
        }
    }

    companion object {
        fun factory(
            container: AppContainer,
            initialZone: PostureZone,
            origin: StretchTriggerOrigin,
            detectedPosture: DetectedPosture
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StretchSessionViewModel(
                    container = container,
                    initialZone = initialZone,
                    origin = origin,
                    detectedPosture = detectedPosture
                ) as T
            }
        }
    }
}
