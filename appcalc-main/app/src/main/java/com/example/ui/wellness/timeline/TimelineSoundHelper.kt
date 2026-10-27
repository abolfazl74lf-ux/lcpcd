package com.example.ui.wellness.timeline

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.sin

object TimelineSoundHelper {

    fun playStartChime(context: Context, coroutineScope: CoroutineScope) {
        coroutineScope.launch(Dispatchers.Default) {
            try {
                // Rising chime: 587 Hz (D5) -> 880 Hz (A5)
                val tone1 = generateSineWave(587.33, 140, 0.45)
                val tone2 = generateSineWave(880.00, 220, 0.55)
                playAudioPcm(tone1 + tone2)
            } catch (_: Exception) {
                // Ignore audio failure gracefully
            }
        }
    }

    fun playCompletionChime(context: Context, coroutineScope: CoroutineScope) {
        coroutineScope.launch(Dispatchers.Default) {
            try {
                // Octave completion chime: 523.25 Hz (C5) -> 1046.50 Hz (C6) as requested
                val tone1 = generateSineWave(523.25, 160, 0.5)
                val silence = ByteArray(800) // slight separation
                val tone2 = generateSineWave(1046.50, 320, 0.6)
                playAudioPcm(tone1 + silence + tone2)
            } catch (_: Exception) {
                // Ignore audio failure gracefully
            }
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
                        // Double pulse for completion
                        val timings = longArrayOf(0, 150, 100, 250)
                        val amplitudes = intArrayOf(0, 200, 0, 255)
                        vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                    } else {
                        // Single pulse for start
                        vibrator.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE))
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(if (isCompletion) 300L else 180L)
                }
            }
        } catch (_: Exception) {
            // Ignore vibration failure
        }
    }

    private fun generateSineWave(freqHz: Double, durationMs: Int, volume: Double): ByteArray {
        val sampleRate = 44100
        val numSamples = (durationMs * sampleRate) / 1000
        val pcm = ByteArray(numSamples * 2)

        for (i in 0 until numSamples) {
            // Add slight linear fade in/out to avoid popping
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
            // Wait for duration then release
            Thread.sleep((pcm.size / (sampleRate * 2.0) * 1000).toLong() + 50)
            track.stop()
            track.release()
        } catch (_: Exception) {
            try { track.release() } catch (_: Exception) {}
        }
    }
}
