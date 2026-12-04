package com.example.strechbreak.domain.model

enum class CardioDataSource(val badgeLabel: String) {
    HEALTH_CONNECT("Galaxy Fit • Health Connect"),
    MANUAL("Manual")
}

data class CardioSessionItem(
    val uniqueKey: String,
    val manualId: Long? = null,
    val type: CardioType,
    val title: String,
    val durationMinutes: Int,
    val distanceKm: Double? = null,
    val steps: Int? = null,
    val caloriesKcal: Int? = null,
    val avgHeartRateBpm: Int? = null,
    val source: CardioDataSource,
    val timestampMillis: Long
) {
    val isManual: Boolean
        get() = source == CardioDataSource.MANUAL && manualId != null
}
