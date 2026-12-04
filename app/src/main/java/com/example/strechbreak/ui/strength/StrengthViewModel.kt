package com.example.strechbreak.ui.strength

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.strechbreak.AppContainer
import com.example.strechbreak.data.local.entity.StrengthWorkoutWithExercises
import com.example.strechbreak.data.repository.ExerciseDraft
import com.example.strechbreak.domain.model.MuscleGroup
import com.example.strechbreak.domain.model.MuscleRecoveryStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

enum class DateFilterMode(val label: String) {
    ALL("Todas las fechas"),
    TODAY("Hoy"),
    LAST_7_DAYS("Últimos 7 días"),
    SPECIFIC_DATE("Fecha exacta")
}

data class PendingWorkoutSubmission(
    val muscleGroup: MuscleGroup,
    val recoveryStatus: MuscleRecoveryStatus,
    val exercises: List<ExerciseDraft>,
    val notes: String
)

data class StrengthUiState(
    val muscleStatuses: List<MuscleRecoveryStatus> = emptyList(),
    val filteredHistory: List<StrengthWorkoutWithExercises> = emptyList(),
    val selectedFilterGroup: MuscleGroup? = null,
    val dateFilterMode: DateFilterMode = DateFilterMode.ALL,
    val specificFilterDate: LocalDate? = null,
    val pendingCooldownConfirmation: PendingWorkoutSubmission? = null,
    val isLogSheetOpen: Boolean = false,
    val initialSheetGroup: MuscleGroup = MuscleGroup.LEGS
)

private data class FilterState(
    val group: MuscleGroup? = null,
    val dateMode: DateFilterMode = DateFilterMode.ALL,
    val specificDate: LocalDate? = null,
    val pendingSubmission: PendingWorkoutSubmission? = null,
    val isSheetOpen: Boolean = false,
    val sheetGroup: MuscleGroup = MuscleGroup.LEGS
)

class StrengthViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())

    val uiState: StateFlow<StrengthUiState> = combine(
        container.strengthRepository.allWorkoutsWithExercises,
        filterState
    ) { allWorkoutsWithExercises, filters ->
        val now = System.currentTimeMillis()
        val workoutsOnly = allWorkoutsWithExercises.map { it.workout }
        val statuses = container.calculateMuscleRecoveryUseCase.evaluateAll(workoutsOnly, now)

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        val filtered = allWorkoutsWithExercises.filter { item ->
            val matchesGroup = filters.group == null || item.workout.muscleGroup == filters.group
            val workoutDate = Instant.ofEpochMilli(item.workout.timestampMillis)
                .atZone(zone)
                .toLocalDate()

            val matchesDate = when (filters.dateMode) {
                DateFilterMode.ALL -> true
                DateFilterMode.TODAY -> workoutDate == today
                DateFilterMode.LAST_7_DAYS -> !workoutDate.isBefore(today.minusDays(6))
                DateFilterMode.SPECIFIC_DATE -> {
                    filters.specificDate == null || workoutDate == filters.specificDate
                }
            }
            matchesGroup && matchesDate
        }

        StrengthUiState(
            muscleStatuses = statuses,
            filteredHistory = filtered,
            selectedFilterGroup = filters.group,
            dateFilterMode = filters.dateMode,
            specificFilterDate = filters.specificDate,
            pendingCooldownConfirmation = filters.pendingSubmission,
            isLogSheetOpen = filters.isSheetOpen,
            initialSheetGroup = filters.sheetGroup
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = StrengthUiState()
    )

    fun openLogSheet(group: MuscleGroup = MuscleGroup.LEGS) {
        filterState.update {
            it.copy(isSheetOpen = true, sheetGroup = group)
        }
    }

    fun closeLogSheet() {
        filterState.update {
            it.copy(isSheetOpen = false)
        }
    }

    fun setGroupFilter(group: MuscleGroup?) {
        filterState.update { it.copy(group = group) }
    }

    fun setDateFilterMode(mode: DateFilterMode) {
        filterState.update {
            it.copy(
                dateMode = mode,
                specificDate = if (mode == DateFilterMode.SPECIFIC_DATE) it.specificDate else null
            )
        }
    }

    fun setSpecificDateFromUtcMillis(utcMillis: Long) {
        // Material3 DatePicker returns epoch millis in UTC midnight
        val selectedDate = Instant.ofEpochMilli(utcMillis)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
        filterState.update {
            it.copy(
                dateMode = DateFilterMode.SPECIFIC_DATE,
                specificDate = selectedDate
            )
        }
    }

    fun requestSaveWorkout(
        muscleGroup: MuscleGroup,
        exercises: List<ExerciseDraft>,
        notes: String
    ) {
        val currentStatus = uiState.value.muscleStatuses
            .firstOrNull { it.muscleGroup == muscleGroup }

        if (currentStatus != null && currentStatus.isInRecovery) {
            filterState.update {
                it.copy(
                    pendingSubmission = PendingWorkoutSubmission(
                        muscleGroup = muscleGroup,
                        recoveryStatus = currentStatus,
                        exercises = exercises,
                        notes = notes
                    )
                )
            }
        } else {
            persistWorkout(muscleGroup, exercises, notes)
        }
    }

    fun confirmCooldownSave() {
        val pending = filterState.value.pendingSubmission ?: return
        filterState.update { it.copy(pendingSubmission = null) }
        persistWorkout(pending.muscleGroup, pending.exercises, pending.notes)
    }

    fun dismissCooldownWarning() {
        filterState.update { it.copy(pendingSubmission = null) }
    }

    private fun persistWorkout(
        muscleGroup: MuscleGroup,
        exercises: List<ExerciseDraft>,
        notes: String
    ) {
        viewModelScope.launch {
            container.strengthRepository.recordWorkout(
                muscleGroup = muscleGroup,
                exercises = exercises,
                notes = notes
            )
            filterState.update { it.copy(isSheetOpen = false) }
        }
    }

    fun deleteWorkout(workoutId: Long) {
        viewModelScope.launch {
            container.strengthRepository.deleteWorkout(workoutId)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StrengthViewModel(container) as T
                }
            }
    }
}
