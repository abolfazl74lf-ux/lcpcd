package com.example.ui.wellness.timeline

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sin

object TimelineNotificationHelper {

    const val CHANNEL_ID = "lab_timeline_channel"
    private const val CHANNEL_NAME = "Lab Timeline & Protocol Alerts"
    private const val CHANNEL_DESC = "Real-time task start and completion alerts for laboratory protocols"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val existing = manager?.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                    enableLights(true)
                }
                manager?.createNotificationChannel(channel)
            }
        }
    }

    // ----------------------------------------------------
    // System Notifications
    // ----------------------------------------------------

    fun sendTaskStartNotification(context: Context, taskTitle: String, track: String, routineName: String) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        try {
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("🚀 Task Started: $taskTitle")
                .setContentText("$track • Active now in $routineName")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)

            val manager = NotificationManagerCompat.from(context)
            val notifId = (taskTitle.hashCode() and 0x7FFFFFFF) + 1000
            manager.notify(notifId, builder.build())
        } catch (_: Exception) {}
    }

    fun sendTaskEndNotification(context: Context, taskTitle: String, track: String, routineName: String) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        try {
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.checkbox_on_background)
                .setContentTitle("✅ Task Completed: $taskTitle")
                .setContentText("$track • Finished in $routineName")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)

            val manager = NotificationManagerCompat.from(context)
            val notifId = (taskTitle.hashCode() and 0x7FFFFFFF) + 2000
            manager.notify(notifId, builder.build())
        } catch (_: Exception) {}
    }

    fun sendSessionStartNotification(context: Context, routineName: String) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        try {
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("🔬 Lab Session Started: $routineName")
                .setContentText("Timeline timer running at T+00:00")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)

            val manager = NotificationManagerCompat.from(context)
            manager.notify(8881, builder.build())
        } catch (_: Exception) {}
    }

    fun sendSessionEndNotification(context: Context, routineName: String, completedCount: Int, totalCount: Int) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        try {
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.checkbox_on_background)
                .setContentTitle("🎉 Protocol Completed: $routineName")
                .setContentText("All scheduled tasks finished ($completedCount/$totalCount steps)")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)

            val manager = NotificationManagerCompat.from(context)
            manager.notify(8882, builder.build())
        } catch (_: Exception) {}
    }

    // ----------------------------------------------------
    // Combined Alerts (System Notification + Toast + Sound + Vibration)
    // ----------------------------------------------------

    fun notifyTaskStarted(
        context: Context,
        taskTitle: String,
        track: String,
        routineName: String,
        scope: CoroutineScope,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean
    ) {
        sendTaskStartNotification(context, taskTitle, track, routineName)
        showToast(context, "🚀 Task Started: $taskTitle ($track)", scope)

        if (soundEnabled) {
            playStartChime(scope)
        }
        if (vibrationEnabled) {
            triggerVibration(context, isCompletion = false)
        }
    }

    fun notifyTaskEnded(
        context: Context,
        taskTitle: String,
        track: String,
        routineName: String,
        scope: CoroutineScope,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean
    ) {
        sendTaskEndNotification(context, taskTitle, track, routineName)
        showToast(context, "✅ Task Completed: $taskTitle ($track)", scope)

        if (soundEnabled) {
            playCompletionChime(scope)
        }
        if (vibrationEnabled) {
            triggerVibration(context, isCompletion = true)
        }
    }

    fun notifySessionStarted(
        context: Context,
        routineName: String,
        scope: CoroutineScope,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean
    ) {
        sendSessionStartNotification(context, routineName)
        showToast(context, "🔬 Session Started: $routineName", scope)

        if (soundEnabled) {
            playStartChime(scope)
        }
        if (vibrationEnabled) {
            triggerVibration(context, isCompletion = false)
        }
    }

    fun notifySessionEnded(
        context: Context,
        routineName: String,
        completedCount: Int,
        totalCount: Int,
        scope: CoroutineScope,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean
    ) {
        sendSessionEndNotification(context, routineName, completedCount, totalCount)
        showToast(context, "🎉 Protocol Finished: $routineName ($completedCount/$totalCount)", scope)

        if (soundEnabled) {
            playCompletionChime(scope)
        }
        if (vibrationEnabled) {
            triggerVibration(context, isCompletion = true)
        }
    }

    fun showToast(context: Context, message: String, scope: CoroutineScope) {
        scope.launch(Dispatchers.Main) {
            try {
                Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {}
        }
    }

    // ----------------------------------------------------
    // Audio Chimes & Haptics
    // ----------------------------------------------------

    fun playStartChime(coroutineScope: CoroutineScope) {
        coroutineScope.launch(Dispatchers.Default) {
            try {
                // Rising chime: 587 Hz (D5) -> 880 Hz (A5)
                val tone1 = generateSineWave(587.33, 140, 0.45)
                val tone2 = generateSineWave(880.00, 220, 0.55)
                playAudioPcm(tone1 + tone2)
            } catch (_: Exception) {}
        }
    }

    fun playCompletionChime(coroutineScope: CoroutineScope) {
        coroutineScope.launch(Dispatchers.Default) {
            try {
                // Octave completion chime: 523.25 Hz (C5) -> 1046.50 Hz (C6)
                val tone1 = generateSineWave(523.25, 160, 0.5)
                val silence = ByteArray(800)
                val tone2 = generateSineWave(1046.50, 320, 0.6)
                playAudioPcm(tone1 + silence + tone2)
            } catch (_: Exception) {}
        }
    }

    fun triggerVibration(context: Context, isCompletion: Boolean = false) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    if (isCompletion) {
                        val timings = longArrayOf(0, 150, 100, 250)
                        val amplitudes = intArrayOf(0, 200, 0, 255)
                        vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                    } else {
                        vibrator.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE))
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(if (isCompletion) 300L else 180L)
                }
            }
        } catch (_: Exception) {}
    }

    private fun generateSineWave(freqHz: Double, durationMs: Int, volume: Double): ByteArray {
        val sampleRate = 44100
        val numSamples = (durationMs * sampleRate) / 1000
        val pcm = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            val fadeIn = if (i < 200) i / 200.0 else 1.0
            val fadeOut = if (i > numSamples - 300) (numSamples - i) / 300.0 else 1.0
            val envelope = fadeIn * fadeOut * volume

            val angle = 2.0 * Math.PI * i / (sampleRate / freqHz)
            val sample = (sin(angle) * 32767 * envelope).toInt().coerceIn(-32768, 32767).toShort()

            pcm[i * 2] = (sample.toInt() and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample.toInt() shr 8) and 0xFF).toByte()
        }
        return pcm
    }

    private fun playAudioPcm(pcm: ByteArray) {
        val sampleRate = 44100
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val audioFormat = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = AudioTrack.Builder()
            .setAudioAttributes(audioAttributes)
            .setAudioFormat(audioFormat)
            .setBufferSizeInBytes(pcm.size)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size / (sampleRate * 2.0) * 1000).toLong() + 50)
            track.stop()
            track.release()
        } catch (_: Exception) {
            try { track.release() } catch (_: Exception) {}
        }
    }
}
