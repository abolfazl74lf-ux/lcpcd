package com.example.ui.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiCopilotEngine
import com.example.data.ai.AiCopilotMessage
import com.example.data.ai.AiKeyVaultRepository
import com.example.data.ai.AiProviderId
import com.example.data.ai.AiProvidersRegistry
import com.example.data.ai.MessageSender
import com.example.data.db.BlockType
import com.example.data.db.DatabaseProvider
import com.example.data.db.LabNote
import com.example.data.db.NoteBlock
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiCopilotUiState(
    val messages: List<AiCopilotMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val currentInput: String = "",
    val activeProvider: AiProviderId = AiProviderId.GEMINI,
    val activeModel: String = "",
    val hasApiKey: Boolean = false,
    val showVaultModal: Boolean = false,
    val toastMessage: String? = null,
    // Exact 5 Voice Assistant States: Idle, Recording Audio..., Transcribing (STT)..., Thinking (LLM)..., Speaking (TTS)...
    val voiceAssistantState: VoiceAssistantState = VoiceAssistantState.IDLE,
    val activeVoiceTranscription: String = "",
    val voiceAmplitude: Float = 0f,
    val recordingDurationSec: Int = 0,
    val sttEndpointUrl: String = CloudVoiceConfig.DEFAULT_STT_URL,
    val ttsEndpointUrl: String = CloudVoiceConfig.DEFAULT_TTS_URL,
    // Compatibility fields
    val voiceRecordingState: VoiceRecordingState = VoiceRecordingState.IDLE,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.FA,
    val voiceRms: Float = 0f
)

class AiCopilotViewModel(application: Application) : AndroidViewModel(application) {

    private val vault = AiKeyVaultRepository.getInstance(application)
    private val engine = AiCopilotEngine(application)
    private val labNoteDao = DatabaseProvider.getDatabase(application).labNoteDao()

    // Cloud Voice Assistant Helpers
    val cloudAudioRecorder = CloudAudioRecorder(application)
    val cloudSttService = CloudSpeechToTextService()
    val cloudTtsPlayer = CloudTextToSpeechPlayer(application)

    // Legacy recognizer for text-mode dictation compatibility
    val voiceController = AiVoiceRecognitionController(application)

    private val _uiState = MutableStateFlow(AiCopilotUiState())
    val uiState: StateFlow<AiCopilotUiState> = _uiState.asStateFlow()

    private var voicePipelineJob: Job? = null
    private var amplitudeJob: Job? = null
    private var timerJob: Job? = null

    init {
        refreshActiveProvider()

        viewModelScope.launch {
            vault.activeProvider.collect {
                refreshActiveProvider()
            }
        }

        viewModelScope.launch {
            vault.lastUpdateTrigger.collect {
                refreshActiveProvider()
            }
        }

        // Welcome message
        val welcome = AiCopilotMessage(
            sender = MessageSender.COPILOT,
            text = "سلام! من دستیار هوشمند صوتی آزمایشگاه شما هستم. می‌توانید دکمه میکروفون را نگه دارید یا لمس کنید تا به صورت صوتی با من گفتگو کنید."
        )
        _uiState.update { it.copy(messages = listOf(welcome)) }
    }

    fun startVoiceAssistantRecording() {
        refreshActiveProvider()
        if (!_uiState.value.hasApiKey) {
            _uiState.update {
                it.copy(
                    showVaultModal = true,
                    toastMessage = "Please enter your personal ${AiProvidersRegistry.get(_uiState.value.activeProvider).name} API key first."
                )
            }
            return
        }

        stopTts()
        voicePipelineJob?.cancel()
        timerJob?.cancel()
        amplitudeJob?.cancel()

        try {
            cloudAudioRecorder.startRecording()
            _uiState.update {
                it.copy(
                    voiceAssistantState = VoiceAssistantState.RECORDING,
                    voiceRecordingState = VoiceRecordingState.RECORDING,
                    recordingDurationSec = 0,
                    activeVoiceTranscription = "",
                    toastMessage = null
                )
            }

            // Amplitude tracker for real-time waveform visualization
            amplitudeJob = viewModelScope.launch {
                while (cloudAudioRecorder.isRecording) {
                    val rawAmp = cloudAudioRecorder.getMaxAmplitude()
                    val normalized = (rawAmp / 32768f).coerceIn(0.05f, 1f)
                    _uiState.update { it.copy(voiceAmplitude = normalized, voiceRms = normalized) }
                    delay(80)
                }
            }

            // Duration counter
            timerJob = viewModelScope.launch {
                var seconds = 0
                while (cloudAudioRecorder.isRecording) {
                    delay(1000)
                    seconds++
                    _uiState.update { it.copy(recordingDurationSec = seconds) }
                }
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    voiceAssistantState = VoiceAssistantState.IDLE,
                    voiceRecordingState = VoiceRecordingState.IDLE,
                    toastMessage = "Error starting audio recorder: ${e.localizedMessage}"
                )
            }
        }
    }

    fun stopVoiceAssistantRecordingAndProcess() {
        if (_uiState.value.voiceAssistantState != VoiceAssistantState.RECORDING) return
        amplitudeJob?.cancel()
        timerJob?.cancel()

        val audioFile = cloudAudioRecorder.stopRecording()
        if (audioFile == null || !audioFile.exists() || audioFile.length() < 120L) {
            _uiState.update {
                it.copy(
                    voiceAssistantState = VoiceAssistantState.IDLE,
                    voiceRecordingState = VoiceRecordingState.IDLE,
                    toastMessage = "صدا به اندازه کافی ضبط نشد."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                voiceAssistantState = VoiceAssistantState.TRANSCRIBING,
                voiceRecordingState = VoiceRecordingState.IDLE
            )
        }

        voicePipelineJob?.cancel()
        voicePipelineJob = viewModelScope.launch {
            // 1. AI Speech-to-Text (STT) for Input
            val activeProvider = vault.activeProvider.value
            val sttKey = when {
                activeProvider == AiProviderId.GEMINI -> vault.getApiKey(AiProviderId.GEMINI)
                vault.getApiKey(AiProviderId.OPENAI).isNotBlank() -> vault.getApiKey(AiProviderId.OPENAI)
                else -> vault.getApiKey(activeProvider)
            }

            val sttResult = cloudSttService.transcribeAudio(
                audioFile = audioFile,
                apiKey = sttKey,
                sttEndpointUrl = _uiState.value.sttEndpointUrl,
                language = "fa"
            )

            val transcribedText = sttResult.getOrElse { error ->
                _uiState.update {
                    it.copy(
                        voiceAssistantState = VoiceAssistantState.IDLE,
                        toastMessage = "STT: ${error.localizedMessage ?: "خطا در تبدیل صدا به متن"}"
                    )
                }
                return@launch
            }

            val userMsg = AiCopilotMessage(
                sender = MessageSender.USER,
                text = transcribedText
            )
            _uiState.update {
                it.copy(
                    messages = it.messages + userMsg,
                    activeVoiceTranscription = transcribedText,
                    voiceAssistantState = VoiceAssistantState.THINKING
                )
            }

            // 2. LLM System Prompting for Voice Responses (strict conciseness without markdown)
            delay(350) // Space calls to avoid hitting sub-second burst rate limit on free tier
            val llmResponse = engine.generateVoiceAssistantResponse(transcribedText)
            _uiState.update {
                it.copy(
                    messages = it.messages + llmResponse
                )
            }

            if (llmResponse.isError || llmResponse.text.isBlank()) {
                _uiState.update {
                    it.copy(
                        voiceAssistantState = VoiceAssistantState.IDLE,
                        toastMessage = if (llmResponse.text.contains("high server demand", ignoreCase = true) || llmResponse.text.contains("quota", ignoreCase = true)) {
                            "سرور جمینای با تقاضای بالا روبرو شد. چند ثانیه بعد مجددا تلاش کنید."
                        } else null
                    )
                }
                return@launch
            }

            // 3. Online Text-to-Speech (TTS) Integration
            _uiState.update { it.copy(voiceAssistantState = VoiceAssistantState.SPEAKING) }
            val ttsKey = vault.getApiKey(AiProviderId.OPENAI)
            cloudTtsPlayer.playText(
                text = llmResponse.text,
                apiKey = ttsKey,
                ttsEndpointUrl = _uiState.value.ttsEndpointUrl,
                onStarted = {
                    _uiState.update { it.copy(voiceAssistantState = VoiceAssistantState.SPEAKING) }
                },
                onFinished = {
                    _uiState.update { it.copy(voiceAssistantState = VoiceAssistantState.IDLE) }
                },
                onError = { err ->
                    _uiState.update {
                        it.copy(
                            voiceAssistantState = VoiceAssistantState.IDLE,
                            toastMessage = "TTS: $err"
                        )
                    }
                }
            )
        }
    }

    fun cancelVoiceAssistant() {
        voicePipelineJob?.cancel()
        amplitudeJob?.cancel()
        timerJob?.cancel()
        cloudAudioRecorder.cancelRecording()
        cloudTtsPlayer.stop()
        _uiState.update {
            it.copy(
                voiceAssistantState = VoiceAssistantState.IDLE,
                voiceRecordingState = VoiceRecordingState.IDLE,
                activeVoiceTranscription = ""
            )
        }
    }

    fun stopTts() {
        cloudTtsPlayer.stop()
        if (_uiState.value.voiceAssistantState == VoiceAssistantState.SPEAKING) {
            _uiState.update { it.copy(voiceAssistantState = VoiceAssistantState.IDLE) }
        }
    }

    fun toggleVoiceAssistant() {
        when (_uiState.value.voiceAssistantState) {
            VoiceAssistantState.IDLE -> startVoiceAssistantRecording()
            VoiceAssistantState.RECORDING -> stopVoiceAssistantRecordingAndProcess()
            VoiceAssistantState.SPEAKING -> stopTts()
            VoiceAssistantState.TRANSCRIBING,
            VoiceAssistantState.THINKING -> cancelVoiceAssistant()
        }
    }

    fun setSttEndpoint(url: String) {
        _uiState.update { it.copy(sttEndpointUrl = url) }
    }

    fun setTtsEndpoint(url: String) {
        _uiState.update { it.copy(ttsEndpointUrl = url) }
    }

    // Traditional text chat input methods
    fun refreshActiveProvider() {
        val active = vault.activeProvider.value
        val model = vault.getSelectedModel(active)
        val key = vault.getApiKey(active)
        _uiState.update {
            it.copy(
                activeProvider = active,
                activeModel = model,
                hasApiKey = key.isNotBlank()
            )
        }
    }

    fun onInputChanged(text: String) {
        _uiState.update { it.copy(currentInput = text) }
    }

    fun setVaultModalOpen(isOpen: Boolean) {
        _uiState.update { it.copy(showVaultModal = isOpen) }
        if (!isOpen) {
            refreshActiveProvider()
        }
    }

    fun sendPrompt(promptText: String? = null) {
        val textToSend = (promptText ?: _uiState.value.currentInput).trim()
        if (textToSend.isBlank() || _uiState.value.isGenerating) return

        refreshActiveProvider()

        if (!_uiState.value.hasApiKey) {
            _uiState.update {
                it.copy(
                    showVaultModal = true,
                    toastMessage = "Please configure your ${AiProvidersRegistry.get(_uiState.value.activeProvider).name} API key."
                )
            }
            return
        }

        val userMsg = AiCopilotMessage(
            sender = MessageSender.USER,
            text = textToSend
        )

        _uiState.update {
            it.copy(
                messages = it.messages + userMsg,
                currentInput = "",
                isGenerating = true
            )
        }

        viewModelScope.launch {
            val response = engine.generateResponse(textToSend)
            _uiState.update {
                it.copy(
                    messages = it.messages + response,
                    isGenerating = false
                )
            }
        }
    }

    fun saveMessageToNotebook(message: AiCopilotMessage) {
        viewModelScope.launch {
            try {
                val title = "AI Lab Note - " + java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                val note = LabNote(
                    title = title,
                    blocks = listOf(
                        NoteBlock(
                            type = BlockType.TEXT,
                            textContent = message.text
                        )
                    )
                )
                labNoteDao.insertNote(note)
                _uiState.update { it.copy(toastMessage = "Saved to Lab Notebook! 📓") }
            } catch (e: Exception) {
                _uiState.update { it.copy(toastMessage = "Failed to save note: ${e.localizedMessage}") }
            }
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        cloudAudioRecorder.cancelRecording()
        cloudTtsPlayer.release()
        voiceController.destroy()
    }
}
