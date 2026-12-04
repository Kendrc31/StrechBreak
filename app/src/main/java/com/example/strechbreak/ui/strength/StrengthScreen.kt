package com.example.strechbreak.ui.strength

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.strechbreak.data.local.entity.StrengthWorkoutWithExercises
import com.example.strechbreak.data.repository.ExerciseDraft
import com.example.strechbreak.domain.model.MuscleGroup
import com.example.strechbreak.domain.model.MuscleRecoveryStatus
import com.example.strechbreak.domain.model.RecoveryStage
import com.example.strechbreak.ui.components.SpatialGlassCard
import com.example.strechbreak.ui.components.SpatialPrimaryButton
import com.example.strechbreak.ui.theme.SpatialCooldownRecent
import com.example.strechbreak.ui.theme.SpatialCooldownRecovering
import com.example.strechbreak.ui.theme.SpatialDivider
import com.example.strechbreak.ui.theme.SpatialLavender
import com.example.strechbreak.ui.theme.SpatialPearl
import com.example.strechbreak.ui.theme.SpatialSheetSurface
import com.example.strechbreak.ui.theme.SpatialStrength
import com.example.strechbreak.ui.theme.SpatialStrengthContainer
import com.example.strechbreak.ui.theme.SpatialStrengthDeep
import com.example.strechbreak.ui.theme.SpatialStrengthGlow
import com.example.strechbreak.ui.theme.SpatialSurfaceElevated
import com.example.strechbreak.ui.theme.SpatialTextMuted
import com.example.strechbreak.ui.theme.SpatialTextPrimary
import com.example.strechbreak.ui.theme.SpatialTextSecondary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrengthScreen(
    viewModel: StrengthViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Fuerza",
                        style = MaterialTheme.typography.headlineLarge,
                        color = SpatialTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Recuperación recomendada de 48 h por grupo muscular",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SpatialTextSecondary
                    )
                }
            }

            // 6 tarjetas musculares compactas en cuadrícula 2x3
            val rows = state.muscleStatuses.chunked(2)
            items(rows) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { status ->
                        SpatialMuscleStatusCard(
                            status = status,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.openLogSheet(status.muscleGroup) }
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Encabezado limpio y filtros espaciales del historial
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Historial",
                    style = MaterialTheme.typography.titleLarge,
                    color = SpatialTextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedFilterGroup == null,
                        onClick = { viewModel.setGroupFilter(null) },
                        label = { Text("Todos") },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SpatialStrengthContainer,
                            selectedLabelColor = SpatialStrengthGlow
                        )
                    )
                    MuscleGroup.entries.forEach { group ->
                        FilterChip(
                            selected = state.selectedFilterGroup == group,
                            onClick = { viewModel.setGroupFilter(group) },
                            label = { Text(group.displayName) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SpatialStrengthContainer,
                                selectedLabelColor = SpatialStrengthGlow
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.dateFilterMode == DateFilterMode.ALL,
                        onClick = { viewModel.setDateFilterMode(DateFilterMode.ALL) },
                        label = { Text("Todas") },
                        shape = CircleShape
                    )
                    FilterChip(
                        selected = state.dateFilterMode == DateFilterMode.TODAY,
                        onClick = { viewModel.setDateFilterMode(DateFilterMode.TODAY) },
                        label = { Text("Hoy") },
                        shape = CircleShape
                    )
                    FilterChip(
                        selected = state.dateFilterMode == DateFilterMode.LAST_7_DAYS,
                        onClick = { viewModel.setDateFilterMode(DateFilterMode.LAST_7_DAYS) },
                        label = { Text("Últimos 7 días") },
                        shape = CircleShape
                    )
                    val dateChipLabel = if (
                        state.dateFilterMode == DateFilterMode.SPECIFIC_DATE &&
                        state.specificFilterDate != null
                    ) {
                        val fmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("es"))
                        state.specificFilterDate!!.format(fmt)
                    } else {
                        "Fecha"
                    }
                    FilterChip(
                        selected = state.dateFilterMode == DateFilterMode.SPECIFIC_DATE,
                        onClick = { showDatePicker = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(dateChipLabel) },
                        shape = CircleShape
                    )
                }
            }

            if (state.filteredHistory.isEmpty()) {
                item {
                    SpatialGlassCard {
                        Text(
                            text = "No hay sesiones registradas para los filtros seleccionados.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SpatialTextSecondary
                        )
                    }
                }
            } else {
                items(
                    items = state.filteredHistory,
                    key = { it.workout.id }
                ) { workoutWithExercises ->
                    WorkoutHistoryCard(
                        item = workoutWithExercises,
                        onDelete = { viewModel.deleteWorkout(workoutWithExercises.workout.id) }
                    )
                }
            }
        }

        // Botón flotante espacial en Rojo Carmesí ubicado sobre la FloatingSpatialNavBar
        SpatialPrimaryButton(
            text = "Registrar sesión",
            icon = Icons.Rounded.Add,
            startColor = SpatialStrength,
            endColor = SpatialStrengthDeep,
            onClick = { viewModel.openLogSheet(MuscleGroup.LEGS) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 92.dp)
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            viewModel.setSpecificDateFromUtcMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aplicar", color = SpatialStrengthGlow)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar", color = SpatialTextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (state.isLogSheetOpen) {
        LogStrengthSessionSheet(
            initialGroup = state.initialSheetGroup,
            muscleStatuses = state.muscleStatuses,
            onDismiss = viewModel::closeLogSheet,
            onSubmit = { group, exercises, notes ->
                viewModel.requestSaveWorkout(group, exercises, notes)
            }
        )
    }

    // Diálogo amigable de confirmación cuando el músculo está en recuperación (< 48h)
    state.pendingCooldownConfirmation?.let { pending ->
        AlertDialog(
            onDismissRequest = viewModel::dismissCooldownWarning,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = SpatialCooldownRecovering
                )
            },
            title = {
                Text(
                    text = "${pending.muscleGroup.displayName} en recuperación",
                    style = MaterialTheme.typography.titleLarge,
                    color = SpatialTextPrimary
                )
            },
            text = {
                Text(
                    text = "Estado actual: ${pending.recoveryStatus.statusDetail}.\n\n" +
                        "Se recomienda descansar al menos 48 horas antes de volver a entrenar el mismo grupo muscular. ¿Deseas guardar la sesión de todos modos?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpatialTextSecondary
                )
            },
            confirmButton = {
                SpatialPrimaryButton(
                    text = "Guardar",
                    startColor = SpatialStrength,
                    endColor = SpatialStrengthDeep,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    onClick = viewModel::confirmCooldownSave
                )
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissCooldownWarning) {
                    Text("Cancelar", color = SpatialTextSecondary)
                }
            },
            containerColor = SpatialSheetSurface
        )
    }
}

/**
 * Tarjeta compacta de grupo muscular:
 * - Si está listo: vidrio neutro limpio, indicador sutil blanco perla/lavanda y barra muy discreta.
 * - Si está en cooldown: borde especular y resplandor en rojo carmesí o ámbar.
 */
@Composable
private fun SpatialMuscleStatusCard(
    status: MuscleRecoveryStatus,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isRecovering = status.isInRecovery
    val cooldownAccent = when (status.stage) {
        RecoveryStage.READY -> null
        RecoveryStage.COOLDOWN_RECENT -> SpatialCooldownRecent
        RecoveryStage.COOLDOWN_RECOVERING -> SpatialCooldownRecovering
    }

    SpatialGlassCard(
        modifier = modifier,
        accentGlowColor = cooldownAccent,
        emphasizeAccentBorder = isRecovering,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = status.muscleGroup.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = SpatialTextPrimary
            )

            if (isRecovering && cooldownAccent != null) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = status.statusHeadline,
                    tint = cooldownAccent,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                // Indicador luminoso sutil (blanco perla / lavanda suave) sin verde
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(SpatialLavender.copy(alpha = 0.85f))
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isRecovering) {
                "${status.remainingCooldownHours} h restantes"
            } else {
                "Disponible"
            },
            style = MaterialTheme.typography.labelMedium,
            color = cooldownAccent ?: SpatialPearl.copy(alpha = 0.80f)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Barra fina y discreta en estado disponible; luminosa en rojo/ámbar en recuperación
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(status.recoveryProgress.coerceIn(0.08f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        if (cooldownAccent != null) {
                            Brush.horizontalGradient(
                                colors = listOf(cooldownAccent, cooldownAccent.copy(alpha = 0.72f))
                            )
                        } else {
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    SpatialLavender.copy(alpha = 0.28f)
                                )
                            )
                        }
                    )
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = status.statusDetail,
            style = MaterialTheme.typography.labelSmall,
            color = SpatialTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WorkoutHistoryCard(
    item: StrengthWorkoutWithExercises,
    onDelete: () -> Unit
) {
    val formatter = remember {
        DateTimeFormatter.ofPattern("EEE dd MMM • HH:mm", Locale.forLanguageTag("es"))
    }
    val formattedDate = remember(item.workout.timestampMillis) {
        val esLocale = Locale.forLanguageTag("es")
        Instant.ofEpochMilli(item.workout.timestampMillis)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(esLocale) else it.toString() }
    }

    SpatialGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SpatialStrengthContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FitnessCenter,
                        contentDescription = null,
                        tint = SpatialStrengthGlow,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = item.workout.muscleGroup.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = SpatialTextPrimary
                    )
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = SpatialTextSecondary
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar sesión",
                    tint = SpatialTextSecondary
                )
            }
        }

        if (item.exercises.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = SpatialDivider)
            Spacer(modifier = Modifier.height(10.dp))

            item.exercises.forEach { ex ->
                val weightLabel = ex.weightKg?.let { "${formatWeight(it)} kg" } ?: "Peso corporal"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = ex.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SpatialPearl,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${ex.sets} × ${ex.reps} • $weightLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = SpatialStrengthGlow
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Sesión rápida sin desglose de ejercicios",
                style = MaterialTheme.typography.bodyMedium,
                color = SpatialTextSecondary
            )
        }

        if (item.workout.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.workout.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = SpatialTextSecondary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LogStrengthSessionSheet(
    initialGroup: MuscleGroup,
    muscleStatuses: List<MuscleRecoveryStatus>,
    onDismiss: () -> Unit,
    onSubmit: (MuscleGroup, List<ExerciseDraft>, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedGroup by remember(initialGroup) { mutableStateOf(initialGroup) }
    val exercises = remember { mutableStateListOf<ExerciseDraft>() }

    var exerciseName by remember { mutableStateOf("") }
    var setsText by remember { mutableStateOf("4") }
    var repsText by remember { mutableStateOf("10") }
    var weightText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var formHint by remember { mutableStateOf<String?>(null) }

    val selectedGroupStatus = muscleStatuses.firstOrNull { it.muscleGroup == selectedGroup }

    fun buildPendingDraftIfTyped(): ExerciseDraft? {
        val cleanName = exerciseName.trim()
        if (cleanName.isEmpty()) return null
        val sets = setsText.toIntOrNull()?.takeIf { it > 0 } ?: return null
        val reps = repsText.toIntOrNull()?.takeIf { it > 0 } ?: return null
        val weight = weightText.replace(',', '.').trim()
            .takeIf { it.isNotEmpty() }
            ?.toDoubleOrNull()
        return ExerciseDraft(
            name = cleanName,
            sets = sets,
            reps = reps,
            weightKg = weight
        )
    }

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
            Text(
                text = "Registrar Sesión",
                style = MaterialTheme.typography.headlineMedium,
                color = SpatialTextPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Grupo muscular",
                style = MaterialTheme.typography.titleSmall,
                color = SpatialStrengthGlow
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MuscleGroup.entries.forEach { group ->
                    FilterChip(
                        selected = selectedGroup == group,
                        onClick = { selectedGroup = group },
                        label = { Text(group.displayName) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SpatialStrengthContainer,
                            selectedLabelColor = SpatialStrengthGlow
                        )
                    )
                }
            }

            if (selectedGroupStatus?.isInRecovery == true) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SpatialCooldownRecovering.copy(alpha = 0.14f))
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = SpatialCooldownRecovering,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${selectedGroup.displayName} en recuperación: ${selectedGroupStatus.statusDetail}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SpatialCooldownRecovering
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Ejercicios realizados",
                style = MaterialTheme.typography.titleSmall,
                color = SpatialStrengthGlow
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selectedGroup.suggestedExercises.forEach { suggestion ->
                    AssistChip(
                        onClick = { exerciseName = suggestion },
                        label = { Text(suggestion) },
                        shape = CircleShape
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = exerciseName,
                onValueChange = {
                    exerciseName = it
                    formHint = null
                },
                label = { Text("Nombre del ejercicio") },
                placeholder = { Text("Ej. Sentadilla con barra") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = setsText,
                    onValueChange = { setsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Series") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Reps") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Peso kg (opc.)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.2f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    val draft = buildPendingDraftIfTyped()
                    if (draft == null) {
                        formHint = "Ingresa un nombre de ejercicio, series y repeticiones válidas."
                    } else {
                        exercises.add(draft)
                        exerciseName = ""
                        weightText = ""
                        formHint = null
                    }
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Añadir ejercicio a la sesión")
            }

            formHint?.let { msg ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpatialStrengthGlow
                )
            }

            if (exercises.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Ejercicios añadidos (${exercises.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = SpatialTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                exercises.forEachIndexed { index, ex ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SpatialSurfaceElevated)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ex.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpatialTextPrimary
                            )
                            val w = ex.weightKg?.let { "${formatWeight(it)} kg" } ?: "Peso corporal"
                            Text(
                                text = "${ex.sets} series × ${ex.reps} reps • $w",
                                style = MaterialTheme.typography.labelMedium,
                                color = SpatialStrengthGlow
                            )
                        }
                        IconButton(onClick = { exercises.removeAt(index) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Quitar",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notas opcionales") },
                placeholder = { Text("Ej. Buena técnica y control") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            SpatialPrimaryButton(
                text = "Guardar sesión de ${selectedGroup.displayName}",
                startColor = SpatialStrength,
                endColor = SpatialStrengthDeep,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val finalList = exercises.toMutableList()
                    buildPendingDraftIfTyped()?.let { typedDraft ->
                        finalList.add(typedDraft)
                    }
                    onSubmit(selectedGroup, finalList, notes)
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private fun formatWeight(weight: Double): String {
    return if (weight % 1.0 == 0.0) {
        weight.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", weight)
    }
}
