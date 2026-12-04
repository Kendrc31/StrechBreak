package com.example.strechbreak.ui.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.strechbreak.domain.model.MonitorActivityState
import com.example.strechbreak.domain.model.RecoveryStage
import com.example.strechbreak.service.NotificationHelper
import com.example.strechbreak.ui.components.SpatialGlassCard
import com.example.strechbreak.ui.components.SpatialMonitorStatusBadge
import com.example.strechbreak.ui.components.SpatialPrimaryButton
import com.example.strechbreak.ui.components.SpatialStatBar
import com.example.strechbreak.ui.theme.SpatialCardio
import com.example.strechbreak.ui.theme.SpatialCardioGlow
import com.example.strechbreak.ui.theme.SpatialCooldownRecent
import com.example.strechbreak.ui.theme.SpatialCooldownRecovering
import com.example.strechbreak.ui.theme.SpatialDivider
import com.example.strechbreak.ui.theme.SpatialLavender
import com.example.strechbreak.ui.theme.SpatialMobility
import com.example.strechbreak.ui.theme.SpatialMobilityGlow
import com.example.strechbreak.ui.theme.SpatialPearl
import com.example.strechbreak.ui.theme.SpatialStrength
import com.example.strechbreak.ui.theme.SpatialStrengthDeep
import com.example.strechbreak.ui.theme.SpatialStrengthGlow
import com.example.strechbreak.ui.theme.SpatialTextPrimary
import com.example.strechbreak.ui.theme.SpatialTextSecondary
import com.example.strechbreak.ui.theme.SpatialViolet
import com.example.strechbreak.ui.theme.SpatialVioletContainer
import com.example.strechbreak.ui.theme.SpatialVioletDeep
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToStrength: () -> Unit,
    onNavigateToCardio: () -> Unit,
    onNavigateToStretch: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasNotificationPerm by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var showNotifDeniedNotice by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = NotificationHelper.hasNotificationPermission(context)
                hasNotificationPerm = granted
                if (granted) showNotifDeniedNotice = false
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
            Text(
                text = "Estado Físico",
                style = MaterialTheme.typography.headlineLarge,
                color = SpatialTextPrimary
            )
        }

        // 1. Tarjeta Espacial con las 3 métricas principales (Fuerza, Cardio con corazón, Movilidad)
        item {
            SpatialGlassCard(accentGlowColor = SpatialViolet) {
                SpatialStatBar(
                    label = "Fuerza",
                    valueText = "${state.weeklyStrength.distinctGroupsTrained}/${state.weeklyStrength.totalGroups}",
                    subtitle = when (val sessions = state.weeklyStrength.totalSessionsThisWeek) {
                        0 -> "Sin sesiones en los últimos 7 días"
                        1 -> "1 sesión esta semana"
                        else -> "$sessions sesiones esta semana"
                    },
                    progress = state.weeklyStrength.hudProgress,
                    accentColor = SpatialStrength,
                    glowColor = SpatialStrengthGlow,
                    icon = Icons.Rounded.FitnessCenter
                )

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = SpatialDivider)
                Spacer(modifier = Modifier.height(18.dp))

                SpatialStatBar(
                    label = "Cardio",
                    valueText = state.cardioSummary.hudValueText,
                    subtitle = state.cardioSummary.hudSubtitle,
                    progress = state.cardioSummary.hudProgress,
                    accentColor = SpatialCardio,
                    glowColor = SpatialCardioGlow,
                    icon = Icons.Rounded.Favorite
                )

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = SpatialDivider)
                Spacer(modifier = Modifier.height(18.dp))

                SpatialStatBar(
                    label = "Movilidad",
                    valueText = "${state.completedStretchesToday}/${state.dailyStretchGoal}",
                    subtitle = when (val count = state.completedStretchesToday) {
                        0 -> "Ninguna pausa activa completada hoy"
                        1 -> "1 pausa activa hoy"
                        else -> "$count pausas activas hoy"
                    },
                    progress = state.mobilityProgress,
                    accentColor = SpatialMobility,
                    glowColor = SpatialMobilityGlow,
                    icon = Icons.Rounded.SelfImprovement
                )
            }
        }

        // 2. Bloque minimalista para el Monitor de Pantalla conectado a ScreenTimerService
        item {
            val monitor = state.monitorStatus
            val indicatorColor = when (monitor.activityState) {
                MonitorActivityState.COUNTING_STILL -> SpatialLavender
                MonitorActivityState.PAUSED_VEHICLE,
                MonitorActivityState.PAUSED_MOVING,
                MonitorActivityState.PAUSED_SCREEN_OFF,
                MonitorActivityState.PAUSED_OUTSIDE_HOURS -> SpatialCooldownRecovering
                MonitorActivityState.STOPPED -> SpatialTextSecondary
            }
            val pulseColor = if (monitor.activityState == MonitorActivityState.COUNTING_STILL) {
                SpatialViolet
            } else {
                SpatialCooldownRecovering
            }

            SpatialGlassCard(
                accentGlowColor = if (monitor.isRunning) SpatialViolet else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Monitor de Pantalla",
                        style = MaterialTheme.typography.titleMedium,
                        color = SpatialTextPrimary
                    )

                    SpatialMonitorStatusBadge(
                        label = monitor.activityState.label,
                        indicatorColor = indicatorColor,
                        isActivelyRunning = monitor.isRunning,
                        pulseColor = pulseColor
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = formatSecondsMmSs(monitor.elapsedSeconds),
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
                                text = "/ ${formatSecondsMmSs(monitor.limitSeconds)}",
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
                        onClick = {
                            if (monitor.isRunning) {
                                viewModel.stopMonitor()
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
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
                    )
                }

                if (showNotifDeniedNotice || (monitor.isRunning && !hasNotificationPerm)) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = SpatialDivider)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Notificaciones desactivadas: el contador avanza en la app, pero no recibirás alertas al cumplir el límite. Puedes habilitarlas en Ajustes si lo deseas.",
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
                            color = SpatialLavender
                        )
                    }
                }
            }
        }

        // 3. Actividad Diaria & Cardio (fusionado con Galaxy Fit / Health Connect)
        item {
            SpatialGlassCard(
                accentGlowColor = SpatialCardio,
                onClick = onNavigateToCardio
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = SpatialCardioGlow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Actividad Diaria & Cardio",
                            style = MaterialTheme.typography.titleMedium,
                            color = SpatialTextPrimary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.isHealthConnectSynced) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SpatialVioletContainer)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Watch,
                                    contentDescription = null,
                                    tint = SpatialLavender,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Galaxy Fit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SpatialLavender
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = SpatialTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (state.cardioSummary.phrases.isEmpty()) {
                    Text(
                        text = state.cardioSummary.emptyInviteMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SpatialTextSecondary
                    )
                } else {
                    state.cardioSummary.phrases.forEachIndexed { index, phrase ->
                        Text(
                            text = phrase,
                            style = if (index == 0) {
                                MaterialTheme.typography.bodyLarge
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            color = if (index == 0) SpatialPearl else SpatialCardioGlow,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 4. Disponibilidad Muscular
        item {
            val readyGroups = state.muscleStatuses.filter { !it.isInRecovery }
            val recoveringGroups = state.muscleStatuses.filter { it.isInRecovery }

            SpatialGlassCard(onClick = onNavigateToStrength) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.FitnessCenter,
                            contentDescription = null,
                            tint = SpatialStrengthGlow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Disponibilidad Muscular",
                            style = MaterialTheme.typography.titleMedium,
                            color = SpatialTextPrimary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = SpatialTextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Listos para entrenar (${readyGroups.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = SpatialTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (readyGroups.isEmpty()) {
                    Text(
                        text = "Todos los grupos musculares están en descanso.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SpatialTextSecondary
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        readyGroups.forEach { item ->
                            SpatialMuscleChip(
                                label = item.muscleGroup.displayName,
                                dotColor = SpatialLavender,
                                textColor = SpatialPearl,
                                backgroundColor = Color.White.copy(alpha = 0.06f),
                                borderColor = Color.White.copy(alpha = 0.14f)
                            )
                        }
                    }
                }

                if (recoveringGroups.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = SpatialDivider)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "En recuperación (${recoveringGroups.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = SpatialCooldownRecovering
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recoveringGroups.forEach { item ->
                            val accent = if (item.stage == RecoveryStage.COOLDOWN_RECENT) {
                                SpatialCooldownRecent
                            } else {
                                SpatialCooldownRecovering
                            }
                            SpatialMuscleChip(
                                label = "${item.muscleGroup.displayName} • ${item.remainingCooldownHours}h",
                                dotColor = accent,
                                textColor = accent,
                                backgroundColor = accent.copy(alpha = 0.12f),
                                borderColor = accent.copy(alpha = 0.34f)
                            )
                        }
                    }
                }
            }
        }

        // 5. Acceso rápido a Pausa Activa
        item {
            SpatialGlassCard(
                accentGlowColor = SpatialMobility,
                onClick = onNavigateToStretch
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelfImprovement,
                            contentDescription = null,
                            tint = SpatialMobilityGlow,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Pausa Activa",
                                style = MaterialTheme.typography.titleMedium,
                                color = SpatialTextPrimary
                            )
                            Text(
                                text = "Rutinas guiadas de cuello, espalda y brazos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpatialTextSecondary
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = SpatialTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SpatialMuscleChip(
    label: String,
    dotColor: Color,
    textColor: Color,
    backgroundColor: Color,
    borderColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(backgroundColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor
        )
    }
}

private fun formatSecondsMmSs(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
