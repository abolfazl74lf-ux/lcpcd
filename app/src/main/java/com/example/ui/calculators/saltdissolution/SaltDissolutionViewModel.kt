package com.example.ui.calculators.saltdissolution

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class DissolutionMode { ACID, BASE }

data class DissolutionInputs(
    val mode: DissolutionMode = DissolutionMode.ACID,
    val compoundMass: String = "",
    val compoundMolarMass: String = "",
    val compoundPka: String = "",
    val equivalents: String = "1",
    val agentMolarMass: String = "40.0",
    val agentConcentration: String = ""
)

data class SaltDissolutionResult(
    val agentMassRequired: Double?,
    val agentVolumeRequired: Double?,
    val targetPh: Double?
)

class SaltDissolutionViewModel : ViewModel() {

    private val _inputs = MutableStateFlow(DissolutionInputs())
    val inputs: StateFlow<DissolutionInputs> = _inputs.asStateFlow()

    val result: StateFlow<SaltDissolutionResult> = _inputs.map { state ->
        val compMass = state.compoundMass.toDoubleOrNull()
        val compMm = state.compoundMolarMass.toDoubleOrNull()
        val pka = state.compoundPka.toDoubleOrNull()
        val eq = state.equivalents.toDoubleOrNull()
        val agentMm = state.agentMolarMass.toDoubleOrNull()
        val agentConc = state.agentConcentration.toDoubleOrNull()
        
        var targetPh: Double? = null
        var massReq: Double? = null
        var volReq: Double? = null
        
        if (pka != null) {
            targetPh = if (state.mode == DissolutionMode.ACID) pka + 2.0 else pka - 2.0
        }
        
        if (compMass != null && compMm != null && compMm > 0 && eq != null && agentMm != null) {
            val molesOfCompound = compMass / compMm
            val molesOfAgentNeeded = molesOfCompound * eq
            massReq = molesOfAgentNeeded * agentMm
            
            if (agentConc != null && agentConc > 0) {
                volReq = (molesOfAgentNeeded / agentConc) * 1000.0
            }
        }
        
        SaltDissolutionResult(
            agentMassRequired = massReq,
            agentVolumeRequired = volReq,
            targetPh = targetPh
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SaltDissolutionResult(null, null, null)
    )

    fun updateMode(mode: DissolutionMode) {
        _inputs.value = _inputs.value.copy(mode = mode)
    }

    fun updateCompoundMass(value: String) {
        _inputs.value = _inputs.value.copy(compoundMass = value)
    }

    fun updateCompoundMolarMass(value: String) {
        _inputs.value = _inputs.value.copy(compoundMolarMass = value)
    }

    fun updateCompoundPka(value: String) {
        _inputs.value = _inputs.value.copy(compoundPka = value)
    }

    fun updateEquivalents(value: String) {
        _inputs.value = _inputs.value.copy(equivalents = value)
    }

    fun updateAgentMolarMass(value: String) {
        _inputs.value = _inputs.value.copy(agentMolarMass = value)
    }

    fun updateAgentConcentration(value: String) {
        _inputs.value = _inputs.value.copy(agentConcentration = value)
    }
}
