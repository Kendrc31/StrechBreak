package com.example.strechbreak.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.strechbreak.AppContainer
import com.example.strechbreak.domain.model.DetectedPosture
import com.example.strechbreak.domain.model.PostureZone
import com.example.strechbreak.domain.model.StretchTriggerOrigin
import com.example.strechbreak.ui.cardio.CardioScreen
import com.example.strechbreak.ui.cardio.CardioViewModel
import com.example.strechbreak.ui.components.FloatingSpatialNavBar
import com.example.strechbreak.ui.components.SpatialAmbientBackground
import com.example.strechbreak.ui.components.SpatialNavItem
import com.example.strechbreak.ui.home.HomeScreen
import com.example.strechbreak.ui.home.HomeViewModel
import com.example.strechbreak.ui.strength.StrengthScreen
import com.example.strechbreak.ui.strength.StrengthViewModel
import com.example.strechbreak.ui.stretch.StretchScreen
import com.example.strechbreak.ui.stretch.StretchSessionScreen
import com.example.strechbreak.ui.stretch.StretchSessionViewModel
import com.example.strechbreak.ui.stretch.StretchViewModel
import com.example.strechbreak.ui.theme.SpatialCardio
import com.example.strechbreak.ui.theme.SpatialMobility
import com.example.strechbreak.ui.theme.SpatialStrength
import com.example.strechbreak.ui.theme.SpatialViolet

@Composable
fun AppNavHost(
    container: AppContainer,
    navController: NavHostController = rememberNavController()
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val pendingSession by container.monitorStateHolder.pendingSessionLaunch
        .collectAsStateWithLifecycle()

    // Sincronización automática con Health Connect cada vez que la app pasa a primer plano
    DisposableEffect(lifecycleOwner, container) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                container.healthConnectManager.triggerAutoSync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navItems = remember {
        listOf(
            SpatialNavItem(
                route = Screen.Home.route,
                title = Screen.Home.title,
                icon = Icons.Rounded.Dashboard,
                accentColor = SpatialViolet
            ),
            SpatialNavItem(
                route = Screen.Strength.route,
                title = Screen.Strength.title,
                icon = Icons.Rounded.FitnessCenter,
                accentColor = SpatialStrength
            ),
            SpatialNavItem(
                route = Screen.Cardio.route,
                title = Screen.Cardio.title,
                icon = Icons.Rounded.Favorite,
                accentColor = SpatialCardio
            ),
            SpatialNavItem(
                route = Screen.Stretch.route,
                title = Screen.Stretch.title,
                icon = Icons.Rounded.SelfImprovement,
                accentColor = SpatialMobility
            )
        )
    }

    val isInStretchSession = currentDestination?.route == Screen.StretchSession.route

    val selectedRoute = navItems.firstOrNull { item ->
        currentDestination?.hierarchy?.any { it.route == item.route } == true
    }?.route ?: Screen.Home.route

    val activeAmbientColor = when {
        isInStretchSession -> SpatialMobility
        selectedRoute == Screen.Strength.route -> SpatialStrength
        selectedRoute == Screen.Cardio.route -> SpatialCardio
        selectedRoute == Screen.Stretch.route -> SpatialMobility
        else -> SpatialViolet
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openStretchSession(
        zone: PostureZone,
        origin: StretchTriggerOrigin,
        posture: DetectedPosture
    ) {
        navController.navigate(
            Screen.StretchSession.createRoute(
                zone = zone,
                origin = origin,
                posture = posture
            )
        ) {
            launchSingleTop = true
        }
    }

    LaunchedEffect(pendingSession?.requestId) {
        val launch = pendingSession ?: return@LaunchedEffect
        container.monitorStateHolder.consumeSessionLaunch(launch.requestId)
        openStretchSession(
            zone = launch.zone,
            origin = launch.origin,
            posture = launch.posture
        )
    }

    SpatialAmbientBackground(ambientColor = activeAmbientColor) {
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Screen.Home.route) {
                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.factory(container)
                )
                HomeScreen(
                    viewModel = homeViewModel,
                    onNavigateToStrength = { navigateToTab(Screen.Strength.route) },
                    onNavigateToCardio = { navigateToTab(Screen.Cardio.route) },
                    onNavigateToStretch = { navigateToTab(Screen.Stretch.route) }
                )
            }

            composable(Screen.Strength.route) {
                val strengthViewModel: StrengthViewModel = viewModel(
                    factory = StrengthViewModel.factory(container)
                )
                StrengthScreen(viewModel = strengthViewModel)
            }

            composable(Screen.Cardio.route) {
                val cardioViewModel: CardioViewModel = viewModel(
                    factory = CardioViewModel.factory(container)
                )
                CardioScreen(viewModel = cardioViewModel)
            }

            composable(Screen.Stretch.route) {
                val stretchViewModel: StretchViewModel = viewModel(
                    factory = StretchViewModel.factory(container)
                )
                StretchScreen(
                    viewModel = stretchViewModel,
                    onStartGuidedSession = { zone, origin, posture ->
                        openStretchSession(zone, origin, posture)
                    }
                )
            }

            composable(
                route = Screen.StretchSession.route,
                arguments = listOf(
                    navArgument(Screen.StretchSession.ARG_ZONE) { type = NavType.StringType },
                    navArgument(Screen.StretchSession.ARG_ORIGIN) { type = NavType.StringType },
                    navArgument(Screen.StretchSession.ARG_POSTURE) { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val zoneArg = backStackEntry.arguments
                    ?.getString(Screen.StretchSession.ARG_ZONE)
                    ?.let { runCatching { PostureZone.valueOf(it) }.getOrNull() }
                    ?: PostureZone.NECK

                val originArg = backStackEntry.arguments
                    ?.getString(Screen.StretchSession.ARG_ORIGIN)
                    ?.let { runCatching { StretchTriggerOrigin.valueOf(it) }.getOrNull() }
                    ?: StretchTriggerOrigin.MANUAL

                val postureArg = backStackEntry.arguments
                    ?.getString(Screen.StretchSession.ARG_POSTURE)
                    ?.let { runCatching { DetectedPosture.valueOf(it) }.getOrNull() }
                    ?: DetectedPosture.NEUTRAL

                val sessionViewModel: StretchSessionViewModel = viewModel(
                    key = "session_${zoneArg.name}_${originArg.name}_${postureArg.name}",
                    factory = StretchSessionViewModel.factory(
                        container = container,
                        initialZone = zoneArg,
                        origin = originArg,
                        detectedPosture = postureArg
                    )
                )

                StretchSessionScreen(
                    viewModel = sessionViewModel,
                    onClose = { navController.popBackStack() }
                )
            }
        }

        if (!isInStretchSession) {
            FloatingSpatialNavBar(
                items = navItems,
                selectedRoute = selectedRoute,
                onSelect = { route -> navigateToTab(route) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
