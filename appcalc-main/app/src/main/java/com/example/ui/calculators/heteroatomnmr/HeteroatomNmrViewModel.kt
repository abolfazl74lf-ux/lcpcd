package com.example.ui.calculators.heteroatomnmr

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class HeteroatomNmrPeak(
    val nucleus: String,
    val minPpm: Double,
    val maxPpm: Double,
    val environment: String,
    val notes: String
)

class HeteroatomNmrViewModel : ViewModel() {

    private val nmrDatabase = listOf(
        // =======================
        // 31P NMR (Ref: 85% H3PO4)
        // =======================
        HeteroatomNmrPeak("31P", -250.0, -230.0, "PH3", "Phosphine gas. Highly shielded."),
        HeteroatomNmrPeak("31P", -100.0, -30.0, "RPH2", "Primary Phosphines. Strongly upfield."),
        HeteroatomNmrPeak("31P", -90.0, -10.0, "R2PH", "Secondary Phosphines."),
        HeteroatomNmrPeak("31P", -70.0, -10.0, "R3P (Aliphatic)", "Tertiary Phosphines (Trialkyl)."),
        HeteroatomNmrPeak("31P", -15.0, 10.0, "Ar3P (e.g. PPh3)", "Tertiary Phosphines (Triaryl). PPh3 is typically ~ -6 ppm."),
        HeteroatomNmrPeak("31P", 10.0, 40.0, "R4P+", "Phosphonium salts. Deshielded due to positive charge."),
        HeteroatomNmrPeak("31P", 20.0, 40.0, "Ar3P=O", "Triarylphosphine Oxides (e.g., TPPO at ~29 ppm)."),
        HeteroatomNmrPeak("31P", 40.0, 60.0, "R3P=O", "Trialkylphosphine Oxides."),
        HeteroatomNmrPeak("31P", 10.0, 40.0, "R-P(=O)(OR')2", "Phosphonates. Common in Horner-Wadsworth-Emmons reagents."),
        HeteroatomNmrPeak("31P", 100.0, 140.0, "P(OR)3", "Phosphites. Highly deshielded relative to phosphates."),
        HeteroatomNmrPeak("31P", -20.0, 0.0, "O=P(OR)3", "Phosphates. Trialkyl/triaryl phosphates."),
        HeteroatomNmrPeak("31P", -25.0, -5.0, "ATP / ADP / AMP", "Biological polyphosphates. Typically distinct α, β, γ signals (-5 to -22 ppm)."),
        HeteroatomNmrPeak("31P", 130.0, 155.0, "(RO)2P-NR2", "Phosphoramidites. Used in oligonucleotide synthesis."),
        HeteroatomNmrPeak("31P", -155.0, -135.0, "PF6-", "Hexafluorophosphate anion. Septet due to coupling to 6 equivalent 19F atoms."),
        HeteroatomNmrPeak("31P", -2.0, 2.0, "H3PO4", "Orthophosphoric acid (Reference at 0 ppm)."),
        HeteroatomNmrPeak("31P", 10.0, 30.0, "R3P=CR2", "Phosphorus Ylides (Wittig reagents)."),
        HeteroatomNmrPeak("31P", 20.0, 35.0, "Pd(PPh3)4 / Pt(PPh3)4", "Metal-bound triphenylphosphine (Pd0/Pt0). Shifted downfield from free PPh3."),
        HeteroatomNmrPeak("31P", 30.0, 50.0, "Rh(PPh3)3Cl", "Wilkinson's Catalyst. Displays Rh-P coupling (doublets/dd)."),
        HeteroatomNmrPeak("31P", 60.0, 120.0, "R2PCl", "Chlorophosphines (Dialkyl/Diaryl)."),
        HeteroatomNmrPeak("31P", 140.0, 200.0, "RPCl2", "Dichlorophosphines (Alkyl/Aryl)."),
        HeteroatomNmrPeak("31P", 215.0, 225.0, "PCl3", "Phosphorus trichloride. Extremely deshielded."),
        HeteroatomNmrPeak("31P", 2.0, 5.0, "POCl3", "Phosphoryl chloride."),
        HeteroatomNmrPeak("31P", -12.0, -5.0, "P2O7 4-", "Pyrophosphates."),
        HeteroatomNmrPeak("31P", -30.0, -15.0, "Polyphosphates", "Internal phosphates in long chains."),
        HeteroatomNmrPeak("31P", -2.0, 5.0, "Monobasic Phosphates", "H2PO4- dependent on pH."),
        HeteroatomNmrPeak("31P", 2.0, 8.0, "Dibasic Phosphates", "HPO4 2- dependent on pH."),

        // =======================
        // 19F NMR (Ref: CFCl3)
        // =======================
        HeteroatomNmrPeak("19F", -2.0, 2.0, "CFCl3", "Trichlorofluoromethane (Reference at 0 ppm)."),
        HeteroatomNmrPeak("19F", 20.0, 50.0, "R-C(=O)F", "Acyl Fluorides. Highly deshielded (positive ppm)."),
        HeteroatomNmrPeak("19F", 30.0, 60.0, "R-SO2F", "Sulfonyl Fluorides. Deshielded, positive ppm."),
        HeteroatomNmrPeak("19F", 55.0, 65.0, "SF6", "Sulfur hexafluoride."),
        HeteroatomNmrPeak("19F", -80.0, -60.0, "-CF3 (Aliphatic)", "Trifluoromethyl group attached to alkyl chains."),
        HeteroatomNmrPeak("19F", -135.0, -100.0, "-CF2- (Aliphatic)", "Methylene fluorines. Diastereotopic if near chiral center."),
        HeteroatomNmrPeak("19F", -220.0, -150.0, "-CF (Aliphatic)", "Methine fluorine. Highly upfield."),
        HeteroatomNmrPeak("19F", -120.0, -110.0, "Ar-F", "Monofluorobenzene derivatives."),
        HeteroatomNmrPeak("19F", -145.0, -135.0, "Ar-F (Ortho)", "Ortho fluorines in C6F5 groups."),
        HeteroatomNmrPeak("19F", -155.0, -150.0, "Ar-F (Para)", "Para fluorine in C6F5 groups."),
        HeteroatomNmrPeak("19F", -165.0, -160.0, "Ar-F (Meta) / C6F6", "Meta fluorines in C6F5 or Hexafluorobenzene."),
        HeteroatomNmrPeak("19F", -65.0, -60.0, "Ar-CF3", "Benzotrifluorides."),
        HeteroatomNmrPeak("19F", -78.0, -70.0, "CF3COO-", "Trifluoroacetate (TFA anion). ~ -76 ppm in D2O."),
        HeteroatomNmrPeak("19F", -80.0, -75.0, "CF3SO3-", "Triflate anion (OTf). Often used as a counterion."),
        HeteroatomNmrPeak("19F", -80.0, -70.0, "CF3-C(=O)R", "Trifluoroacetyl group."),
        HeteroatomNmrPeak("19F", -155.0, -145.0, "BF4-", "Tetrafluoroborate anion. Sharp multiplet (B coupling)."),
        HeteroatomNmrPeak("19F", -75.0, -65.0, "PF6-", "Hexafluorophosphate anion. Doublet due to 31P coupling (J ~ 710 Hz)."),
        HeteroatomNmrPeak("19F", -130.0, -110.0, "SbF6-", "Hexafluoroantimonate anion."),
        HeteroatomNmrPeak("19F", -70.0, -60.0, "AsF6-", "Hexafluoroarsenate anion."),
        HeteroatomNmrPeak("19F", -125.0, -115.0, "F-", "Aqueous / Naked fluoride ion. Shift highly solvent dependent."),
        HeteroatomNmrPeak("19F", -160.0, -150.0, "HF2-", "Bifluoride anion."),
        HeteroatomNmrPeak("19F", -165.0, -160.0, "HF (aq)", "Aqueous hydrofluoric acid."),
        HeteroatomNmrPeak("19F", -85.0, -80.0, "CF3-CF2- (Terminal)", "Terminal CF3 of a perfluoroalkyl chain."),
        HeteroatomNmrPeak("19F", -130.0, -115.0, "-CF2- (Perfluoro)", "Internal CF2 groups in Teflon-like chains."),
        HeteroatomNmrPeak("19F", -120.0, -90.0, "C=C-F", "Fluoroalkenes (Vinylic fluorines)."),
        HeteroatomNmrPeak("19F", 210.0, 230.0, "NF4+", "Tetrafluoroammonium. Extremely deshielded."),
        HeteroatomNmrPeak("19F", -180.0, -170.0, "XeF2", "Xenon difluoride."),
        HeteroatomNmrPeak("19F", -110.0, -90.0, "gem-Difluoro", "C-F2-C isolated groups in aliphatic chains."),
        HeteroatomNmrPeak("19F", -180.0, -170.0, "Fluorocyclohexane", "Axial/Equatorial fluorine (dynamic at RT, split at low temp).")
    )

    private val _selectedNucleus = MutableStateFlow("31P")
    val selectedNucleus: StateFlow<String> = _selectedNucleus.asStateFlow()

    private val _inputShift = MutableStateFlow("")
    val inputShift: StateFlow<String> = _inputShift.asStateFlow()

    private val _searchResults = MutableStateFlow<List<HeteroatomNmrPeak>>(
        nmrDatabase.filter { it.nucleus == "31P" }
    )
    val searchResults: StateFlow<List<HeteroatomNmrPeak>> = _searchResults.asStateFlow()

    fun updateNucleus(nucleus: String) {
        _selectedNucleus.value = nucleus
        filterResults(_inputShift.value, nucleus)
    }

    fun updateInput(input: String) {
        // Allow formatting characters so the user can easily type '-' for negative shifts
        // Filter handles the parsing safely.
        _inputShift.value = input
        filterResults(input, _selectedNucleus.value)
    }

    private fun filterResults(input: String, nucleus: String) {
        val baseList = nmrDatabase.filter { it.nucleus == nucleus }
        val shift = input.trim().toDoubleOrNull()
        
        if (shift == null) {
            _searchResults.value = baseList
            return
        }
        
        val tolerance = 5.0
        val filteredList = baseList.filter { peak ->
            shift >= (peak.minPpm - tolerance) && 
            shift <= (peak.maxPpm + tolerance)
        }
        
        _searchResults.value = filteredList
    }
}
