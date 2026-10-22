package com.example.ui.calculators.luxmeter

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log2

private const val TAG = "LuxLoggerService"
private const val NOTIFICATION_ID = 3001
private const val CHANNEL_ID = "lux_logger_channel"

/**
 * Structured data point captured during continuous time-lapse illuminance logging.
 */
data class LuxDataPoint(
    val timestamp: Long,
    val lux: Float,
    val fc: Float,
    val ev: Float
)

/**
 * Generates an Excel-compatible CSV string from a list of [LuxDataPoint] entries.
 * Header: "Timestamp,Date/Time,Lux,Foot-candle (fc),Exposure Value (EV)\n"
 */
fun generateLuxLogCsv(dataPoints: List<LuxDataPoint>): String {
    val sb = StringBuilder()
    sb.append("Timestamp,Date/Time,Lux,Foot-candle (fc),Exposure Value (EV)\n")
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    for (point in dataPoints) {
        val dateTimeStr = sdf.format(Date(point.timestamp))
        sb.append(
            "${point.timestamp}," +
                "$dateTimeStr," +
                "${String.format(Locale.US, "%.2f", point.lux)}," +
                "${String.format(Locale.US, "%.2f", point.fc)}," +
                "${String.format(Locale.US, "%.2f", point.ev)}\n"
        )
    }
    return sb.toString()
}

/**
 * Formats elapsed seconds into MM:SS or HH:MM:SS for UI and notifications.
 */
fun formatElapsedDuration(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

/**
 * Formats custom seconds into strict HH:MM:SS format (e.g., Custom 02:15:00).
 */
fun formatCustomHms(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
}

/**
 * Headless ForegroundService that acquires a PARTIAL_WAKE_LOCK and continuously
 * polls Sensor.TYPE_LIGHT in the background (even when the screen is turned off).
 */
class LuxLoggerService : Service(), SensorEventListener {

    companion object {
        const val ACTION_START_LOGGING = "com.example.action.START_LUX_LOGGING"
        const val ACTION_STOP_LOGGING = "com.example.action.STOP_LUX_LOGGING"

        const val EXTRA_INTERVAL_SECONDS = "extra_lux_interval_seconds"
        const val EXTRA_DURATION_SECONDS = "extra_lux_duration_seconds" // 0L = Manual Stop

        private val _isLogging = MutableStateFlow(false)
        val isLogging: StateFlow<Boolean> = _isLogging.asStateFlow()

        private val _recordedPoints = MutableStateFlow<List<LuxDataPoint>>(emptyList())
        val recordedPoints: StateFlow<List<LuxDataPoint>> = _recordedPoints.asStateFlow()

        private val _elapsedSeconds = MutableStateFlow(0L)
        val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

        private val _liveLux = MutableStateFlow(0f)
        val liveLux: StateFlow<Float> = _liveLux.asStateFlow()

        private val _configuredIntervalSec = MutableStateFlow(5L)
        val configuredIntervalSec: StateFlow<Long> = _configuredIntervalSec.asStateFlow()

        private val _configuredDurationSec = MutableStateFlow(0L)
        val configuredDurationSec: StateFlow<Long> = _configuredDurationSec.asStateFlow()

        // Holds the generated CSV string when a session completes so the UI can trigger immediate export
        private val _completedCsvReport = MutableStateFlow<String?>(null)
        val completedCsvReport: StateFlow<String?> = _completedCsvReport.asStateFlow()

        private val _lastSavedReportFile = MutableStateFlow<File?>(null)
        val lastSavedReportFile: StateFlow<File?> = _lastSavedReportFile.asStateFlow()

        fun startLogging(context: Context, intervalSeconds: Long, durationSeconds: Long) {
            _completedCsvReport.value = null
            val intent = Intent(context, LuxLoggerService::class.java).apply {
                action = ACTION_START_LOGGING
                putExtra(EXTRA_INTERVAL_SECONDS, intervalSeconds)
                putExtra(EXTRA_DURATION_SECONDS, durationSeconds)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopLogging(context: Context) {
            val intent = Intent(context, LuxLoggerService::class.java).apply {
                action = ACTION_STOP_LOGGING
            }
            context.startService(intent)
        }

        fun clearCompletedCsvReport() {
            _completedCsvReport.value = null
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loggingJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private lateinit var sensorManager: SensorManager
    private var lightSensor: Sensor? = null

    @Volatile
    private var currentLuxReading: Float = 0f

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_LOGGING -> {
                val intervalSec = intent.getLongExtra(
                    EXTRA_INTERVAL_SECONDS,
                    intent.getIntExtra(EXTRA_INTERVAL_SECONDS, 5).toLong()
                ).coerceAtLeast(1L)
                val durationSec = intent.getLongExtra(EXTRA_DURATION_SECONDS, 0L).coerceAtLeast(0L)
                startLoggingSession(intervalSec, durationSec)
            }
            ACTION_STOP_LOGGING -> {
                finishAndExportSession()
            }
        }
        return START_STICKY
    }

    private fun startLoggingSession(intervalSeconds: Long, durationSeconds: Long) {
        loggingJob?.cancel()
        releaseWakeLock()

        _configuredIntervalSec.value = intervalSeconds
        _configuredDurationSec.value = durationSeconds
        _recordedPoints.value = emptyList()
        _elapsedSeconds.value = 0L
        _isLogging.value = true

        // 1. Acquire PARTIAL_WAKE_LOCK so CPU continues polling Sensor.TYPE_LIGHT with screen off
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        val maxWakeLockMs = if (durationSeconds > 0L) {
            (durationSeconds + 60L) * 1000L
        } else {
            24 * 60 * 60 * 1000L // Up to 24 hours for manual mode
        }
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "LabCalc::LuxLoggerWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(maxWakeLockMs)
        }

        // 2. Register hardware light sensor listener
        lightSensor?.let { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }

        // 3. Promote to Foreground Service with ongoing notification
        val initialNotification = buildNotification(
            lux = currentLuxReading,
            elapsedSec = 0L,
            pointsCount = 0
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        // 4. Launch periodic sampling and timer coroutine
        loggingJob = serviceScope.launch {
            val startTimeMs = System.currentTimeMillis()
            var nextSampleElapsedSec = 0L

            while (isActive && _isLogging.value) {
                val nowMs = System.currentTimeMillis()
                val elapsedSec = ((nowMs - startTimeMs) / 1000L).coerceAtLeast(0L)
                _elapsedSeconds.value = elapsedSec

                // Record a data point at t = 0 and every intervalSeconds thereafter
                if (elapsedSec >= nextSampleElapsedSec) {
                    val lux = currentLuxReading
                    val fc = lux / 10.764f
                    val ev = if (lux > 0f) log2(lux / 2.5f) else 0f
                    val point = LuxDataPoint(
                        timestamp = nowMs,
                        lux = lux,
                        fc = fc,
                        ev = ev
                    )
                    val updatedList = _recordedPoints.value + point
                    _recordedPoints.value = updatedList
                    nextSampleElapsedSec = elapsedSec + intervalSeconds

                    updateNotification(
                        lux = lux,
                        elapsedSec = elapsedSec,
                        pointsCount = updatedList.size
                    )
                } else {
                    updateNotification(
                        lux = currentLuxReading,
                        elapsedSec = elapsedSec,
                        pointsCount = _recordedPoints.value.size
                    )
                }

                // Auto-stop if target session duration has been reached
                if (durationSeconds > 0L && elapsedSec >= durationSeconds) {
                    Log.i(TAG, "Target session duration ($durationSeconds s) reached. Finalizing CSV.")
                    finishAndExportSession()
                    break
                }

                delay(1000L)
            }
        }
    }

    private fun finishAndExportSession() {
        if (!_isLogging.value) {
            stopSelf()
            return
        }
        _isLogging.value = false
        loggingJob?.cancel()
        loggingJob = null

        try {
            sensorManager.unregisterListener(this)
        } catch (e: Exception) {
            Log.w(TAG, "Error unregistering sensor listener: ${e.message}")
        }
        releaseWakeLock()

        val collected = _recordedPoints.value
        if (collected.isNotEmpty()) {
            val csvString = generateLuxLogCsv(collected)
            try {
                val exportsDir = File(cacheDir, "exports").apply { mkdirs() }
                val reportFile = File(exportsDir, "Lux_Log_Report.csv")
                FileWriter(reportFile).use { writer ->
                    writer.write(csvString)
                }
                _lastSavedReportFile.value = reportFile
            } catch (e: Exception) {
                Log.w(TAG, "Failed to write cached CSV file: ${e.message}")
            }
            _completedCsvReport.value = csvString
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            val lux = event.values[0]
            currentLuxReading = lux
            _liveLux.value = lux
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lux Continuous Data Logger",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Displays live illuminance (lx) and elapsed time during background logging"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(lux: Float, elapsedSec: Long, pointsCount: Int) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(lux, elapsedSec, pointsCount))
    }

    private fun buildNotification(lux: Float, elapsedSec: Long, pointsCount: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, LuxLoggerService::class.java).apply {
            action = ACTION_STOP_LOGGING
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formattedElapsed = formatElapsedDuration(elapsedSec)
        val contentText = String.format(
            Locale.US,
            "Live: %.1f lx • %d pts • Elapsed: %s",
            lux,
            pointsCount,
            formattedElapsed
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Lux Meter Continuous Logger")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Stop & Export CSV",
                stopPendingIntent
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing WakeLock: ${e.message}")
        }
        wakeLock = null
    }

    override fun onDestroy() {
        _isLogging.value = false
        loggingJob?.cancel()
        try {
            sensorManager.unregisterListener(this)
        } catch (_: Exception) {
        }
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
