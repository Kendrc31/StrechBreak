package com.example.strechbreak.service

import android.Manifest
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.strechbreak.AppContainer
import com.example.strechbreak.StrechBreakApp
import com.example.strechbreak.data.preferences.MonitorPreferences
import com.example.strechbreak.domain.model.DetectedPosture
import com.example.strechbreak.domain.model.MonitorActivityState
import com.example.strechbreak.domain.model.MotionState
import com.example.strechbreak.domain.model.PostureZone
import com.example.strechbreak.domain.model.StretchTriggerOrigin
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityRecognitionClient
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.DetectedActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalTime
import kotlin.math.abs

class ScreenTimerService : Service() {

    companion object {
        const val ACTION_START = "com.example.strechbreak.action.START_MONITOR"
        const val ACTION_STOP = "com.example.strechbreak.action.STOP_MONITOR"
        const val ACTION_STRETCH_DONE = "com.example.strechbreak.action.STRETCH_DONE"
        const val ACTION_QUICK_MOVED = "com.example.strechbreak.action.QUICK_MOVED"
        const val ACTION_SNOOZE = "com.example.strechbreak.action.SNOOZE_MONITOR"

        fun start(context: Context) {
            val intent = Intent(context, ScreenTimerService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val app = context.applicationContext as? StrechBreakApp
            val isRunning = app?.container?.monitorStateHolder?.status?.value?.isRunning == true
            if (isRunning) {
                runCatching {
                    context.startService(
                        Intent(context, ScreenTimerService::class.java).apply {
                            action = ACTION_STOP
                        }
                    )
                }.onFailure {
                    val limit = app?.container?.monitorStateHolder?.status?.value?.limitSeconds ?: 1800
                    app?.container?.monitorStateHolder?.onServiceStopped(limit)
                }
            } else {
                val limit = app?.container?.monitorStateHolder?.status?.value?.limitSeconds ?: 1800
                app?.container?.monitorStateHolder?.onServiceStopped(limit)
            }
        }

        fun notifyStretchDone(context: Context) {
            NotificationHelper.cancelAlertNotifications(context)
            val app = context.applicationContext as? StrechBreakApp
            if (app?.container?.monitorStateHolder?.status?.value?.isRunning == true) {
                runCatching {
                    context.startService(
                        Intent(context, ScreenTimerService::class.java).apply {
                            action = ACTION_STRETCH_DONE
                        }
                    )
                }
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var container: AppContainer
    private lateinit var powerManager: PowerManager
    private lateinit var sensorManager: SensorManager
    private lateinit var activityClient: ActivityRecognitionClient

    private var timerJob: Job? = null
    private var prefsJob: Job? = null
    private var activeSensorListener: SensorEventListener? = null

    private var currentPrefs = MonitorPreferences()
    private var isMonitorRunning = false
    private var isScreenReceiverRegistered = false
    private var isActivityTrackingRegistered = false

    private var isScreenInteractive = true
    private var screenOffElapsedRealtime = 0L

    private var elapsedSeconds = 0
    private var alertFiredForCycle = false

    // Acumuladores de postura de bajo consumo
    private var headDownSamples = 0
    private var armsRaisedSamples = 0
    private var neutralSamples = 0

    private var lastNotificationState: MonitorActivityState? = null
    private var lastNotificationUpdateSec = -10

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    screenOffElapsedRealtime = SystemClock.elapsedRealtime()
                    publishStateAndNotification(forceNotification = true)
                }

                Intent.ACTION_SCREEN_ON,
                Intent.ACTION_USER_PRESENT -> {
                    if (!isScreenInteractive && screenOffElapsedRealtime > 0L) {
                        val offDurationSec =
                            (SystemClock.elapsedRealtime() - screenOffElapsedRealtime) / 1000L
                        if (offDurationSec >= currentPrefs.gracePeriodSeconds) {
                            resetCycleCounters()
                            NotificationHelper.cancelAlertNotifications(this@ScreenTimerService)
                        }
                    }
                    isScreenInteractive = true
                    screenOffElapsedRealtime = 0L
                    publishStateAndNotification(forceNotification = true)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        container = (application as StrechBreakApp).container
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        activityClient = ActivityRecognition.getClient(this)
        NotificationHelper.ensureChannels(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                shutdownMonitor()
                return START_NOT_STICKY
            }

            ACTION_STRETCH_DONE -> {
                NotificationHelper.cancelAlertNotifications(this)
                resetCycleCounters()
                if (isMonitorRunning) {
                    publishStateAndNotification(forceNotification = true)
                }
                return START_STICKY
            }

            ACTION_QUICK_MOVED -> {
                val zoneName = intent.getStringExtra(NotificationHelper.EXTRA_RECOMMENDED_ZONE)
                val originName = intent.getStringExtra(NotificationHelper.EXTRA_TRIGGER_ORIGIN)
                val zone = zoneName?.let {
                    runCatching { PostureZone.valueOf(it) }.getOrNull()
                } ?: PostureZone.GENERAL
                val origin = originName?.let {
                    runCatching { StretchTriggerOrigin.valueOf(it) }.getOrNull()
                } ?: StretchTriggerOrigin.TIMER

                NotificationHelper.cancelAlertNotifications(this)
                resetCycleCounters()
                serviceScope.launch(Dispatchers.IO) {
                    container.stretchRepository.logCompletedStretch(
                        zone = zone,
                        routineTitle = "Movimiento rápido completado",
                        durationSeconds = 60,
                        triggerSource = origin.dbValue
                    )
                }
                if (isMonitorRunning) {
                    publishStateAndNotification(forceNotification = true)
                } else {
                    stopSelf()
                }
                return START_STICKY
            }

            ACTION_SNOOZE -> {
                NotificationHelper.cancelAlertNotifications(this)
                val snoozeSeconds = if (currentPrefs.limitSeconds <= 15) 10 else 300
                elapsedSeconds = (currentPrefs.limitSeconds - snoozeSeconds).coerceAtLeast(0)
                alertFiredForCycle = false
                if (isMonitorRunning) {
                    publishStateAndNotification(forceNotification = true)
                }
                return START_STICKY
            }

            ACTION_START, null -> {
                startMonitorEngine()
                return START_STICKY
            }
        }
        return START_STICKY
    }

    private fun startMonitorEngine() {
        isScreenInteractive = powerManager.isInteractive

        val initialNotification = NotificationHelper.buildOngoingNotification(
            context = this,
            activityState = MonitorActivityState.COUNTING_STILL,
            elapsedSeconds = elapsedSeconds,
            limitSeconds = currentPrefs.limitSeconds,
            dominantPosture = computeDominantPosture()
        )

        ServiceCompat.startForeground(
            this,
            NotificationHelper.NOTIFICATION_ID_ONGOING,
            initialNotification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
        )

        if (isMonitorRunning) {
            publishStateAndNotification(forceNotification = true)
            return
        }

        isMonitorRunning = true
        registerScreenReceiverIfNeeded()
        observePreferences()
        startTickerLoop()
    }

    private fun observePreferences() {
        prefsJob?.cancel()
        prefsJob = serviceScope.launch {
            container.preferencesRepository.preferencesFlow.collectLatest { prefs ->
                val previousLimit = currentPrefs.limitSeconds
                currentPrefs = prefs
                if (prefs.limitSeconds != previousLimit && elapsedSeconds < prefs.limitSeconds) {
                    alertFiredForCycle = false
                }
                syncActivityRecognitionRegistration(prefs.pauseOnMotion)
                publishStateAndNotification(forceNotification = true)
            }
        }
    }

    private fun startTickerLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive && isMonitorRunning) {
                delay(1000L)
                val state = evaluateCurrentActivityState()
                if (state == MonitorActivityState.COUNTING_STILL) {
                    elapsedSeconds += 1

                    // Muestreo rápido de gravedad (1 lectura al segundo 2 y luego cada 30 s)
                    if (elapsedSeconds == 2 || elapsedSeconds % 30 == 0) {
                        samplePostureOnce()
                    }

                    if (elapsedSeconds >= currentPrefs.limitSeconds && !alertFiredForCycle) {
                        alertFiredForCycle = true
                        val posture = computeDominantPosture()
                        val origin = container.monitorStateHolder.status.value.postureOrigin
                        NotificationHelper.showBreakAlertNotification(
                            context = this@ScreenTimerService,
                            posture = posture,
                            origin = origin,
                            limitSeconds = currentPrefs.limitSeconds
                        )
                    }
                }
                publishStateAndNotification(forceNotification = false)
            }
        }
    }

    private fun evaluateCurrentActivityState(): MonitorActivityState {
        if (!isScreenInteractive) {
            return MonitorActivityState.PAUSED_SCREEN_OFF
        }

        if (currentPrefs.activeHoursEnabled && !isWithinActiveSchedule(
                currentPrefs.startHour,
                currentPrefs.endHour
            )
        ) {
            return MonitorActivityState.PAUSED_OUTSIDE_HOURS
        }

        if (currentPrefs.pauseOnMotion && hasActivityRecognitionPermission()) {
            return when (container.monitorStateHolder.motionState.value) {
                MotionState.IN_VEHICLE -> MonitorActivityState.PAUSED_VEHICLE
                MotionState.MOVING -> MonitorActivityState.PAUSED_MOVING
                MotionState.STILL -> MonitorActivityState.COUNTING_STILL
            }
        }

        return MonitorActivityState.COUNTING_STILL
    }

    private fun isWithinActiveSchedule(startHour: Int, endHour: Int): Boolean {
        val nowHour = LocalTime.now().hour
        return if (startHour <= endHour) {
            nowHour in startHour until endHour
        } else {
            nowHour >= startHour || nowHour < endHour
        }
    }

    /**
     * Toma una única lectura rápida de Sensor.TYPE_GRAVITY (o acelerómetro de respaldo)
     * y desregistra el listener de inmediato para evitar consumo de batería.
     */
    private fun samplePostureOnce() {
        unregisterActivePostureSensor()
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                unregisterActivePostureSensor()
                val values = event?.values ?: return
                if (values.size < 3) return

                val gy = values[1]
                val gz = values[2]

                when {
                    // Teléfono casi horizontal o inclinado hacia el regazo (mirando hacia abajo)
                    gz >= 7.1f -> headDownSamples += 1
                    // Teléfono sostenido verticalmente frente al rostro/pecho
                    gy >= 7.4f && abs(gz) < 6.2f -> armsRaisedSamples += 1
                    else -> neutralSamples += 1
                }
                publishStateAndNotification(forceNotification = false)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        activeSensorListener = listener
        val registered = runCatching {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }.getOrDefault(false)

        if (registered) {
            // Salvaguarda para desregistrar aunque el hardware tarde en emitir
            serviceScope.launch {
                delay(1500L)
                if (activeSensorListener === listener) {
                    unregisterActivePostureSensor()
                }
            }
        } else {
            activeSensorListener = null
        }
    }

    private fun unregisterActivePostureSensor() {
        activeSensorListener?.let { listener ->
            runCatching { sensorManager.unregisterListener(listener) }
        }
        activeSensorListener = null
    }

    private fun computeDominantPosture(): DetectedPosture {
        val currentStatus = container.monitorStateHolder.status.value
        if (currentStatus.postureOrigin == StretchTriggerOrigin.BUDS_ALERT) {
            return DetectedPosture.HEAD_DOWN
        }

        val total = headDownSamples + armsRaisedSamples + neutralSamples
        if (total == 0) return DetectedPosture.NEUTRAL

        return when {
            headDownSamples >= armsRaisedSamples && headDownSamples >= neutralSamples && headDownSamples > 0 ->
                DetectedPosture.HEAD_DOWN
            armsRaisedSamples > headDownSamples && armsRaisedSamples >= neutralSamples ->
                DetectedPosture.ARMS_RAISED
            else ->
                DetectedPosture.NEUTRAL
        }
    }

    private fun resetCycleCounters() {
        elapsedSeconds = 0
        alertFiredForCycle = false
        headDownSamples = 0
        armsRaisedSamples = 0
        neutralSamples = 0
        container.monitorStateHolder.updateFromService(
            isRunning = isMonitorRunning,
            elapsedSeconds = 0,
            limitSeconds = currentPrefs.limitSeconds,
            activityState = evaluateCurrentActivityState(),
            dominantPosture = DetectedPosture.NEUTRAL,
            postureOrigin = StretchTriggerOrigin.TIMER
        )
    }

    private fun publishStateAndNotification(forceNotification: Boolean) {
        if (!isMonitorRunning) return
        val activityState = evaluateCurrentActivityState()
        val posture = computeDominantPosture()
        val origin = container.monitorStateHolder.status.value.postureOrigin

        container.monitorStateHolder.updateFromService(
            isRunning = true,
            elapsedSeconds = elapsedSeconds,
            limitSeconds = currentPrefs.limitSeconds,
            activityState = activityState,
            dominantPosture = posture,
            postureOrigin = origin
        )

        val updateInterval = if (currentPrefs.limitSeconds <= 15) 1 else 5
        val shouldRefreshOngoing = forceNotification ||
            activityState != lastNotificationState ||
            abs(elapsedSeconds - lastNotificationUpdateSec) >= updateInterval

        if (shouldRefreshOngoing && NotificationHelper.hasNotificationPermission(this)) {
            lastNotificationState = activityState
            lastNotificationUpdateSec = elapsedSeconds
            val notification = NotificationHelper.buildOngoingNotification(
                context = this,
                activityState = activityState,
                elapsedSeconds = elapsedSeconds,
                limitSeconds = currentPrefs.limitSeconds,
                dominantPosture = posture
            )
            runCatching {
                NotificationManagerCompat.from(this)
                    .notify(NotificationHelper.NOTIFICATION_ID_ONGOING, notification)
            }
        }
    }

    private fun registerScreenReceiverIfNeeded() {
        if (isScreenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenReceiver, filter)
        isScreenReceiverRegistered = true
    }

    private fun unregisterScreenReceiverIfNeeded() {
        if (!isScreenReceiverRegistered) return
        runCatching { unregisterReceiver(screenReceiver) }
        isScreenReceiverRegistered = false
    }

    private fun hasActivityRecognitionPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun buildTransitionPendingIntent(): PendingIntent {
        val intent = Intent(this, ActivityTransitionReceiver::class.java).apply {
            action = ActivityTransitionReceiver.ACTION_PROCESS_TRANSITIONS
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(this, 40, intent, flags)
    }

    private fun syncActivityRecognitionRegistration(shouldEnable: Boolean) {
        if (shouldEnable && hasActivityRecognitionPermission()) {
            if (isActivityTrackingRegistered) return
            val transitions = listOf(
                DetectedActivity.STILL,
                DetectedActivity.IN_VEHICLE,
                DetectedActivity.WALKING,
                DetectedActivity.RUNNING,
                DetectedActivity.ON_BICYCLE
            ).map { activityType ->
                ActivityTransition.Builder()
                    .setActivityType(activityType)
                    .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
                    .build()
            }

            val request = ActivityTransitionRequest(transitions)
            runCatching {
                activityClient.requestActivityTransitionUpdates(
                    request,
                    buildTransitionPendingIntent()
                )
                isActivityTrackingRegistered = true
            }
        } else {
            unregisterActivityRecognitionIfNeeded()
            container.monitorStateHolder.updateMotionState(MotionState.STILL)
        }
    }

    private fun unregisterActivityRecognitionIfNeeded() {
        if (!isActivityTrackingRegistered) return
        runCatching {
            activityClient.removeActivityTransitionUpdates(buildTransitionPendingIntent())
        }
        isActivityTrackingRegistered = false
    }

    private fun shutdownMonitor() {
        isMonitorRunning = false
        timerJob?.cancel()
        prefsJob?.cancel()
        unregisterActivePostureSensor()
        unregisterScreenReceiverIfNeeded()
        unregisterActivityRecognitionIfNeeded()
        NotificationHelper.cancelAlertNotifications(this)
        container.monitorStateHolder.onServiceStopped(currentPrefs.limitSeconds)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (isMonitorRunning) {
            shutdownMonitor()
        } else {
            unregisterActivePostureSensor()
            unregisterScreenReceiverIfNeeded()
            unregisterActivityRecognitionIfNeeded()
        }
        serviceScope.cancel()
        super.onDestroy()
    }
}
