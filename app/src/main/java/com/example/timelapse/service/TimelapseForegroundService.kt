package com.example.timelapse.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Environment
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.example.MainActivity
import com.example.R
import com.example.timelapse.alarm.TimelapseAlarmManager
import com.example.timelapse.camera.HeadlessCameraManager
import com.example.timelapse.model.SessionStatus
import com.example.timelapse.model.TimelapseSession
import com.example.timelapse.receiver.TimelapseAlarmReceiver
import com.example.timelapse.recovery.TimelapseRecoveryManager
import com.example.timelapse.video.VideoStitcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "TimelapseService"
private const val NOTIFICATION_ID = 2001

class TimelapseForegroundService : LifecycleService() {

    companion object {
        const val CHANNEL_SERVICE_ID = "timelapse_service_channel"
        const val CHANNEL_ALERTS_ID = "timelapse_alerts_channel"

        const val ACTION_START_SESSION = "com.example.action.START_SESSION"
        const val ACTION_CAPTURE_PHOTO = "com.example.action.CAPTURE_PHOTO"
        const val ACTION_STOP_SESSION = "com.example.action.STOP_SESSION"
        const val ACTION_STITCH_VIDEO = "com.example.action.STITCH_VIDEO"

        const val EXTRA_INTERVAL_SECONDS = "extra_interval_seconds"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
        const val EXTRA_SESSION_TITLE = "extra_session_title"
        const val EXTRA_LENS_FACING = "extra_lens_facing"
        const val EXTRA_FLASH_ENABLED = "extra_flash_enabled"
        const val EXTRA_FOCUS_MODE = "extra_focus_mode"
        const val EXTRA_OUTPUT_FPS = "extra_output_fps"
        const val EXTRA_TIMESTAMP_OVERLAY = "extra_timestamp_overlay"

        // Observable state for UI
        private val _currentSessionState = MutableStateFlow<TimelapseSession?>(null)
        val currentSessionState: StateFlow<TimelapseSession?> = _currentSessionState.asStateFlow()

        private val _isServiceRunning = MutableStateFlow(false)
        val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

        fun startSession(
            context: Context,
            intervalSeconds: Int,
            durationMinutes: Int,
            title: String,
            lensFacing: Int = CameraSelector.LENS_FACING_BACK,
            isFlashEnabled: Boolean = false,
            focusMode: com.example.timelapse.model.TimelapseFocusMode = com.example.timelapse.model.TimelapseFocusMode.AUTO,
            outputFps: Int = 30,
            enableTimestampOverlay: Boolean = true
        ) {
            val intent = Intent(context, TimelapseForegroundService::class.java).apply {
                action = ACTION_START_SESSION
                putExtra(EXTRA_INTERVAL_SECONDS, intervalSeconds)
                putExtra(EXTRA_DURATION_MINUTES, durationMinutes)
                putExtra(EXTRA_SESSION_TITLE, title)
                putExtra(EXTRA_LENS_FACING, lensFacing)
                putExtra(EXTRA_FLASH_ENABLED, isFlashEnabled)
                putExtra(EXTRA_FOCUS_MODE, focusMode.name)
                putExtra(EXTRA_OUTPUT_FPS, outputFps)
                putExtra(EXTRA_TIMESTAMP_OVERLAY, enableTimestampOverlay)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopSession(context: Context) {
            val intent = Intent(context, TimelapseForegroundService::class.java).apply {
                action = ACTION_STOP_SESSION
            }
            context.startService(intent)
        }

        fun triggerVideoStitching(context: Context) {
            val intent = Intent(context, TimelapseForegroundService::class.java).apply {
                action = ACTION_STITCH_VIDEO
            }
            context.startService(intent)
        }
    }

    private lateinit var cameraManager: HeadlessCameraManager
    private val captureMutex = Mutex()

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannels()
        cameraManager = HeadlessCameraManager(this)
        _isServiceRunning.value = true
        Log.d(TAG, "TimelapseForegroundService created.")
    }

    private fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val serviceChannel = NotificationChannel(
                CHANNEL_SERVICE_ID,
                getString(R.string.channel_timelapse_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_timelapse_desc)
                setShowBadge(false)
            }
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS_ID,
                getString(R.string.channel_timelapse_alerts_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.channel_timelapse_alerts_desc)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(serviceChannel)
            notificationManager.createNotificationChannel(alertsChannel)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START_SESSION -> handleStartSession(intent)
            ACTION_CAPTURE_PHOTO -> handleCapturePhoto()
            ACTION_STOP_SESSION -> handleStopSession(userInitiated = true)
            ACTION_STITCH_VIDEO -> handleStitchVideo()
        }
        return START_STICKY
    }

    private fun handleStartSession(intent: Intent) {
        TimelapseAlarmManager.cancelAlarms(this)
        TimelapseAlarmReceiver.releaseWakeLock()
        cameraManager.releaseResources()

        val intervalSeconds = intent.getIntExtra(EXTRA_INTERVAL_SECONDS, 60).coerceAtLeast(3)
        val durationMinutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 60).coerceIn(1, 1440) // Up to 24 hours (1440 min)
        val isFlashEnabled = intent.getBooleanExtra(EXTRA_FLASH_ENABLED, false)
        val focusModeName = intent.getStringExtra(EXTRA_FOCUS_MODE)
        val focusMode = focusModeName?.let {
            try {
                com.example.timelapse.model.TimelapseFocusMode.valueOf(it)
            } catch (e: Exception) {
                com.example.timelapse.model.TimelapseFocusMode.AUTO
            }
        } ?: com.example.timelapse.model.TimelapseFocusMode.AUTO

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val defaultTitle = "TimeLapse_$timestamp"
        val rawTitle = intent.getStringExtra(EXTRA_SESSION_TITLE)
        val title = if (!rawTitle.isNullOrBlank()) rawTitle else defaultTitle
        val lensFacing = intent.getIntExtra(EXTRA_LENS_FACING, CameraSelector.LENS_FACING_BACK)
        val outputFps = intent.getIntExtra(EXTRA_OUTPUT_FPS, 30).coerceIn(1, 120)
        val enableTimestampOverlay = intent.getBooleanExtra(EXTRA_TIMESTAMP_OVERLAY, true)

        val totalDurationSeconds = durationMinutes * 60L
        val targetPhotos = (totalDurationSeconds / intervalSeconds).toInt().coerceAtLeast(1)

        val baseDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: filesDir
        val sessionFolder = File(baseDir, "timelapse_sessions/TimeLapse_$timestamp").apply {
            mkdirs()
        }

        val session = TimelapseSession(
            id = sessionFolder.name,
            title = title,
            intervalSeconds = intervalSeconds,
            durationMinutes = durationMinutes,
            targetPhotoCount = targetPhotos,
            capturedCount = 0,
            status = SessionStatus.RUNNING,
            lensFacing = lensFacing,
            folderPath = sessionFolder.absolutePath,
            createdAt = System.currentTimeMillis(),
            isFlashEnabled = isFlashEnabled,
            focusMode = focusMode,
            outputFps = outputFps,
            enableTimestampOverlay = enableTimestampOverlay
        )

        _currentSessionState.value = session
        Log.i(TAG, "Started new session '${session.id}' in folder: ${sessionFolder.absolutePath} (flash: $isFlashEnabled, focus: $focusMode, fps: $outputFps, watermark: $enableTimestampOverlay, max 24h supported)")

        // Fault Tolerance: Persist session parameters immediately before any work starts
        TimelapseRecoveryManager.recordSessionStart(this, session)

        promoteToForeground(session)
        handleCapturePhoto()
    }

    private fun handleCapturePhoto() {
        val session = _currentSessionState.value ?: run {
            Log.w(TAG, "Capture requested but no active session found. Releasing WakeLock.")
            TimelapseAlarmReceiver.releaseWakeLock()
            return
        }

        if (session.status != SessionStatus.RUNNING && session.status != SessionStatus.CAPTURING) {
            Log.w(TAG, "Session status is ${session.status}, skipping capture.")
            TimelapseAlarmReceiver.releaseWakeLock()
            return
        }

        lifecycleScope.launch(Dispatchers.Main) {
            captureMutex.withLock {
                try {
                    _currentSessionState.value = session.copy(status = SessionStatus.CAPTURING)
                    val nextIndex = session.capturedCount + 1
                    val fileName = String.format(Locale.US, "img_%04d.jpg", nextIndex)
                    val targetFile = File(session.directory, fileName)

                    Log.d(TAG, "Starting headless capture for frame #$nextIndex -> ${targetFile.name} (flash: ${session.isFlashEnabled})")

                    // Inside captureHeadlessPhoto's camera capture callback, stampTimeOnBitmap
                    // is invoked when session.enableTimestampOverlay is true before saving the frame.
                    val result = cameraManager.captureHeadlessPhoto(
                        lifecycleOwner = this@TimelapseForegroundService,
                        lensFacing = session.lensFacing,
                        outputFile = targetFile,
                        isFlashEnabled = session.isFlashEnabled,
                        focusMode = session.focusMode,
                        enableTimestampOverlay = session.enableTimestampOverlay
                    )

                    if (result.isSuccess) {
                        val updatedCount = nextIndex
                        val isComplete = updatedCount >= session.targetPhotoCount
                        val updatedSession = session.copy(
                            capturedCount = updatedCount,
                            status = if (isComplete) SessionStatus.COMPLETED else SessionStatus.RUNNING,
                            lastCaptureAt = System.currentTimeMillis(),
                            lastCapturedImagePath = targetFile.absolutePath,
                            errorMessage = null
                        )
                        _currentSessionState.value = updatedSession
                        updateNotification(updatedSession)

                        // Fault Tolerance: Update persistent storage immediately after successful capture
                        TimelapseRecoveryManager.recordFrameCaptured(
                            context = this@TimelapseForegroundService,
                            capturedCount = updatedCount,
                            lastImagePath = targetFile.absolutePath
                        )

                        if (isComplete) {
                            Log.i(TAG, "Target photos ($updatedCount) reached! Completing session.")
                            TimelapseAlarmManager.cancelAlarms(this@TimelapseForegroundService)
                            TimelapseRecoveryManager.clearActiveSession(this@TimelapseForegroundService)
                            handleStitchVideo()
                        } else {
                            TimelapseAlarmManager.scheduleNextCapture(
                                this@TimelapseForegroundService,
                                session.intervalSeconds
                            )
                        }
                    } else {
                        val error = result.exceptionOrNull()
                        Log.e(TAG, "Headless capture failed: ${error?.message}")
                        _currentSessionState.value = session.copy(
                            status = SessionStatus.RUNNING,
                            errorMessage = error?.message
                        )
                        TimelapseAlarmManager.scheduleNextCapture(
                            this@TimelapseForegroundService,
                            session.intervalSeconds
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Unexpected error during capture execution: ${e.message}", e)
                } finally {
                    TimelapseAlarmReceiver.releaseWakeLock()
                }
            }
        }
    }

    private fun handleStopSession(userInitiated: Boolean) {
        Log.d(TAG, "Stopping timelapse session. User initiated: $userInitiated")
        TimelapseAlarmManager.cancelAlarms(this)
        TimelapseAlarmReceiver.releaseWakeLock()
        cameraManager.releaseResources()
        TimelapseRecoveryManager.clearActiveSession(this)
        _currentSessionState.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleStitchVideo() {
        val session = _currentSessionState.value ?: return
        if (session.isStitchingVideo) return

        lifecycleScope.launch(Dispatchers.IO) {
            _currentSessionState.value = session.copy(isStitchingVideo = true)
            Log.d(TAG, "Initiating video stitching for session: ${session.id} at ${session.outputFps}fps")
            val result = VideoStitcher.stitchImagesToVideo(
                context = this@TimelapseForegroundService,
                sessionDir = session.directory,
                frameRate = session.outputFps
            )

            val updatedSession = _currentSessionState.value?.copy(
                isStitchingVideo = false,
                videoPath = result.outputFile?.absolutePath,
                errorMessage = if (!result.success) result.logs.takeLast(200) else null
            )
            _currentSessionState.value = updatedSession

            if (result.success && result.outputFile != null) {
                Log.i(TAG, "Video stitching complete: ${result.outputFile.absolutePath}")
                showVideoReadyNotification(result.outputFile, session.outputFps)
            } else {
                Log.e(TAG, "Stitching failed: ${result.logs}")
            }
        }
    }

    private fun promoteToForeground(session: TimelapseSession) {
        val notification = buildServiceNotification(session)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(session: TimelapseSession) {
        val notification = buildServiceNotification(session)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildServiceNotification(session: TimelapseSession): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, TimelapseForegroundService::class.java).apply {
            action = ACTION_STOP_SESSION
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remainingSec = session.estimatedRemainingSeconds
        val formattedRemaining = if (remainingSec >= 3600) {
            val h = remainingSec / 3600
            val m = (remainingSec % 3600) / 60
            "${h}h ${m}m"
        } else {
            "${(remainingSec / 60).coerceAtLeast(0)}m"
        }
        val contentText = getString(
            R.string.notification_timelapse_running,
            session.capturedCount,
            formattedRemaining
        )

        return NotificationCompat.Builder(this, CHANNEL_SERVICE_ID)
            .setContentTitle(getString(R.string.notification_timelapse_title))
            .setContentText(contentText)
            .setSubText("${session.capturedCount}/${session.targetPhotoCount}")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.action_timelapse_stop), stopPendingIntent)
            .setProgress(session.targetPhotoCount, session.capturedCount, false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun showVideoReadyNotification(videoFile: File, fps: Int = 30) {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            2,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS_ID)
            .setContentTitle("Time-Lapse Video Ready")
            .setContentText("Stitched ${fps}fps MP4 video created successfully (${videoFile.length() / 1024} KB)")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID + 1, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        _isServiceRunning.value = false
        TimelapseAlarmManager.cancelAlarms(this)
        TimelapseAlarmReceiver.releaseWakeLock()
        cameraManager.releaseResources()
        _currentSessionState.value = null
        Log.d(TAG, "TimelapseForegroundService destroyed and all resources released.")
    }
}
