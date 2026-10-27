package com.example.data.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

data class AiCopilotMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val suggestedToolRoute: String? = null,
    val toolTitle: String? = null,
    val isError: Boolean = false
)

enum class MessageSender {
    USER,
    COPILOT
}

class AiCopilotEngine(private val context: Context) {

    private val vault = AiKeyVaultRepository.getInstance(context)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val systemPrompt = """
        You are LabCalc Pro Copilot, an expert computational chemist and laboratory assistant.
        Provide precise, mathematically rigorous, and safe laboratory assistance.
        Always state molecular formulas, molar masses (g/mol), units, balanced equations, and hazard warnings when applicable.
        If a question asks for a specific laboratory calculation (e.g. molarity, buffer, stoichiometry, dilution, percent yield, pH),
        explicitly give the direct step-by-step solution, followed by the formula.
        Keep your answer concise, structured, and easy to read at the lab bench.
        
        If the user speaks or queries in Persian, provide scientific and calculation responses in clear, professional Persian while keeping international chemical formulas (e.g. NaCl, Molar Mass) in standard notation.
    """.trimIndent()

    suspend fun generateResponse(
        userPrompt: String,
        systemInstruction: String? = null
    ): AiCopilotMessage = withContext(Dispatchers.IO) {
        val activeProvider = vault.activeProvider.value
        val apiKey = vault.getApiKey(activeProvider)
        val model = vault.getSelectedModel(activeProvider)
        val customBaseUrl = vault.getCustomBaseUrl()
        val effectiveSystemPrompt = systemInstruction ?: systemPrompt

        if (apiKey.isBlank()) {
            return@withContext AiCopilotMessage(
                sender = MessageSender.COPILOT,
                text = "⚠️ No API key configured for ${AiProvidersRegistry.get(activeProvider).name}.\n\nPlease open the AI Providers & Key Vault in settings to enter your key.",
                isError = true
            )
        }

        try {
            val responseText = when (activeProvider) {
                AiProviderId.GEMINI -> callGemini(
                    apiKey = apiKey,
                    model = model,
                    prompt = userPrompt,
                    customBaseUrl = customBaseUrl,
                    instruction = effectiveSystemPrompt
                )
                AiProviderId.OPENAI,
                AiProviderId.GROK,
                AiProviderId.OPENROUTER,
                AiProviderId.GROQ -> callOpenAiCompatible(
                    provider = activeProvider,
                    apiKey = apiKey,
                    model = model,
                    prompt = userPrompt,
                    customBaseUrl = customBaseUrl,
                    instruction = effectiveSystemPrompt
                )
                AiProviderId.ANTHROPIC -> callAnthropic(
                    apiKey = apiKey,
                    model = model,
                    prompt = userPrompt,
                    customBaseUrl = customBaseUrl,
                    instruction = effectiveSystemPrompt
                )
            }

            val (toolRoute, toolTitle) = detectRelevantTool(userPrompt, responseText)

            AiCopilotMessage(
                sender = MessageSender.COPILOT,
                text = responseText,
                suggestedToolRoute = toolRoute,
                toolTitle = toolTitle
            )
        } catch (e: SocketTimeoutException) {
            AiCopilotMessage(
                sender = MessageSender.COPILOT,
                text = "❌ Error contacting ${AiProvidersRegistry.get(activeProvider).name}:\nNetwork Timeout: The server did not respond in time.",
                isError = true
            )
        } catch (e: InterruptedIOException) {
            AiCopilotMessage(
                sender = MessageSender.COPILOT,
                text = "❌ Error contacting ${AiProvidersRegistry.get(activeProvider).name}:\nNetwork Timeout: Request was interrupted.",
                isError = true
            )
        } catch (e: Exception) {
            AiCopilotMessage(
                sender = MessageSender.COPILOT,
                text = "❌ Error contacting ${AiProvidersRegistry.get(activeProvider).name}:\n${e.localizedMessage ?: "Unknown network failure"}",
                isError = true
            )
        }
    }

    /**
     * Dedicated voice assistant generation with strict pronunciation and conciseness rules.
     */
    suspend fun generateVoiceAssistantResponse(userPrompt: String): AiCopilotMessage = withContext(Dispatchers.IO) {
        val strictInstruction = "You are a helpful laboratory assistant. Respond in Persian. " +
            "Your response will be read aloud by a Text-to-Speech engine. " +
            "Keep your answers extremely concise, conversational, and direct. " +
            "Do NOT use markdown, asterisks, bullet points, tables, or complex chemical formulas that are hard to pronounce. " +
            "Spell out numbers and units naturally."
        generateResponse(userPrompt, systemInstruction = strictInstruction)
    }

    private fun getGeminiCandidateModels(model: String): List<String> {
        val primary = AiProvidersRegistry.sanitizeModel(AiProviderId.GEMINI, model)
        return when (primary) {
            "gemini-2.5-flash" -> listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.0-flash")
            "gemini-2.5-pro" -> listOf("gemini-2.5-pro", "gemini-2.5-flash", "gemini-2.0-flash")
            "gemini-2.5-flash-lite" -> listOf("gemini-2.5-flash-lite", "gemini-2.5-flash", "gemini-2.0-flash")
            "gemini-2.0-flash" -> listOf("gemini-2.0-flash", "gemini-2.5-flash-lite", "gemini-2.5-flash")
            else -> listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.0-flash")
        }
    }

    private fun isHighDemandOrQuotaError(code: Int, errorBody: String): Boolean {
        if (code == 429 || code == 503 || code == 504 || code == 500) return true
        val lower = errorBody.lowercase()
        return lower.contains("overload") ||
                lower.contains("demand") ||
                lower.contains("exhaust") ||
                lower.contains("quota") ||
                lower.contains("rate limit") ||
                lower.contains("rate_limit") ||
                lower.contains("too many requests") ||
                lower.contains("try again later") ||
                lower.contains("temporarily unavailable") ||
                lower.contains("resource_exhausted") ||
                lower.contains("unavailable") ||
                lower.contains("busy")
    }

    private fun callGemini(
        apiKey: String,
        model: String,
        prompt: String,
        customBaseUrl: String?,
        instruction: String
    ): String {
        val candidates = getGeminiCandidateModels(model)
        var lastException: Exception? = null

        for (candidateIndex in candidates.indices) {
            val candidateModel = candidates[candidateIndex]
            if (candidateIndex > 0) {
                try {
                    Thread.sleep(400L * candidateIndex)
                } catch (_: InterruptedException) {}
            }

            val url = AiKeyVaultRepository.buildGeminiGenerateContentUrl(
                model = candidateModel,
                apiKey = apiKey,
                customBaseUrl = customBaseUrl
            )

            val combinedText = if (instruction.isNotBlank()) {
                "$instruction\n\nUser query:\n$prompt"
            } else {
                prompt
            }

            val json = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().put("text", combinedText))
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.2)
                    put("maxOutputTokens", 1200)
                })
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = json.toString().toRequestBody(mediaType)
            val request = Request.Builder()
                .url(url)
                .header("x-goog-api-key", apiKey.trim())
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string() ?: ""
                    if (!response.isSuccessful) {
                        val formattedMsg = AiKeyVaultRepository.formatHttpError(
                            code = response.code,
                            statusMessage = response.message,
                            responseBody = body
                        )
                        val isOverload = isHighDemandOrQuotaError(response.code, "$formattedMsg $body")
                        if (isOverload && candidateIndex < candidates.lastIndex) {
                            lastException = RuntimeException(formattedMsg)
                            return@use
                        }
                        throw RuntimeException(formattedMsg)
                    }

                    val root = JSONObject(body)
                    val candidatesArr = root.optJSONArray("candidates")
                    if (candidatesArr != null && candidatesArr.length() > 0) {
                        val content = candidatesArr.getJSONObject(0).optJSONObject("content")
                        val parts = content?.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            return parts.getJSONObject(0).optString("text", "No response text.")
                        }
                    }
                    return "No content generated."
                }
            } catch (e: Exception) {
                lastException = e
                val isRecoverable = isHighDemandOrQuotaError(0, e.localizedMessage ?: "")
                if (isRecoverable && candidateIndex < candidates.lastIndex) {
                    continue
                }
                if (candidateIndex == candidates.lastIndex) {
                    throw lastException ?: e
                }
            }
        }

        val finalErrMsg = lastException?.localizedMessage ?: "Unknown network failure"
        if (isHighDemandOrQuotaError(0, finalErrMsg)) {
            throw RuntimeException(
                "$finalErrMsg\n\n" +
                "Tips to resolve:\n" +
                "• Wait 10–20 seconds and resend your prompt.\n" +
                "• In AI Providers & Key Vault, select 'gemini-2.5-flash-lite' for highest availability."
            )
        }
        throw lastException ?: RuntimeException("Failed to generate content from Gemini.")
    }

    private fun callOpenAiCompatible(
        provider: AiProviderId,
        apiKey: String,
        model: String,
        prompt: String,
        customBaseUrl: String?,
        instruction: String
    ): String {
        val endpoint = AiKeyVaultRepository.buildOpenAiChatCompletionsUrl(provider, customBaseUrl)
        val resolvedModel = AiProvidersRegistry.sanitizeModel(provider, model)

        val json = JSONObject().apply {
            put("model", resolvedModel)
            val messages = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", instruction)
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            }
            put("messages", messages)
            put("temperature", 0.2)
            put("max_tokens", 1200)
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = json.toString().toRequestBody(mediaType)

        val reqBuilder = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(requestBody)

        if (provider == AiProviderId.OPENROUTER) {
            reqBuilder.header("HTTP-Referer", "https://labcalcpro.app")
            reqBuilder.header("X-Title", "LabCalc Pro Android")
        }

        httpClient.newCall(reqBuilder.build()).execute().use { response ->
            val body = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                throw RuntimeException(
                    AiKeyVaultRepository.formatHttpError(response.code, response.message, body)
                )
            }

            val root = JSONObject(body)
            val choices = root.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                val choice = choices.getJSONObject(0)
                val msg = choice.optJSONObject("message")
                return msg?.optString("content", "") ?: "Empty response"
            }
            return "No response choices returned."
        }
    }

    private fun callAnthropic(
        apiKey: String,
        model: String,
        prompt: String,
        customBaseUrl: String?,
        instruction: String
    ): String {
        val endpoint = AiKeyVaultRepository.buildAnthropicMessagesUrl(customBaseUrl)
        val resolvedModel = AiProvidersRegistry.sanitizeModel(AiProviderId.ANTHROPIC, model)

        val json = JSONObject().apply {
            put("model", resolvedModel)
            put("system", instruction)
            put("max_tokens", 1200)
            val messages = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            }
            put("messages", messages)
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = json.toString().toRequestBody(mediaType)

        val request = Request.Builder()
            .url(endpoint)
            .header("x-api-key", apiKey.trim())
            .header("anthropic-version", "2023-06-01")
            .header("Content-Type", "application/json")
            .post(requestBody)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                throw RuntimeException(
                    AiKeyVaultRepository.formatHttpError(response.code, response.message, body)
                )
            }

            val root = JSONObject(body)
            val contentArr = root.optJSONArray("content")
            if (contentArr != null && contentArr.length() > 0) {
                val first = contentArr.getJSONObject(0)
                return first.optString("text", "Empty Anthropic response")
            }
            return "No content received from Claude."
        }
    }

    private fun detectRelevantTool(prompt: String, answer: String): Pair<String?, String?> {
        val lower = (prompt + " " + answer).lowercase()
        return when {
            lower.contains("buffer") || lower.contains("henderson") -> "buffer_ph" to "Buffer pH Calculator"
            lower.contains("dilution") || lower.contains("c1v1") || lower.contains("m1v1") -> "solution_dilution" to "Solution Dilution"
            lower.contains("molar") || lower.contains("molarity") || lower.contains("mol/l") -> "molarity" to "Molarity Calculator"
            lower.contains("stoichiometry") || lower.contains("limiting reactant") || lower.contains("grams to moles") -> "universal_stoichiometry" to "Universal Stoichiometry"
            lower.contains("sds") || lower.contains("safety data sheet") -> "offline_sds" to "Offline SDS Library"
            lower.contains("incompatible") || lower.contains("incompatibility") -> "chemical_incompatibility" to "Chemical Incompatibility"
            lower.contains("cleaning") || lower.contains("wash") || lower.contains("aqua regia") -> "labware_cleaning_guide" to "Labware Cleaning Guide"
            lower.contains("periodic") || lower.contains("atomic number") -> "periodic_table" to "Periodic Table"
            else -> null to null
        }
    }
}
