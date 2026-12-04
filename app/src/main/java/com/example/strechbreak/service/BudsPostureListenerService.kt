package com.example.strechbreak.service

import android.app.Notification
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.strechbreak.StrechBreakApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

class BudsPostureListenerService : NotificationListenerService() {

    companion object {
        private const val TAG = "BudsListener"
        private const val DEBOUNCE_MILLIS = 45_000L

        private val WEARABLE_TOKENS = listOf(
            "buds",
            "wearable",
            "watchmanager",
            "accessory",
            "zenith"
        )

        private val POSTURE_KEYWORDS = listOf(
            "cuello",
            "estira",
            "postura",
            "neck",
            "stretch"
        )
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastAlertElapsedRealtime = 0L

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val lowerPkg = pkg.lowercase(Locale.ROOT)
        if (!lowerPkg.contains("samsung")) return

        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val fullBody = if (bigText.isNotBlank()) bigText else text

        // Registro en Logcat para verificar en pruebas reales el paquete exacto de Galaxy Buds 4
        Log.d(TAG, "pkg=$pkg title=$title text=$fullBody")

        val isSamsungWearableOrBuds = WEARABLE_TOKENS.any { token -> lowerPkg.contains(token) }
        if (!isSamsungWearableOrBuds) return

        val combinedLower = "$title $text $bigText".lowercase(Locale.ROOT)
        val matchesPostureAlert = POSTURE_KEYWORDS.any { kw -> combinedLower.contains(kw) }
        if (!matchesPostureAlert) return

        val nowElapsed = SystemClock.elapsedRealtime()
        if (lastAlertElapsedRealtime > 0L && nowElapsed - lastAlertElapsedRealtime < DEBOUNCE_MILLIS) {
            return
        }
        lastAlertElapsedRealtime = nowElapsed

        val app = applicationContext as? StrechBreakApp ?: return
        serviceScope.launch {
            val prefs = app.container.preferencesRepository.preferencesFlow.first()
            if (!prefs.budsNeckAlertsEnabled) return@launch

            app.container.monitorStateHolder.onBudsNeckAlertDetected()
            NotificationHelper.showBudsNeckAlertNotification(
                context = this@BudsPostureListenerService,
                limitSeconds = prefs.limitSeconds
            )
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
