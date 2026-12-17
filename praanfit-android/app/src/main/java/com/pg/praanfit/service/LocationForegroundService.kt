package com.pg.praanfit.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationAvailability
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.pg.praanfit.R
import com.pg.praanfit.data.local.dao.LocationDao
import com.pg.praanfit.data.local.dao.RaceDao
import com.pg.praanfit.data.local.entity.LocationEntity
import com.pg.praanfit.data.local.entity.RaceEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

@AndroidEntryPoint
class LocationForegroundService : Service(), SensorEventListener {

    @Inject lateinit var tracker: RunTracker
    @Inject lateinit var raceDao: RaceDao
    @Inject lateinit var locationDao: LocationDao

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    // Everything belonging to one run; null while idle.
    private class Session {
        var startJob: Job? = null
        var limitJob: Job? = null
        // A start tapped while the previous run was still saving.
        var restartAfterStop = false
        var race: RaceEntity? = null
        var lastPoint: Location? = null
        var distance = 0f
        var stepBaseline: Int? = null
        val startedAtNanos = SystemClock.elapsedRealtimeNanos()
    }

    private var wakeLock: PowerManager.WakeLock? = null

    private var session: Session? = null
    private var latestStartId = 0

    private val phase get() = tracker.state.value.phase

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations.forEach(::record)
        }

        override fun onLocationAvailability(availability: LocationAvailability) {
            if (phase != RunPhase.TRACKING) return
            tracker.state.update { it.copy(locationAvailable = availability.isLocationAvailable) }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        latestStartId = startId
        when (intent?.action) {
            ACTION_START -> startRun()
            ACTION_STOP -> stopRun()
            ACTION_SHOW_NOTIFICATION -> showNotificationAgain()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startRun() {
        session?.let { running ->
            // Every startForegroundService call must be answered with startForeground, or Android
            // crashes the app. A run is already going, so just answer and carry on.
            if (phase == RunPhase.STOPPING) running.restartAfterStop = true else repostNotification()
            return
        }
        try {
            startForeground(NOTIFICATION_ID, createNotification())
        } catch (_: SecurityException) {
            stopSelf()
            return
        }

        val startTime = System.currentTimeMillis()
        tracker.state.value = RunState(phase = RunPhase.STARTING, startTime = startTime)

        val run = Session()
        session = run
        run.startJob = scope.launch {
            closeInterruptedRuns()
            val newRace = RaceEntity(startTime = startTime)
            run.race = newRace.copy(id = raceDao.insert(newRace))
            // Stop may have been pressed while the run was being created.
            if (phase == RunPhase.STARTING) {
                tracker.state.update { it.copy(phase = RunPhase.TRACKING) }
                requestUpdates()
            }
        }
    }

    // Android 14 lets the user swipe the notification away while the run carries on.
    private fun showNotificationAgain() {
        if (session == null) {
            stopSelf()
        } else if (phase != RunPhase.STOPPING) {
            repostNotification()
        }
    }

    private fun repostNotification() {
        try {
            startForeground(NOTIFICATION_ID, createNotification())
        } catch (_: SecurityException) {
            stopRun()
        }
    }

    private fun requestUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
            .setMinUpdateIntervalMillis(1000L)
            .build()
        try {
            fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
        } catch (_: SecurityException) {
            stopRun()
            return
        }

        // Keeps the CPU awake so the route is still recorded with the screen off.
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "praanfit:run")
            .apply { acquire(MAX_RUN_MILLIS) }
        // Without the wake lock the route would stop being recorded, so end the run with it.
        session?.limitJob = scope.launch {
            delay(MAX_RUN_MILLIS)
            stopRun()
        }

        val sensors = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)?.let {
            sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    private fun record(location: Location) {
        val run = session ?: return
        val current = run.race ?: return
        if (phase != RunPhase.TRACKING) return
        if (!location.hasAccuracy() || !RouteFilter.isAccurate(location.accuracy)) return
        // A cached fix from before the run would start the route somewhere else.
        if (location.elapsedRealtimeNanos < run.startedAtNanos) return

        val previous = run.lastPoint
        if (previous != null) {
            val moved = previous.distanceTo(location)
            val seconds = (location.elapsedRealtimeNanos - previous.elapsedRealtimeNanos) / 1e9f
            if (!RouteFilter.isRealMove(moved, seconds, location.accuracy)) return
            run.distance += moved
        }
        run.lastPoint = location

        tracker.state.update {
            it.copy(
                distanceMeters = run.distance.roundToInt(),
                routePoints = it.routePoints + (location.latitude to location.longitude)
            )
        }
        scope.launch {
            locationDao.insert(
                LocationEntity(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    timestamp = location.time,
                    raceId = current.id
                )
            )
            // A late save must not reopen a finished run.
            if (phase == RunPhase.TRACKING) save(current)
        }
    }

    // Saved as the run goes, so a killed process keeps what was recorded.
    private suspend fun save(current: RaceEntity, endTime: Long? = null) {
        val state = tracker.state.value
        raceDao.update(
            current.copy(
                endTime = endTime,
                totalSteps = state.steps,
                distanceMeters = state.distanceMeters
            )
        )
    }

    private suspend fun closeInterruptedRuns() {
        raceDao.getUnfinished().forEach { old ->
            val end = locationDao.getLocationsForRace(old.id).lastOrNull()?.timestamp ?: old.startTime
            raceDao.update(old.copy(endTime = end))
        }
    }

    private fun stopRun() {
        val run = session
        if (run == null) {
            stopSelf()
            return
        }
        if (phase == RunPhase.STOPPING) return
        tracker.state.update { it.copy(phase = RunPhase.STOPPING) }
        stopSensors()
        run.limitJob?.cancel()
        scope.launch {
            run.startJob?.join()
            run.race?.let { save(it, endTime = System.currentTimeMillis()) }
            session = null
            tracker.state.value = RunState()
            if (run.restartAfterStop) {
                startRun()
            } else {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelfResult(latestStartId)
            }
        }
    }

    private fun stopSensors() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        (getSystemService(Context.SENSOR_SERVICE) as SensorManager).unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        // The sensor counts since boot, so measure from the first reading.
        val total = event.values[0].toInt()
        val run = session ?: return
        val baseline = run.stepBaseline ?: total.also { run.stepBaseline = it }
        tracker.state.update { it.copy(steps = total - baseline) }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Running Tracker",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun createNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("PraanFit")
            .setContentText("Tracking your run...")
            .setSmallIcon(R.drawable.ic_stat_runner)
            .setContentIntent(
                packageManager.getLaunchIntentForPackage(packageName)?.let {
                    android.app.PendingIntent.getActivity(this, 0, it, android.app.PendingIntent.FLAG_IMMUTABLE)
                }
            )
            .setOngoing(true)
            // Called when the user dismisses it.
            .setDeleteIntent(
                android.app.PendingIntent.getService(
                    this,
                    1,
                    Intent(this, LocationForegroundService::class.java)
                        .setAction(ACTION_SHOW_NOTIFICATION),
                    android.app.PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    override fun onDestroy() {
        stopSensors()
        scope.cancel()
        tracker.state.value = RunState()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_START = "start"
        private const val ACTION_STOP = "stop"
        private const val ACTION_SHOW_NOTIFICATION = "show_notification"
        private const val CHANNEL_ID = "praanfit_location"
        private const val NOTIFICATION_ID = 1001
        private const val MAX_RUN_MILLIS = 12 * 60 * 60 * 1000L

        fun start(context: Context) = ContextCompat.startForegroundService(
            context, Intent(context, LocationForegroundService::class.java).setAction(ACTION_START)
        )

        fun stop(context: Context) {
            context.startService(
                Intent(context, LocationForegroundService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}
