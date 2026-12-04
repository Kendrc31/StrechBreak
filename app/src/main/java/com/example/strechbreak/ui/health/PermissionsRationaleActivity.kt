package com.example.strechbreak.ui.health

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.strechbreak.ui.components.SpatialAmbientBackground
import com.example.strechbreak.ui.components.SpatialGlassCard
import com.example.strechbreak.ui.components.SpatialPrimaryButton
import com.example.strechbreak.ui.theme.SpatialCardio
import com.example.strechbreak.ui.theme.SpatialCardioGlow
import com.example.strechbreak.ui.theme.SpatialPearl
import com.example.strechbreak.ui.theme.SpatialTextPrimary
import com.example.strechbreak.ui.theme.SpatialTextSecondary
import com.example.strechbreak.ui.theme.SpatialViolet
import com.example.strechbreak.ui.theme.SpatialVioletDeep
import com.example.strechbreak.ui.theme.StrechBreakTheme

/**
 * Pantalla de privacidad requerida por Android Health Connect (Android 13, 14 y 15)
 * para mostrar por qué la app solicita lectura de métricas de actividad.
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            StrechBreakTheme {
                SpatialAmbientBackground(ambientColor = SpatialCardio) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .systemBarsPadding()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SpatialGlassCard(accentGlowColor = SpatialCardio) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = SpatialCardioGlow,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Privacidad de Datos de Salud",
                                style = MaterialTheme.typography.headlineMedium,
                                color = SpatialTextPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "StrechBreak utiliza Android Health Connect únicamente en modo lectura para mostrar tu actividad sincronizada desde Samsung Health / Galaxy Fit:",
                                style = MaterialTheme.typography.bodyLarge,
                                color = SpatialPearl
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "• Pasos y distancia diaria para calcular tu progreso de Cardio.\n" +
                                    "• Sesiones de ejercicio, calorías y pulso promedio para generar tu resumen diario.\n" +
                                    "• Tus datos permanecen de forma local en tu teléfono y nunca se envían a servidores externos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpatialTextSecondary
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                            SpatialPrimaryButton(
                                text = "Entendido",
                                startColor = SpatialViolet,
                                endColor = SpatialVioletDeep,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { finish() }
                            )
                        }
                    }
                }
            }
        }
    }
}
