package com.example.strechbreak

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.util.Consumer
import androidx.lifecycle.lifecycleScope
import com.example.strechbreak.domain.model.DetectedPosture
import com.example.strechbreak.domain.model.PostureZone
import com.example.strechbreak.domain.model.StretchTriggerOrigin
import com.example.strechbreak.service.NotificationHelper
import com.example.strechbreak.service.ScreenTimerService
import com.example.strechbreak.ui.navigation.AppNavHost
import com.example.strechbreak.ui.theme.StrechBreakTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val newIntentListener = Consumer<Intent> { incomingIntent ->
        handleSessionDeepLinkIntent(incomingIntent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val appContainer = (application as StrechBreakApp).container

        handleSessionDeepLinkIntent(intent)
        addOnNewIntentListener(newIntentListener)

        setContent {
            StrechBreakTheme {
                AppNavHost(container = appContainer)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val appContainer = (application as StrechBreakApp).container
        lifecycleScope.launch {
            val prefs = appContainer.preferencesRepository.preferencesFlow.first()
            if (prefs.monitorEnabled && !appContainer.monitorStateHolder.status.value.isRunning) {
                ScreenTimerService.start(this@MainActivity)
            }
        }
    }

    override fun onDestroy() {
        removeOnNewIntentListener(newIntentListener)
        super.onDestroy()
    }

    private fun handleSessionDeepLinkIntent(incomingIntent: Intent?) {
        if (incomingIntent == null) return

        val shouldReactivate = incomingIntent.getBooleanExtra(
            NotificationHelper.EXTRA_REACTIVATE_MONITOR,
            false
        )
        if (shouldReactivate) {
            incomingIntent.removeExtra(NotificationHelper.EXTRA_REACTIVATE_MONITOR)
            NotificationHelper.cancelBootPausedNotification(this)
            ScreenTimerService.start(this)
        }

        val shouldOpen = incomingIntent.getBooleanExtra(
            NotificationHelper.EXTRA_OPEN_STRETCH_SESSION,
            false
        )
        if (!shouldOpen) return

        val zone = incomingIntent.getStringExtra(NotificationHelper.EXTRA_RECOMMENDED_ZONE)
            ?.let { runCatching { PostureZone.valueOf(it) }.getOrNull() }
            ?: PostureZone.NECK

        val origin = incomingIntent.getStringExtra(NotificationHelper.EXTRA_TRIGGER_ORIGIN)
            ?.let { runCatching { StretchTriggerOrigin.valueOf(it) }.getOrNull() }
            ?: StretchTriggerOrigin.TIMER

        val posture = incomingIntent.getStringExtra(NotificationHelper.EXTRA_DETECTED_POSTURE)
            ?.let { runCatching { DetectedPosture.valueOf(it) }.getOrNull() }
            ?: DetectedPosture.NEUTRAL

        // Limpiar el flag para no relanzar en rotaciones de pantalla
        incomingIntent.removeExtra(NotificationHelper.EXTRA_OPEN_STRETCH_SESSION)
        NotificationHelper.cancelAlertNotifications(this)

        val appContainer = (application as StrechBreakApp).container
        appContainer.monitorStateHolder.requestOpenSession(
            zone = zone,
            origin = origin,
            posture = posture
        )
    }
}
