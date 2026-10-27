package com.example.data.ai

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class AiKeyVaultRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val _activeProvider = MutableStateFlow(loadActiveProvider())
    val activeProvider: StateFlow<AiProviderId> = _activeProvider.asStateFlow()

    private val _lastUpdateTrigger = MutableStateFlow(System.currentTimeMillis())
    val lastUpdateTrigger: StateFlow<Long> = _lastUpdateTrigger.asStateFlow()

    init {
        migrateLegacyGeminiModelIfNeeded()
    }

    private fun migrateLegacyGeminiModelIfNeeded() {
        val rawSaved = prefs.getString(modelKeyForProvider(AiProviderId.GEMINI), null)
        if (rawSaved != null) {
            val sanitized = AiProvidersRegistry.sanitizeModel(AiProviderId.GEMINI, rawSaved)
            if (sanitized != rawSaved) {
                prefs.edit().putString(modelKeyForProvider(AiProviderId.GEMINI), sanitized).apply()
            }
        }
    }

    private fun loadActiveProvider(): AiProviderId {
        val saved = prefs.getString(KEY_ACTIVE_PROVIDER, AiProviderId.GEMINI.id) ?: AiProviderId.GEMINI.id
        return AiProviderId.fromId(saved)
    }

    fun setActiveProvider(provider: AiProviderId) {
        prefs.edit().putString(KEY_ACTIVE_PROVIDER, provider.id).apply()
        _activeProvider.value = provider
        _lastUpdateTrigger.value = System.currentTimeMillis()
    }

    /**
     * Strict BYOK (Bring Your Own Key) lookup:
     * Returns ONLY the personal API key entered and saved by the user on this device.
     * Never falls back to a developer/shared BuildConfig key.
     */
    fun getApiKey(provider: AiProviderId): String {
        val stored = prefs.getString(keyForProvider(provider), "") ?: ""
        return stored.trim()
    }

    fun saveApiKey(provider: AiProviderId, key: String) {
        val cleaned = key.trim()
        if (cleaned.isNotBlank()) {
            prefs.edit().putString(keyForProvider(provider), cleaned).apply()
        } else {
            prefs.edit().remove(keyForProvider(provider)).apply()
        }
        _lastUpdateTrigger.value = System.currentTimeMillis()
    }

    fun clearApiKey(provider: AiProviderId) {
        prefs.edit().remove(keyForProvider(provider)).apply()
        _lastUpdateTrigger.value = System.currentTimeMillis()
    }

    fun getSelectedModel(provider: AiProviderId): String {
        val defaultModel = AiProvidersRegistry.get(provider).defaultModel
        val saved = prefs.getString(modelKeyForProvider(provider), defaultModel) ?: defaultModel
        val sanitized = AiProvidersRegistry.sanitizeModel(provider, saved)
        if (sanitized != saved) {
            prefs.edit().putString(modelKeyForProvider(provider), sanitized).apply()
        }
        return sanitized
    }

    fun saveSelectedModel(provider: AiProviderId, model: String) {
        val sanitized = AiProvidersRegistry.sanitizeModel(provider, model)
        prefs.edit().putString(modelKeyForProvider(provider), sanitized).apply()
        _lastUpdateTrigger.value = System.currentTimeMillis()
    }

    fun getCustomBaseUrl(): String? {
        val url = prefs.getString(KEY_CUSTOM_BASE_URL, null)?.trim()
        return if (url.isNullOrBlank()) null else url.trimEnd('/')
    }

    fun saveCustomBaseUrl(url: String?) {
        val cleaned = url?.trim()?.trimEnd('/')
        if (cleaned.isNullOrBlank()) {
            prefs.edit().remove(KEY_CUSTOM_BASE_URL).apply()
        } else {
            prefs.edit().putString(KEY_CUSTOM_BASE_URL, cleaned).apply()
        }
        _lastUpdateTrigger.value = System.currentTimeMillis()
    }

    /**
     * Sends a live minimal generation request ("Respond with OK") using the selected provider,
     * model, API key, and optional custom proxy URL to verify end-to-end connectivity and model validity.
     */
    suspend fun testConnection(
        provider: AiProviderId,
        key: String,
        model: String,
        customBaseUrl: String? = null
    ): AiKeyValidationResult = withContext(Dispatchers.IO) {
        val trimmedKey = key.trim()
        if (trimmedKey.isBlank()) {
            return@withContext AiKeyValidationResult(
                isValid = false,
                message = "400 Bad Request: API key cannot be empty. Please enter a valid key."
            )
        }

        val resolvedModel = AiProvidersRegistry.sanitizeModel(provider, model)
        val cleanBaseUrl = customBaseUrl?.trim()?.trimEnd('/')?.takeIf { it.isNotBlank() }
        val testPrompt = "Respond with OK"
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val startTime = System.currentTimeMillis()

        try {
            val request: Request = when (provider) {
                AiProviderId.GEMINI -> {
                    val url = buildGeminiGenerateContentUrl(
                        model = resolvedModel,
                        apiKey = trimmedKey,
                        customBaseUrl = cleanBaseUrl
                    )
                    val payload = JSONObject().apply {
                        put("contents", JSONArray().apply {
                            put(JSONObject().apply {
                                put("parts", JSONArray().apply {
                                    put(JSONObject().put("text", testPrompt))
                                })
                            })
                        })
                        put("generationConfig", JSONObject().apply {
                            put("maxOutputTokens", 16)
                            put("temperature", 0.0)
                        })
                    }
                    Request.Builder()
                        .url(url)
                        .header("x-goog-api-key", trimmedKey)
                        .header("Content-Type", "application/json")
                        .post(payload.toString().toRequestBody(mediaType))
                        .build()
                }

                AiProviderId.OPENAI,
                AiProviderId.GROK,
                AiProviderId.OPENROUTER,
                AiProviderId.GROQ -> {
                    val url = buildOpenAiChatCompletionsUrl(provider, cleanBaseUrl)
                    val payload = JSONObject().apply {
                        put("model", resolvedModel)
                        put("messages", JSONArray().apply {
                            put(JSONObject().apply {
                                put("role", "user")
                                put("content", testPrompt)
                            })
                        })
                        put("max_tokens", 16)
                        put("temperature", 0.0)
                    }
                    val builder = Request.Builder()
                        .url(url)
                        .header("Authorization", "Bearer $trimmedKey")
                        .header("Content-Type", "application/json")
                        .post(payload.toString().toRequestBody(mediaType))

                    if (provider == AiProviderId.OPENROUTER) {
                        builder.header("HTTP-Referer", "https://labcalcpro.app")
                        builder.header("X-Title", "LabCalc Pro Android")
                    }
                    builder.build()
                }

                AiProviderId.ANTHROPIC -> {
                    val url = buildAnthropicMessagesUrl(cleanBaseUrl)
                    val payload = JSONObject().apply {
                        put("model", resolvedModel)
                        put("max_tokens", 16)
                        put("messages", JSONArray().apply {
                            put(JSONObject().apply {
                                put("role", "user")
                                put("content", testPrompt)
                            })
                        })
                    }
                    Request.Builder()
                        .url(url)
                        .header("x-api-key", trimmedKey)
                        .header("anthropic-version", "2023-06-01")
                        .header("Content-Type", "application/json")
                        .post(payload.toString().toRequestBody(mediaType))
                        .build()
                }
            }

            httpClient.newCall(request).execute().use { response ->
                val latency = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
                val body = response.body?.string().orEmpty()

                if (response.isSuccessful) {
                    return@withContext AiKeyValidationResult(
                        isValid = true,
                        message = "Connection Successful! (Latency: $latency ms)",
                        httpStatusCode = response.code,
                        latencyMs = latency
                    )
                } else {
                    val formattedError = formatHttpError(response.code, response.message, body)
                    return@withContext AiKeyValidationResult(
                        isValid = false,
                        message = formattedError,
                        httpStatusCode = response.code,
                        latencyMs = latency
                    )
                }
            }
        } catch (e: SocketTimeoutException) {
            val latency = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
            AiKeyValidationResult(
                isValid = false,
                message = "Network Timeout: Request timed out after ${latency} ms.",
                latencyMs = latency
            )
        } catch (e: InterruptedIOException) {
            val latency = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
            AiKeyValidationResult(
                isValid = false,
                message = "Network Timeout: Connection interrupted after ${latency} ms.",
                latencyMs = latency
            )
        } catch (e: UnknownHostException) {
            val latency = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
            AiKeyValidationResult(
                isValid = false,
                message = "Network Error: Unable to resolve host (${e.localizedMessage ?: "Check internet or proxy URL"}).",
                latencyMs = latency
            )
        } catch (e: ConnectException) {
            val latency = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
            AiKeyValidationResult(
                isValid = false,
                message = "Connection Refused: Could not connect to endpoint (${e.localizedMessage ?: "Check server status"}).",
                latencyMs = latency
            )
        } catch (e: Exception) {
            val latency = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
            AiKeyValidationResult(
                isValid = false,
                message = "Connection Error: ${e.localizedMessage ?: "Unexpected network failure"}",
                latencyMs = latency
            )
        }
    }

    suspend fun validateApiKey(
        provider: AiProviderId,
        key: String,
        customBaseUrl: String? = null
    ): AiKeyValidationResult {
        val model = getSelectedModel(provider)
        return testConnection(provider, key, model, customBaseUrl)
    }

    companion object {
        private const val PREFS_NAME = "labcalc_ai_vault"
        private const val KEY_ACTIVE_PROVIDER = "vault_active_provider"
        private const val KEY_CUSTOM_BASE_URL = "vault_custom_base_url"

        private fun keyForProvider(provider: AiProviderId) = "vault_key_${provider.id}"
        private fun modelKeyForProvider(provider: AiProviderId) = "vault_model_${provider.id}"

        @Volatile
        private var instance: AiKeyVaultRepository? = null

        fun getInstance(context: Context): AiKeyVaultRepository {
            return instance ?: synchronized(this) {
                instance ?: AiKeyVaultRepository(context).also { instance = it }
            }
        }

        /**
         * Builds the official Google Gemini generateContent endpoint:
         * https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={API_KEY}
         * Handles optional custom proxy base URLs without introducing double slashes.
         */
        fun buildGeminiGenerateContentUrl(
            model: String,
            apiKey: String,
            customBaseUrl: String? = null
        ): String {
            val cleanModel = model.trim().removePrefix("models/")
            val rawBase = customBaseUrl?.trim()?.trimEnd('/')
            val baseRoot = if (rawBase.isNullOrBlank()) {
                "https://generativelanguage.googleapis.com"
            } else {
                rawBase.removeSuffix("/v1beta").trimEnd('/')
            }
            return "$baseRoot/v1beta/models/$cleanModel:generateContent?key=${apiKey.trim()}"
        }

        /**
         * Builds the `/v1/chat/completions` endpoint for OpenAI, Grok, OpenRouter, and Groq.
         * Cleanly falls back to the official provider Base URL when customBaseUrl is blank,
         * and prevents trailing/double slash issues.
         */
        fun buildOpenAiChatCompletionsUrl(
            provider: AiProviderId,
            customBaseUrl: String? = null
        ): String {
            val rawCustom = customBaseUrl?.trim()?.trimEnd('/')
            if (rawCustom.isNullOrBlank()) {
                val defaultBase = AiProvidersRegistry.get(provider).defaultBaseUrl.trimEnd('/')
                return "$defaultBase/chat/completions"
            }
            return when {
                rawCustom.endsWith("/chat/completions") -> rawCustom
                rawCustom.endsWith("/v1") -> "$rawCustom/chat/completions"
                else -> "$rawCustom/v1/chat/completions"
            }
        }

        /**
         * Builds the `/v1/messages` endpoint for Anthropic Claude without double slashes.
         */
        fun buildAnthropicMessagesUrl(customBaseUrl: String? = null): String {
            val rawCustom = customBaseUrl?.trim()?.trimEnd('/')
            if (rawCustom.isNullOrBlank()) {
                return "https://api.anthropic.com/v1/messages"
            }
            return when {
                rawCustom.endsWith("/v1/messages") -> rawCustom
                rawCustom.endsWith("/v1") -> "$rawCustom/messages"
                else -> "$rawCustom/v1/messages"
            }
        }

        /**
         * Extracts exact HTTP status code and server error detail from JSON or raw error body.
         */
        fun formatHttpError(code: Int, statusMessage: String?, responseBody: String): String {
            val statusLabel = when (code) {
                400 -> "400 Bad Request"
                401 -> "401 Unauthorized"
                403 -> "403 Forbidden"
                404 -> "404 Model Not Found"
                408 -> "408 Request Timeout"
                429 -> "429 Quota Exceeded"
                500 -> "500 Internal Server Error"
                502 -> "502 Bad Gateway"
                503 -> "503 Service Unavailable"
                504 -> "504 Gateway Timeout"
                else -> "$code ${statusMessage?.takeIf { it.isNotBlank() } ?: "HTTP Error"}"
            }

            val parsedMessage = try {
                val root = JSONObject(responseBody)
                val errNode = root.opt("error")
                when (errNode) {
                    is JSONObject -> errNode.optString("message").takeIf { it.isNotBlank() }
                        ?: errNode.optString("status").takeIf { it.isNotBlank() }
                    is String -> errNode.takeIf { it.isNotBlank() }
                    else -> root.optString("message").takeIf { it.isNotBlank() }
                }
            } catch (_: Exception) {
                null
            } ?: responseBody.trim().take(200).takeIf { it.isNotBlank() } ?: "Request failed"

            return "$statusLabel: $parsedMessage"
        }
    }
}
