package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiKeyVaultRepository
import com.example.data.ai.AiProviderId
import com.example.data.ai.AiProvidersRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AiAssistantIntegrationTest {

    @Test
    fun testGeminiDefaultModelIsValid() {
        val geminiInfo = AiProvidersRegistry.get(AiProviderId.GEMINI)
        assertEquals("gemini-3.5-flash", geminiInfo.defaultModel)
        assertTrue(geminiInfo.supportedModels.contains("gemini-3.5-flash"))
        assertTrue(geminiInfo.supportedModels.contains("gemini-flash-latest"))
        assertTrue(geminiInfo.supportedModels.contains("gemini-3.1-flash-lite-preview"))
        assertFalse(geminiInfo.supportedModels.contains("gemini-2.5-flash"))
    }

    @Test
    fun testSelectedModelNormalizesLegacyModel() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vault = AiKeyVaultRepository.getInstance(context)

        // Save legacy invalid model
        vault.saveSelectedModel(AiProviderId.GEMINI, "gemini-2.5-flash")
        val resolved = vault.getSelectedModel(AiProviderId.GEMINI)
        assertEquals("gemini-3.5-flash", resolved)
    }

    @Test
    fun testApiKeyResolutionFromBuildConfig() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vault = AiKeyVaultRepository.getInstance(context)

        val geminiKey = vault.getApiKey(AiProviderId.GEMINI)
        assertNotNull(geminiKey)
        // If BuildConfig has GEMINI_API_KEY, it should not be DEFAULT_API_KEY
        if (geminiKey.isNotBlank()) {
            assertNotEquals("DEFAULT_API_KEY", geminiKey)
        }
    }
}
