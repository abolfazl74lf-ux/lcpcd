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
    val defaultModel: String,
    val supportedModels: List<String>,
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
            defaultModel = "gemini-3.5-flash",
            supportedModels = listOf(
                "gemini-flash-latest",
                "gemini-3.1-flash-lite-preview",
                "gemini-3.5-flash",
                "gemini-3.1-pro-preview"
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
            defaultModel = "gpt-4o-mini",
            supportedModels = listOf(
                "gpt-4o-mini",
                "gpt-4o",
                "gpt-4-turbo",
                "o3-mini"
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
            defaultModel = "claude-3-5-sonnet-latest",
            supportedModels = listOf(
                "claude-3-5-sonnet-latest",
                "claude-3-5-haiku-latest",
                "claude-3-opus-latest"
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
            defaultModel = "grok-2-latest",
            supportedModels = listOf(
                "grok-2-latest",
                "grok-2",
                "grok-2-vision-1212",
                "grok-beta",
                "grok-vision-beta"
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
            defaultModel = "deepseek/deepseek-r1",
            supportedModels = listOf(
                "deepseek/deepseek-r1",
                "meta-llama/llama-3.3-70b-instruct",
                "anthropic/claude-3.5-sonnet",
                "mistralai/mistral-large-2411"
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
            defaultModel = "llama-3.3-70b-versatile",
            supportedModels = listOf(
                "llama-3.3-70b-versatile",
                "mixtral-8x7b-32768",
                "gemma2-9b-it"
            ),
            docsUrl = "https://console.groq.com/keys",
            placeholder = "gsk_...",
            supportsDirectAudio = false
        )
    )

    fun get(providerId: AiProviderId): AiProviderInfo =
        providers[providerId] ?: providers.getValue(AiProviderId.GEMINI)
}

data class AiKeyValidationResult(
    val isValid: Boolean,
    val message: String,
    val latencyMs: Long = 0L,
    val testedAt: Long = System.currentTimeMillis()
)
