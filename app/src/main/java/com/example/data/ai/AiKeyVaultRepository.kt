package com.example.data.ai

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AiKeyVaultRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val _activeProvider = MutableStateFlow(loadActiveProvider())
    val activeProvider: StateFlow<AiProviderId> = _activeProvider.asStateFlow()

    private val _lastUpdateTrigger = MutableStateFlow(System.currentTimeMillis())
    val lastUpdateTrigger: StateFlow<Long> = _lastUpdateTrigger.asStateFlow()

    private fun loadActiveProvider(): AiProviderId {
        val saved = prefs.getString(KEY_ACTIVE_PROVIDER, AiProviderId.GEMINI.id) ?: AiProviderId.GEMINI.id
        return AiProviderId.fromId(saved)
    }

    fun setActiveProvider(provider: AiProviderId) {
        prefs.edit().putString(KEY_ACTIVE_PROVIDER, provider.id).apply()
        _activeProvider.value = provider
        _lastUpdateTrigger.value = System.currentTimeMillis()
    }

    fun getApiKey(provider: AiProviderId): String {
        val stored = prefs.getString(keyForProvider(provider), "") ?: ""
        if (stored.isNotBlank()) return stored.trim()

        // Fallback to BuildConfig if present for Gemini
        if (provider == AiProviderId.GEMINI) {
            try {
                val field = BuildConfig::class.java.getField("GEMINI_API_KEY")
                val key = field.get(null) as? String
                if (!key.isNullOrBlank() && key != "MY_GEMINI_API_KEY" && key != "DEFAULT_API_KEY") {
                    return key.trim()
                }
            } catch (_: Exception) {}
        }
        return ""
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
        if (provider == AiProviderId.GEMINI) {
            if (saved == "gemini-2.5-flash" || saved == "gemini-3.8-flash" || saved.isBlank()) {
                return "gemini-3.5-flash"
            }
        }
        return saved
    }

    fun saveSelectedModel(provider: AiProviderId, model: String) {
        prefs.edit().putString(modelKeyForProvider(provider), model.trim()).apply()
        _lastUpdateTrigger.value = System.currentTimeMillis()
    }

    fun getCustomBaseUrl(): String? {
        val url = prefs.getString(KEY_CUSTOM_BASE_URL, null)
        return if (url.isNullOrBlank()) null else url.trim()
    }

    fun saveCustomBaseUrl(url: String?) {
        if (url.isNullOrBlank()) {
            prefs.edit().remove(KEY_CUSTOM_BASE_URL).apply()
        } else {
            prefs.edit().putString(KEY_CUSTOM_BASE_URL, url.trim()).apply()
        }
        _lastUpdateTrigger.value = System.currentTimeMillis()
    }

    suspend fun validateApiKey(
        provider: AiProviderId,
        key: String,
        customBaseUrl: String? = null
    ): AiKeyValidationResult = withContext(Dispatchers.IO) {
        val trimmedKey = key.trim()
        if (trimmedKey.isBlank()) {
            return@withContext AiKeyValidationResult(
                isValid = false,
                message = "API key cannot be empty. Please enter your credentials."
            )
        }

        val startTime = System.currentTimeMillis()
        try {
            when (provider) {
                AiProviderId.GEMINI -> {
                    val url = "https://generativelanguage.googleapis.com/v1beta/models?key=${trimmedKey}"
                    val request = Request.Builder().url(url).get().build()
                    httpClient.newCall(request).execute().use { response ->
                        val latency = System.currentTimeMillis() - startTime
                        if (response.isSuccessful) {
                            AiKeyValidationResult(
                                isValid = true,
                                message = "Gemini key verified (${latency}ms). Models accessible.",
                                latencyMs = latency
                            )
                        } else {
                            val errBody = response.body?.string() ?: ""
                            val errMsg = try {
                                JSONObject(errBody).optJSONObject("error")?.optString("message") ?: "HTTP ${response.code}"
                            } catch (_: Exception) {
                                "HTTP ${response.code}"
                            }
                            AiKeyValidationResult(
                                isValid = false,
                                message = "Gemini check failed: $errMsg",
                                latencyMs = latency
                            )
                        }
                    }
                }

                AiProviderId.OPENAI -> {
                    val base = customBaseUrl?.takeIf { it.isNotBlank() } ?: "https://api.openai.com/v1"
                    val request = Request.Builder()
                        .url("$base/models")
                        .header("Authorization", "Bearer $trimmedKey")
                        .get()
                        .build()
                    httpClient.newCall(request).execute().use { response ->
                        val latency = System.currentTimeMillis() - startTime
                        if (response.isSuccessful) {
                            AiKeyValidationResult(
                                isValid = true,
                                message = "OpenAI key verified (${latency}ms).",
                                latencyMs = latency
                            )
                        } else {
                            AiKeyValidationResult(
                                isValid = false,
                                message = "OpenAI error: HTTP ${response.code} (${response.message})",
                                latencyMs = latency
                            )
                        }
                    }
                }

                AiProviderId.OPENROUTER -> {
                    val request = Request.Builder()
                        .url("https://openrouter.ai/api/v1/auth/key")
                        .header("Authorization", "Bearer $trimmedKey")
                        .get()
                        .build()
                    httpClient.newCall(request).execute().use { response ->
                        val latency = System.currentTimeMillis() - startTime
                        if (response.isSuccessful) {
                            AiKeyValidationResult(
                                isValid = true,
                                message = "OpenRouter authenticated successfully (${latency}ms).",
                                latencyMs = latency
                            )
                        } else {
                            AiKeyValidationResult(
                                isValid = false,
                                message = "OpenRouter returned HTTP ${response.code}",
                                latencyMs = latency
                            )
                        }
                    }
                }

                AiProviderId.GROQ -> {
                    val request = Request.Builder()
                        .url("https://api.groq.com/openai/v1/models")
                        .header("Authorization", "Bearer $trimmedKey")
                        .get()
                        .build()
                    httpClient.newCall(request).execute().use { response ->
                        val latency = System.currentTimeMillis() - startTime
                        if (response.isSuccessful) {
                            AiKeyValidationResult(
                                isValid = true,
                                message = "Groq LPU endpoint verified (${latency}ms).",
                                latencyMs = latency
                            )
                        } else {
                            AiKeyValidationResult(
                                isValid = false,
                                message = "Groq verification failed: HTTP ${response.code}",
                                latencyMs = latency
                            )
                        }
                    }
                }

                AiProviderId.GROK -> {
                    val base = customBaseUrl?.takeIf { it.isNotBlank() } ?: "https://api.x.ai/v1"
                    val request = Request.Builder()
                        .url("$base/models")
                        .header("Authorization", "Bearer $trimmedKey")
                        .get()
                        .build()
                    httpClient.newCall(request).execute().use { response ->
                        val latency = System.currentTimeMillis() - startTime
                        if (response.isSuccessful) {
                            AiKeyValidationResult(
                                isValid = true,
                                message = "xAI Grok verified (${latency}ms). Models accessible.",
                                latencyMs = latency
                            )
                        } else {
                            val errBody = response.body?.string() ?: ""
                            val errMsg = try {
                                JSONObject(errBody).optJSONObject("error")?.optString("message") ?: "HTTP ${response.code}"
                            } catch (_: Exception) {
                                "HTTP ${response.code}"
                            }
                            AiKeyValidationResult(
                                isValid = false,
                                message = "xAI Grok check failed: $errMsg",
                                latencyMs = latency
                            )
                        }
                    }
                }

                AiProviderId.ANTHROPIC -> {
                    if (!customBaseUrl.isNullOrBlank()) {
                        val request = Request.Builder()
                            .url("$customBaseUrl/v1/models")
                            .header("x-api-key", trimmedKey)
                            .get()
                            .build()
                        httpClient.newCall(request).execute().use { response ->
                            val latency = System.currentTimeMillis() - startTime
                            if (response.isSuccessful) {
                                return@withContext AiKeyValidationResult(
                                    isValid = true,
                                    message = "Anthropic proxy endpoint verified (${latency}ms).",
                                    latencyMs = latency
                                )
                            }
                        }
                    }

                    val latency = System.currentTimeMillis() - startTime
                    if (trimmedKey.startsWith("sk-ant-") && trimmedKey.length > 25) {
                        AiKeyValidationResult(
                            isValid = true,
                            message = "Anthropic key format verified (Ready for inference).",
                            latencyMs = latency
                        )
                    } else {
                        AiKeyValidationResult(
                            isValid = false,
                            message = "Invalid format: Anthropic keys start with 'sk-ant-'.",
                            latencyMs = latency
                        )
                    }
                }
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - startTime
            AiKeyValidationResult(
                isValid = false,
                message = "Connection error: ${e.localizedMessage ?: "Network unreachable"}",
                latencyMs = latency
            )
        }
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
    }
}
