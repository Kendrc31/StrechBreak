package com.example.strechbreak.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.strechbreak.domain.model.DetectedPosture
import com.example.strechbreak.domain.model.PostureZone
import com.example.strechbreak.domain.model.StretchTriggerOrigin

sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector? = null
) {
    data object Home : Screen(
        route = "home",
        title = "Inicio",
        icon = Icons.Rounded.Dashboard
    )

    data object Strength : Screen(
        route = "strength",
        title = "Fuerza",
        icon = Icons.Rounded.FitnessCenter
    )

    data object Cardio : Screen(
        route = "cardio",
        title = "Cardio",
        icon = Icons.Rounded.Favorite
    )

    data object Stretch : Screen(
        route = "stretch",
        title = "Pausa",
        icon = Icons.Rounded.SelfImprovement
    )

    data object StretchSession : Screen(
        route = "stretch_session/{zone}/{origin}/{posture}",
        title = "Tiempo de moverse o estirarse"
    ) {
        const val ARG_ZONE = "zone"
        const val ARG_ORIGIN = "origin"
        const val ARG_POSTURE = "posture"

        fun createRoute(
            zone: PostureZone,
            origin: StretchTriggerOrigin,
            posture: DetectedPosture
        ): String = "stretch_session/${zone.name}/${origin.name}/${posture.name}"
    }

    companion object {
        val bottomTabs = listOf(Home, Strength, Cardio, Stretch)
    }
}
