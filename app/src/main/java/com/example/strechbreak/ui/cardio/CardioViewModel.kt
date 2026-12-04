package com.example.strechbreak.ui.cardio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.strechbreak.AppContainer
import com.example.strechbreak.data.health.HealthConnectManager
import com.example.strechbreak.data.health.HealthSyncSnapshot
import com.example.strechbreak.domain.model.CardioSessionItem
import com.example.strechbreak.domain.model.CardioType
import com.example.strechbreak.domain.usecase.DailyCardioSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CardioUiState(
    val todaySummary: DailyCardioSummary = DailyCardioSummary(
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
    val healthSnapshot: HealthSyncSnapshot = HealthSyncSnapshot(),
    val combinedActivities: List<CardioSessionItem> = emptyList(),
    val isAddDialogOpen: Boolean = false
)

class CardioViewModel(
    private val container: AppContainer
) : ViewModel() {

    val requiredHealthPermissions: Set<String> = HealthConnectManager.REQUIRED_PERMISSIONS

    private val isDialogOpenFlow = MutableStateFlow(false)

    val uiState: StateFlow<CardioUiState> = combine(
        container.cardioRepository.observeTodayActivities(),
        container.cardioRepository.allActivities,
        container.healthConnectManager.snapshot,
        isDialogOpenFlow
    ) { todayManual, allManual, healthSnap, isDialogOpen ->
        val summary = container.generateCardioSummaryUseCase.generate(
            manualTodayActivities = todayManual,
            healthSnapshot = healthSnap
        )

        val manualSessionItems = allManual.map { entity ->
            container.cardioRepository.mapEntityToSessionItem(entity)
        }

        val mergedList = (healthSnap.last7DaysSessions + manualSessionItems)
            .sortedByDescending { it.timestampMillis }

        CardioUiState(
            todaySummary = summary,
            healthSnapshot = healthSnap,
            combinedActivities = mergedList,
            isAddDialogOpen = isDialogOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CardioUiState()
    )

    fun refreshHealthConnect() {
        viewModelScope.launch {
            container.healthConnectManager.refreshData()
        }
    }

    fun openHealthConnectStore() {
        container.healthConnectManager.openHealthConnectPlayStore()
    }

    fun openHealthConnectSettings() {
        container.healthConnectManager.openHealthConnectSettings()
    }

    fun openAddDialog() {
        isDialogOpenFlow.value = true
    }

    fun closeAddDialog() {
        isDialogOpenFlow.value = false
    }

    fun addManualCardio(
        type: CardioType,
        durationMinutes: Int,
        distanceKm: Double?,
        customTitle: String?,
        steps: Int?
    ) {
        viewModelScope.launch {
            container.cardioRepository.addManualActivity(
                type = type,
                durationMinutes = durationMinutes,
                distanceKm = distanceKm,
                customTitle = customTitle,
                steps = steps
            )
            isDialogOpenFlow.value = false
        }
    }

    fun deleteManualActivity(manualId: Long) {
        viewModelScope.launch {
            container.cardioRepository.deleteActivity(manualId)
        }
    }

    fun formatDuration(minutes: Int): String {
        return container.generateCardioSummaryUseCase.formatDuration(minutes)
    }

    fun formatDistance(km: Double): String {
        return container.generateCardioSummaryUseCase.formatDistance(km)
    }

    fun formatSteps(steps: Int): String {
        return container.generateCardioSummaryUseCase.formatSteps(steps)
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CardioViewModel(container) as T
                }
            }
    }
}
