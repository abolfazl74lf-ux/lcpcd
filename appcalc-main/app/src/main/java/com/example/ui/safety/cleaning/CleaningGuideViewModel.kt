package com.example.ui.safety.cleaning

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CleaningUiState(
    val selectedResidue: ResidueType? = null,
    val selectedMaterial: LabwareType? = null,
    val currentProtocol: CleaningProtocol? = null,
    val isGenerating: Boolean = false
)

class CleaningGuideViewModel : ViewModel() {
    private val repository = CleaningProtocolRepository()
    private val _uiState = MutableStateFlow(CleaningUiState())
    val uiState: StateFlow<CleaningUiState> = _uiState.asStateFlow()

    fun selectResidue(residue: ResidueType) {
        _uiState.update { it.copy(selectedResidue = residue) }
        computeProtocol()
    }

    fun selectMaterial(material: LabwareType) {
        _uiState.update { it.copy(selectedMaterial = material) }
        computeProtocol()
    }

    private fun computeProtocol() {
        val state = _uiState.value
        if (state.selectedResidue != null && state.selectedMaterial != null) {
            val protocol = repository.getProtocol(state.selectedResidue, state.selectedMaterial)
            _uiState.update { it.copy(currentProtocol = protocol) }
        } else {
            _uiState.update { it.copy(currentProtocol = null) }
        }
    }

    fun reset() {
        _uiState.update { CleaningUiState() }
    }
}
