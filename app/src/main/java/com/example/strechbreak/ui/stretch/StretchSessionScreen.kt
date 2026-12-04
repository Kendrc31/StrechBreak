package com.example.strechbreak.ui.stretch

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.strechbreak.domain.model.PostureZone
import com.example.strechbreak.ui.components.SpatialGlassCard
import com.example.strechbreak.ui.components.SpatialPrimaryButton
import com.example.strechbreak.ui.theme.SpatialLavender
import com.example.strechbreak.ui.theme.SpatialMobility
import com.example.strechbreak.ui.theme.SpatialMobilityContainer
import com.example.strechbreak.ui.theme.SpatialMobilityDeep
import com.example.strechbreak.ui.theme.SpatialMobilityGlow
import com.example.strechbreak.ui.theme.SpatialPearl
import com.example.strechbreak.ui.theme.SpatialTextMuted
import com.example.strechbreak.ui.theme.SpatialTextPrimary
import com.example.strechbreak.ui.theme.SpatialTextSecondary
import com.example.strechbreak.ui.theme.SpatialViolet
import com.example.strechbreak.ui.theme.SpatialVioletDeep
import java.util.Locale

@Composable
fun StretchSessionScreen(
    viewModel: StretchSessionViewModel,
    onClose: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val animatedRingProgress by animateFloatAsState(
        targetValue = state.ringProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "sessionRingProgress"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = statusTopPadding + 12.dp,
            bottom = navBottomPadding + 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Barra superior con etiqueta espacial y botón de cierre
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SpatialMobilityContainer)
                        .border(
                            width = 1.dp,
                            color = SpatialMobility.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SelfImprovement,
                        contentDescription = null,
                        tint = SpatialMobilityGlow,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pausa Guiada",
                        style = MaterialTheme.typography.labelMedium,
                        color = SpatialMobilityGlow
                    )
                }

                SpatialRoundIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Cerrar",
                    onClick = onClose
                )
            }
        }

        // Encabezado contextual inteligente
        item {
            Column {
                Text(
                    text = state.contextHeadline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = SpatialTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.contextSubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = SpatialTextSecondary
                )
            }
        }

        // Chips rápidos para cambiar de zona en cualquier momento
        item {
            val zoneLabels = listOf(
                PostureZone.NECK to "Cuello",
                PostureZone.BACK to "Espalda",
                PostureZone.ARMS to "Brazos",
                PostureZone.GENERAL to "Básica"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                zoneLabels.forEach { (zone, shortTitle) ->
                    val selected = state.selectedZone == zone
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectZone(zone) },
                        label = { Text(shortTitle) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SpatialMobilityContainer,
                            selectedLabelColor = SpatialMobilityGlow
                        )
                    )
                }
            }
        }

        // Temporizador circular espacial + ejercicio activo
        item {
            val currentEx = state.currentExercise
            val totalSteps = state.routine.exercises.size

            SpatialGlassCard(accentGlowColor = SpatialMobility) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.routine.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = SpatialMobilityGlow
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Box(
                        modifier = Modifier.size(196.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 10.dp.toPx()
                            val glowStrokePx = 18.dp.toPx()
                            val inset = glowStrokePx / 2f
                            val arcSize = Size(
                                width = size.width - inset * 2f,
                                height = size.height - inset * 2f
                            )

                            // Pista translúcida de vidrio
                            drawArc(
                                color = Color.White.copy(alpha = 0.08f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )

                            if (animatedRingProgress > 0f) {
                                val sweep = 360f * animatedRingProgress
                                // Halo luminoso azul espacial
                                drawArc(
                                    color = SpatialMobilityGlow.copy(alpha = 0.24f),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = glowStrokePx, cap = StrokeCap.Round)
                                )

                                // Arco principal en degradado azul -> lavanda
                                drawArc(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            SpatialMobility,
                                            SpatialMobilityGlow,
                                            SpatialLavender
                                        )
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatCountdownMmSs(state.remainingSeconds),
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 40.sp,
                                    letterSpacing = (-1).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = SpatialTextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Ejercicio ${state.currentStepIndex + 1} de $totalSteps",
                                style = MaterialTheme.typography.labelMedium,
                                color = SpatialTextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (currentEx != null) {
                        Text(
                            text = currentEx.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = SpatialTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentEx.instruction,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SpatialPearl.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Controles del temporizador: Reiniciar, Iniciar/Pausar (Violeta), Siguiente
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SpatialRoundIconButton(
                            icon = Icons.Rounded.Replay,
                            contentDescription = "Reiniciar ejercicio",
                            onClick = viewModel::resetCurrentStep
                        )

                        SpatialPrimaryButton(
                            text = if (state.isTimerRunning) "Pausar" else "Iniciar",
                            icon = if (state.isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            startColor = SpatialViolet,
                            endColor = SpatialVioletDeep,
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 13.dp),
                            onClick = viewModel::toggleTimer
                        )

                        SpatialRoundIconButton(
                            icon = Icons.Rounded.SkipNext,
                            contentDescription = "Siguiente ejercicio",
                            onClick = viewModel::nextStep
                        )
                    }
                }
            }
        }

        // Lista interactiva de los 3–4 ejercicios de la rutina
        item {
            Text(
                text = "Pasos de la rutina",
                style = MaterialTheme.typography.titleMedium,
                color = SpatialTextPrimary
            )
        }

        itemsIndexed(state.routine.exercises) { index, step ->
            val isActive = index == state.currentStepIndex
            val isCompleted = index in state.completedSteps

            SpatialGlassCard(
                accentGlowColor = if (isActive) SpatialMobility else null,
                emphasizeAccentBorder = isActive,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                onClick = { viewModel.selectStep(index) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isActive -> SpatialMobility
                                    isCompleted -> SpatialMobilityContainer
                                    else -> Color.White.copy(alpha = 0.08f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCompleted && !isActive) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = SpatialMobilityGlow,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isActive) Color.White else SpatialTextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isActive) SpatialTextPrimary else SpatialPearl
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = step.instruction,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isActive) SpatialTextSecondary else SpatialTextMuted
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = "${step.durationSeconds} s",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isActive) SpatialMobilityGlow else SpatialTextSecondary
                    )
                }
            }
        }

        // Botón final: Completar pausa (+Movilidad y reinicio de ScreenTimerService)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SpatialPrimaryButton(
                text = "Completar pausa",
                icon = Icons.Rounded.Check,
                startColor = SpatialMobility,
                endColor = SpatialMobilityDeep,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 15.dp),
                onClick = {
                    viewModel.completeBreak(onCompleted = onClose)
                }
            )
        }
    }
}

@Composable
private fun SpatialRoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.18f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = SpatialPearl,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun formatCountdownMmSs(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}
