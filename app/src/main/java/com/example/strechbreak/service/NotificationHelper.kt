package com.example.strechbreak.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.strechbreak.MainActivity
import com.example.strechbreak.R
import com.example.strechbreak.domain.model.DetectedPosture
import com.example.strechbreak.domain.model.MonitorActivityState
import com.example.strechbreak.domain.model.PostureZone
import com.example.strechbreak.domain.model.StretchTriggerOrigin
import com.example.strechbreak.domain.usecase.ScreenTimerPolicy
import java.util.Locale

object NotificationHelper {

    const val CHANNEL_ONGOING = "stretch_monitor_ongoing"
    const val CHANNEL_ALERTS = "stretch_break_alerts"

    const val NOTIFICATION_ID_ONGOING = 1001
    const val NOTIFICATION_ID_BREAK_ALERT = 1002
    const val NOTIFICATION_ID_BUDS_ALERT = 1003

    const val EXTRA_OPEN_STRETCH_SESSION = "extra_open_stretch_session"
    const val EXTRA_RECOMMENDED_ZONE = "extra_recommended_zone"
    const val EXTRA_TRIGGER_ORIGIN = "extra_trigger_origin"
    const val EXTRA_DETECTED_POSTURE = "extra_detected_posture"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING,
            "Monitor de Pausa Activa",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Estado continuo del monitor inteligente de pantalla y postura"
            setShowBadge(false)
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Alertas de Estiramiento y Postura",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos cuando cumples el tiempo continuo de pantalla o alerta de Galaxy Buds"
            enableVibration(true)
        }

        manager.createNotificationChannel(ongoingChannel)
        manager.createNotificationChannel(alertsChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        return runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        }.getOrDefault(false)
    }

    fun openAppNotificationSettings(context: Context) {
        val notifIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(notifIntent)
        }.onFailure {
            openAppDetailsSettings(context)
        }
    }

    fun openAppDetailsSettings(context: Context) {
        val detailsIntent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(detailsIntent) }
    }

    fun openNotificationListenerSettings(context: Context) {
        val listenerIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(listenerIntent)
        }.onFailure {
            openAppDetailsSettings(context)
        }
    }

    fun buildOngoingNotification(
        context: Context,
        activityState: MonitorActivityState,
        elapsedSeconds: Int,
        limitSeconds: Int,
        dominantPosture: DetectedPosture
    ): Notification {
        ensureChannels(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            10,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, ScreenTimerService::class.java).apply {
            action = ScreenTimerService.ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            context,
            11,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeText = "${formatMmSs(elapsedSeconds)} / ${formatMmSs(limitSeconds)}"
        val contentText = when (activityState) {
            MonitorActivityState.COUNTING_STILL ->
                "${activityState.label} ($timeText) • ${dominantPosture.label}"
            else ->
                "${activityState.label} ($timeText)"
        }

        return NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_stretch)
            .setContentTitle("Monitor de Pausa Activa")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "Detener", stopPendingIntent)
            .build()
    }

    fun showBreakAlertNotification(
        context: Context,
        posture: DetectedPosture,
        origin: StretchTriggerOrigin,
        limitSeconds: Int
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val recommendedZone = ScreenTimerPolicy.resolveRecommendedZone(posture, origin)

        val bodyText = when {
            origin == StretchTriggerOrigin.BUDS_ALERT ->
                "Galaxy Buds detectó inclinación de cuello • Toma 2 min para estirar."
            posture == DetectedPosture.HEAD_DOWN ->
                "Detectamos postura mirando hacia abajo • Enfócate en relajar el cuello."
            posture == DetectedPosture.ARMS_RAISED ->
                "Sostuviste el teléfono al frente • Descarga brazos, muñecas y hombros."
            else ->
                "Cumpliste tu tiempo continuo de pantalla • Levántate y descomprime la espalda."
        }

        val stretchNowIntent = buildOpenSessionIntent(
            context = context,
            zone = recommendedZone,
            origin = origin,
            posture = posture
        )
        val stretchNowPending = PendingIntent.getActivity(
            context,
            20,
            stretchNowIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val quickMovedIntent = Intent(context, ScreenTimerService::class.java).apply {
            action = ScreenTimerService.ACTION_QUICK_MOVED
            putExtra(EXTRA_RECOMMENDED_ZONE, recommendedZone.name)
            putExtra(EXTRA_TRIGGER_ORIGIN, origin.name)
        }
        val quickMovedPending = PendingIntent.getService(
            context,
            21,
            quickMovedIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeLabel = if (limitSeconds <= 15) "Posponer 10 s" else "Posponer 5 min"
        val snoozeIntent = Intent(context, ScreenTimerService::class.java).apply {
            action = ScreenTimerService.ACTION_SNOOZE
        }
        val snoozePending = PendingIntent.getService(
            context,
            22,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_stretch)
            .setContentTitle("Tiempo de moverse o estirarse")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(stretchNowPending)
            .addAction(0, "Estirar ahora", stretchNowPending)
            .addAction(0, "Ya me moví", quickMovedPending)
            .addAction(0, snoozeLabel, snoozePending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_BREAK_ALERT, notification)
        }
    }

    fun showBudsNeckAlertNotification(context: Context) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openSessionIntent = buildOpenSessionIntent(
            context = context,
            zone = PostureZone.NECK,
            origin = StretchTriggerOrigin.BUDS_ALERT,
            posture = DetectedPosture.HEAD_DOWN
        )
        val openPending = PendingIntent.getActivity(
            context,
            30,
            openSessionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = "Detectamos una alerta de postura de tus Galaxy Buds. Abre la rutina guiada de cuello."

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_stretch)
            .setContentTitle("Tiempo de moverse o estirarse")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Estirar cuello", openPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_BUDS_ALERT, notification)
        }
    }

    fun cancelAlertNotifications(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(NOTIFICATION_ID_BREAK_ALERT)
        manager.cancel(NOTIFICATION_ID_BUDS_ALERT)
    }

    fun buildOpenSessionIntent(
        context: Context,
        zone: PostureZone,
        origin: StretchTriggerOrigin,
        posture: DetectedPosture
    ): Intent {
        return Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_OPEN_STRETCH_SESSION, true)
            putExtra(EXTRA_RECOMMENDED_ZONE, zone.name)
            putExtra(EXTRA_TRIGGER_ORIGIN, origin.name)
            putExtra(EXTRA_DETECTED_POSTURE, posture.name)
        }
    }

    private fun formatMmSs(totalSeconds: Int): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }
}
