package com.example.strechbreak.ui.stretch

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.strechbreak.data.repository.StretchRoutineTemplate
import com.example.strechbreak.domain.model.DetectedPosture
import com.example.strechbreak.domain.model.MonitorActivityState
import com.example.strechbreak.domain.model.PostureZone
import com.example.strechbreak.domain.model.StretchTriggerOrigin
import com.example.strechbreak.service.NotificationHelper
import com.example.strechbreak.ui.components.SpatialGlassCard
import com.example.strechbreak.ui.components.SpatialMonitorStatusBadge
import com.example.strechbreak.ui.components.SpatialPrimaryButton
import com.example.strechbreak.ui.components.SpatialScreenHeader
import com.example.strechbreak.ui.theme.SpatialCooldownRecovering
import com.example.strechbreak.ui.theme.SpatialDivider
import com.example.strechbreak.ui.theme.SpatialLavender
import com.example.strechbreak.ui.theme.SpatialMobility
import com.example.strechbreak.ui.theme.SpatialMobilityContainer
import com.example.strechbreak.ui.theme.SpatialMobilityDeep
import com.example.strechbreak.ui.theme.SpatialMobilityGlow
import com.example.strechbreak.ui.theme.SpatialPearl
import com.example.strechbreak.ui.theme.SpatialStrength
import com.example.strechbreak.ui.theme.SpatialStrengthDeep
import com.example.strechbreak.ui.theme.SpatialTextPrimary
import com.example.strechbreak.ui.theme.SpatialTextSecondary
import com.example.strechbreak.ui.theme.SpatialViolet
import com.example.strechbreak.ui.theme.SpatialVioletContainer
import com.example.strechbreak.ui.theme.SpatialVioletDeep
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StretchScreen(
    viewModel: StretchViewModel,
    onStartGuidedSession: (PostureZone, StretchTriggerOrigin, DetectedPosture) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = state.preferences
    val monitor = state.monitorStatus

    var isBudsListenerGranted by remember {
        mutableStateOf(NotificationHelper.isNotificationListenerEnabled(context))
    }
    var hasNotificationPerm by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var hasActivityPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showNotifDeniedNotice by remember { mutableStateOf(false) }
    var showActivityDeniedNotice by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isBudsListenerGranted = NotificationHelper.isNotificationListenerEnabled(context)
                val notifGranted = NotificationHelper.hasNotificationPermission(context)
                hasNotificationPerm = notifGranted
                if (notifGranted) showNotifDeniedNotice = false

                val actGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
                hasActivityPerm = actGranted
                if (actGranted) showActivityDeniedNotice = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPerm = granted
        showNotifDeniedNotice = !granted
        viewModel.startMonitor()
    }

    val activityRecognitionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasActivityPerm = granted
        if (granted) {
            showActivityDeniedNotice = false
            viewModel.setPauseOnMotion(true)
        } else {
            showActivityDeniedNotice = true
            viewModel.setPauseOnMotion(false)
        }
    }

    fun handleStartOrStop() {
        if (monitor.isRunning) {
            viewModel.stopMonitor()
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationHelper.hasNotificationPermission(context)
            ) {
                runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }.onFailure {
                    showNotifDeniedNotice = true
                    viewModel.startMonitor()
                }
            } else {
                viewModel.startMonitor()
            }
        }
    }

    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = statusTopPadding + 16.dp,
            bottom = navBottomPadding + 118.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SpatialScreenHeader(
                title = "Pausa Activa",
                icon = Icons.Rounded.SelfImprovement,
                accentColor = SpatialMobility,
                iconTint = SpatialMobilityGlow,
                subtitle = "Pausas completadas hoy: ${state.todayLogs.size}",
                subtitleColor = SpatialMobilityGlow
            )
        }

        // 1. Tarjeta espacial de control en vivo del Monitor
        item {
            val statusTint = when (monitor.activityState) {
                MonitorActivityState.COUNTING_STILL -> SpatialMobilityGlow
                MonitorActivityState.PAUSED_VEHICLE,
                MonitorActivityState.PAUSED_MOVING,
                MonitorActivityState.PAUSED_SCREEN_OFF,
                MonitorActivityState.PAUSED_OUTSIDE_HOURS -> SpatialCooldownRecovering
                MonitorActivityState.STOPPED -> SpatialTextSecondary
            }
            val pulseTint = if (monitor.activityState == MonitorActivityState.COUNTING_STILL) {
                SpatialMobility
            } else {
                SpatialCooldownRecovering
            }

            SpatialGlassCard(
                accentGlowColor = if (monitor.isRunning) SpatialMobility else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Monitor en Segundo Plano",
                        style = MaterialTheme.typography.titleMedium,
                        color = SpatialTextPrimary
                    )

                    SpatialMonitorStatusBadge(
                        label = monitor.activityState.label,
                        indicatorColor = statusTint,
                        isActivelyRunning = monitor.isRunning,
                        pulseColor = pulseTint
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = formatMmSs(monitor.elapsedSeconds),
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 36.sp,
                                    letterSpacing = (-0.5).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = SpatialTextPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "/ ${formatMmSs(prefs.limitSeconds)}",
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = SpatialTextSecondary,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = monitor.dominantPosture.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SpatialTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    SpatialPrimaryButton(
                        text = if (monitor.isRunning) "Detener" else "Iniciar",
                        icon = if (monitor.isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        startColor = if (monitor.isRunning) SpatialStrength else SpatialViolet,
                        endColor = if (monitor.isRunning) SpatialStrengthDeep else SpatialVioletDeep,
                        onClick = ::handleStartOrStop
                    )
                }

                if (showNotifDeniedNotice || (monitor.isRunning && !hasNotificationPerm)) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = SpatialDivider)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Permiso de notificaciones denegado: el contador funciona en la app, pero para recibir avisos al cumplir tu tiempo límite activa las notificaciones en Ajustes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SpatialTextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { NotificationHelper.openAppNotificationSettings(context) },
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Habilitar notificaciones en Ajustes",
                            style = MaterialTheme.typography.labelMedium,
                            color = SpatialMobilityGlow
                        )
                    }
                }
            }
        }

        // 2. Tarjeta de Configuración del Monitor
        item {
            SpatialGlassCard(accentGlowColor = SpatialMobility) {
                Text(
                    text = "Configuración",
                    style = MaterialTheme.typography.titleMedium,
                    color = SpatialTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Tiempo límite continuo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpatialTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))

                val limitOptions = listOf(
                    15 to "15s Prueba",
                    1800 to "30 min",
                    2700 to "45 min",
                    3600 to "60 min"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    limitOptions.forEach { (seconds, label) ->
                        FilterChip(
                            selected = prefs.limitSeconds == seconds,
                            onClick = { viewModel.setScreenLimitSeconds(seconds) },
                            label = { Text(label) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SpatialMobilityContainer,
                                selectedLabelColor = SpatialMobilityGlow
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Gracia con pantalla apagada para reiniciar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpatialTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))

                val graceOptions = listOf(
                    60 to "1 min",
                    120 to "2 min",
                    300 to "5 min"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    graceOptions.forEach { (seconds, label) ->
                        FilterChip(
                            selected = prefs.gracePeriodSeconds == seconds,
                            onClick = { viewModel.setGracePeriodSeconds(seconds) },
                            label = { Text(label) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SpatialMobilityContainer,
                                selectedLabelColor = SpatialMobilityGlow
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = SpatialDivider)
                Spacer(modifier = Modifier.height(14.dp))

                SettingToggleRow(
                    title = "Pausar en vehículo o movimiento",
                    subtitle = if (prefs.pauseOnMotion && !hasActivityPerm) {
                        "Toca para conceder permiso de actividad física"
                    } else {
                        "Pausa el conteo automáticamente al caminar o ir en vehículo"
                    },
                    checked = prefs.pauseOnMotion && hasActivityPerm,
                    onCheckedChange = { enabled ->
                        if (enabled && !hasActivityPerm) {
                            runCatching {
                                activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                            }.onFailure {
                                showActivityDeniedNotice = true
                            }
                        } else {
                            showActivityDeniedNotice = false
                            viewModel.setPauseOnMotion(enabled)
                        }
                    }
                )

                if (showActivityDeniedNotice) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Permiso de actividad física denegado. La app sigue funcionando normalmente; si deseas pausar el conteo al caminar o ir en vehículo, actívalo en Ajustes > Permisos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SpatialTextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { NotificationHelper.openAppDetailsSettings(context) },
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Abrir permisos de la app",
                            style = MaterialTheme.typography.labelMedium,
                            color = SpatialMobilityGlow
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val scheduleStr = String.format(
                    Locale.US,
                    "%02d:00 – %02d:00",
                    prefs.startHour,
                    prefs.endHour
                )
                SettingToggleRow(
                    title = "Horario activo ($scheduleStr)",
                    subtitle = "Pausa las alertas automáticamente fuera del horario diurno",
                    checked = prefs.activeHoursEnabled,
                    onCheckedChange = viewModel::setActiveHoursEnabled
                )
            }
        }

        // 3. Tarjeta de estado para Alertas de cuello Galaxy Buds 4
        item {
            SpatialGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(SpatialVioletContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headset,
                            contentDescription = null,
                            tint = SpatialLavender,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Alertas de cuello Galaxy Buds",
                            style = MaterialTheme.typography.titleMedium,
                            color = SpatialPearl
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isBudsListenerGranted) {
                                "Acceso a notificaciones activo • Listo para detectar alertas"
                            } else {
                                "100 % opcional • Activa el acceso a notificaciones si deseas vincular tus Buds"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isBudsListenerGranted) SpatialLavender else SpatialTextSecondary
                        )
                    }
                    Switch(
                        checked = prefs.budsNeckAlertsEnabled,
                        onCheckedChange = viewModel::setBudsNeckAlertsEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SpatialViolet
                        )
                    )
                }

                if (prefs.budsNeckAlertsEnabled && !isBudsListenerGranted) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "En Android 13–15, habilita StrechBreak en Acceso a notificaciones. Si el interruptor del sistema aparece bloqueado, permite antes «Ajustes restringidos» en Información de la aplicación.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SpatialTextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { NotificationHelper.openNotificationListenerSettings(context) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isBudsListenerGranted) {
                            "Revisar acceso a notificaciones (Activo)"
                        } else {
                            "Activar acceso a notificaciones"
                        },
                        color = SpatialLavender
                    )
                }
            }
        }

        // 4. Catálogo pre-cargado de rutinas rápidas (1–3 min) en 4 categorías
        item {
            Text(
                text = "Rutinas Guiadas",
                style = MaterialTheme.typography.titleLarge,
                color = SpatialTextPrimary
            )
        }

        items(
            items = state.routines,
            key = { it.id }
        ) { routine ->
            RoutineCatalogCard(
                routine = routine,
                onStartSession = {
                    onStartGuidedSession(
                        routine.zone,
                        StretchTriggerOrigin.MANUAL,
                        DetectedPosture.NEUTRAL
                    )
                }
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = SpatialTextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SpatialTextSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SpatialMobility
            )
        )
    }
}

@Composable
private fun RoutineCatalogCard(
    routine: StretchRoutineTemplate,
    onStartSession: () -> Unit
) {
    val minutes = routine.durationSeconds / 60
    val remSec = routine.durationSeconds % 60
    val durationLabel = if (remSec == 0) {
        "$minutes min"
    } else if (minutes > 0) {
        "$minutes min $remSec s"
    } else {
        "$remSec s"
    }

    SpatialGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SpatialMobilityContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SelfImprovement,
                        contentDescription = null,
                        tint = SpatialMobilityGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = routine.zone.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = SpatialMobilityGlow
                    )
                    Text(
                        text = routine.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = SpatialTextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = durationLabel,
                style = MaterialTheme.typography.labelMedium,
                color = SpatialMobilityGlow
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        routine.exercises.forEach { ex ->
            Text(
                text = "• ${ex.title} (${ex.durationSeconds} s)",
                style = MaterialTheme.typography.bodyMedium,
                color = SpatialPearl.copy(alpha = 0.85f),
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        SpatialPrimaryButton(
            text = "Iniciar rutina guiada",
            icon = Icons.Rounded.PlayArrow,
            startColor = SpatialMobility,
            endColor = SpatialMobilityDeep,
            modifier = Modifier.fillMaxWidth(),
            onClick = onStartSession
        )
    }
}

private fun formatMmSs(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}
