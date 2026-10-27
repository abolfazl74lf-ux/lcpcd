package com.example.ui.calculators.saltdissolution

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Locale

enum class DissolutionMode { ACID, BASE }
enum class BasePhysicalState { SOLID, LIQUID }

data class AcidPreset(
    val name: String,
    val molarMass: Double,
    val pka: Double,
    val protons: Int
)

data class BasePreset(
    val name: String,
    val molarMass: Double
)

data class InsolubleBasePreset(
    val name: String,
    val molarMass: Double,
    val pka: Double,
    val basicGroups: Int
)

data class NeutralizingAcidPreset(
    val name: String,
    val molarMass: Double
)

object SaltDissolutionPresets {
    val commonAcids = listOf(
        AcidPreset("Salicylic Acid", 138.12, 2.97, 1),
        AcidPreset("Citric Acid", 192.12, 3.13, 3),
        AcidPreset("Benzoic Acid", 122.12, 4.20, 1)
    )

    val commonBases = listOf(
        BasePreset("NaOH", 40.0),
        BasePreset("KOH", 56.11),
        BasePreset("TEA (Triethanolamine)", 149.19)
    )

    val commonInsolubleBases = listOf(
        InsolubleBasePreset("Lidocaine (Free Base)", 234.34, 7.90, 1),
        InsolubleBasePreset("Diphenhydramine", 255.36, 9.00, 1),
        InsolubleBasePreset("Aniline", 93.13, 4.60, 1)
    )

    val commonNeutralizingAcids = listOf(
        NeutralizingAcidPreset("HCl (Hydrochloric Acid)", 36.46),
        NeutralizingAcidPreset("Citric Acid", 192.12),
        NeutralizingAcidPreset("Sulfuric Acid", 98.08),
        NeutralizingAcidPreset("Acetic Acid", 60.05)
    )
}

data class DissolutionInputs(
    val mode: DissolutionMode = DissolutionMode.ACID,
    val selectedAcid: String = "Custom",
    val selectedInsolubleBase: String = "Custom",
    val compoundMass: String = "",
    val compoundMolarMass: String = "",
    val compoundPka: String = "",
    val equivalents: String = "1", // Number of Acidic Protons (n) or Basic Groups (n)
    val baseState: BasePhysicalState = BasePhysicalState.SOLID,
    val selectedBase: String = "Custom",
    val selectedNeutralizingAcid: String = "Custom",
    val agentMolarMass: String = "40.0",
    val agentConcentration: String = "", // Molarity (M)
    val finalVolumeMl: String = "" // Final Target Volume (mL)
)

data class SaltDissolutionResult(
    val baseState: BasePhysicalState,
    val agentMassRequired: Double?,
    val agentVolumeRequired: Double?,
    val targetPh: Double?,
    val mainResultText: String?,
    val saltMassGrams: Double?,
    val saltPercentWv: Double?,
    val saltMgPerMl: Double?,
    val acidPercentWv: Double?,
    val acidMgPerMl: Double?,
    val isLiquidMolarityMissing: Boolean = false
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
        val finalVol = state.finalVolumeMl.toDoubleOrNull()

        var targetPh: Double? = null
        var massReq: Double? = null
        var volReq: Double? = null
        var mainText: String? = null
        var saltMassG: Double? = null
        var saltPercent: Double? = null
        var saltMgMl: Double? = null
        var activePercent: Double? = null
        var activeMgMl: Double? = null
        var isMissingMolarity = false

        if (pka != null) {
            targetPh = if (state.mode == DissolutionMode.ACID) pka + 2.0 else pka - 2.0
        }

        val agentLabel = if (state.mode == DissolutionMode.ACID) {
            if (state.selectedBase != "Custom" && state.selectedBase.isNotBlank()) state.selectedBase else "Base"
        } else {
            if (state.selectedNeutralizingAcid != "Custom" && state.selectedNeutralizingAcid.isNotBlank()) state.selectedNeutralizingAcid else "Acid"
        }

        if (compMass != null && compMm != null && compMm > 0 && eq != null && eq > 0) {
            val molesOfCompound = compMass / compMm
            val molesOfAgentNeeded = molesOfCompound * eq

            if (state.baseState == BasePhysicalState.SOLID) {
                if (agentMm != null && agentMm > 0) {
                    val m = molesOfAgentNeeded * agentMm
                    massReq = m
                    mainText = String.format(Locale.US, "Add %.4f g of %s (Solid)", m, agentLabel)
                }
            } else {
                // Liquid Agent: Volume (mL) = (Moles of Compound * Equivalents * 1000) / Molarity
                if (agentConc != null && agentConc > 0) {
                    val v = (molesOfCompound * eq * 1000.0) / agentConc
                    volReq = v
                    mainText = String.format(Locale.US, "Add %.2f mL of %s (Liquid)", v, agentLabel)
                } else {
                    isMissingMolarity = true
                }
            }

            // Salt mass and concentration calculations
            if (agentMm != null && agentMm > 0) {
                val saltMolarMass = if (state.mode == DissolutionMode.ACID) {
                    val isAmine = state.selectedBase.contains("TEA", ignoreCase = true) ||
                            state.selectedBase.contains("Triethanolamine", ignoreCase = true) ||
                            state.selectedBase.contains("Amine", ignoreCase = true)
                    if (isAmine) {
                        compMm + (eq * agentMm)
                    } else {
                        val cationNetAddition = (agentMm - 18.0153).coerceAtLeast(0.0)
                        compMm + (eq * cationNetAddition)
                    }
                } else {
                    // Dissolve Base mode: Base + Acid -> Addition salt (e.g., Lidocaine + HCl -> Lidocaine·HCl)
                    compMm + (eq * agentMm)
                }
                val saltTotalG = molesOfCompound * saltMolarMass
                saltMassG = saltTotalG

                if (finalVol != null && finalVol > 0) {
                    saltPercent = (saltTotalG / finalVol) * 100.0
                    saltMgMl = (saltTotalG * 1000.0) / finalVol
                    activePercent = (compMass / finalVol) * 100.0
                    activeMgMl = (compMass * 1000.0) / finalVol
                }
            } else if (finalVol != null && finalVol > 0) {
                activePercent = (compMass / finalVol) * 100.0
                activeMgMl = (compMass * 1000.0) / finalVol
            }
        }

        SaltDissolutionResult(
            baseState = state.baseState,
            agentMassRequired = massReq,
            agentVolumeRequired = volReq,
            targetPh = targetPh,
            mainResultText = mainText,
            saltMassGrams = saltMassG,
            saltPercentWv = saltPercent,
            saltMgPerMl = saltMgMl,
            acidPercentWv = activePercent,
            acidMgPerMl = activeMgMl,
            isLiquidMolarityMissing = isMissingMolarity
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SaltDissolutionResult(
            baseState = BasePhysicalState.SOLID,
            agentMassRequired = null,
            agentVolumeRequired = null,
            targetPh = null,
            mainResultText = null,
            saltMassGrams = null,
            saltPercentWv = null,
            saltMgPerMl = null,
            acidPercentWv = null,
            acidMgPerMl = null
        )
    )

    fun updateMode(mode: DissolutionMode) {
        _inputs.value = _inputs.value.copy(mode = mode)
    }

    fun selectAcid(name: String) {
        val preset = SaltDissolutionPresets.commonAcids.find { it.name == name }
        if (preset != null) {
            _inputs.value = _inputs.value.copy(
                selectedAcid = name,
                compoundMolarMass = preset.molarMass.toString(),
                compoundPka = preset.pka.toString(),
                equivalents = preset.protons.toString()
            )
        } else {
            _inputs.value = _inputs.value.copy(selectedAcid = "Custom")
        }
    }

    fun selectInsolubleBase(name: String) {
        val preset = SaltDissolutionPresets.commonInsolubleBases.find { it.name == name }
        if (preset != null) {
            _inputs.value = _inputs.value.copy(
                selectedInsolubleBase = name,
                compoundMolarMass = preset.molarMass.toString(),
                compoundPka = preset.pka.toString(),
                equivalents = preset.basicGroups.toString()
            )
        } else {
            _inputs.value = _inputs.value.copy(selectedInsolubleBase = "Custom")
        }
    }

    fun selectBase(name: String) {
        val preset = SaltDissolutionPresets.commonBases.find { it.name == name }
        if (preset != null) {
            _inputs.value = _inputs.value.copy(
                selectedBase = name,
                agentMolarMass = preset.molarMass.toString()
            )
        } else {
            _inputs.value = _inputs.value.copy(selectedBase = "Custom")
        }
    }

    fun selectNeutralizingAcid(name: String) {
        val preset = SaltDissolutionPresets.commonNeutralizingAcids.find { it.name == name }
        if (preset != null) {
            _inputs.value = _inputs.value.copy(
                selectedNeutralizingAcid = name,
                agentMolarMass = preset.molarMass.toString()
            )
        } else {
            _inputs.value = _inputs.value.copy(selectedNeutralizingAcid = "Custom")
        }
    }

    fun updateBaseState(state: BasePhysicalState) {
        _inputs.value = _inputs.value.copy(baseState = state)
    }

    fun updateCompoundMass(value: String) {
        _inputs.value = _inputs.value.copy(compoundMass = value)
    }

    fun updateCompoundMolarMass(value: String) {
        _inputs.value = _inputs.value.copy(
            compoundMolarMass = value,
            selectedAcid = "Custom",
            selectedInsolubleBase = "Custom"
        )
    }

    fun updateCompoundPka(value: String) {
        _inputs.value = _inputs.value.copy(
            compoundPka = value,
            selectedAcid = "Custom",
            selectedInsolubleBase = "Custom"
        )
    }

    fun updateEquivalents(value: String) {
        _inputs.value = _inputs.value.copy(
            equivalents = value,
            selectedAcid = "Custom",
            selectedInsolubleBase = "Custom"
        )
    }

    fun updateAgentMolarMass(value: String) {
        _inputs.value = _inputs.value.copy(
            agentMolarMass = value,
            selectedBase = "Custom",
            selectedNeutralizingAcid = "Custom"
        )
    }

    fun updateAgentConcentration(value: String) {
        _inputs.value = _inputs.value.copy(agentConcentration = value)
    }

    fun updateFinalVolume(value: String) {
        _inputs.value = _inputs.value.copy(finalVolumeMl = value)
    }
}

