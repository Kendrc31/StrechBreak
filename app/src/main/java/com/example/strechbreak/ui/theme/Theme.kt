package com.example.strechbreak.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SpatialDarkColorScheme = darkColorScheme(
    primary = SpatialViolet,
    onPrimary = Color.White,
    primaryContainer = SpatialVioletContainer,
    onPrimaryContainer = SpatialLavender,
    secondary = SpatialCardio,
    onSecondary = Color.White,
    secondaryContainer = SpatialCardioContainer,
    onSecondaryContainer = SpatialCardioGlow,
    tertiary = SpatialMobility,
    onTertiary = Color.White,
    tertiaryContainer = SpatialMobilityContainer,
    onTertiaryContainer = SpatialMobilityGlow,
    background = SpatialBlack,
    onBackground = SpatialTextPrimary,
    surface = SpatialSheetSurface,
    onSurface = SpatialTextPrimary,
    surfaceVariant = SpatialSurfaceElevated,
    onSurfaceVariant = SpatialTextSecondary,
    surfaceContainer = SpatialSheetSurface,
    surfaceContainerHigh = SpatialSurfaceElevated,
    surfaceContainerHighest = SpatialSurfaceVariant,
    outline = Color(0x38FFFFFF),
    outlineVariant = SpatialDivider,
    error = SpatialStrength,
    onError = Color.White
)

@Composable
fun StrechBreakTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SpatialDarkColorScheme,
        typography = Typography,
        content = content
    )
}
