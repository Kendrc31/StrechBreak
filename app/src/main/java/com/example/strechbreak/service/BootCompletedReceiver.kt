package com.example.strechbreak.service

import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.strechbreak.StrechBreakApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Reactiva automáticamente [ScreenTimerService] tras reiniciar el teléfono o actualizar la app
 * siempre que el usuario haya dejado el monitor activo (`monitorEnabled == true`).
 *
 * En Android 14/15, los servicios en primer plano de tipo `specialUse` pueden ser bloqueados
 * al iniciarse desde `BOOT_COMPLETED`; en ese caso captura la excepción y muestra una notificación
 * emergente con el botón «Reactivar ahora» para reanudarlo con un solo toque.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val appContext = context.applicationContext
        val app = appContext as? StrechBreakApp ?: return
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = app.container.preferencesRepository.preferencesFlow.first()
                if (!prefs.monitorEnabled) return@launch

                val serviceIntent = Intent(appContext, ScreenTimerService::class.java).apply {
                    this.action = ScreenTimerService.ACTION_START
                    putExtra(ScreenTimerService.EXTRA_FROM_BOOT_OR_UPDATE, true)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    startServiceApi31Safe(appContext, serviceIntent)
                } else {
                    try {
                        ContextCompat.startForegroundService(appContext, serviceIntent)
                    } catch (_: SecurityException) {
                        NotificationHelper.showMonitorPausedAfterBootNotification(appContext)
                    } catch (_: IllegalStateException) {
                        NotificationHelper.showMonitorPausedAfterBootNotification(appContext)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun startServiceApi31Safe(context: Context, serviceIntent: Intent) {
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (_: ForegroundServiceStartNotAllowedException) {
            NotificationHelper.showMonitorPausedAfterBootNotification(context)
        } catch (_: SecurityException) {
            NotificationHelper.showMonitorPausedAfterBootNotification(context)
        } catch (_: IllegalStateException) {
            NotificationHelper.showMonitorPausedAfterBootNotification(context)
        }
    }
}
