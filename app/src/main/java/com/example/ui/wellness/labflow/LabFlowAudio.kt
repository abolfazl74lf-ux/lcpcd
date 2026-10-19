package com.example.ui.wellness.labflow

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class LabFlowAudioSynthesizer {

    private val scope = CoroutineScope(Dispatchers.Default)
    private val sampleRate = 44100

    fun playClampSnap() {
        scope.launch {
            try {
                // Short crisp wooden/glass Keck clamp snap (35ms)
                val durationMs = 35
                val numSamples = (sampleRate * durationMs) / 1000
                val samples = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val decay = exp(-t * 120.0)
                    // High-frequency transient + resonance
                    val snap = sin(2.0 * PI * 2200.0 * t) * 0.6 + sin(2.0 * PI * 3400.0 * t) * 0.4
                    samples[i] = (snap * decay * Short.MAX_VALUE * 0.7).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                playPcm(samples)
            } catch (_: Exception) {}
        }
    }

    fun playLiquidDrip() {
        scope.launch {
            try {
                // Water bloop / drip frequency sweep (500Hz -> 900Hz, 80ms)
                val durationMs = 80
                val numSamples = (sampleRate * durationMs) / 1000
                val samples = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val freq = 450.0 + 500.0 * (i.toDouble() / numSamples)
                    val decay = exp(-t * 40.0)
                    val value = sin(2.0 * PI * freq * t)
                    samples[i] = (value * decay * Short.MAX_VALUE * 0.75).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                playPcm(samples)
            } catch (_: Exception) {}
        }
    }

    fun playLeakWarning() {
        scope.launch {
            try {
                // Gentle bubbling/hissing acoustic pulse
                val durationMs = 180
                val numSamples = (sampleRate * durationMs) / 1000
                val samples = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val noise = (Math.random() * 2.0 - 1.0) * 0.5
                    val lowTone = sin(2.0 * PI * 180.0 * t) * 0.5
                    val decay = exp(-t * 12.0)
                    samples[i] = ((noise + lowTone) * decay * Short.MAX_VALUE * 0.6).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                playPcm(samples)
            } catch (_: Exception) {}
        }
    }

    fun playSuccessChime() {
        scope.launch {
            try {
                // Ascending bright laboratory victory chime: C5 (523), E5 (659), G5 (784), C6 (1046)
                val notes = listOf(523.25, 659.25, 783.99, 1046.50)
                val noteDurationMs = 120
                val totalDurationMs = noteDurationMs * notes.size + 200
                val numSamples = (sampleRate * totalDurationMs) / 1000
                val samples = ShortArray(numSamples)

                notes.forEachIndexed { noteIndex, freq ->
                    val startSample = (noteIndex * noteDurationMs * sampleRate) / 1000
                    val noteSamples = (sampleRate * (totalDurationMs - (noteIndex * noteDurationMs))) / 1000
                    for (i in 0 until noteSamples) {
                        val sampleIdx = startSample + i
                        if (sampleIdx >= numSamples) break
                        val t = i.toDouble() / sampleRate
                        val decay = exp(-t * 8.0)
                        val wave = (sin(2.0 * PI * freq * t) + 0.3 * sin(2.0 * PI * freq * 2.0 * t))
                        val currentVal = samples[sampleIdx].toInt()
                        val added = (wave * decay * Short.MAX_VALUE * 0.35).toInt()
                        samples[sampleIdx] = (currentVal + added).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                }
                playPcm(samples)
            } catch (_: Exception) {}
        }
    }

    private fun playPcm(samples: ShortArray) {
        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack.write(samples, 0, samples.size)
        audioTrack.play()
    }
}
