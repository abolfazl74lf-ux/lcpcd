package com.example.ui.wellness.soundscapes

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Random
import kotlin.math.PI
import kotlin.math.sin

enum class SoundType(val title: String, val subtitle: String, val description: String) {
    ALPHA_BINAURAL("Alpha Waves (10 Hz)", "Calm Alertness & Pipetting", "200 Hz Left / 210 Hz Right. Synchronizes parietal-occipital alpha rhythm for smooth motor execution and stress reduction."),
    BETA_BINAURAL("Beta Waves (18 Hz)", "Analytical Data Processing", "200 Hz Left / 218 Hz Right. Stimulates active cognitive focus, statistical calculations and thesis writing."),
    THETA_BINAURAL("Theta Waves (6 Hz)", "Deep Insight & Flow State", "200 Hz Left / 206 Hz Right. Facilitates intuitive problem-solving and brainstorming novel hypotheses."),
    PINK_NOISE("Pink Noise (1/f)", "Fume Hood & Shaker Masker", "Equal energy per octave. Natural soothing waterfall acoustic masking for noisy laboratory rooms."),
    BROWN_NOISE("Brownian (Red) Noise", "Deep Bench Rumble Masking", "Low-frequency weighted rumble. Blocks unpredictable chatter and corridor footsteps."),
    WHITE_NOISE("White Noise", "Acoustic Shielding", "Full-spectrum equal energy noise. Complete isolation for intense manuscript review."),
    GENTLE_RAIN("Lab Rain Drops", "Calming Bench Ambiance", "Rhythmic modulated raindrop noise envelope creating a quiet, peaceful workspace.")
}

data class SoundscapeTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val soundType: SoundType? = null,
    val audioUri: Uri? = null,
    val isCustom: Boolean = false
) {
    companion object {
        fun fromPreset(soundType: SoundType): SoundscapeTrack {
            return SoundscapeTrack(
                id = soundType.name,
                title = soundType.title,
                subtitle = soundType.subtitle,
                description = soundType.description,
                soundType = soundType,
                isCustom = false
            )
        }
    }
}

data class SoundscapesUiState(
    val selectedTrack: SoundscapeTrack = SoundscapeTrack.fromPreset(SoundType.ALPHA_BINAURAL),
    val customTracks: List<SoundscapeTrack> = emptyList(),
    val isPlaying: Boolean = false,
    val volume: Float = 0.7f,
    val timerDurationMinutes: Int = 30, // 0 means continuous / infinite
    val timerSecondsRemaining: Int = 30 * 60
)

class SoundscapesViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SoundscapesUiState())
    val uiState: StateFlow<SoundscapesUiState> = _uiState.asStateFlow()

    private var audioTrack: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null
    private var synthesisJob: Job? = null
    private var timerJob: Job? = null
    private var appContext: Context? = null

    fun setContext(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    fun selectTrack(track: SoundscapeTrack, context: Context? = null) {
        if (context != null) {
            setContext(context)
        }
        val wasPlaying = _uiState.value.isPlaying
        if (wasPlaying) {
            stopAudio()
        }
        _uiState.update { it.copy(selectedTrack = track) }
        if (wasPlaying) {
            playAudio()
        }
    }

    fun addCustomTrack(uri: Uri, fileName: String, context: Context) {
        setContext(context)
        val cleanName = fileName.replace(Regex("\\.[^/.]+$"), "").ifBlank { "Local Audio Track" }
        val newTrack = SoundscapeTrack(
            id = "custom_${System.currentTimeMillis()}_${cleanName.hashCode()}",
            title = cleanName,
            subtitle = "Custom Track",
            description = "Imported local audio file for background laboratory sound masking and focus.",
            soundType = null,
            audioUri = uri,
            isCustom = true
        )

        _uiState.update { state ->
            val updatedCustom = state.customTracks + newTrack
            state.copy(
                customTracks = updatedCustom,
                selectedTrack = newTrack
            )
        }

        // Automatically start playing the newly imported track
        playAudio()
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        _uiState.update { it.copy(volume = clamped) }
        audioTrack?.setVolume(clamped)
        try {
            mediaPlayer?.setVolume(clamped, clamped)
        } catch (e: Exception) {
            // Ignore volume set error if released
        }
    }

    fun setTimerDuration(minutes: Int) {
        _uiState.update {
            it.copy(
                timerDurationMinutes = minutes,
                timerSecondsRemaining = if (minutes > 0) minutes * 60 else 0
            )
        }
    }

    fun togglePlay() {
        if (_uiState.value.isPlaying) {
            stopAudio()
        } else {
            playAudio()
        }
    }

    fun playAudio() {
        stopAudio()
        val currentTrack = _uiState.value.selectedTrack
        _uiState.update { it.copy(isPlaying = true) }

        // Start duration timer if configured
        if (_uiState.value.timerDurationMinutes > 0) {
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_uiState.value.timerSecondsRemaining > 0 && _uiState.value.isPlaying) {
                    delay(1000L)
                    _uiState.update {
                        val next = it.timerSecondsRemaining - 1
                        if (next <= 0) {
                            it.copy(timerSecondsRemaining = 0, isPlaying = false)
                        } else {
                            it.copy(timerSecondsRemaining = next)
                        }
                    }
                }
                if (_uiState.value.timerSecondsRemaining <= 0) {
                    stopAudio()
                }
            }
        }

        // If it's a custom track with a Uri, play using MediaPlayer
        if (currentTrack.isCustom && currentTrack.audioUri != null && appContext != null) {
            try {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(appContext!!, currentTrack.audioUri)
                    isLooping = true
                    setVolume(_uiState.value.volume, _uiState.value.volume)
                    prepare()
                    start()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.update { it.copy(isPlaying = false) }
            }
            return
        }

        // Otherwise, synthesize preset sound in background AudioTrack
        val soundType = currentTrack.soundType ?: SoundType.ALPHA_BINAURAL

        synthesisJob = viewModelScope.launch(Dispatchers.Default) {
            val sampleRate = 44100
            val channelConfig = AudioFormat.CHANNEL_OUT_STEREO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT
            val minBuf = AudioTrack.getMinBufferSize(sampleRate, channelConfig, audioFormat)
            val bufferSize = maxOf(minBuf, 8192)

            val track = AudioTrack(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(audioFormat)
                    .setChannelMask(channelConfig)
                    .build(),
                bufferSize,
                AudioTrack.MODE_STREAM,
                AudioManager.AUDIO_SESSION_ID_GENERATE
            )
            audioTrack = track
            track.setVolume(_uiState.value.volume)
            track.play()

            val pcmBuffer = ShortArray(bufferSize)
            val random = Random()

            var leftPhase = 0.0
            var rightPhase = 0.0

            // Pink noise filter state
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var b3 = 0.0
            var b4 = 0.0
            var b5 = 0.0
            var b6 = 0.0

            // Brown noise state
            var brownSample = 0.0

            val leftFreq: Double
            val rightFreq: Double
            when (soundType) {
                SoundType.ALPHA_BINAURAL -> {
                    leftFreq = 200.0
                    rightFreq = 210.0
                }
                SoundType.BETA_BINAURAL -> {
                    leftFreq = 200.0
                    rightFreq = 218.0
                }
                SoundType.THETA_BINAURAL -> {
                    leftFreq = 200.0
                    rightFreq = 206.0
                }
                else -> {
                    leftFreq = 0.0
                    rightFreq = 0.0
                }
            }

            try {
                while (isActive && _uiState.value.isPlaying) {
                    val frameCount = pcmBuffer.size / 2
                    for (i in 0 until frameCount) {
                        var leftSample = 0.0
                        var rightSample = 0.0

                        when (soundType) {
                            SoundType.ALPHA_BINAURAL, SoundType.BETA_BINAURAL, SoundType.THETA_BINAURAL -> {
                                leftSample = sin(leftPhase)
                                rightSample = sin(rightPhase)
                                leftPhase += 2.0 * PI * leftFreq / sampleRate
                                rightPhase += 2.0 * PI * rightFreq / sampleRate
                                if (leftPhase > 2.0 * PI) leftPhase -= 2.0 * PI
                                if (rightPhase > 2.0 * PI) rightPhase -= 2.0 * PI
                            }
                            SoundType.PINK_NOISE -> {
                                val white = random.nextDouble() * 2.0 - 1.0
                                b0 = 0.99886 * b0 + white * 0.0555179
                                b1 = 0.99332 * b1 + white * 0.0750759
                                b2 = 0.96900 * b2 + white * 0.1538520
                                b3 = 0.86650 * b3 + white * 0.3104856
                                b4 = 0.55000 * b4 + white * 0.5329522
                                b5 = -0.7616 * b5 - white * 0.0168980
                                val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.11
                                b6 = white * 0.115926
                                leftSample = pink
                                rightSample = pink
                            }
                            SoundType.BROWN_NOISE -> {
                                val white = random.nextDouble() * 2.0 - 1.0
                                brownSample = (brownSample + (0.02 * white)) / 1.02
                                val brown = brownSample * 3.5
                                leftSample = brown
                                rightSample = brown
                            }
                            SoundType.WHITE_NOISE -> {
                                val white = (random.nextDouble() * 2.0 - 1.0) * 0.3
                                leftSample = white
                                rightSample = white
                            }
                            SoundType.GENTLE_RAIN -> {
                                val white = random.nextDouble() * 2.0 - 1.0
                                b0 = 0.998 * b0 + white * 0.05
                                b1 = 0.99 * b1 + white * 0.07
                                val rainNoise = (b0 + b1) * 0.25
                                // Random water drop pulse
                                val drop = if (random.nextInt(1000) < 2) (random.nextDouble() * 0.6) else 0.0
                                leftSample = (rainNoise + drop).coerceIn(-1.0, 1.0)
                                rightSample = (rainNoise - drop).coerceIn(-1.0, 1.0)
                            }
                        }

                        // Convert float (-1.0 to 1.0) to 16-bit PCM (-32767 to 32767)
                        val amp = 14000.0 // comfortable baseline
                        pcmBuffer[i * 2] = (leftSample.coerceIn(-1.0, 1.0) * amp).toInt().toShort()
                        pcmBuffer[i * 2 + 1] = (rightSample.coerceIn(-1.0, 1.0) * amp).toInt().toShort()
                    }
                    track.write(pcmBuffer, 0, pcmBuffer.size)
                }
            } catch (e: Exception) {
                // Ignore stream cancellation
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (e: Exception) {
                    // Safe release
                }
            }
        }
    }

    fun stopAudio() {
        _uiState.update { it.copy(isPlaying = false) }
        synthesisJob?.cancel()
        synthesisJob = null
        timerJob?.cancel()
        timerJob = null

        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            // Ignore
        }
        audioTrack = null

        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {
            // Ignore
        }
        mediaPlayer = null
    }

    override fun onCleared() {
        super.onCleared()
        stopAudio()
    }
}
