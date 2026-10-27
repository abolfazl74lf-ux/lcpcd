package com.example.data.ai

enum class AiProviderId(val id: String) {
    GEMINI("gemini"),
    OPENAI("openai"),
    ANTHROPIC("anthropic"),
    GROK("grok"),
    OPENROUTER("openrouter"),
    GROQ("groq");

    companion object {
        fun fromId(id: String): AiProviderId {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: GEMINI
        }
    }
}

data class AiProviderInfo(
    val id: AiProviderId,
    val name: String,
    val badge: String,
    val tagline: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val supportedModels: List<String>,
    val modelDescriptions: Map<String, String> = emptyMap(),
    val docsUrl: String,
    val placeholder: String,
    val supportsDirectAudio: Boolean = false
)

object AiProvidersRegistry {
    val providers = mapOf(
        AiProviderId.GEMINI to AiProviderInfo(
            id = AiProviderId.GEMINI,
            name = "Google Gemini",
            badge = "Native Multimodal",
            tagline = "High-speed reasoning, chemistry tool calling & multimodal parsing",
            defaultBaseUrl = "https://generativelanguage.googleapis.com",
            defaultModel = "gemini-2.5-flash",
            supportedModels = listOf(
                "gemini-2.5-flash",
                "gemini-2.5-pro",
                "gemini-2.5-flash-lite",
                "gemini-2.0-flash"
            ),
            modelDescriptions = mapOf(
                "gemini-2.5-flash" to "Default - Fast & Multimodal",
                "gemini-2.5-pro" to "Complex STEM & Deep Reasoning",
                "gemini-2.5-flash-lite" to "Low Latency & High Availability",
                "gemini-2.0-flash" to "Stable Fallback"
            ),
            docsUrl = "https://aistudio.google.com/app/apikey",
            placeholder = "AIzaSy...",
            supportsDirectAudio = true
        ),
        AiProviderId.OPENAI to AiProviderInfo(
            id = AiProviderId.OPENAI,
            name = "OpenAI",
            badge = "GPT-4o Reasoning",
            tagline = "Industry standard structured calculations & biochemical synthesis",
            defaultBaseUrl = "https://api.openai.com/v1",
            defaultModel = "gpt-4o-mini",
            supportedModels = listOf(
                "gpt-4o-mini",
                "gpt-4o",
                "gpt-4-turbo",
                "o3-mini"
            ),
            modelDescriptions = mapOf(
                "gpt-4o-mini" to "Default - Fast & Cost-Effective",
                "gpt-4o" to "High-Intelligence Multimodal Flagship",
                "gpt-4-turbo" to "High-Context Analytical Model",
                "o3-mini" to "Advanced STEM & Quantitative Reasoning"
            ),
            docsUrl = "https://platform.openai.com/api-keys",
            placeholder = "sk-proj-...",
            supportsDirectAudio = false
        ),
        AiProviderId.ANTHROPIC to AiProviderInfo(
            id = AiProviderId.ANTHROPIC,
            name = "Anthropic Claude",
            badge = "Scientific Synthesis",
            tagline = "Exceptional analytical depth, safety protocols & experimental design",
            defaultBaseUrl = "https://api.anthropic.com",
            defaultModel = "claude-3-5-sonnet-latest",
            supportedModels = listOf(
                "claude-3-5-sonnet-latest",
                "claude-3-5-haiku-latest",
                "claude-3-opus-latest"
            ),
            modelDescriptions = mapOf(
                "claude-3-5-sonnet-latest" to "Default - Balanced Intelligence & Speed",
                "claude-3-5-haiku-latest" to "Fastest Response & Low Latency",
                "claude-3-opus-latest" to "Deep Research & Complex Synthesis"
            ),
            docsUrl = "https://console.anthropic.com/",
            placeholder = "sk-ant-...",
            supportsDirectAudio = false
        ),
        AiProviderId.GROK to AiProviderInfo(
            id = AiProviderId.GROK,
            name = "xAI Grok",
            badge = "Frontier Reasoning",
            tagline = "High-speed reasoning, deep scientific synthesis & benchmark intelligence",
            defaultBaseUrl = "https://api.x.ai/v1",
            defaultModel = "grok-2-latest",
            supportedModels = listOf(
                "grok-2-latest",
                "grok-2-vision-1212",
                "grok-beta"
            ),
            modelDescriptions = mapOf(
                "grok-2-latest" to "Default - Frontier Reasoning & STEM",
                "grok-2-vision-1212" to "Multimodal Spectrum & Image Analysis",
                "grok-beta" to "Experimental High-Speed Inference"
            ),
            docsUrl = "https://console.x.ai/",
            placeholder = "xai-...",
            supportsDirectAudio = false
        ),
        AiProviderId.OPENROUTER to AiProviderInfo(
            id = AiProviderId.OPENROUTER,
            name = "OpenRouter",
            badge = "100+ Open Models",
            tagline = "Unified gateway to DeepSeek R1, Llama 3.3, Mistral & Qwen",
            defaultBaseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "deepseek/deepseek-r1",
            supportedModels = listOf(
                "deepseek/deepseek-r1",
                "meta-llama/llama-3.3-70b-instruct",
                "anthropic/claude-3.5-sonnet",
                "mistralai/mistral-large-2411"
            ),
            modelDescriptions = mapOf(
                "deepseek/deepseek-r1" to "Default - Open-Weights Reasoning",
                "meta-llama/llama-3.3-70b-instruct" to "High-Speed General Instruct",
                "anthropic/claude-3.5-sonnet" to "Claude 3.5 Sonnet via OpenRouter",
                "mistralai/mistral-large-2411" to "Mistral Flagship Scientific"
            ),
            docsUrl = "https://openrouter.ai/keys",
            placeholder = "sk-or-v1-...",
            supportsDirectAudio = false
        ),
        AiProviderId.GROQ to AiProviderInfo(
            id = AiProviderId.GROQ,
            name = "Groq Cloud",
            badge = "Ultra-Fast LPU",
            tagline = "Sub-second real-time inference for rapid benchtop chemistry",
            defaultBaseUrl = "https://api.groq.com/openai/v1",
            defaultModel = "llama-3.3-70b-versatile",
            supportedModels = listOf(
                "llama-3.3-70b-versatile",
                "mixtral-8x7b-32768",
                "gemma2-9b-it"
            ),
            modelDescriptions = mapOf(
                "llama-3.3-70b-versatile" to "Default - Ultra-Fast 70B LPU",
                "mixtral-8x7b-32768" to "Long-Context Mixture of Experts",
                "gemma2-9b-it" to "Compact High-Throughput Model"
            ),
            docsUrl = "https://console.groq.com/keys",
            placeholder = "gsk_...",
            supportsDirectAudio = false
        )
    )

    fun get(providerId: AiProviderId): AiProviderInfo =
        providers[providerId] ?: providers.getValue(AiProviderId.GEMINI)

    /**
     * Ensures any legacy/deprecated or hallucinated Gemini model ID is sanitized to a valid official model ID.
     */
    fun sanitizeModel(providerId: AiProviderId, rawModel: String?): String {
        val info = get(providerId)
        val cleaned = rawModel?.trim().orEmpty()
        if (cleaned.isBlank()) return info.defaultModel

        if (providerId == AiProviderId.GEMINI) {
            return when (cleaned) {
                "gemini-2.5-flash",
                "gemini-2.5-pro",
                "gemini-2.5-flash-lite",
                "gemini-2.0-flash" -> cleaned
                "gemini-3.1-pro-preview", "gemini-1.5-pro", "gemini-pro" -> "gemini-2.5-pro"
                "gemini-3.1-flash-lite-preview" -> "gemini-2.5-flash-lite"
                else -> "gemini-2.5-flash"
            }
        }

        return if (cleaned in info.supportedModels) cleaned else info.defaultModel
    }
}

data class AiKeyValidationResult(
    val isValid: Boolean,
    val message: String,
    val httpStatusCode: Int? = null,
    val latencyMs: Long = 0L,
    val testedAt: Long = System.currentTimeMillis()
)
