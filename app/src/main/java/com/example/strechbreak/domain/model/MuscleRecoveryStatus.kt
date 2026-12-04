package com.example.strechbreak.domain.model

enum class RecoveryStage {
    READY,
    COOLDOWN_RECENT,     // < 24h (Rojo)
    COOLDOWN_RECOVERING  // 24h..47h (Naranja)
}

data class MuscleRecoveryStatus(
    val muscleGroup: MuscleGroup,
    val lastTrainedMillis: Long?,
    val hoursSinceLastTrained: Long?,
    val remainingCooldownHours: Long,
    val stage: RecoveryStage,
    val statusHeadline: String,
    val statusDetail: String,
    val recoveryProgress: Float
) {
    val isInRecovery: Boolean
        get() = stage != RecoveryStage.READY
}

data class WeeklyStrengthStats(
    val distinctGroupsTrained: Int,
    val totalGroups: Int,
    val totalSessionsThisWeek: Int,
    val hudProgress: Float
)
