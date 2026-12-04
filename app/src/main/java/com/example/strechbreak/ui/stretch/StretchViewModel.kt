package com.example.strechbreak.ui.stretch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.strechbreak.AppContainer
import com.example.strechbreak.data.local.entity.StretchLogEntity
import com.example.strechbreak.data.preferences.MonitorPreferences
import com.example.strechbreak.data.repository.StretchRoutineTemplate
import com.example.strechbreak.domain.model.MonitorStatus
import com.example.strechbreak.service.ScreenTimerService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StretchUiState(
    val preferences: MonitorPreferences = MonitorPreferences(),
    val monitorStatus: MonitorStatus = MonitorStatus(),
    val routines: List<StretchRoutineTemplate> = emptyList(),
    val todayLogs: List<StretchLogEntity> = emptyList()
)

class StretchViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val catalog = container.stretchRepository.getRoutineCatalog()

    val uiState: StateFlow<StretchUiState> = combine(
        container.preferencesRepository.preferencesFlow,
        container.monitorStateHolder.status,
        container.stretchRepository.observeTodayLogs()
    ) { prefs, monitor, todayLogs ->
        StretchUiState(
            preferences = prefs,
            monitorStatus = monitor,
            routines = catalog,
            todayLogs = todayLogs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = StretchUiState(routines = catalog)
    )

    fun startMonitor() {
        ScreenTimerService.start(container.application)
    }

    fun stopMonitor() {
        ScreenTimerService.stop(container.application)
    }

    fun setScreenLimitSeconds(seconds: Int) {
        viewModelScope.launch {
            container.preferencesRepository.setScreenLimitSeconds(seconds)
            container.monitorStateHolder.updateLimitSeconds(seconds)
        }
    }

    fun setGracePeriodSeconds(seconds: Int) {
        viewModelScope.launch {
            container.preferencesRepository.setGracePeriodSeconds(seconds)
        }
    }

    fun setPauseOnMotion(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.setPauseOnMotion(enabled)
        }
    }

    fun setBudsNeckAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.setBudsNeckAlertsEnabled(enabled)
        }
    }

    fun setActiveHoursEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.setActiveHoursEnabled(enabled)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StretchViewModel(container) as T
                }
            }
    }
}
