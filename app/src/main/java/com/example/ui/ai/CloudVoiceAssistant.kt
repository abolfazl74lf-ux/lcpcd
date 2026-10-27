package com.example.ui.ai

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Exact voice assistant states specified for UI visualization:
 * 'Idle', 'Recording Audio...', 'Transcribing (STT)...', 'Thinking (LLM)...', and 'Speaking (TTS)...'
 */
enum class VoiceAssistantState(val displayTitle: String) {
    IDLE("Idle"),
    RECORDING("Recording Audio..."),
    TRANSCRIBING("Transcribing (STT)..."),
    THINKING("Thinking (LLM)..."),
    SPEAKING("Speaking (TTS)...")
}

object CloudVoiceConfig {
    // 1. Online AI Speech-to-Text REST API (Whisper API placeholder)
    const val DEFAULT_STT_URL = "https://api.openai.com/v1/audio/transcriptions"

    // 2. Online Text-to-Speech REST API placeholder
    const val DEFAULT_TTS_URL = "https://api.example.com/tts?voice=shahrzad&text="

    // 3. Strict LLM System Prompting for Voice Responses
    const val STRICT_VOICE_SYSTEM_PROMPT =
        "You are a helpful laboratory assistant. Respond in Persian. " +
        "Your response will be read aloud by a Text-to-Speech engine. " +
        "Keep your answers extremely concise, conversational, and direct. " +
        "Do NOT use markdown, asterisks, bullet points, tables, or complex chemical formulas that are hard to pronounce. " +
        "Spell out numbers and units naturally."
}

/**
 * Audio recorder capturing microphone input into an M4A file in cache.
 */
class CloudAudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    var isRecording: Boolean = false
        private set

    fun startRecording(): File {
        stopRecording()
        val cacheDir = context.cacheDir
        val audioFile = File(cacheDir, "voice_input_${System.currentTimeMillis()}.m4a")
        currentFile = audioFile

        val newRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        newRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44100)
            setAudioEncodingBitRate(128000)
            setOutputFile(audioFile.absolutePath)
            prepare()
            start()
        }
        recorder = newRecorder
        isRecording = true
        return audioFile
    }

    fun stopRecording(): File? {
        if (!isRecording) return currentFile
        isRecording = false
        try {
            recorder?.stop()
        } catch (_: Exception) {}
        try {
            recorder?.release()
        } catch (_: Exception) {}
        recorder = null
        return currentFile
    }

    fun cancelRecording() {
        if (!isRecording) return
        isRecording = false
        try {
            recorder?.stop()
        } catch (_: Exception) {}
        try {
            recorder?.release()
        } catch (_: Exception) {}
        recorder = null
        currentFile?.delete()
        currentFile = null
    }

    fun getMaxAmplitude(): Int {
        return try {
            recorder?.maxAmplitude ?: 0
        } catch (_: Exception) {
            0
        }
    }
}

/**
 * Speech-to-Text service sending recorded audio to online REST STT API via OkHttp.
 */
class CloudSpeechToTextService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    suspend fun transcribeAudio(
        audioFile: File,
        apiKey: String,
        sttEndpointUrl: String = CloudVoiceConfig.DEFAULT_STT_URL,
        language: String = "fa"
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!audioFile.exists() || audioFile.length() == 0L) {
            return@withContext Result.failure(IllegalStateException("No audio recorded."))
        }

        // If Gemini API key is configured or default STT is used with Gemini key, transcribe natively with Gemini
        if (apiKey.startsWith("AIza") || sttEndpointUrl.contains("googleapis.com")) {
            return@withContext transcribeWithGemini(audioFile, apiKey, language)
        }

        try {
            val mediaType = "audio/m4a".toMediaType()
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    audioFile.name,
                    audioFile.asRequestBody(mediaType)
                )
                .addFormDataPart("model", "whisper-1")
                .addFormDataPart("language", language)
                .addFormDataPart("response_format", "json")
                .build()

            val reqBuilder = Request.Builder()
                .url(sttEndpointUrl)
                .post(requestBody)

            if (apiKey.isNotBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer $apiKey")
            }

            val response = client.newCall(reqBuilder.build()).execute()
            val bodyString = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                val errorMsg = try {
                    JSONObject(bodyString).optJSONObject("error")?.optString("message")
                        ?: "STT HTTP ${response.code}"
                } catch (_: Exception) {
                    "STT HTTP ${response.code}: $bodyString"
                }
                return@withContext Result.failure(RuntimeException(errorMsg))
            }

            val json = JSONObject(bodyString)
            val transcription = json.optString("text", "").trim()
            if (transcription.isBlank()) {
                Result.failure(RuntimeException("No speech recognized in audio."))
            } else {
                Result.success(transcription)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun transcribeWithGemini(
        audioFile: File,
        apiKey: String,
        language: String
    ): Result<String> {
        val candidates = listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.0-flash")
        var lastErr: String? = null

        for (candidateIndex in candidates.indices) {
            val candidateModel = candidates[candidateIndex]
            if (candidateIndex > 0) {
                try {
                    Thread.sleep(350L * candidateIndex)
                } catch (_: InterruptedException) {}
            }
            try {
                val audioBytes = audioFile.readBytes()
                val base64 = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
                val langInstruction = if (language == "fa") "Transcribe the spoken audio in Persian." else "Transcribe the spoken audio accurately."
                val url = com.example.data.ai.AiKeyVaultRepository.buildGeminiGenerateContentUrl(
                    model = candidateModel,
                    apiKey = apiKey
                )

                val payload = JSONObject().apply {
                    val contents = JSONArray().apply {
                        val turn = JSONObject().apply {
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("text", "$langInstruction Return ONLY the transcribed text, without any explanation, markdown, quotation marks, or extra notes.")
                                })
                                put(JSONObject().apply {
                                    put("inlineData", JSONObject().apply {
                                        put("mimeType", "audio/mp4")
                                        put("data", base64)
                                    })
                                })
                            })
                        }
                        put(turn)
                    }
                    put("contents", contents)
                    put("generationConfig", JSONObject().apply {
                        put("temperature", 0.0)
                        put("maxOutputTokens", 500)
                    })
                }

                val mediaType = "application/json; charset=utf-8".toMediaType()
                val req = Request.Builder()
                    .url(url)
                    .post(payload.toString().toRequestBody(mediaType))
                    .build()

                val response = client.newCall(req).execute()
                val bodyString = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    val errObj = try { JSONObject(bodyString).optJSONObject("error") } catch (_: Exception) { null }
                    val msg = errObj?.optString("message") ?: "Gemini STT HTTP ${response.code}"
                    lastErr = msg
                    val isOverload = response.code == 429 || response.code == 503 ||
                            msg.contains("overload", ignoreCase = true) ||
                            msg.contains("demand", ignoreCase = true) ||
                            msg.contains("exhaust", ignoreCase = true) ||
                            msg.contains("quota", ignoreCase = true)
                    if (isOverload && candidateIndex < candidates.lastIndex) {
                        continue
                    }
                    return Result.failure(RuntimeException(msg))
                }
                val root = JSONObject(bodyString)
                val candidatesArr = root.optJSONArray("candidates")
                if (candidatesArr != null && candidatesArr.length() > 0) {
                    val content = candidatesArr.getJSONObject(0).optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        val text = parts.getJSONObject(0).optString("text", "").trim()
                        if (text.isNotBlank()) {
                            return Result.success(text)
                        }
                    }
                }
            } catch (e: Exception) {
                lastErr = e.localizedMessage
                if (candidateIndex < candidates.lastIndex) continue
                return Result.failure(e)
            }
        }
        return Result.failure(RuntimeException(lastErr ?: "No speech recognized by Gemini."))
    }
}

/**
 * Text-to-Speech player that fetches audio from an online TTS REST API
 * and plays it smoothly using Android's MediaPlayer.
 */
class CloudTextToSpeechPlayer(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()
) {
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackTts: TextToSpeech? = null
    private var isFallbackInitialized = false

    init {
        // Initialize Android TextToSpeech as a graceful fallback if online server is placeholder/unreachable
        try {
            fallbackTts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val faLocale = Locale("fa")
                    val result = fallbackTts?.setLanguage(faLocale)
                    isFallbackInitialized = result != TextToSpeech.LANG_MISSING_DATA &&
                            result != TextToSpeech.LANG_NOT_SUPPORTED
                }
            }
        } catch (_: Exception) {}
    }

    suspend fun playText(
        text: String,
        apiKey: String = "",
        ttsEndpointUrl: String = CloudVoiceConfig.DEFAULT_TTS_URL,
        onStarted: () -> Unit = {},
        onFinished: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) = withContext(Dispatchers.IO) {
        stop()

        // If endpoint is the placeholder example URL or blank, use local TextToSpeech immediately
        val isPlaceholder = ttsEndpointUrl.contains("api.example.com") || ttsEndpointUrl.isBlank()
        if (isPlaceholder) {
            withContext(Dispatchers.Main) {
                speakLocally(text, onStarted, onFinished, onError)
            }
            return@withContext
        }

        try {
            val encodedText = URLEncoder.encode(text, "UTF-8")
            val fullUrl = if (ttsEndpointUrl.contains("text=")) {
                ttsEndpointUrl + encodedText
            } else {
                "$ttsEndpointUrl?voice=shahrzad&text=$encodedText"
            }

            val reqBuilder = Request.Builder()
                .url(fullUrl)
                .get()

            if (apiKey.isNotBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer $apiKey")
            }

            val response = client.newCall(reqBuilder.build()).execute()

            if (response.isSuccessful) {
                val audioBytes = response.body?.bytes()
                if (audioBytes != null && audioBytes.isNotEmpty()) {
                    val tempAudioFile = File(context.cacheDir, "tts_response_${System.currentTimeMillis()}.mp3")
                    FileOutputStream(tempAudioFile).use { it.write(audioBytes) }

                    withContext(Dispatchers.Main) {
                        playAudioFile(tempAudioFile, onStarted, onFinished, onError)
                    }
                    return@withContext
                }
            }

            // Fallback to local TextToSpeech
            withContext(Dispatchers.Main) {
                speakLocally(text, onStarted, onFinished, onError)
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                speakLocally(text, onStarted, onFinished, onError)
            }
        }
    }

    private fun speakLocally(
        text: String,
        onStarted: () -> Unit,
        onFinished: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (isFallbackInitialized && fallbackTts != null) {
            onStarted()
            fallbackTts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_id")
            val estDurationMs = (text.length * 70L).coerceIn(1200L, 10000L)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                onFinished()
            }, estDurationMs)
        } else {
            onFinished()
        }
    }

    private fun playAudioFile(
        file: File,
        onStarted: () -> Unit,
        onFinished: () -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    onStarted()
                    mp.start()
                }
                setOnCompletionListener { mp ->
                    mp.release()
                    mediaPlayer = null
                    file.delete()
                    onFinished()
                }
                setOnErrorListener { mp, what, extra ->
                    mp.release()
                    mediaPlayer = null
                    file.delete()
                    onError("MediaPlayer error: $what, $extra")
                    onFinished()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            file.delete()
            onError("Failed to initialize player: ${e.localizedMessage}")
            onFinished()
        }
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null

        try {
            fallbackTts?.stop()
        } catch (_: Exception) {}
    }

    fun release() {
        stop()
        try {
            fallbackTts?.shutdown()
        } catch (_: Exception) {}
        fallbackTts = null
    }
}
