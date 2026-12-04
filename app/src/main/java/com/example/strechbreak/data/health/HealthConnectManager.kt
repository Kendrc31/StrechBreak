package com.example.strechbreak.data.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.strechbreak.domain.model.CardioDataSource
import com.example.strechbreak.domain.model.CardioSessionItem
import com.example.strechbreak.domain.model.CardioType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthSyncSnapshot(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val isConnected: Boolean = false,
    val hasAllPermissions: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncMillis: Long? = null,
    val todaySteps: Int = 0,
    val todayDistanceKm: Double = 0.0,
    val todayCaloriesKcal: Int = 0,
    val todaySessions: List<CardioSessionItem> = emptyList(),
    val last7DaysSessions: List<CardioSessionItem> = emptyList()
)

class HealthConnectManager(private val context: Context) {

    companion object {
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"

        val PERM_READ_STEPS = HealthPermission.getReadPermission(StepsRecord::class)
        val PERM_READ_EXERCISE = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        val PERM_READ_DISTANCE = HealthPermission.getReadPermission(DistanceRecord::class)
        val PERM_READ_CALORIES = HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
        val PERM_READ_HEART_RATE = HealthPermission.getReadPermission(HeartRateRecord::class)

        val REQUIRED_PERMISSIONS: Set<String> = setOf(
            PERM_READ_STEPS,
            PERM_READ_EXERCISE,
            PERM_READ_DISTANCE,
            PERM_READ_CALORIES,
            PERM_READ_HEART_RATE
        )
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()

    private val _snapshot = MutableStateFlow(
        HealthSyncSnapshot(availability = checkAvailability())
    )
    val snapshot: StateFlow<HealthSyncSnapshot> = _snapshot.asStateFlow()

    fun checkAvailability(): HealthConnectAvailability {
        val status = runCatching {
            HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)
        }.getOrDefault(HealthConnectClient.SDK_UNAVAILABLE)

        return when (status) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    fun openHealthConnectPlayStore() {
        val marketUri = Uri.parse(
            "market://details?id=$PROVIDER_PACKAGE_NAME&url=healthconnect%3A%2F%2Fonboarding"
        )
        val marketIntent = Intent(Intent.ACTION_VIEW, marketUri).apply {
            setPackage("com.android.vending")
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        runCatching {
            context.startActivity(marketIntent)
        }.onFailure {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$PROVIDER_PACKAGE_NAME")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun openHealthConnectSettings() {
        val settingsIntent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(settingsIntent)
        }.onFailure {
            openHealthConnectPlayStore()
        }
    }

    /**
     * Dispara una sincronización en segundo plano (ej. en ON_RESUME o al abrir la app).
     */
    fun triggerAutoSync() {
        scope.launch {
            refreshData()
        }
    }

    /**
     * Consulta disponibilidad, permisos y registros de hoy + últimos 7 días de forma segura.
     */
    suspend fun refreshData(zoneId: ZoneId = ZoneId.systemDefault()) = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val availability = checkAvailability()
            if (availability != HealthConnectAvailability.AVAILABLE) {
                _snapshot.update {
                    HealthSyncSnapshot(
                        availability = availability,
                        isConnected = false,
                        hasAllPermissions = false,
                        isSyncing = false
                    )
                }
                return@withLock
            }

            val client = runCatching { HealthConnectClient.getOrCreate(context) }
                .getOrNull() ?: return@withLock

            val granted = runCatching {
                client.permissionController.getGrantedPermissions()
            }.getOrDefault(emptySet())

            val hasAnyRelevant = granted.intersect(REQUIRED_PERMISSIONS).isNotEmpty()
            val hasAll = granted.containsAll(REQUIRED_PERMISSIONS)

            if (!hasAnyRelevant) {
                _snapshot.update {
                    HealthSyncSnapshot(
                        availability = availability,
                        isConnected = false,
                        hasAllPermissions = false,
                        isSyncing = false
                    )
                }
                return@withLock
            }

            _snapshot.update {
                it.copy(
                    availability = availability,
                    isConnected = true,
                    hasAllPermissions = hasAll,
                    isSyncing = true
                )
            }

            val now = Instant.now()
            val todayLocal = LocalDate.now(zoneId)
            val startOfToday = todayLocal.atStartOfDay(zoneId).toInstant()
            val startOfTomorrow = todayLocal.plusDays(1).atStartOfDay(zoneId).toInstant()
            val startOfLast7Days = todayLocal.minusDays(6).atStartOfDay(zoneId).toInstant()

            // Rango de día completo [00:00 hoy, 00:00 mañana) en zona local.
            // Samsung Health escribe los pasos diarios como un único registro 00:00–23:59;
            // si el rango terminara en now(), aggregate() prorratearía ese bloque según la hora
            // actual y devolvería solo una fracción de los pasos reales.
            val todayRange = TimeRangeFilter.between(startOfToday, startOfTomorrow)

            val todaySteps = if (PERM_READ_STEPS in granted) {
                readAggregatedSteps(client, todayRange)
            } else {
                0
            }

            val todayDistanceKm = if (PERM_READ_DISTANCE in granted) {
                readAggregatedDistanceKm(client, todayRange)
            } else {
                0.0
            }

            // Calorías totales (basal + actividad) de TotalCaloriesBurnedRecord.
            val todayCaloriesKcal = if (PERM_READ_CALORIES in granted) {
                readAggregatedCaloriesKcal(client, todayRange)
            } else {
                0
            }

            val sevenDaySessions = if (PERM_READ_EXERCISE in granted && now.isAfter(startOfLast7Days)) {
                readExerciseSessions(
                    client = client,
                    startInstant = startOfLast7Days,
                    endInstant = now,
                    grantedPermissions = granted
                )
            } else {
                emptyList()
            }

            val todayStartMillis = startOfToday.toEpochMilli()
            val todaySessions = sevenDaySessions.filter { it.timestampMillis >= todayStartMillis }

            _snapshot.update {
                HealthSyncSnapshot(
                    availability = availability,
                    isConnected = true,
                    hasAllPermissions = hasAll,
                    isSyncing = false,
                    lastSyncMillis = System.currentTimeMillis(),
                    todaySteps = todaySteps,
                    todayDistanceKm = todayDistanceKm,
                    todayCaloriesKcal = todayCaloriesKcal,
                    todaySessions = todaySessions,
                    last7DaysSessions = sevenDaySessions
                )
            }
        }
    }

    private suspend fun readAggregatedSteps(
        client: HealthConnectClient,
        start: Instant,
        end: Instant
    ): Int = readAggregatedSteps(client, TimeRangeFilter.between(start, end))

    private suspend fun readAggregatedSteps(
        client: HealthConnectClient,
        range: TimeRangeFilter
    ): Int {
        return runCatching {
            val result = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = range
                )
            )
            (result[StepsRecord.COUNT_TOTAL] ?: 0L).toInt().coerceAtLeast(0)
        }.getOrDefault(0)
    }

    private suspend fun readAggregatedDistanceKm(
        client: HealthConnectClient,
        start: Instant,
        end: Instant
    ): Double = readAggregatedDistanceKm(client, TimeRangeFilter.between(start, end))

    private suspend fun readAggregatedDistanceKm(
        client: HealthConnectClient,
        range: TimeRangeFilter
    ): Double {
        return runCatching {
            val result = client.aggregate(
                AggregateRequest(
                    metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                    timeRangeFilter = range
                )
            )
            (result[DistanceRecord.DISTANCE_TOTAL]?.inKilometers ?: 0.0).coerceAtLeast(0.0)
        }.getOrDefault(0.0)
    }

    private suspend fun readAggregatedCaloriesKcal(
        client: HealthConnectClient,
        start: Instant,
        end: Instant
    ): Int = readAggregatedCaloriesKcal(client, TimeRangeFilter.between(start, end))

    private suspend fun readAggregatedCaloriesKcal(
        client: HealthConnectClient,
        range: TimeRangeFilter
    ): Int {
        return runCatching {
            val result = client.aggregate(
                AggregateRequest(
                    metrics = setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL),
                    timeRangeFilter = range
                )
            )
            (result[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories ?: 0.0)
                .toInt()
                .coerceAtLeast(0)
        }.getOrDefault(0)
    }

    private suspend fun readExerciseSessions(
        client: HealthConnectClient,
        startInstant: Instant,
        endInstant: Instant,
        grantedPermissions: Set<String>
    ): List<CardioSessionItem> {
        val records = runCatching {
            client.readRecords(
                ReadRecordsRequest(
                    recordType = ExerciseSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                )
            ).records
        }.getOrDefault(emptyList())

        return records
            .sortedByDescending { it.startTime }
            .map { record ->
                val (mappedType, defaultLabel) = mapExerciseType(record.exerciseType)
                val cleanTitle = record.title?.trim()?.takeIf { it.isNotEmpty() } ?: defaultLabel
                val durationMins = Duration.between(record.startTime, record.endTime)
                    .toMinutes()
                    .toInt()
                    .coerceAtLeast(1)

                val sessionRangeValid = record.endTime.isAfter(record.startTime)

                val sessionDistanceKm = if (sessionRangeValid && PERM_READ_DISTANCE in grantedPermissions) {
                    readAggregatedDistanceKm(client, record.startTime, record.endTime)
                        .takeIf { it > 0.01 }
                } else {
                    null
                }

                val sessionAvgBpm = if (sessionRangeValid && PERM_READ_HEART_RATE in grantedPermissions) {
                    readSessionAvgHeartRate(client, record.startTime, record.endTime)
                } else {
                    null
                }

                val sessionCalories = if (sessionRangeValid && PERM_READ_CALORIES in grantedPermissions) {
                    readAggregatedCaloriesKcal(client, record.startTime, record.endTime)
                        .takeIf { it > 0 }
                } else {
                    null
                }

                val sessionSteps = if (sessionRangeValid && PERM_READ_STEPS in grantedPermissions) {
                    readAggregatedSteps(client, record.startTime, record.endTime)
                        .takeIf { it > 0 }
                } else {
                    null
                }

                CardioSessionItem(
                    uniqueKey = "hc_${record.metadata.id}_${record.startTime.toEpochMilli()}",
                    manualId = null,
                    type = mappedType,
                    title = cleanTitle,
                    durationMinutes = durationMins,
                    distanceKm = sessionDistanceKm,
                    steps = sessionSteps,
                    caloriesKcal = sessionCalories,
                    avgHeartRateBpm = sessionAvgBpm,
                    source = CardioDataSource.HEALTH_CONNECT,
                    timestampMillis = record.startTime.toEpochMilli()
                )
            }
    }

    private suspend fun readSessionAvgHeartRate(
        client: HealthConnectClient,
        start: Instant,
        end: Instant
    ): Int? {
        return runCatching {
            val result = client.aggregate(
                AggregateRequest(
                    metrics = setOf(HeartRateRecord.BPM_AVG),
                    timeRangeFilter = TimeRangeFilter.between(start, end)
                )
            )
            result[HeartRateRecord.BPM_AVG]?.toInt()?.takeIf { it > 0 }
        }.getOrNull()
    }

    private fun mapExerciseType(exerciseType: Int): Pair<CardioType, String> {
        return when (exerciseType) {
            ExerciseSessionRecord.EXERCISE_TYPE_WALKING ->
                CardioType.WALK to "Caminata"

            ExerciseSessionRecord.EXERCISE_TYPE_HIKING ->
                CardioType.WALK to "Senderismo"

            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL ->
                CardioType.RUN to "Carrera"

            ExerciseSessionRecord.EXERCISE_TYPE_BIKING ->
                CardioType.BIKE to "Bicicleta"

            ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY ->
                CardioType.BIKE to "Bicicleta fija"

            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER ->
                CardioType.OTHER to "Natación"

            ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL ->
                CardioType.OTHER to "Elíptica"

            ExerciseSessionRecord.EXERCISE_TYPE_YOGA ->
                CardioType.OTHER to "Yoga"

            ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING ->
                CardioType.OTHER to "Fuerza"

            else ->
                CardioType.OTHER to "Actividad física"
        }
    }
}
