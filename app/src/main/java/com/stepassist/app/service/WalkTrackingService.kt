package com.stepassist.app.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.stepassist.app.R
import com.stepassist.app.StepAssistApp
import com.stepassist.app.data.db.GpsPointEntity
import com.stepassist.app.data.db.SensorSampleEntity
import com.stepassist.app.domain.AnalyticsEngine
import com.stepassist.app.ui.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.sqrt

data class LiveTrackingState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val walkName: String = "Walk Session",
    val destination: String? = null,
    val notes: String? = null,
    val weather: String? = null,
    val durationMillis: Long = 0L,
    val distanceMeters: Double = 0.0,
    val stepCount: Int = 0,
    val currentSpeedMps: Float = 0f,
    val avgSpeedMps: Double = 0.0,
    val currentPaceMinPerKm: Double = 0.0,
    val gpsAccuracyMeters: Float = 0f,
    val batteryPercent: Int = 100,
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 0f,
    val linAccelX: Float = 0f,
    val linAccelY: Float = 0f,
    val linAccelZ: Float = 0f,
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val gpsPoints: List<GpsPointEntity> = emptyList(),
    val sensorSamples: List<SensorSampleEntity> = emptyList()
)

class WalkTrackingService : LifecycleService(), SensorEventListener, LocationListener {

    private val binder = LocalBinder()

    inner class LocalBinder : Binder() {
        fun getService(): WalkTrackingService = this@WalkTrackingService
    }

    private lateinit var sensorManager: SensorManager
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationManager: LocationManager

    // Dynamic Sensor Handles
    private var accelSensor: Sensor? = null
    private var linAccelSensor: Sensor? = null
    private var gravitySensor: Sensor? = null
    private var gyroSensor: Sensor? = null
    private var stepCounterSensor: Sensor? = null
    private var stepDetectorSensor: Sensor? = null

    // Real-time State
    private val _trackingState = MutableStateFlow(LiveTrackingState())
    val trackingState: StateFlow<LiveTrackingState> = _trackingState.asStateFlow()

    private var startTimeMillis: Long = 0L
    private var pauseTimeAccumulatedMillis: Long = 0L
    private var pauseStartTimestampMillis: Long = 0L
    private var timerJob: Job? = null

    // Sensor & Tracking Collections
    private val gpsPointsList = mutableListOf<GpsPointEntity>()
    private val sensorSamplesList = mutableListOf<SensorSampleEntity>()

    // Current Sensor Values Buffer
    private var lastAccelX = 0f
    private var lastAccelY = 0f
    private var lastAccelZ = 0f
    private var lastLinX = 0f
    private var lastLinY = 0f
    private var lastLinZ = 0f
    private var lastGravX = 0f
    private var lastGravY = 0f
    private var lastGravZ = 0f
    private var lastGyroX = 0f
    private var lastGyroY = 0f
    private var lastGyroZ = 0f

    // Step Tracking (Hardware + Software Fallback)
    private var initialHardwareStepCount: Int = -1
    private var sessionStepCount: Int = 0
    private var lastAccelMagnitude = 0.0
    private var lastPeakTimestamp = 0L

    private var lastLocation: Location? = null
    private var totalDistanceMeters: Double = 0.0
    private var batteryPercent: Int = 100

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            intent?.let {
                val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) {
                    batteryPercent = (level * 100) / scale
                }
            }
        }
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            for (location in result.locations) {
                onNewLocation(location)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager

        // Inspect hardware sensors dynamically
        accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        linAccelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        when (intent?.action) {
            ACTION_START -> {
                val name = intent.getStringExtra(EXTRA_WALK_NAME) ?: "Walk Session"
                val dest = intent.getStringExtra(EXTRA_DESTINATION)
                val notes = intent.getStringExtra(EXTRA_NOTES)
                val weather = intent.getStringExtra(EXTRA_WEATHER)
                val samplingRateMs = intent.getLongExtra(EXTRA_SAMPLING_RATE, 100L)
                startRecording(name, dest, notes, weather, samplingRateMs)
            }
            ACTION_PAUSE -> pauseRecording()
            ACTION_RESUME -> resumeRecording()
            ACTION_STOP -> stopRecording()
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    private fun startRecording(
        name: String,
        destination: String?,
        notes: String?,
        weather: String?,
        samplingRateMs: Long
    ) {
        if (_trackingState.value.isRecording) return

        startForeground(StepAssistApp.NOTIFICATION_ID, createNotification("Starting walk recording..."))

        startTimeMillis = System.currentTimeMillis()
        pauseTimeAccumulatedMillis = 0L
        initialHardwareStepCount = -1
        sessionStepCount = 0
        totalDistanceMeters = 0.0
        gpsPointsList.clear()
        sensorSamplesList.clear()
        lastLocation = null

        _trackingState.value = LiveTrackingState(
            isRecording = true,
            isPaused = false,
            walkName = name,
            destination = destination,
            notes = notes,
            weather = weather
        )

        registerSensors(samplingRateMs)
        startLocationUpdates()

        // Timer Loop
        timerJob = lifecycleScope.launch(Dispatchers.Default) {
            while (_trackingState.value.isRecording) {
                if (!_trackingState.value.isPaused) {
                    val duration = System.currentTimeMillis() - startTimeMillis - pauseTimeAccumulatedMillis
                    val durationSec = duration / 1000.0
                    val avgSpeedMps = if (durationSec > 0) totalDistanceMeters / durationSec else 0.0
                    val avgSpeedKmH = avgSpeedMps * 3.6
                    val paceMinKm = if (avgSpeedKmH > 0) 60.0 / avgSpeedKmH else 0.0

                    // Record periodic sensor sample snapshot
                    val sample = SensorSampleEntity(
                        walkId = 0,
                        timestampMillis = System.currentTimeMillis(),
                        accelX = lastAccelX,
                        accelY = lastAccelY,
                        accelZ = lastAccelZ,
                        linAccelX = lastLinX,
                        linAccelY = lastLinY,
                        linAccelZ = lastLinZ,
                        gravityX = lastGravX,
                        gravityY = lastGravY,
                        gravityZ = lastGravZ,
                        gyroX = lastGyroX,
                        gyroY = lastGyroY,
                        gyroZ = lastGyroZ,
                        stepCount = sessionStepCount,
                        batteryPercent = batteryPercent,
                        speedMps = (lastLocation?.speed ?: 0f)
                    )
                    sensorSamplesList.add(sample)

                    _trackingState.value = _trackingState.value.copy(
                        durationMillis = duration,
                        distanceMeters = totalDistanceMeters,
                        stepCount = sessionStepCount,
                        avgSpeedMps = avgSpeedMps,
                        currentPaceMinPerKm = paceMinKm,
                        batteryPercent = batteryPercent,
                        accelX = lastAccelX,
                        accelY = lastAccelY,
                        accelZ = lastAccelZ,
                        linAccelX = lastLinX,
                        linAccelY = lastLinY,
                        linAccelZ = lastLinZ,
                        gyroX = lastGyroX,
                        gyroY = lastGyroY,
                        gyroZ = lastGyroZ,
                        gpsPoints = gpsPointsList.toList(),
                        sensorSamples = sensorSamplesList.toList()
                    )

                    updateNotification()
                }
                delay(200L) // UI refresh 5Hz
            }
        }
    }

    private fun pauseRecording() {
        if (!_trackingState.value.isRecording || _trackingState.value.isPaused) return
        pauseStartTimestampMillis = System.currentTimeMillis()
        _trackingState.value = _trackingState.value.copy(isPaused = true)
        updateNotification()
    }

    private fun resumeRecording() {
        if (!_trackingState.value.isRecording || !_trackingState.value.isPaused) return
        pauseTimeAccumulatedMillis += (System.currentTimeMillis() - pauseStartTimestampMillis)
        _trackingState.value = _trackingState.value.copy(isPaused = false)
        updateNotification()
    }

    fun stopRecording(): LiveTrackingState {
        val finalState = _trackingState.value.copy(isRecording = false, isPaused = false)
        _trackingState.value = finalState

        timerJob?.cancel()
        unregisterSensors()
        stopLocationUpdates()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()

        return finalState
    }

    private fun registerSensors(samplingRateMs: Long) {
        val rateUs = (samplingRateMs * 1000).toInt().coerceIn(10000, 500000)
        accelSensor?.let { sensorManager.registerListener(this, it, rateUs) }
        linAccelSensor?.let { sensorManager.registerListener(this, it, rateUs) }
        gravitySensor?.let { sensorManager.registerListener(this, it, rateUs) }
        gyroSensor?.let { sensorManager.registerListener(this, it, rateUs) }
        stepCounterSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        stepDetectorSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    private fun unregisterSensors() {
        try {
            sensorManager.unregisterListener(this)
        } catch (_: Exception) {}
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        try {
            val locationRequest = com.google.android.gms.location.LocationRequest.Builder(
                com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY,
                2000L
            ).setMinUpdateIntervalMillis(1000L).build()

            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
        } catch (_: Exception) {
            // Offline fallback to LocationManager
            try {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 1f, this)
                }
            } catch (_: Exception) {}
        }
    }

    private fun stopLocationUpdates() {
        try {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        } catch (_: Exception) {}
        try {
            locationManager.removeUpdates(this)
        } catch (_: Exception) {}
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || !_trackingState.value.isRecording || _trackingState.value.isPaused) return

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                lastAccelX = event.values[0]
                lastAccelY = event.values[1]
                lastAccelZ = event.values[2]

                // Software peak-detection fallback for step counting if hardware step counter is absent
                if (stepCounterSensor == null) {
                    detectStepFromAccel(lastAccelX, lastAccelY, lastAccelZ)
                }
            }
            Sensor.TYPE_LINEAR_ACCELERATION -> {
                lastLinX = event.values[0]
                lastLinY = event.values[1]
                lastLinZ = event.values[2]
            }
            Sensor.TYPE_GRAVITY -> {
                lastGravX = event.values[0]
                lastGravY = event.values[1]
                lastGravZ = event.values[2]
            }
            Sensor.TYPE_GYROSCOPE -> {
                lastGyroX = event.values[0]
                lastGyroY = event.values[1]
                lastGyroZ = event.values[2]
            }
            Sensor.TYPE_STEP_COUNTER -> {
                val totalSteps = event.values[0].toInt()
                if (initialHardwareStepCount < 0) {
                    initialHardwareStepCount = totalSteps
                }
                sessionStepCount = (totalSteps - initialHardwareStepCount).coerceAtLeast(0)
            }
            Sensor.TYPE_STEP_DETECTOR -> {
                if (stepCounterSensor == null) {
                    sessionStepCount++
                }
            }
        }
    }

    private fun detectStepFromAccel(x: Float, y: Float, z: Float) {
        val magnitude = sqrt((x * x + y * y + z * z).toDouble())
        val now = SystemClock.elapsedRealtime()

        // Threshold peak detection for walking gait (threshold ~ 11.5 m/s^2, min 300ms gap)
        if (magnitude > 11.5 && lastAccelMagnitude <= 11.5 && (now - lastPeakTimestamp) > 300L) {
            sessionStepCount++
            lastPeakTimestamp = now
        }
        lastAccelMagnitude = magnitude
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onLocationChanged(location: Location) {
        onNewLocation(location)
    }

    private fun onNewLocation(location: Location) {
        if (!_trackingState.value.isRecording || _trackingState.value.isPaused) return

        // Filter bad accuracy (> 35m)
        if (location.accuracy > 35f) return

        lastLocation?.let { prev ->
            val dist = prev.distanceTo(location)
            if (dist > 0.8) { // Filter micro-jitter stationary noise
                totalDistanceMeters += dist
            }
        }
        lastLocation = location

        val point = GpsPointEntity(
            walkId = 0,
            timestampMillis = System.currentTimeMillis(),
            latitude = location.latitude,
            longitude = location.longitude,
            altitude = location.altitude,
            speedMps = location.speed,
            bearing = location.bearing,
            accuracyMeters = location.accuracy
        )
        gpsPointsList.add(point)

        _trackingState.value = _trackingState.value.copy(
            currentSpeedMps = location.speed,
            gpsAccuracyMeters = location.accuracy,
            distanceMeters = totalDistanceMeters
        )
    }

    private fun createNotification(content: String): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, StepAssistApp.NOTIFICATION_CHANNEL_ID)
            .setContentTitle("StepAssist Walk Recording")
            .setContentText(content)
            .setSmallIcon(R.drawable.ic_footsteps)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification() {
        val state = _trackingState.value
        val sec = (state.durationMillis / 1000) % 60
        val min = (state.durationMillis / (1000 * 60)) % 60
        val hr = state.durationMillis / (1000 * 60 * 60)
        val timeStr = if (hr > 0) String.format(Locale.getDefault(), "%02d:%02d:%02d", hr, min, sec)
        else String.format(Locale.getDefault(), "%02d:%02d", min, sec)

        val distKm = state.distanceMeters / 1000.0
        val text = "$timeStr • ${"%.2f".format(distKm)} km • ${state.stepCount} steps"

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.notify(StepAssistApp.NOTIFICATION_ID, createNotification(text))
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {}
    }

    companion object {
        const val ACTION_START = "com.stepassist.action.START"
        const val ACTION_PAUSE = "com.stepassist.action.PAUSE"
        const val ACTION_RESUME = "com.stepassist.action.RESUME"
        const val ACTION_STOP = "com.stepassist.action.STOP"

        const val EXTRA_WALK_NAME = "extra_walk_name"
        const val EXTRA_DESTINATION = "extra_destination"
        const val EXTRA_NOTES = "extra_notes"
        const val EXTRA_WEATHER = "extra_weather"
        const val EXTRA_SAMPLING_RATE = "extra_sampling_rate"
    }
}
