package com.example.strechbreak.ui.cardio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.strechbreak.data.health.HealthConnectAvailability
import com.example.strechbreak.data.health.HealthSyncSnapshot
import com.example.strechbreak.domain.model.CardioDataSource
import com.example.strechbreak.domain.model.CardioSessionItem
import com.example.strechbreak.domain.model.CardioType
import com.example.strechbreak.ui.components.SpatialGlassCard
import com.example.strechbreak.ui.components.SpatialPrimaryButton
import com.example.strechbreak.ui.components.SpatialScreenHeader
import com.example.strechbreak.ui.theme.SpatialCardio
import com.example.strechbreak.ui.theme.SpatialCardioContainer
import com.example.strechbreak.ui.theme.SpatialCardioDeep
import com.example.strechbreak.ui.theme.SpatialCardioGlow
import com.example.strechbreak.ui.theme.SpatialDivider
import com.example.strechbreak.ui.theme.SpatialLavender
import com.example.strechbreak.ui.theme.SpatialPearl
import com.example.strechbreak.ui.theme.SpatialSheetSurface
import com.example.strechbreak.ui.theme.SpatialStrengthGlow
import com.example.strechbreak.ui.theme.SpatialTextMuted
import com.example.strechbreak.ui.theme.SpatialTextPrimary
import com.example.strechbreak.ui.theme.SpatialTextSecondary
import com.example.strechbreak.ui.theme.SpatialViolet
import com.example.strechbreak.ui.theme.SpatialVioletContainer
import com.example.strechbreak.ui.theme.SpatialVioletDeep
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CardioScreen(
    viewModel: CardioViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showPermissionDeniedHint by remember { mutableStateOf(false) }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { grantedPermissions ->
        val grantedAny = grantedPermissions.intersect(viewModel.requiredHealthPermissions).isNotEmpty()
        showPermissionDeniedHint = !grantedAny
        viewModel.refreshHealthConnect()
    }

    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = statusTopPadding + 16.dp,
                bottom = navBottomPadding + 168.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SpatialScreenHeader(
                    title = "Cardio",
                    icon = Icons.Rounded.Favorite,
                    accentColor = SpatialCardio,
                    iconTint = SpatialCardioGlow
                )
            }

            // 1. Bloque destacado: Resumen Diario en Lenguaje Natural + 4 métricas clave
            item {
                SpatialGlassCard(accentGlowColor = SpatialCardio) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = SpatialCardioGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Resumen de Hoy",
                            style = MaterialTheme.typography.titleSmall,
                            color = SpatialCardioGlow
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (state.todaySummary.phrases.isEmpty()) {
                        Text(
                            text = state.todaySummary.emptyInviteMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = SpatialPearl
                        )
                    } else {
                        state.todaySummary.phrases.forEachIndexed { idx, phrase ->
                            Text(
                                text = phrase,
                                style = if (idx == 0) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.bodyLarge
                                },
                                color = if (idx == 0) {
                                    SpatialTextPrimary
                                } else {
                                    SpatialCardioGlow
                                },
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = SpatialDivider)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryMetricItem(
                            label = "Pasos",
                            value = viewModel.formatSteps(state.todaySummary.totalSteps)
                        )
                        SummaryMetricItem(
                            label = "Duración",
                            value = viewModel.formatDuration(state.todaySummary.totalMinutes)
                        )
                        SummaryMetricItem(
                            label = "Distancia",
                            value = "${viewModel.formatDistance(state.todaySummary.totalDistanceKm)} km"
                        )
                        SummaryMetricItem(
                            label = "Calorías",
                            value = "${state.todaySummary.totalCalories} kcal"
                        )
                    }
                }
            }

            // 2. Tarjeta interactiva Galaxy Fit • Health Connect
            item {
                HealthConnectStatusCard(
                    snapshot = state.healthSnapshot,
                    showDeniedHint = showPermissionDeniedHint && !state.healthSnapshot.isConnected,
                    onConnectClick = {
                        runCatching {
                            healthPermissionLauncher.launch(viewModel.requiredHealthPermissions)
                        }.onFailure {
                            showPermissionDeniedHint = true
                            viewModel.openHealthConnectSettings()
                        }
                    },
                    onOpenSettingsClick = viewModel::openHealthConnectSettings,
                    onRefreshClick = viewModel::refreshHealthConnect,
                    onUpdateStoreClick = viewModel::openHealthConnectStore
                )
            }

            // 3. Lista combinada de sesiones (Galaxy Fit últimos 7 días + Manuales)
            item {
                Text(
                    text = "Actividades Recientes",
                    style = MaterialTheme.typography.titleLarge,
                    color = SpatialTextPrimary
                )
            }

            if (state.combinedActivities.isEmpty()) {
                item {
                    SpatialGlassCard {
                        Text(
                            text = "Todavía no hay sesiones registradas en los últimos días.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SpatialTextSecondary
                        )
                    }
                }
            } else {
                items(
                    items = state.combinedActivities,
                    key = { it.uniqueKey }
                ) { session ->
                    CardioSessionCard(
                        session = session,
                        durationFormatted = viewModel.formatDuration(session.durationMinutes),
                        distanceFormatted = session.distanceKm?.let { "${viewModel.formatDistance(it)} km" },
                        stepsFormatted = session.steps?.let { "${viewModel.formatSteps(it)} pasos" },
                        onDeleteManual = session.manualId?.let { id ->
                            { viewModel.deleteManualActivity(id) }
                        }
                    )
                }
            }
        }

        // Botón flotante espacial en Rosado Magenta sobre la FloatingSpatialNavBar
        SpatialPrimaryButton(
            text = "Registrar cardio",
            icon = Icons.Rounded.Add,
            startColor = SpatialCardio,
            endColor = SpatialCardioDeep,
            onClick = viewModel::openAddDialog,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 92.dp)
        )
    }

    if (state.isAddDialogOpen) {
        AddManualCardioSheet(
            onDismiss = viewModel::closeAddDialog,
            onSave = { type, duration, distance, customTitle, steps ->
                viewModel.addManualCardio(
                    type = type,
                    durationMinutes = duration,
                    distanceKm = distance,
                    customTitle = customTitle,
                    steps = steps
                )
            }
        )
    }
}

@Composable
private fun HealthConnectStatusCard(
    snapshot: HealthSyncSnapshot,
    showDeniedHint: Boolean,
    onConnectClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onUpdateStoreClick: () -> Unit
) {
    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    }
    val formattedSyncTime = remember(snapshot.lastSyncMillis) {
        snapshot.lastSyncMillis?.let { millis ->
            Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .format(timeFormatter)
        }
    }

    SpatialGlassCard(
        accentGlowColor = if (snapshot.isConnected) SpatialViolet else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(SpatialVioletContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Watch,
                        contentDescription = null,
                        tint = SpatialLavender,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "Galaxy Fit • Health Connect",
                        style = MaterialTheme.typography.titleMedium,
                        color = SpatialPearl
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    when {
                        snapshot.availability == HealthConnectAvailability.AVAILABLE && snapshot.isConnected -> {
                            val syncStatus = when {
                                snapshot.isSyncing -> "Sincronizando actividad…"
                                formattedSyncTime != null ->
                                    "Sincronizado con Health Connect • $formattedSyncTime"
                                else -> "Sincronizado con Health Connect"
                            }
                            Text(
                                text = syncStatus,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpatialLavender
                            )
                        }

                        snapshot.availability == HealthConnectAvailability.AVAILABLE -> {
                            Text(
                                text = "Vincula tus permisos para leer pasos, ejercicios y pulso de Samsung Health.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpatialTextSecondary
                            )
                        }

                        snapshot.availability == HealthConnectAvailability.UPDATE_REQUIRED -> {
                            Text(
                                text = "Instala o actualiza Health Connect desde Google Play para sincronizar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpatialTextSecondary
                            )
                        }

                        else -> {
                            Text(
                                text = "Health Connect no disponible en este dispositivo • Modo manual activo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpatialTextSecondary
                            )
                        }
                    }
                }
            }

            if (snapshot.availability == HealthConnectAvailability.AVAILABLE && snapshot.isConnected) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.18f),
                            shape = CircleShape
                        )
                        .clickable(
                            enabled = !snapshot.isSyncing,
                            onClick = onRefreshClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refrescar Health Connect",
                        tint = SpatialLavender,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        when {
            snapshot.availability == HealthConnectAvailability.AVAILABLE && !snapshot.isConnected -> {
                if (showDeniedHint) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Permisos de Health Connect no concedidos. El registro manual sigue disponible; si deseas vincular tu Galaxy Fit más adelante, concédelos desde Health Connect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SpatialTextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                SpatialPrimaryButton(
                    text = "Conectar Health Connect",
                    startColor = SpatialViolet,
                    endColor = SpatialVioletDeep,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onConnectClick
                )
                if (showDeniedHint) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenSettingsClick,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Abrir ajustes de Health Connect",
                            color = SpatialLavender
                        )
                    }
                }
            }

            snapshot.availability == HealthConnectAvailability.AVAILABLE &&
                snapshot.isConnected &&
                !snapshot.hasAllPermissions -> {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onConnectClick,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Conceder permisos de métricas restantes",
                        color = SpatialLavender
                    )
                }
            }

            snapshot.availability == HealthConnectAvailability.UPDATE_REQUIRED -> {
                Spacer(modifier = Modifier.height(14.dp))
                SpatialPrimaryButton(
                    text = "Actualizar Health Connect",
                    startColor = SpatialViolet,
                    endColor = SpatialVioletDeep,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onUpdateStoreClick
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricItem(
    label: String,
    value: String
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SpatialTextSecondary
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = SpatialPearl
        )
    }
}

@Composable
private fun CardioSessionCard(
    session: CardioSessionItem,
    durationFormatted: String,
    distanceFormatted: String?,
    stepsFormatted: String?,
    onDeleteManual: (() -> Unit)?
) {
    val formatter = remember {
        DateTimeFormatter.ofPattern("EEE dd MMM • HH:mm", Locale.forLanguageTag("es"))
    }
    val formattedDate = remember(session.timestampMillis) {
        val esLocale = Locale.forLanguageTag("es")
        Instant.ofEpochMilli(session.timestampMillis)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(esLocale) else it.toString() }
    }

    val icon: ImageVector = when (session.type) {
        CardioType.WALK -> Icons.AutoMirrored.Rounded.DirectionsWalk
        CardioType.RUN -> Icons.AutoMirrored.Rounded.DirectionsRun
        CardioType.BIKE -> Icons.AutoMirrored.Rounded.DirectionsBike
        CardioType.OTHER -> Icons.Rounded.Favorite
    }

    val isSynced = session.source == CardioDataSource.HEALTH_CONNECT

    SpatialGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(SpatialCardioContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = session.title,
                        tint = SpatialCardioGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = SpatialTextPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (isSynced) {
                                        SpatialVioletContainer
                                    } else {
                                        Color.White.copy(alpha = 0.08f)
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isSynced) "Galaxy Fit" else "Manual",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSynced) SpatialLavender else SpatialTextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = SpatialTextSecondary
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    val metrics = buildList {
                        add(durationFormatted)
                        distanceFormatted?.let { add(it) }
                        session.avgHeartRateBpm?.let { add("♥ $it bpm") }
                        stepsFormatted?.let { add(it) }
                        session.caloriesKcal?.let { add("$it kcal") }
                    }.joinToString(" • ")

                    Text(
                        text = metrics,
                        style = MaterialTheme.typography.labelMedium,
                        color = SpatialCardioGlow
                    )
                }
            }

            if (onDeleteManual != null) {
                IconButton(onClick = onDeleteManual) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar actividad manual",
                        tint = SpatialTextSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddManualCardioSheet(
    onDismiss: () -> Unit,
    onSave: (
        type: CardioType,
        durationMinutes: Int,
        distanceKm: Double?,
        customTitle: String?,
        steps: Int?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by remember { mutableStateOf(CardioType.WALK) }
    var customTitle by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("30") }
    var distanceText by remember { mutableStateOf("") }
    var stepsText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SpatialSheetSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = SpatialCardioGlow,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Registrar Cardio Manual",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SpatialTextPrimary
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Tipo de actividad",
                style = MaterialTheme.typography.titleSmall,
                color = SpatialCardioGlow
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardioType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type.displayName) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SpatialCardioContainer,
                            selectedLabelColor = SpatialCardioGlow
                        )
                    )
                }
            }

            if (selectedType == CardioType.OTHER) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = { Text("Nombre del ejercicio (opcional)") },
                    placeholder = { Text("Ej. Natación, Elíptica, Cuerda") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Duración rápida",
                style = MaterialTheme.typography.titleSmall,
                color = SpatialCardioGlow
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 45, 60, 75, 90).forEach { mins ->
                    val label = if (mins >= 60) {
                        val h = mins / 60
                        val m = mins % 60
                        if (m > 0) "${h}h ${m}m" else "${h}h"
                    } else {
                        "$mins min"
                    }
                    AssistChip(
                        onClick = { durationText = mins.toString() },
                        label = { Text(label) },
                        shape = CircleShape
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = durationText,
                    onValueChange = {
                        durationText = it.filter { ch -> ch.isDigit() }
                        errorMessage = null
                    },
                    label = { Text("Duración (min)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = distanceText,
                    onValueChange = {
                        distanceText = it
                        errorMessage = null
                    },
                    label = { Text("Distancia km (opc.)") },
                    placeholder = { Text("Ej. 3.2") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = stepsText,
                onValueChange = { stepsText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Pasos estimados (opcional)") },
                placeholder = { Text("Ej. 7450") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            errorMessage?.let { msg ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpatialStrengthGlow
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            SpatialPrimaryButton(
                text = "Guardar actividad",
                startColor = SpatialCardio,
                endColor = SpatialCardioDeep,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val mins = durationText.toIntOrNull()
                    if (mins == null || mins <= 0) {
                        errorMessage = "Ingresa una duración en minutos mayor a 0."
                    } else {
                        val distance = distanceText.replace(',', '.').trim()
                            .takeIf { it.isNotEmpty() }
                            ?.toDoubleOrNull()
                        val steps = stepsText.trim()
                            .takeIf { it.isNotEmpty() }
                            ?.toIntOrNull()
                        onSave(selectedType, mins, distance, customTitle, steps)
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
