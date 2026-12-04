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
import com.example.strechbreak.domain.usecase.ScreenTimerPolicy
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
        const val ACTION_REACTIVATE_FROM_NOTIFICATION =
            "com.example.strechbreak.action.REACTIVATE_MONITOR"
        const val EXTRA_FROM_BOOT_OR_UPDATE = "extra_from_boot_or_update"

        private val ioPersistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun start(context: Context): Boolean {
            val app = context.applicationContext as? StrechBreakApp
            app?.let {
                ioPersistenceScope.launch {
                    it.container.preferencesRepository.setMonitorEnabled(true)
                }
            }
            NotificationHelper.cancelBootPausedNotification(context)

            val intent = Intent(context, ScreenTimerService::class.java).apply {
                action = ACTION_START
            }
            return runCatching {
                ContextCompat.startForegroundService(context, intent)
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            val app = context.applicationContext as? StrechBreakApp
            app?.let {
                ioPersistenceScope.launch {
                    it.container.preferencesRepository.setMonitorEnabled(false)
                }
            }
            NotificationHelper.cancelBootPausedNotification(context)

            val isRunning = app?.container?.monitorStateHolder?.status?.value?.isRunning == true
            if (isRunning) {
                runCatching {
                    context.startService(
                        Intent(context, ScreenTimerService::class.java).apply {
                            action = ACTION_STOP
                        }
                    )
                }.onFailure {
                    val limit = app.container.monitorStateHolder.status.value.limitSeconds
                    app.container.monitorStateHolder.onServiceStopped(limit)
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
                    val shouldReset = ScreenTimerPolicy.shouldResetAfterScreenOff(
                        wasScreenInteractive = isScreenInteractive,
                        screenOffElapsedRealtime = screenOffElapsedRealtime,
                        nowElapsedRealtime = SystemClock.elapsedRealtime(),
                        gracePeriodSeconds = currentPrefs.gracePeriodSeconds
                    )
                    if (shouldReset) {
                        resetCycleCounters()
                        NotificationHelper.cancelAlertNotifications(this@ScreenTimerService)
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
                // Solo cuando el usuario pulsa explícitamente Detener se apaga monitorEnabled
                serviceScope.launch(Dispatchers.IO) {
                    container.preferencesRepository.setMonitorEnabled(false)
                }
                NotificationHelper.cancelBootPausedNotification(this)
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
                elapsedSeconds = ScreenTimerPolicy.computeSnoozedElapsedSeconds(currentPrefs.limitSeconds)
                alertFiredForCycle = false
                if (isMonitorRunning) {
                    publishStateAndNotification(forceNotification = true)
                }
                return START_STICKY
            }

            ACTION_REACTIVATE_FROM_NOTIFICATION,
            ACTION_START,
            null -> {
                NotificationHelper.cancelBootPausedNotification(this)
                if (intent?.action == ACTION_START || intent?.action == ACTION_REACTIVATE_FROM_NOTIFICATION) {
                    serviceScope.launch(Dispatchers.IO) {
                        container.preferencesRepository.setMonitorEnabled(true)
                    }
                }
                val fromBoot = intent?.getBooleanExtra(EXTRA_FROM_BOOT_OR_UPDATE, false) == true
                startMonitorEngine(triggeredFromBoot = fromBoot)
                return START_STICKY
            }
        }
        return START_STICKY
    }

    private fun startMonitorEngine(triggeredFromBoot: Boolean = false) {
        isScreenInteractive = powerManager.isInteractive

        val initialNotification = NotificationHelper.buildOngoingNotification(
            context = this,
            activityState = MonitorActivityState.COUNTING_STILL,
            elapsedSeconds = elapsedSeconds,
            limitSeconds = currentPrefs.limitSeconds,
            dominantPosture = computeDominantPosture()
        )

        val startedForeground = runCatching {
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
            true
        }.getOrDefault(false)

        if (!startedForeground) {
            if (triggeredFromBoot) {
                NotificationHelper.showMonitorPausedAfterBootNotification(this)
            }
            container.monitorStateHolder.onServiceStopped(currentPrefs.limitSeconds)
            stopSelf()
            return
        }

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
        return ScreenTimerPolicy.evaluateActivityState(
            isScreenInteractive = isScreenInteractive,
            prefs = currentPrefs,
            hasActivityPermission = hasActivityRecognitionPermission(),
            motionState = container.monitorStateHolder.motionState.value,
            currentHour = LocalTime.now().hour
        )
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

                when (ScreenTimerPolicy.classifyGravitySample(gy = values[1], gz = values[2])) {
                    DetectedPosture.HEAD_DOWN -> headDownSamples += 1
                    DetectedPosture.ARMS_RAISED -> armsRaisedSamples += 1
                    DetectedPosture.NEUTRAL -> neutralSamples += 1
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
        return ScreenTimerPolicy.computeDominantPosture(
            postureOrigin = currentStatus.postureOrigin,
            headDownSamples = headDownSamples,
            armsRaisedSamples = armsRaisedSamples,
            neutralSamples = neutralSamples
        )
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
        runCatching {
            ContextCompat.registerReceiver(
                this,
                screenReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isScreenReceiverRegistered = true
        }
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
