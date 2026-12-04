package com.example.strechbreak.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.strechbreak.AppContainer
import com.example.strechbreak.data.repository.StretchRepository
import com.example.strechbreak.domain.model.MonitorStatus
import com.example.strechbreak.domain.model.MuscleRecoveryStatus
import com.example.strechbreak.domain.model.WeeklyStrengthStats
import com.example.strechbreak.domain.usecase.DailyCardioSummary
import com.example.strechbreak.service.ScreenTimerService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val weeklyStrength: WeeklyStrengthStats = WeeklyStrengthStats(0, 6, 0, 0f),
    val muscleStatuses: List<MuscleRecoveryStatus> = emptyList(),
    val cardioSummary: DailyCardioSummary = DailyCardioSummary(
        phrases = emptyList(),
        headlinePhrase = "Conecta Health Connect o registra cardio manual",
        emptyInviteMessage = "Conecta Health Connect para leer tu Galaxy Fit o registra cardio manual.",
        hudValueText = "0 min",
        totalMinutes = 0,
        totalDistanceKm = 0.0,
        totalSteps = 0,
        totalCalories = 0,
        hudProgress = 0f
    ),
    val isHealthConnectSynced: Boolean = false,
    val completedStretchesToday: Int = 0,
    val dailyStretchGoal: Int = StretchRepository.DAILY_STRETCH_GOAL,
    val mobilityProgress: Float = 0f,
    val monitorStatus: MonitorStatus = MonitorStatus()
)

class HomeViewModel(
    private val container: AppContainer
) : ViewModel() {

    init {
        container.preferencesRepository.preferencesFlow
            .onEach { prefs ->
                container.monitorStateHolder.updateLimitSeconds(prefs.limitSeconds)
            }
            .launchIn(viewModelScope)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        container.strengthRepository.allWorkouts,
        container.cardioRepository.observeTodayActivities(),
        container.healthConnectManager.snapshot,
        container.stretchRepository.observeTodayLogs(),
        container.monitorStateHolder.status
    ) { workouts, todayManualCardio, healthSnapshot, todayStretches, monitor ->
        val now = System.currentTimeMillis()
        val muscleStatuses = container.calculateMuscleRecoveryUseCase.evaluateAll(workouts, now)
        val weeklyStrength = container.calculateMuscleRecoveryUseCase.calculateWeeklyStats(workouts, now)
        val cardioSummary = container.generateCardioSummaryUseCase.generate(
            manualTodayActivities = todayManualCardio,
            healthSnapshot = healthSnapshot
        )
        val stretchCount = todayStretches.size
        val goal = StretchRepository.DAILY_STRETCH_GOAL

        HomeUiState(
            weeklyStrength = weeklyStrength,
            muscleStatuses = muscleStatuses,
            cardioSummary = cardioSummary,
            isHealthConnectSynced = healthSnapshot.isConnected,
            completedStretchesToday = stretchCount,
            dailyStretchGoal = goal,
            mobilityProgress = (stretchCount.toFloat() / goal.toFloat()).coerceIn(0f, 1f),
            monitorStatus = monitor
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HomeUiState()
    )

    fun startMonitor() {
        ScreenTimerService.start(container.application)
    }

    fun stopMonitor() {
        ScreenTimerService.stop(container.application)
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(container) as T
                }
            }
    }
}
