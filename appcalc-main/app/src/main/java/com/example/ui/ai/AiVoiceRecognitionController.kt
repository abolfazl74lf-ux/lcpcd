package com.example.ui.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VoiceRecordingState {
    IDLE,
    RECORDING,
    PAUSED
}

enum class VoiceLanguage(val code: String, val displayLabel: String, val flag: String, val shortTag: String) {
    FA("fa-IR", "فارسی", "🇮🇷", "FA"),
    EN("en-US", "English", "🇺🇸", "EN")
}

class AiVoiceRecognitionController(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _recordingState = MutableStateFlow(VoiceRecordingState.IDLE)
    val recordingState: StateFlow<VoiceRecordingState> = _recordingState.asStateFlow()

    private val _currentLanguage = MutableStateFlow(VoiceLanguage.FA)
    val currentLanguage: StateFlow<VoiceLanguage> = _currentLanguage.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private var accumulatedText: String = ""
    private var currentPartial: String = ""
    private var isUserInitiatedStop = false
    private var silenceDebounceRunnable: Runnable? = null

    var onTextUpdated: ((String) -> Unit)? = null
    var onErrorOccurred: ((String) -> Unit)? = null

    fun setLanguage(lang: VoiceLanguage) {
        _currentLanguage.value = lang
        // If currently recording, restart with the new language
        if (_recordingState.value == VoiceRecordingState.RECORDING) {
            pause()
            resume()
        }
    }

    fun isAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun start(existingText: String = "") {
        accumulatedText = existingText.trim()
        currentPartial = ""
        isUserInitiatedStop = false
        _recordingState.value = VoiceRecordingState.RECORDING

        mainHandler.post {
            initAndStartListening()
        }
    }

    fun pause() {
        if (_recordingState.value != VoiceRecordingState.RECORDING) return
        _recordingState.value = VoiceRecordingState.PAUSED
        isUserInitiatedStop = true
        cancelSilenceDebounce()

        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {}
        }
    }

    fun resume() {
        if (_recordingState.value != VoiceRecordingState.PAUSED) return
        _recordingState.value = VoiceRecordingState.RECORDING
        isUserInitiatedStop = false

        mainHandler.post {
            initAndStartListening()
        }
    }

    fun stopAndFinish(): String {
        isUserInitiatedStop = true
        _recordingState.value = VoiceRecordingState.IDLE
        cancelSilenceDebounce()

        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (_: Exception) {}
        }

        val finalText = combineText(accumulatedText, currentPartial)
        accumulatedText = ""
        currentPartial = ""
        _rmsLevel.value = 0f
        return finalText
    }

    fun cancel() {
        isUserInitiatedStop = true
        _recordingState.value = VoiceRecordingState.IDLE
        cancelSilenceDebounce()

        mainHandler.post {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (_: Exception) {}
        }
        accumulatedText = ""
        currentPartial = ""
        _rmsLevel.value = 0f
    }

    private fun initAndStartListening() {
        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(createListener())
                }
            }

            val langCode = _currentLanguage.value.code
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langCode)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                // 5-second silence grace period to avoid premature cut-off on short breath/pause
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 10000L)
            }

            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _recordingState.value = VoiceRecordingState.IDLE
            onErrorOccurred?.invoke("Speech recognizer initialization error: ${e.message}")
        }
    }

    private fun createListener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}

            override fun onBeginningOfSpeech() {
                cancelSilenceDebounce()
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (_recordingState.value == VoiceRecordingState.RECORDING) {
                    _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                // Speech paused. Schedule debounce to allow breath/pause without immediate cutoff
                scheduleSilenceDebounce()
            }

            override fun onError(error: Int) {
                _rmsLevel.value = 0f
                if (isUserInitiatedStop || _recordingState.value != VoiceRecordingState.RECORDING) {
                    return
                }

                // If error is No Match or Client timeout during speech pause, auto-restart to stay continuous
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        mainHandler.postDelayed({
                            if (_recordingState.value == VoiceRecordingState.RECORDING && !isUserInitiatedStop) {
                                initAndStartListening()
                            }
                        }, 300)
                    }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                        mainHandler.postDelayed({
                            if (_recordingState.value == VoiceRecordingState.RECORDING && !isUserInitiatedStop) {
                                initAndStartListening()
                            }
                        }, 500)
                    }
                    else -> {
                        // For transient audio errors, attempt restart after brief delay
                        mainHandler.postDelayed({
                            if (_recordingState.value == VoiceRecordingState.RECORDING && !isUserInitiatedStop) {
                                initAndStartListening()
                            }
                        }, 600)
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                if (text.isNotBlank()) {
                    accumulatedText = combineText(accumulatedText, text)
                    currentPartial = ""
                    onTextUpdated?.invoke(accumulatedText)
                }

                // Continuous mode: if still in RECORDING state, restart listening for subsequent speech
                if (_recordingState.value == VoiceRecordingState.RECORDING && !isUserInitiatedStop) {
                    mainHandler.postDelayed({
                        if (_recordingState.value == VoiceRecordingState.RECORDING && !isUserInitiatedStop) {
                            initAndStartListening()
                        }
                    }, 250)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                if (text.isNotBlank()) {
                    currentPartial = text
                    val combined = combineText(accumulatedText, currentPartial)
                    onTextUpdated?.invoke(combined)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
    }

    private fun scheduleSilenceDebounce() {
        cancelSilenceDebounce()
        silenceDebounceRunnable = Runnable {
            if (_recordingState.value == VoiceRecordingState.RECORDING && !isUserInitiatedStop) {
                // Restart to keep continuous listening
                initAndStartListening()
            }
        }.also {
            mainHandler.postDelayed(it, 4500L) // 4.5s grace period
        }
    }

    private fun cancelSilenceDebounce() {
        silenceDebounceRunnable?.let { mainHandler.removeCallbacks(it) }
        silenceDebounceRunnable = null
    }

    private fun combineText(acc: String, part: String): String {
        return when {
            acc.isBlank() -> part
            part.isBlank() -> acc
            else -> "$acc $part"
        }
    }

    fun destroy() {
        cancel()
    }
}
