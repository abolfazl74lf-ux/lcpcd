package com.example.ui.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiKeyValidationResult
import com.example.data.ai.AiKeyVaultRepository
import com.example.data.ai.AiProviderId
import com.example.data.ai.AiProvidersRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AiKeyVaultUiState(
    val activeProvider: AiProviderId = AiProviderId.GEMINI,
    val selectedTabProvider: AiProviderId = AiProviderId.GEMINI,
    val currentKeyInput: String = "",
    val selectedModel: String = "",
    val customProxyUrl: String = "",
    val isTesting: Boolean = false,
    val validationResult: AiKeyValidationResult? = null,
    val savedConfirmation: Boolean = false,
    val isKeyConfiguredMap: Map<AiProviderId, Boolean> = emptyMap()
)

class AiKeyVaultViewModel(application: Application) : AndroidViewModel(application) {

    private val vault = AiKeyVaultRepository.getInstance(application)

    private val _uiState = MutableStateFlow(AiKeyVaultUiState())
    val uiState: StateFlow<AiKeyVaultUiState> = _uiState.asStateFlow()

    init {
        loadState()
    }

    fun loadState() {
        val active = vault.activeProvider.value
        val configured = AiProviderId.entries.associateWith { pid ->
            vault.getApiKey(pid).isNotBlank()
        }
        val tab = _uiState.value.selectedTabProvider
        val key = vault.getApiKey(tab)
        val model = vault.getSelectedModel(tab)
        val proxy = vault.getCustomBaseUrl() ?: ""

        _uiState.value = _uiState.value.copy(
            activeProvider = active,
            selectedTabProvider = tab,
            currentKeyInput = key,
            selectedModel = model,
            customProxyUrl = proxy,
            isKeyConfiguredMap = configured,
            validationResult = null
        )
    }

    fun selectTab(providerId: AiProviderId) {
        val key = vault.getApiKey(providerId)
        val model = vault.getSelectedModel(providerId)
        _uiState.value = _uiState.value.copy(
            selectedTabProvider = providerId,
            currentKeyInput = key,
            selectedModel = model,
            validationResult = null
        )
    }

    fun onKeyInputChanged(newKey: String) {
        _uiState.value = _uiState.value.copy(
            currentKeyInput = newKey,
            validationResult = null
        )
    }

    fun onModelSelected(model: String) {
        _uiState.value = _uiState.value.copy(selectedModel = model)
        vault.saveSelectedModel(_uiState.value.selectedTabProvider, model)
    }

    fun onProxyUrlChanged(url: String) {
        _uiState.value = _uiState.value.copy(customProxyUrl = url)
    }

    fun saveProxyUrl() {
        vault.saveCustomBaseUrl(_uiState.value.customProxyUrl)
    }

    fun setAsActiveEngine(providerId: AiProviderId) {
        vault.setActiveProvider(providerId)
        _uiState.value = _uiState.value.copy(activeProvider = providerId)
    }

    fun saveKey() {
        val tab = _uiState.value.selectedTabProvider
        val key = _uiState.value.currentKeyInput
        vault.saveApiKey(tab, key)
        val model = _uiState.value.selectedModel.ifBlank {
            AiProvidersRegistry.get(tab).defaultModel
        }
        vault.saveSelectedModel(tab, model)

        val updatedMap = _uiState.value.isKeyConfiguredMap.toMutableMap()
        updatedMap[tab] = key.isNotBlank()

        _uiState.value = _uiState.value.copy(
            savedConfirmation = true,
            isKeyConfiguredMap = updatedMap
        )

        viewModelScope.launch {
            kotlinx.coroutines.delay(2000)
            _uiState.value = _uiState.value.copy(savedConfirmation = false)
        }
    }

    fun removeKey() {
        val tab = _uiState.value.selectedTabProvider
        vault.clearApiKey(tab)
        val updatedMap = _uiState.value.isKeyConfiguredMap.toMutableMap()
        updatedMap[tab] = false
        _uiState.value = _uiState.value.copy(
            currentKeyInput = "",
            isKeyConfiguredMap = updatedMap,
            validationResult = null
        )
    }

    fun testConnection() {
        val tab = _uiState.value.selectedTabProvider
        val key = _uiState.value.currentKeyInput
        val proxy = _uiState.value.customProxyUrl

        _uiState.value = _uiState.value.copy(isTesting = true, validationResult = null)

        viewModelScope.launch {
            val result = vault.validateApiKey(tab, key, proxy)
            _uiState.value = _uiState.value.copy(
                isTesting = false,
                validationResult = result
            )
        }
    }
}
