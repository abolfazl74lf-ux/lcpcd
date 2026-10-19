package com.example.ui.ai.spectra

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiKeyVaultRepository
import com.example.data.ai.AiProviderId
import com.example.data.db.BlockType
import com.example.data.db.DatabaseProvider
import com.example.data.db.LabNote
import com.example.data.db.NoteBlock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * UI States for Spectra Auto-Interpreter:
 * Idle, ImageSelected, Analyzing, Success (holding the parsed markdown text), and Error.
 */
sealed interface SpectraVisionState {
    data object Idle : SpectraVisionState

    data class ImageSelected(
        val imageUri: Uri? = null,
        val imageBitmap: Bitmap? = null,
        val base64Data: String,
        val sampleTitle: String = "Spectrum Image"
    ) : SpectraVisionState

    data class Analyzing(
        val imageUri: Uri? = null,
        val imageBitmap: Bitmap? = null,
        val progressStage: String = "Scanning spectral peaks & baseline..."
    ) : SpectraVisionState

    data class Success(
        val analysisMarkdown: String,
        val imageUri: Uri? = null,
        val imageBitmap: Bitmap? = null,
        val techniqueDetected: String = "Spectroscopic Analysis"
    ) : SpectraVisionState

    data class Error(
        val errorMessage: String,
        val imageUri: Uri? = null,
        val imageBitmap: Bitmap? = null
    ) : SpectraVisionState
}

enum class SpectrumTechnique(val label: String, val promptHint: String) {
    AUTO_DETECT("Auto-Detect", "Determine the analytical technique automatically (NMR, IR, Mass Spec, UV-Vis, or TLC/HPLC)."),
    NMR_1H("¹H-NMR", "Focus on chemical shifts (δ in ppm), multiplicity/splitting (singlet, doublet, triplet, multiplet), coupling constants (J values), and integration ratios."),
    NMR_13C("¹³C-NMR / DEPT", "Focus on distinct carbon chemical shifts, quaternary vs CH/CH2/CH3 signals, and characteristic functional group ranges."),
    FT_IR("FT-IR", "Identify characteristic wavenumber bands (cm⁻¹), such as O-H/N-H stretch (3200-3600 cm⁻¹), C=O carbonyl (1680-1750 cm⁻¹), C=C, fingerprint region, and functional groups."),
    MASS_SPEC("Mass Spec (MS)", "Analyze the molecular ion peak [M]⁺, base peak, characteristic fragmentation patterns, and isotope abundance (e.g. M+2 for Cl/Br)."),
    CHROMATOGRAPHY("TLC / HPLC / GC", "Identify retention times, peak areas, retention factor (Rf values), and purity estimation.")
}

class SpectraVisionViewModel(application: Application) : AndroidViewModel(application) {

    private val vault = AiKeyVaultRepository.getInstance(application)
    private val labNoteDao = DatabaseProvider.getDatabase(application).labNoteDao()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _uiState = MutableStateFlow<SpectraVisionState>(SpectraVisionState.Idle)
    val uiState: StateFlow<SpectraVisionState> = _uiState.asStateFlow()

    private val _selectedTechnique = MutableStateFlow(SpectrumTechnique.AUTO_DETECT)
    val selectedTechnique: StateFlow<SpectrumTechnique> = _selectedTechnique.asStateFlow()

    private val _userNotesPrompt = MutableStateFlow("")
    val userNotesPrompt: StateFlow<String> = _userNotesPrompt.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Configurable API endpoint (defaulting to OpenAI chat completions placeholder)
    private val _visionApiEndpoint = MutableStateFlow("https://api.openai.com/v1/chat/completions")
    val visionApiEndpoint: StateFlow<String> = _visionApiEndpoint.asStateFlow()

    companion object {
        const val DEFAULT_OPENAI_VISION_URL = "https://api.openai.com/v1/chat/completions"
        const val STRICT_SYSTEM_PROMPT =
            "You are an expert analytical chemist and spectroscopist. " +
            "Analyze the provided image, which is a chemical analysis result (e.g., NMR, IR, Mass Spec, Chromatography, or a lab test). " +
            "Identify the key peaks, values, or visual markers. " +
            "Explain what they signify and deduce the potential chemical structure, purity, or conclusion. " +
            "Be precise, scientific, and format your response cleanly."
    }

    fun setTechnique(technique: SpectrumTechnique) {
        _selectedTechnique.value = technique
    }

    fun setUserNotes(notes: String) {
        _userNotesPrompt.value = notes
    }

    fun setVisionApiEndpoint(url: String) {
        _visionApiEndpoint.value = url.trim()
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun resetToIdle() {
        _uiState.value = SpectraVisionState.Idle
    }

    /**
     * Handles image picked from gallery via URI.
     */
    fun onImageSelectedFromGallery(uri: Uri) {
        viewModelScope.launch {
            try {
                val context = getApplication<Application>()
                val bitmap = loadBitmapFromUri(context, uri)
                if (bitmap != null) {
                    val (resizedBitmap, base64) = resizeAndEncodeBitmap(bitmap, maxDimension = 1200)
                    _uiState.value = SpectraVisionState.ImageSelected(
                        imageUri = uri,
                        imageBitmap = resizedBitmap,
                        base64Data = base64,
                        sampleTitle = "Gallery Spectrum"
                    )
                } else {
                    _uiState.value = SpectraVisionState.Error("Unable to decode selected image file.")
                }
            } catch (e: Exception) {
                _uiState.value = SpectraVisionState.Error("Failed to load image: ${e.localizedMessage}")
            }
        }
    }

    /**
     * Handles photo captured directly from camera preview Bitmap.
     */
    fun onImageCapturedFromCamera(bitmap: Bitmap) {
        viewModelScope.launch {
            try {
                val (resizedBitmap, base64) = resizeAndEncodeBitmap(bitmap, maxDimension = 1200)
                _uiState.value = SpectraVisionState.ImageSelected(
                    imageUri = null,
                    imageBitmap = resizedBitmap,
                    base64Data = base64,
                    sampleTitle = "Camera Capture"
                )
            } catch (e: Exception) {
                _uiState.value = SpectraVisionState.Error("Failed to process photo: ${e.localizedMessage}")
            }
        }
    }

    /**
     * Loads a built-in synthetic spectrum sample (NMR, IR, or MS) for instant testing.
     */
    fun loadSampleSpectrum(technique: SpectrumTechnique) {
        viewModelScope.launch {
            _selectedTechnique.value = technique
            val bitmap = generateSampleSpectrumBitmap(technique)
            val (resized, base64) = resizeAndEncodeBitmap(bitmap)
            _uiState.value = SpectraVisionState.ImageSelected(
                imageUri = null,
                imageBitmap = resized,
                base64Data = base64,
                sampleTitle = "Sample ${technique.label} Spectrum"
            )
        }
    }

    /**
     * Helper to resize image and convert Bitmap to Base64 encoded string.
     */
    fun resizeAndEncodeBitmap(bitmap: Bitmap, maxDimension: Int = 1024): Pair<Bitmap, String> {
        val width = bitmap.width
        val height = bitmap.height

        val scale = if (width > maxDimension || height > maxDimension) {
            val maxSide = maxOf(width, height).toFloat()
            maxDimension / maxSide
        } else {
            1f
        }

        val targetWidth = (width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (height * scale).toInt().coerceAtLeast(1)

        val scaledBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
        } else {
            bitmap
        }

        val outputStream = ByteArrayOutputStream()
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        val byteArray = outputStream.toByteArray()
        val base64String = Base64.encodeToString(byteArray, Base64.NO_WRAP)

        return Pair(scaledBitmap, base64String)
    }

    private suspend fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        var inputStream: InputStream? = null
        try {
            inputStream = context.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inputStream)
        } catch (_: Exception) {
            null
        } finally {
            try {
                inputStream?.close()
            } catch (_: Exception) {}
        }
    }

    /**
     * Sends multimodal request (Base64 Image + Text Prompt) to Vision LLM API.
     */
    fun analyzeSpectrum() {
        val currentState = _uiState.value
        if (currentState !is SpectraVisionState.ImageSelected &&
            currentState !is SpectraVisionState.Error &&
            currentState !is SpectraVisionState.Success
        ) {
            return
        }

        val base64Data = when (currentState) {
            is SpectraVisionState.ImageSelected -> currentState.base64Data
            is SpectraVisionState.Success -> {
                val bmp = currentState.imageBitmap
                if (bmp != null) resizeAndEncodeBitmap(bmp).second else return
            }
            is SpectraVisionState.Error -> {
                val bmp = currentState.imageBitmap
                if (bmp != null) resizeAndEncodeBitmap(bmp).second else return
            }
            else -> return
        }

        val currentUri = when (currentState) {
            is SpectraVisionState.ImageSelected -> currentState.imageUri
            is SpectraVisionState.Success -> currentState.imageUri
            is SpectraVisionState.Error -> currentState.imageUri
            else -> null
        }

        val currentBitmap = when (currentState) {
            is SpectraVisionState.ImageSelected -> currentState.imageBitmap
            is SpectraVisionState.Success -> currentState.imageBitmap
            is SpectraVisionState.Error -> currentState.imageBitmap
            else -> null
        }

        _uiState.value = SpectraVisionState.Analyzing(
            imageUri = currentUri,
            imageBitmap = currentBitmap,
            progressStage = "Analyzing spectral markers & peaks..."
        )

        viewModelScope.launch {
            try {
                val analysisResult = executeMultimodalVisionCall(
                    base64Image = base64Data,
                    technique = _selectedTechnique.value,
                    userNotes = _userNotesPrompt.value
                )

                _uiState.value = SpectraVisionState.Success(
                    analysisMarkdown = analysisResult,
                    imageUri = currentUri,
                    imageBitmap = currentBitmap,
                    techniqueDetected = _selectedTechnique.value.label
                )
            } catch (e: Exception) {
                _uiState.value = SpectraVisionState.Error(
                    errorMessage = e.localizedMessage ?: "Unknown spectral analysis error occurred.",
                    imageUri = currentUri,
                    imageBitmap = currentBitmap
                )
            }
        }
    }

    private suspend fun executeMultimodalVisionCall(
        base64Image: String,
        technique: SpectrumTechnique,
        userNotes: String
    ): String = withContext(Dispatchers.IO) {
        val promptBuilder = StringBuilder()
        promptBuilder.append("Please analyze the attached chemical spectrum or analytical result.\n")
        if (technique != SpectrumTechnique.AUTO_DETECT) {
            promptBuilder.append("Technique hint: ${technique.label} (${technique.promptHint})\n")
        }
        if (userNotes.isNotBlank()) {
            promptBuilder.append("User Context / Suspected Molecule: $userNotes\n")
        }
        promptBuilder.append("\nPlease detail:\n")
        promptBuilder.append("1. **Technique Identification & Spectrum Quality**\n")
        promptBuilder.append("2. **Key Detected Peaks & Values** (chemical shifts, wavenumbers, m/z, or Rf)\n")
        promptBuilder.append("3. **Functional Group & Structural Assignments**\n")
        promptBuilder.append("4. **Proposed Chemical Structure & Formula**\n")
        promptBuilder.append("5. **Purity & Spectroscopic Conclusion**")

        val userPrompt = promptBuilder.toString()

        // Determine API key and provider configuration
        val activeProvider = vault.activeProvider.value
        val geminiKey = vault.getApiKey(AiProviderId.GEMINI)
        val openAiKey = vault.getApiKey(AiProviderId.OPENAI)
        val endpoint = _visionApiEndpoint.value.trim()

        // 1. If Gemini key is available (either active provider is Gemini, or OpenAI key is empty and Gemini key exists)
        if (geminiKey.isNotBlank() && (activeProvider == AiProviderId.GEMINI || openAiKey.isBlank())) {
            return@withContext callGeminiVisionApi(geminiKey, base64Image, userPrompt)
        }

        // 2. If OpenAI key is present or custom OpenAI-compatible endpoint specified
        if (openAiKey.isNotBlank() || (endpoint.isNotBlank() && endpoint != DEFAULT_OPENAI_VISION_URL)) {
            val resolvedKey = if (openAiKey.isNotBlank()) openAiKey else geminiKey
            return@withContext callOpenAiVisionApi(endpoint, resolvedKey, base64Image, userPrompt)
        }

        // 3. Fallback to Gemini if any key exists
        if (geminiKey.isNotBlank()) {
            return@withContext callGeminiVisionApi(geminiKey, base64Image, userPrompt)
        }

        throw IllegalStateException("No AI API Key found. Please open AI Key Vault (🔑) and enter your Gemini API Key or OpenAI Key.")
    }

    private fun callOpenAiVisionApi(
        endpointUrl: String,
        apiKey: String,
        base64Image: String,
        userPrompt: String
    ): String {
        val payload = JSONObject().apply {
            put("model", "gpt-4o")
            val messages = JSONArray().apply {
                // System message
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", STRICT_SYSTEM_PROMPT)
                })

                // User multimodal message
                put(JSONObject().apply {
                    put("role", "user")
                    val contentArray = JSONArray().apply {
                        put(JSONObject().apply {
                            put("type", "text")
                            put("text", userPrompt)
                        })
                        put(JSONObject().apply {
                            put("type", "image_url")
                            put("image_url", JSONObject().apply {
                                put("url", "data:image/jpeg;base64,$base64Image")
                            })
                        })
                    }
                    put("content", contentArray)
                })
            }
            put("messages", messages)
            put("max_tokens", 2048)
            put("temperature", 0.2)
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = payload.toString().toRequestBody(mediaType)
        val reqBuilder = Request.Builder()
            .url(endpointUrl)
            .post(requestBody)

        if (apiKey.isNotBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer $apiKey")
        }

        httpClient.newCall(reqBuilder.build()).execute().use { response ->
            val bodyString = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                val errMessage = try {
                    JSONObject(bodyString).optJSONObject("error")?.optString("message")
                        ?: "HTTP ${response.code}: $bodyString"
                } catch (_: Exception) {
                    "HTTP ${response.code}: $bodyString"
                }
                throw RuntimeException("Vision API Error: $errMessage")
            }

            val json = JSONObject(bodyString)
            val choices = json.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                val firstChoice = choices.getJSONObject(0)
                val msg = firstChoice.optJSONObject("message")
                val text = msg?.optString("content") ?: ""
                if (text.isNotBlank()) return text
            }
            return "No content returned from Vision model."
        }
    }

    private fun getGeminiVisionCandidateModels(): List<String> {
        val configured = vault.getSelectedModel(AiProviderId.GEMINI).trim()
        val candidates = mutableListOf<String>()

        // Map configured model to valid multimodal models
        if (configured.isNotBlank()) {
            when (configured) {
                "gemini-2.5-flash", "gemini-3.8-flash", "gemini-3.5-flash" -> {
                    candidates.add("gemini-flash-latest")
                    candidates.add("gemini-3.1-flash-lite-preview")
                    candidates.add("gemini-3.5-flash")
                }
                "gemini-flash-latest" -> {
                    candidates.add("gemini-flash-latest")
                    candidates.add("gemini-3.1-flash-lite-preview")
                    candidates.add("gemini-3.5-flash")
                }
                "gemini-3.1-flash-lite-preview" -> {
                    candidates.add("gemini-3.1-flash-lite-preview")
                    candidates.add("gemini-flash-latest")
                    candidates.add("gemini-3.5-flash")
                }
                "gemini-3.1-pro-preview" -> {
                    candidates.add("gemini-3.1-pro-preview")
                    candidates.add("gemini-flash-latest")
                    candidates.add("gemini-3.1-flash-lite-preview")
                }
                else -> {
                    // Normalize any legacy -image postfixes if user typed them
                    val clean = configured.replace("-image", "")
                    if (clean.isNotBlank()) candidates.add(clean)
                }
            }
        }

        // Standard high-capacity fallback cascade
        val defaults = listOf(
            "gemini-flash-latest",
            "gemini-3.1-flash-lite-preview",
            "gemini-3.5-flash",
            "gemini-3.1-pro-preview"
        )
        for (m in defaults) {
            if (!candidates.contains(m)) {
                candidates.add(m)
            }
        }
        return candidates
    }

    private fun callGeminiVisionApi(apiKey: String, base64Image: String, userPrompt: String): String {
        val candidateModels = getGeminiVisionCandidateModels()
        var lastException: Exception? = null

        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().put("text", STRICT_SYSTEM_PROMPT))
                })
            })

            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", userPrompt))
                        put(JSONObject().apply {
                            put("inlineData", JSONObject().apply {
                                put("mimeType", "image/jpeg")
                                put("data", base64Image)
                            })
                        })
                    })
                })
            })

            put("generationConfig", JSONObject().apply {
                put("temperature", 0.2)
                put("maxOutputTokens", 2048)
            })
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = payload.toString().toRequestBody(mediaType)

        for ((index, candidateModel) in candidateModels.withIndex()) {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$candidateModel:generateContent?key=$apiKey"
            val request = Request.Builder().url(url).post(requestBody).build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val bodyString = response.body?.string() ?: ""

                    if (response.isSuccessful) {
                        val root = JSONObject(bodyString)
                        val candidates = root.optJSONArray("candidates")
                        if (candidates != null && candidates.length() > 0) {
                            val content = candidates.getJSONObject(0).optJSONObject("content")
                            val parts = content?.optJSONArray("parts")
                            if (parts != null && parts.length() > 0) {
                                val text = parts.getJSONObject(0).optString("text", "")
                                if (text.isNotBlank()) {
                                    return text
                                }
                            }
                        }
                    }

                    // Check for rate limit, quota exhaustion or overload
                    val isRateLimited = response.code == 429 ||
                            response.code == 503 ||
                            response.code == 500 ||
                            response.code == 504 ||
                            bodyString.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
                            bodyString.contains("overloaded", ignoreCase = true) ||
                            bodyString.contains("quota", ignoreCase = true) ||
                            bodyString.contains("high demand", ignoreCase = true)

                    val errMessage = try {
                        JSONObject(bodyString).optJSONObject("error")?.optString("message")
                            ?: "HTTP ${response.code}: $bodyString"
                    } catch (_: Exception) {
                        "HTTP ${response.code}: $bodyString"
                    }

                    val ex = RuntimeException("Model $candidateModel error: $errMessage")
                    lastException = ex

                    // If more candidates exist, sleep briefly and try next model
                    if (index < candidateModels.size - 1 && (isRateLimited || response.code in 400..599)) {
                        try {
                            Thread.sleep(300L * (index + 1))
                        } catch (_: InterruptedException) {}
                        return@use // continue loop to next candidate
                    } else {
                        throw ex
                    }
                }
            } catch (e: Exception) {
                lastException = e
                // If network/IO exception and candidates left, continue
                if (index < candidateModels.size - 1) {
                    try {
                        Thread.sleep(250L)
                    } catch (_: InterruptedException) {}
                    continue
                }
            }
        }

        val errMsg = lastException?.message ?: "Unknown error calling Gemini Vision"
        if (errMsg.contains("RESOURCE_EXHAUSTED") || errMsg.contains("429") || errMsg.contains("overload") || errMsg.contains("high demand")) {
            throw RuntimeException("All vision models are currently at capacity. Please wait 10 seconds or switch model in AI Key Vault (🔑).")
        }
        throw (lastException ?: RuntimeException("Gemini Vision failed after checking models: ${candidateModels.joinToString()}"))
    }

    /**
     * Saves the current analysis to the user's local Room database Lab Notebook.
     */
    fun saveAnalysisToNotebook(analysisMarkdown: String) {
        viewModelScope.launch {
            try {
                val timeStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                val note = LabNote(
                    title = "Spectra Auto-Interpretation ($timeStr)",
                    blocks = listOf(
                        NoteBlock(
                            type = BlockType.TEXT,
                            textContent = analysisMarkdown
                        )
                    )
                )
                labNoteDao.insertNote(note)
                _toastMessage.value = "Saved to Lab Notebook! 📓"
            } catch (e: Exception) {
                _toastMessage.value = "Failed to save note: ${e.localizedMessage}"
            }
        }
    }

    /**
     * Generates a realistic synthetic visual chemical spectrum bitmap for testing
     * (NMR, FT-IR, or Mass Spec) with axes, labels, and peak curves.
     */
    private fun generateSampleSpectrumBitmap(technique: SpectrumTechnique): Bitmap {
        val width = 900
        val height = 450
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Dark lab grid background
        canvas.drawColor(AndroidColor.rgb(18, 24, 38))

        val gridPaint = Paint().apply {
            color = AndroidColor.argb(40, 255, 255, 255)
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        for (x in 60..width - 40 step 70) {
            canvas.drawLine(x.toFloat(), 40f, x.toFloat(), (height - 60).toFloat(), gridPaint)
        }
        for (y in 50..height - 60 step 60) {
            canvas.drawLine(60f, y.toFloat(), (width - 40).toFloat(), y.toFloat(), gridPaint)
        }

        val axisPaint = Paint().apply {
            color = AndroidColor.rgb(203, 213, 225)
            strokeWidth = 2.5f
            style = Paint.Style.STROKE
        }
        val textPaint = Paint().apply {
            color = AndroidColor.rgb(226, 232, 240)
            textSize = 20f
            isAntiAlias = true
        }
        val peakPaint = Paint().apply {
            color = AndroidColor.rgb(16, 185, 129) // Emerald green
            strokeWidth = 3f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }

        // Draw Axes
        val baselineY = (height - 70).toFloat()
        canvas.drawLine(60f, baselineY, (width - 40).toFloat(), baselineY, axisPaint)
        canvas.drawLine(60f, 40f, 60f, baselineY, axisPaint)

        when (technique) {
            SpectrumTechnique.NMR_1H -> {
                canvas.drawText("¹H-NMR (400 MHz, CDCl₃) - Ethyl Acetate Sample", 70f, 32f, textPaint)
                canvas.drawText("Chemical Shift δ (ppm)", (width / 2 - 80).toFloat(), (height - 25).toFloat(), textPaint)

                // Baseline and peaks
                var prevX = 60f
                var prevY = baselineY
                for (x in 60..(width - 40)) {
                    var y = baselineY
                    // Triplet at ~1.2 ppm (x ~ 650)
                    if (x in 630..670) {
                        val d = kotlin.math.abs(x - 650)
                        y -= (140 * kotlin.math.exp(-((d * d) / 100.0))).toFloat()
                    }
                    // Singlet at ~2.0 ppm (x ~ 500)
                    if (x in 480..520) {
                        val d = kotlin.math.abs(x - 500)
                        y -= (260 * kotlin.math.exp(-((d * d) / 60.0))).toFloat()
                    }
                    // Quartet at ~4.1 ppm (x ~ 260)
                    if (x in 235..285) {
                        val d = kotlin.math.abs(x - 260)
                        y -= (170 * kotlin.math.exp(-((d * d) / 120.0))).toFloat()
                    }
                    // TMS standard peak at 0 ppm (x ~ 800)
                    if (x in 790..810) {
                        val d = kotlin.math.abs(x - 800)
                        y -= (80 * kotlin.math.exp(-((d * d) / 20.0))).toFloat()
                    }

                    canvas.drawLine(prevX, prevY, x.toFloat(), y, peakPaint)
                    prevX = x.toFloat()
                    prevY = y
                }
            }

            SpectrumTechnique.FT_IR -> {
                canvas.drawText("FT-IR Spectrum - Carbonyl & Hydroxyl Absorption", 70f, 32f, textPaint)
                canvas.drawText("Wavenumber (cm⁻¹)", (width / 2 - 70).toFloat(), (height - 25).toFloat(), textPaint)

                val irPaint = Paint().apply {
                    color = AndroidColor.rgb(56, 189, 248) // Sky blue
                    strokeWidth = 3f
                    style = Paint.Style.STROKE
                    isAntiAlias = true
                }
                val topY = 70f
                var prevX = 60f
                var prevY = topY

                // IR transmittance curve dips downward
                for (x in 60..(width - 40)) {
                    var y = topY + 20f
                    // Broad O-H dip around 3300 cm-1 (x ~ 160)
                    if (x in 100..230) {
                        val d = kotlin.math.abs(x - 165)
                        y += (180 * kotlin.math.exp(-((d * d) / 1500.0))).toFloat()
                    }
                    // Sharp C=O stretch at 1715 cm-1 (x ~ 520)
                    if (x in 500..545) {
                        val d = kotlin.math.abs(x - 522)
                        y += (280 * kotlin.math.exp(-((d * d) / 100.0))).toFloat()
                    }
                    // C-O fingerprint bands (x ~ 680-740)
                    if (x in 670..760) {
                        val d = kotlin.math.abs(x - 710)
                        y += (140 * kotlin.math.exp(-((d * d) / 600.0))).toFloat()
                    }

                    canvas.drawLine(prevX, prevY, x.toFloat(), y, irPaint)
                    prevX = x.toFloat()
                    prevY = y
                }
            }

            else -> {
                canvas.drawText("Mass Spectrum (EI) - Molecular Ion & Fragments", 70f, 32f, textPaint)
                canvas.drawText("Mass-to-Charge Ratio (m/z)", (width / 2 - 90).toFloat(), (height - 25).toFloat(), textPaint)

                val barPaint = Paint().apply {
                    color = AndroidColor.rgb(245, 158, 11) // Amber
                    strokeWidth = 4f
                    style = Paint.Style.STROKE
                    isAntiAlias = true
                }
                // Draw distinct mass spectrometry stick peaks
                val peaks = listOf(
                    Pair(140f, 90f),
                    Pair(220f, 160f),
                    Pair(310f, 260f), // Base peak
                    Pair(430f, 180f),
                    Pair(540f, 120f),
                    Pair(680f, 220f), // Molecular ion [M]+
                    Pair(692f, 30f)   // [M+1]+
                )
                for ((px, pHeight) in peaks) {
                    canvas.drawLine(px, baselineY, px, baselineY - pHeight, barPaint)
                    canvas.drawText("${(px / 6.5).toInt()}", px - 12f, baselineY - pHeight - 8f, Paint().apply {
                        color = AndroidColor.WHITE
                        textSize = 14f
                        isAntiAlias = true
                    })
                }
            }
        }

        return bitmap
    }
}
