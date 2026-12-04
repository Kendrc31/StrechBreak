package com.example.strechbreak.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stretch_break_preferences"
)

data class MonitorPreferences(
    val limitSeconds: Int = 1800,
    val gracePeriodSeconds: Int = 120,
    val pauseOnMotion: Boolean = true,
    val activeHoursEnabled: Boolean = false,
    val startHour: Int = 7,
    val endHour: Int = 22,
    val budsNeckAlertsEnabled: Boolean = true,
    val monitorEnabled: Boolean = false
) {
    val screenLimitSeconds: Int get() = limitSeconds
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LIMIT_SECONDS = intPreferencesKey("screen_limit_seconds")
        val GRACE_PERIOD_SECONDS = intPreferencesKey("grace_period_seconds")
        val PAUSE_ON_MOTION = booleanPreferencesKey("pause_on_motion")
        val ACTIVE_HOURS_ENABLED = booleanPreferencesKey("active_schedule_enabled")
        val START_HOUR = intPreferencesKey("schedule_start_hour")
        val END_HOUR = intPreferencesKey("schedule_end_hour")
        val BUDS_NECK_ALERTS = booleanPreferencesKey("buds_neck_alerts_enabled")
        val MONITOR_ENABLED = booleanPreferencesKey("monitor_enabled")
    }

    val preferencesFlow: Flow<MonitorPreferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            MonitorPreferences(
                limitSeconds = prefs[Keys.LIMIT_SECONDS] ?: 1800,
                gracePeriodSeconds = prefs[Keys.GRACE_PERIOD_SECONDS] ?: 120,
                pauseOnMotion = prefs[Keys.PAUSE_ON_MOTION] ?: true,
                activeHoursEnabled = prefs[Keys.ACTIVE_HOURS_ENABLED] ?: false,
                startHour = prefs[Keys.START_HOUR] ?: 7,
                endHour = prefs[Keys.END_HOUR] ?: 22,
                budsNeckAlertsEnabled = prefs[Keys.BUDS_NECK_ALERTS] ?: true,
                monitorEnabled = prefs[Keys.MONITOR_ENABLED] ?: false
            )
        }

    suspend fun setMonitorEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MONITOR_ENABLED] = enabled }
    }

    suspend fun setScreenLimitSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.LIMIT_SECONDS] = seconds }
    }

    suspend fun setGracePeriodSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.GRACE_PERIOD_SECONDS] = seconds }
    }

    suspend fun setPauseOnMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PAUSE_ON_MOTION] = enabled }
    }

    suspend fun setActiveHoursEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ACTIVE_HOURS_ENABLED] = enabled }
    }

    suspend fun setActiveHoursWindow(startHour: Int, endHour: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.START_HOUR] = startHour
            prefs[Keys.END_HOUR] = endHour
        }
    }

    suspend fun setBudsNeckAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BUDS_NECK_ALERTS] = enabled }
    }
}
