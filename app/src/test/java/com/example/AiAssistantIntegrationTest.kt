package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiKeyVaultRepository
import com.example.data.ai.AiProviderId
import com.example.data.ai.AiProvidersRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AiAssistantIntegrationTest {

    @Test
    fun testGeminiDefaultModelIsValid() {
        val geminiInfo = AiProvidersRegistry.get(AiProviderId.GEMINI)
        assertEquals("gemini-2.5-flash", geminiInfo.defaultModel)
        assertTrue(geminiInfo.supportedModels.contains("gemini-2.5-flash"))
        assertTrue(geminiInfo.supportedModels.contains("gemini-2.5-pro"))
        assertTrue(geminiInfo.supportedModels.contains("gemini-2.5-flash-lite"))
        assertTrue(geminiInfo.supportedModels.contains("gemini-2.0-flash"))
        assertFalse(geminiInfo.supportedModels.contains("gemini-3.5-flash"))
    }

    @Test
    fun testSelectedModelNormalizesLegacyModel() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vault = AiKeyVaultRepository.getInstance(context)

        // Save legacy invalid model
        vault.saveSelectedModel(AiProviderId.GEMINI, "gemini-3.5-flash")
        val resolved = vault.getSelectedModel(AiProviderId.GEMINI)
        assertEquals("gemini-2.5-flash", resolved)
    }

    @Test
    fun testStrictByokUserKeyIsolation() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vault = AiKeyVaultRepository.getInstance(context)

        // Clear any stored key: must return empty string (never fall back to a shared developer key)
        vault.clearApiKey(AiProviderId.GEMINI)
        assertEquals("", vault.getApiKey(AiProviderId.GEMINI))

        // When a user saves their personal Gemini API key, it is stored and retrieved accurately
        vault.saveApiKey(AiProviderId.GEMINI, "  AIzaSyUserPersonalKey123  ")
        assertEquals("AIzaSyUserPersonalKey123", vault.getApiKey(AiProviderId.GEMINI))

        vault.clearApiKey(AiProviderId.GEMINI)
        assertEquals("", vault.getApiKey(AiProviderId.GEMINI))
    }
}
