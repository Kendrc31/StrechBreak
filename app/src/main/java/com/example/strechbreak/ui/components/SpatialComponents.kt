package com.example.strechbreak.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.strechbreak.ui.theme.SpatialBlack
import com.example.strechbreak.ui.theme.SpatialTextMuted
import com.example.strechbreak.ui.theme.SpatialTextPrimary
import com.example.strechbreak.ui.theme.SpatialTextSecondary
import com.example.strechbreak.ui.theme.SpatialViolet
import com.example.strechbreak.ui.theme.SpatialVioletDeep

/**
 * Fondo negro espacial profundo (#05070D) con degradado radial ambiental (alpha 0.17)
 * que se adapta suavemente al color de la pestaña activa.
 */
@Composable
fun SpatialAmbientBackground(
    ambientColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val animatedAmbient by animateColorAsState(
        targetValue = ambientColor,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "spatialAmbientColor"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SpatialBlack)
            .drawBehind {
                val primaryRadius = size.width * 0.95f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedAmbient.copy(alpha = 0.18f),
                            animatedAmbient.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.12f),
                        radius = primaryRadius.coerceAtLeast(1f)
                    ),
                    radius = primaryRadius.coerceAtLeast(1f),
                    center = Offset(size.width * 0.5f, size.height * 0.12f)
                )

                val secondaryRadius = size.width * 0.75f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedAmbient.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.88f),
                        radius = secondaryRadius.coerceAtLeast(1f)
                    ),
                    radius = secondaryRadius.coerceAtLeast(1f),
                    center = Offset(size.width * 0.85f, size.height * 0.88f)
                )
            },
        content = content
    )
}

/**
 * Encabezado unificado de pantallas de módulo: ícono dentro de un círculo translúcido
 * del color del módulo (alpha 0.18f, equivalente a los colores *Container) + título grande.
 *
 * @param accentColor color base del módulo (fondo del círculo).
 * @param iconTint tinte del ícono; por defecto usa [accentColor] (se suele pasar la variante *Glow).
 * @param subtitle texto opcional bajo el título.
 */
@Composable
fun SpatialScreenHeader(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    iconTint: Color = accentColor,
    subtitle: String? = null,
    subtitleColor: Color = SpatialTextSecondary
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0x2E / 255f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = SpatialTextPrimary
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = subtitleColor
                )
            }
        }
    }
}

/**
 * Tarjeta translúcida estilo visionOS con degradado vertical de vidrio (0.09f -> 0.03f)
 * y borde especular diagonal (0.26f arriba-izquierda -> 0.04f abajo-derecha).
 */
@Composable
fun SpatialGlassCard(
    modifier: Modifier = Modifier,
    accentGlowColor: Color? = null,
    emphasizeAccentBorder: Boolean = false,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.09f),
            Color.White.copy(alpha = 0.03f)
        )
    )

    val borderBrush = if (accentGlowColor != null) {
        Brush.linearGradient(
            colors = listOf(
                accentGlowColor.copy(alpha = if (emphasizeAccentBorder) 0.58f else 0.36f),
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.04f)
            ),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.04f)
            ),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = accentGlowColor ?: Color.White),
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(backgroundBrush)
            .then(
                if (accentGlowColor != null) {
                    Modifier.drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accentGlowColor.copy(
                                        alpha = if (emphasizeAccentBorder) 0.15f else 0.09f
                                    ),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.18f, 0f),
                                radius = (size.width * 0.85f).coerceAtLeast(1f)
                            )
                        )
                    }
                } else {
                    Modifier
                }
            )
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(clickModifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

data class SpatialNavItem(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val accentColor: Color
)

/**
 * Barra de navegación inferior en cápsula flotante (RoundedCornerShape(32.dp))
 * con efecto vidrio translúcido, borde especular y resplandor suave por módulo.
 */
@Composable
fun FloatingSpatialNavBar(
    items: List<SpatialNavItem>,
    selectedRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val capsuleShape = RoundedCornerShape(32.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .shadow(
                elevation = 20.dp,
                shape = capsuleShape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = Color.Black.copy(alpha = 0.65f)
            )
            .clip(capsuleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0E1A).copy(alpha = 0.90f),
                        Color(0xFF070A14).copy(alpha = 0.94f)
                    )
                )
            )
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.02f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.04f)
                    ),
                    start = Offset.Zero,
                    end = Offset.Infinite
                ),
                shape = capsuleShape
            )
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = selectedRoute == item.route
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) Color.White else SpatialTextMuted,
                    animationSpec = tween(240),
                    label = "navIconTint"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) item.accentColor else SpatialTextMuted,
                    animationSpec = tween(240),
                    label = "navLabelTint"
                )
                val itemShape = RoundedCornerShape(24.dp)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(itemShape)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .drawBehind {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    item.accentColor.copy(alpha = 0.34f),
                                                    item.accentColor.copy(alpha = 0.10f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(size.width / 2f, size.height / 2f),
                                                radius = (size.maxDimension * 0.65f).coerceAtLeast(1f)
                                            ),
                                            radius = (size.maxDimension * 0.65f).coerceAtLeast(1f)
                                        )
                                    }
                                    .background(item.accentColor.copy(alpha = 0.15f))
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                item.accentColor.copy(alpha = 0.45f),
                                                item.accentColor.copy(alpha = 0.08f)
                                            )
                                        ),
                                        shape = itemShape
                                    )
                            } else {
                                Modifier
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(item.route) }
                        )
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = labelColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Barra de progreso fina (8.dp, CircleShape) con pista translúcida y relleno en degradado
 * con brillo luminoso del pilar correspondiente.
 */
@Composable
fun SpatialStatBar(
    label: String,
    valueText: String,
    subtitle: String,
    progress: Float,
    accentColor: Color,
    glowColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    var hasAppeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        hasAppeared = true
    }

    val targetProgress = if (hasAppeared) progress.coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(
            durationMillis = 750,
            easing = FastOutSlowInEasing
        ),
        label = "spatialStatProgress"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(
                            width = 1.dp,
                            color = accentColor.copy(alpha = 0.30f),
                            shape = RoundedCornerShape(11.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = glowColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = SpatialTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SpatialTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = glowColor,
                maxLines = 1,
                softWrap = false
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            if (animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                        .fillMaxHeight()
                        .drawBehind {
                            drawRoundRect(
                                color = glowColor.copy(alpha = 0.38f),
                                topLeft = Offset(0f, -2.dp.toPx()),
                                size = Size(size.width, size.height + 4.dp.toPx()),
                                cornerRadius = CornerRadius(size.height, size.height)
                            )
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(accentColor, glowColor)
                            )
                        )
                )
            }
        }
    }
}

/**
 * Botón tipo cápsula (CircleShape) con degradado sutil y borde superior luminoso especular.
 */
@Composable
fun SpatialPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    startColor: Color = SpatialViolet,
    endColor: Color = SpatialVioletDeep,
    contentColor: Color = Color.White,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                ambientColor = startColor.copy(alpha = 0.45f),
                spotColor = startColor.copy(alpha = 0.45f)
            )
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(startColor, endColor)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.46f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                shape = CircleShape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
        }
    }
}

/**
 * Insignia de estado para el Monitor de Pantalla con punto luminoso pulsante
 * cuando el servicio está corriendo activamente.
 */
@Composable
fun SpatialMonitorStatusBadge(
    label: String,
    indicatorColor: Color,
    isActivelyRunning: Boolean,
    modifier: Modifier = Modifier,
    pulseColor: Color = indicatorColor
) {
    val animatedColor by animateColorAsState(
        targetValue = indicatorColor,
        animationSpec = tween(durationMillis = 300),
        label = "monitorBadgeTint"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(CircleShape)
            .background(
                if (isActivelyRunning) {
                    pulseColor.copy(alpha = 0.11f)
                } else {
                    Color.White.copy(alpha = 0.06f)
                }
            )
            .border(
                width = 1.dp,
                color = if (isActivelyRunning) {
                    pulseColor.copy(alpha = 0.30f)
                } else {
                    Color.White.copy(alpha = 0.10f)
                },
                shape = CircleShape
            )
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        if (isActivelyRunning) {
            val infiniteTransition = rememberInfiniteTransition(label = "monitorStatusPulse")
            val haloScale by infiniteTransition.animateFloat(
                initialValue = 1.0f,
                targetValue = 2.25f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "monitorHaloScale"
            )
            val haloAlpha by infiniteTransition.animateFloat(
                initialValue = 0.55f,
                targetValue = 0.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "monitorHaloAlpha"
            )
            val coreAlpha by infiniteTransition.animateFloat(
                initialValue = 0.74f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "monitorCoreAlpha"
            )

            Box(
                modifier = Modifier
                    .size(14.dp)
                    .drawBehind {
                        val baseRadius = 3.5.dp.toPx()
                        drawCircle(
                            color = pulseColor.copy(alpha = haloAlpha),
                            radius = baseRadius * haloScale
                        )
                        drawCircle(
                            color = animatedColor.copy(alpha = coreAlpha),
                            radius = baseRadius
                        )
                    }
            )
        } else {
            Box(
                modifier = Modifier.size(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(animatedColor)
                )
            }
        }

        Spacer(modifier = Modifier.width(5.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = animatedColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

