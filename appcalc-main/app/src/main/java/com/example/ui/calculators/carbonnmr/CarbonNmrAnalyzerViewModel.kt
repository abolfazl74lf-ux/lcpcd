package com.example.ui.calculators.carbonnmr

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CarbonNmrAnalyzerViewModel : ViewModel() {

    // 13C Chemical Shift Reference Database
    val nmrDatabase: List<CarbonNmrPeak> = listOf(
        // Aliphatic Alkyl (Unsubstituted)
        CarbonNmrPeak(8.0, 30.0, "R-CH3", "Primary Alkyl (Methyl)", "Methyl groups. Heavily shielded. DEPT-135 positive (+)", "Aliphatic"),
        CarbonNmrPeak(15.0, 55.0, "R-CH2-R", "Secondary Alkyl (Methylene)", "Methylene groups. DEPT-135 negative/inverted (-)", "Aliphatic"),
        CarbonNmrPeak(20.0, 60.0, "R3-CH", "Tertiary Alkyl (Methine)", "Methine groups. DEPT-90 & DEPT-135 positive (+)", "Aliphatic"),
        CarbonNmrPeak(30.0, 70.0, "R4-C", "Quaternary Alkyl", "Fully substituted quaternary carbon. No DEPT signal", "Aliphatic"),

        // Aliphatic (Heteroatom & Halogens)
        CarbonNmrPeak(0.0, 40.0, "C-I", "Alkyl Iodide", "Heavy atom shielding effect causes unusual upfield shift", "Heteroatom / Halogen"),
        CarbonNmrPeak(25.0, 65.0, "C-Br", "Alkyl Bromide", "Deshielded relative to alkyl iodide", "Heteroatom / Halogen"),
        CarbonNmrPeak(35.0, 80.0, "C-Cl", "Alkyl Chloride", "Deshielded due to electronegative chlorine", "Heteroatom / Halogen"),
        CarbonNmrPeak(70.0, 95.0, "C-F", "Alkyl Fluoride", "Strongest halogen deshielding. Splits into doublets (J_C-F)", "Heteroatom / Halogen"),
        CarbonNmrPeak(20.0, 45.0, "C-S-R", "Thioether / Thiol", "Sulfur is less electronegative than oxygen", "Heteroatom / Halogen"),
        CarbonNmrPeak(40.0, 60.0, "C-N", "Amine", "Aliphatic amines (primary, secondary, tertiary)", "Heteroatom / Halogen"),
        CarbonNmrPeak(50.0, 90.0, "C-O", "Alcohol / Ether", "Deshielded by electronegative oxygen", "Heteroatom / Halogen"),

        // Polymers & Biopolymers
        CarbonNmrPeak(50.0, 85.0, "Ring Carbons", "Saccharides", "Bulk ring carbons (C2, C3, C4, C5) in chitosan, alginate, cellulose", "Polymers"),
        CarbonNmrPeak(60.0, 65.0, "C6-OH", "Saccharides", "Primary alcohol carbon on hexose rings (glucopyranose)", "Polymers"),
        CarbonNmrPeak(90.0, 110.0, "Anomeric (C1)", "Saccharides / Glycosides", "Highly deshielded carbon between two oxygens (O-C-O)", "Polymers"),
        CarbonNmrPeak(65.0, 75.0, "-O-CH2-CH2-O-", "PEG Backbone", "Polyethylene Glycol repeating units (distinct sharp resonance)", "Polymers"),
        CarbonNmrPeak(20.0, 25.0, "N-Ac CH3", "Acetamides / Chitin", "Methyl carbon of N-acetyl group in chitin/chitosan", "Polymers"),
        CarbonNmrPeak(40.0, 45.0, "Polystyrene CH", "Polystyrene Backbone", "Methine backbone carbon", "Polymers"),
        CarbonNmrPeak(40.0, 50.0, "Polystyrene CH2", "Polystyrene Backbone", "Methylene backbone carbon", "Polymers"),

        // Alkynes, Nitriles & Heterocumulenes
        CarbonNmrPeak(65.0, 75.0, "C≡C-H", "Terminal Alkyne", "Shielded by magnetic anisotropy of the triple bond", "Alkene & Alkyne"),
        CarbonNmrPeak(75.0, 95.0, "C≡C-R", "Internal Alkyne", "Deshielded relative to terminal alkynes", "Alkene & Alkyne"),
        CarbonNmrPeak(110.0, 125.0, "C≡N", "Nitrile", "Characteristic sharp, weak singlet", "Alkene & Alkyne"),
        CarbonNmrPeak(105.0, 120.0, "R-N=C=O", "Isocyanate", "Crucial reagent in polyurethane synthesis", "Alkene & Alkyne"),
        CarbonNmrPeak(125.0, 140.0, "R-S-C≡N", "Thiocyanate", "Downfield of nitriles", "Alkene & Alkyne"),

        // Alkenes and Aromatics (100 - 165 ppm)
        CarbonNmrPeak(100.0, 150.0, "C=C", "Alkene (Olefinic)", "Vinylic carbons; sp2 hybridized", "Alkene & Alkyne"),
        CarbonNmrPeak(110.0, 160.0, "Ar-C", "Aromatic", "Benzene rings, PAHs, aromatic core", "Aromatic"),
        CarbonNmrPeak(135.0, 160.0, "Ar-C-O / Ar-C-N", "Substituted Aromatic", "Ipso carbons with electron-donating groups (Phenol, Aniline)", "Aromatic"),
        CarbonNmrPeak(100.0, 120.0, "Ar-C (ortho/para)", "Substituted Aromatic", "Ortho/para carbons shielded by electron-donating groups", "Aromatic"),
        CarbonNmrPeak(145.0, 155.0, "Ar-C (Pyridine C2/C6)", "Pyridine / Bipyridine", "Alpha carbons adjacent to Nitrogen in heterocycles", "Aromatic"),
        CarbonNmrPeak(140.0, 165.0, "C=N-OH", "Oxime", "Coordination chemistry ligands (e.g. Dimethylglyoxime)", "Aromatic"),
        CarbonNmrPeak(145.0, 170.0, "C=N-R", "Imine / Schiff Base", "Dynamic covalent chemistry and hydrogel crosslinking", "Aromatic"),

        // Carbonyl Derivatives (150 - 185 ppm)
        CarbonNmrPeak(150.0, 160.0, "O-CO-O", "Carbonate", "Highly oxidized carbon, shielded for a carbonyl", "Carbonyl (C=O)"),
        CarbonNmrPeak(155.0, 165.0, "N-CO-N", "Urea", "Carbonyl flanked by two nitrogens", "Carbonyl (C=O)"),
        CarbonNmrPeak(160.0, 175.0, "R-CO-NR2", "Amide", "Peptide bonds, polyacrylamides, chitin N-acetyl", "Carbonyl (C=O)"),
        CarbonNmrPeak(160.0, 175.0, "R-CO-O-Ar", "Aryl Ester", "Phenolic esters", "Carbonyl (C=O)"),
        CarbonNmrPeak(165.0, 180.0, "R-CO-O-R", "Alkyl Ester", "Ester linkages (e.g., PLGA, PMMA, ethyl acetate)", "Carbonyl (C=O)"),
        CarbonNmrPeak(165.0, 185.0, "R-COOH", "Carboxylic Acid", "Free carboxylic acids (e.g., Polyacrylic acid, Alginate)", "Carbonyl (C=O)"),
        CarbonNmrPeak(160.0, 175.0, "R-CO-X", "Acid Halide", "Acid chlorides, highly reactive carbonyls", "Carbonyl (C=O)"),
        CarbonNmrPeak(165.0, 175.0, "R-CO-O-CO-R", "Anhydride", "Typically two closely spaced signals if asymmetric", "Carbonyl (C=O)"),

        // Aldehydes & Ketones (185 - 220 ppm)
        CarbonNmrPeak(185.0, 200.0, "Ar-CO-R", "Ketone (Aromatic/Conjugated)", "Conjugation with aromatic ring shields carbonyl", "Carbonyl (C=O)"),
        CarbonNmrPeak(190.0, 205.0, "R-CHO", "Aldehyde", "Very highly deshielded carbonyl carbon", "Carbonyl (C=O)"),
        CarbonNmrPeak(195.0, 220.0, "R-CO-R", "Ketone (Aliphatic)", "Most deshielded standard organic functional group", "Carbonyl (C=O)"),
        CarbonNmrPeak(180.0, 190.0, "Quinone C=O", "Quinones", "Conjugated cyclic diones", "Carbonyl (C=O)"),
        CarbonNmrPeak(190.0, 225.0, "C=S", "Thiocarbonyl", "Extremely deshielded, further downfield than C=O (RAFT agents)", "Carbonyl (C=O)"),
        CarbonNmrPeak(200.0, 230.0, "Metal-Carbene", "Organometallic", "Carbenes (e.g., Grubbs catalyst). Extremely downfield", "Carbonyl (C=O)")
    )

    // --- Tab Navigation State ---
    // 0 = "13C Digitizer", 1 = "Chemical Shift Library"
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // --- Digitizer State ---
    private val _digitizerState = MutableStateFlow(CarbonNmrDigitizerUiState(tolerancePpm = 5.0))
    val digitizerState: StateFlow<CarbonNmrDigitizerUiState> = _digitizerState.asStateFlow()

    private val _calibration = MutableStateFlow(CarbonNmrCalibrationAxis())
    val calibration: StateFlow<CarbonNmrCalibrationAxis> = _calibration.asStateFlow()

    private val _spectrumBitmap = MutableStateFlow<Bitmap?>(null)
    val spectrumBitmap: StateFlow<Bitmap?> = _spectrumBitmap.asStateFlow()

    // --- Chemical Shift Library State ---
    private val _inputShift = MutableStateFlow("")
    val inputShift: StateFlow<String> = _inputShift.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchResults = MutableStateFlow<List<CarbonNmrPeak>>(nmrDatabase)
    val searchResults: StateFlow<List<CarbonNmrPeak>> = _searchResults.asStateFlow()

    init {
        // Automatically load initial sample 13C-NMR chart on first creation
        loadSampleSpectrum()
    }

    // --- Tab Switching ---
    fun setSelectedTab(index: Int) {
        _selectedTab.value = index
    }

    // --- Digitizer Actions ---

    fun addPeak(normalizedX: Float, carbonType: CarbonType = CarbonType.UNASSIGNED) {
        val currentCal = _calibration.value
        val newPeak = CarbonNmrCalibrationEngine.createPeak(
            normalizedX = normalizedX,
            calibration = currentCal,
            carbonType = carbonType,
            isSelected = true
        )
        _digitizerState.update { state ->
            val unselectedExisting = state.peaks.map { it.copy(isSelected = false) }
            state.copy(
                peaks = (unselectedExisting + newPeak).sortedByDescending { it.ppm },
                selectedPeakId = newPeak.id,
                hasUnanalyzedChanges = true
            )
        }
    }

    fun movePeak(id: String, newNormalizedX: Float) {
        val currentCal = _calibration.value
        _digitizerState.update { state ->
            val updated = state.peaks.map { peak ->
                if (peak.id == id) {
                    CarbonNmrCalibrationEngine.updatePeakPosition(peak, newNormalizedX, currentCal)
                } else peak
            }.sortedByDescending { it.ppm }
            state.copy(peaks = updated, hasUnanalyzedChanges = true)
        }
    }

    fun selectPeak(id: String?) {
        _digitizerState.update { state ->
            val updated = state.peaks.map { it.copy(isSelected = it.id == id) }
            state.copy(
                peaks = updated,
                selectedPeakId = id,
                selectedCalibrationPin = null
            )
        }
    }

    fun deletePeak(id: String) {
        _digitizerState.update { state ->
            val updated = state.peaks.filterNot { it.id == id }
            val nextSelectedId = if (state.selectedPeakId == id) null else state.selectedPeakId
            state.copy(
                peaks = updated,
                selectedPeakId = nextSelectedId,
                hasUnanalyzedChanges = true
            )
        }
    }

    fun clearAllPeaks() {
        _digitizerState.update { state ->
            state.copy(
                peaks = emptyList(),
                peakMatches = emptyList(),
                selectedPeakId = null,
                hasUnanalyzedChanges = false
            )
        }
    }

    fun nudgePeakPpm(deltaPpm: Double) {
        val state = _digitizerState.value
        val selId = state.selectedPeakId ?: return
        val currentCal = _calibration.value

        val peak = state.peaks.firstOrNull { it.id == selId } ?: return
        val minP = minOf(currentCal.startAnchor.ppm, currentCal.endAnchor.ppm)
        val maxP = maxOf(currentCal.startAnchor.ppm, currentCal.endAnchor.ppm)
        val targetPpm = (peak.ppm + deltaPpm).coerceIn(minP, maxP)
        val newNormX = CarbonNmrCalibrationEngine.calculateNormalizedX(targetPpm, currentCal)

        val updated = CarbonNmrCalibrationEngine.updatePeakPosition(peak, newNormX, currentCal)
        _digitizerState.update { s ->
            val newPeaks = s.peaks.map { if (it.id == selId) updated else it }.sortedByDescending { it.ppm }
            s.copy(peaks = newPeaks, hasUnanalyzedChanges = true)
        }
    }

    fun setPeakPpm(id: String, targetPpm: Double) {
        val currentCal = _calibration.value
        val minP = minOf(currentCal.startAnchor.ppm, currentCal.endAnchor.ppm)
        val maxP = maxOf(currentCal.startAnchor.ppm, currentCal.endAnchor.ppm)
        val clampedPpm = targetPpm.coerceIn(minP, maxP)
        val newNormX = CarbonNmrCalibrationEngine.calculateNormalizedX(clampedPpm, currentCal)

        _digitizerState.update { state ->
            val newPeaks = state.peaks.map { peak ->
                if (peak.id == id) {
                    CarbonNmrCalibrationEngine.updatePeakPosition(peak, newNormX, currentCal)
                } else peak
            }.sortedByDescending { it.ppm }
            state.copy(peaks = newPeaks, hasUnanalyzedChanges = true)
        }
    }

    fun setPeakCarbonType(id: String, carbonType: CarbonType) {
        _digitizerState.update { state ->
            val newPeaks = state.peaks.map { peak ->
                if (peak.id == id) peak.copy(carbonType = carbonType) else peak
            }
            state.copy(peaks = newPeaks, hasUnanalyzedChanges = true)
        }
    }

    /**
     * Cross-Reference action:
     * Automatically switches to "Chemical Shift Library" tab and filters functional ranges
     * within ±5.0 ppm around active peak.
     */
    fun searchInLibraryForPeak(ppm: Double) {
        val formattedPpm = String.format("%.1f", ppm)
        _inputShift.value = formattedPpm
        _selectedCategory.value = "All"
        filterResults(formattedPpm, "All")
        _selectedTab.value = 1 // Switch to Chemical Shift Library tab
    }

    /**
     * Pin a reference entry from Library directly onto the 13C Digitizer canvas.
     */
    fun pinToDigitizer(ppm: Double, carbonType: CarbonType = CarbonType.UNASSIGNED) {
        val currentCal = _calibration.value
        val normX = CarbonNmrCalibrationEngine.calculateNormalizedX(ppm, currentCal)
        val newPeak = Carbon13Peak(
            ppm = CarbonNmrCalibrationEngine.roundToOneDecimal(ppm),
            carbonType = carbonType,
            normalizedX = normX,
            isSelected = true
        )
        _digitizerState.update { state ->
            val unselected = state.peaks.map { it.copy(isSelected = false) }
            state.copy(
                peaks = (unselected + newPeak).sortedByDescending { it.ppm },
                selectedPeakId = newPeak.id,
                hasUnanalyzedChanges = true
            )
        }
        _selectedTab.value = 0 // Switch to 13C Digitizer tab
    }

    fun setTolerancePpm(tolerance: Double) {
        _digitizerState.update { it.copy(tolerancePpm = tolerance, hasUnanalyzedChanges = true) }
        analyzeSpectrum()
    }

    // --- Calibration Controls ---

    fun updateCalibration(newCal: CarbonNmrCalibrationAxis) {
        _calibration.value = newCal
        // Recalculate ppm for all peaks based on new axis coordinates
        _digitizerState.update { state ->
            val updatedPeaks = state.peaks.map { peak ->
                CarbonNmrCalibrationEngine.updatePeakPpm(peak, newCal)
            }.sortedByDescending { it.ppm }
            state.copy(peaks = updatedPeaks, hasUnanalyzedChanges = true)
        }
    }

    fun selectCalibrationPin(pinType: CarbonNmrCalibrationPinType?) {
        _digitizerState.update { state ->
            state.copy(
                selectedCalibrationPin = pinType,
                selectedPeakId = null,
                peaks = state.peaks.map { it.copy(isSelected = false) }
            )
        }
    }

    fun nudgeCalibrationPin(pinType: CarbonNmrCalibrationPinType, deltaPx: Int, canvasWidth: Float = 1000f) {
        val cal = _calibration.value
        val deltaNorm = deltaPx / canvasWidth

        val updatedCal = when (pinType) {
            CarbonNmrCalibrationPinType.START -> {
                val maxLim = (cal.midAnchor?.normalizedX ?: cal.endAnchor.normalizedX) - 0.01f
                val newX = (cal.startAnchor.normalizedX + deltaNorm).coerceIn(0.001f, maxLim)
                cal.copy(startAnchor = cal.startAnchor.copy(normalizedX = newX))
            }
            CarbonNmrCalibrationPinType.END -> {
                val minLim = (cal.midAnchor?.normalizedX ?: cal.startAnchor.normalizedX) + 0.01f
                val newX = (cal.endAnchor.normalizedX + deltaNorm).coerceIn(minLim, 0.999f)
                cal.copy(endAnchor = cal.endAnchor.copy(normalizedX = newX))
            }
            CarbonNmrCalibrationPinType.MID -> {
                val mid = cal.midAnchor
                if (mid != null) {
                    val minLim = cal.startAnchor.normalizedX + 0.01f
                    val maxLim = cal.endAnchor.normalizedX - 0.01f
                    val newX = (mid.normalizedX + deltaNorm).coerceIn(minLim, maxLim)
                    cal.copy(midAnchor = mid.copy(normalizedX = newX))
                } else cal
            }
        }
        updateCalibration(updatedCal)
    }

    fun setAnchorPpm(pinType: CarbonNmrCalibrationPinType, newPpm: Double) {
        val cal = _calibration.value
        val rounded = CarbonNmrCalibrationEngine.roundToOneDecimal(newPpm)
        val updatedCal = when (pinType) {
            CarbonNmrCalibrationPinType.START -> cal.copy(startAnchor = cal.startAnchor.copy(ppm = rounded))
            CarbonNmrCalibrationPinType.END -> cal.copy(endAnchor = cal.endAnchor.copy(ppm = rounded))
            CarbonNmrCalibrationPinType.MID -> {
                if (cal.midAnchor != null) {
                    cal.copy(midAnchor = cal.midAnchor.copy(ppm = rounded))
                } else cal
            }
        }
        updateCalibration(updatedCal)
    }

    fun toggleSplitAnchor() {
        val cal = _calibration.value
        val updatedCal = if (cal.midAnchor == null) {
            val midX = (cal.startAnchor.normalizedX + cal.endAnchor.normalizedX) / 2f
            val midPpm = CarbonNmrCalibrationEngine.roundToOneDecimal((cal.startAnchor.ppm + cal.endAnchor.ppm) / 2.0)
            cal.copy(midAnchor = CarbonNmrCalibrationAnchor(normalizedX = midX, ppm = midPpm))
        } else {
            cal.copy(midAnchor = null)
        }
        updateCalibration(updatedCal)
    }

    fun loadSampleSpectrum() {
        val cal = _calibration.value
        val sampleBmp = CarbonNmrSampleSpectrumGenerator.generateSampleBitmap(calibration = cal)
        _spectrumBitmap.value = sampleBmp

        // Initialize sample digitized peaks corresponding to the synthetic spectrum:
        // 171.2 (C=O), 128.5 (Arom), 60.5 (CH2), 21.0 (CH3), 14.2 (CH3), 0.0 (TMS)
        val samplePeakConfigs = listOf(
            Pair(171.2, CarbonType.CARBONYL),
            Pair(128.5, CarbonType.AROMATIC_OLEFINIC),
            Pair(60.5, CarbonType.METHYLENE),
            Pair(21.0, CarbonType.METHYL),
            Pair(14.2, CarbonType.METHYL)
        )

        val generatedPeaks = samplePeakConfigs.map { (ppm, type) ->
            val normX = CarbonNmrCalibrationEngine.calculateNormalizedX(ppm, cal)
            Carbon13Peak(
                ppm = ppm,
                carbonType = type,
                normalizedX = normX,
                isSelected = false
            )
        }.sortedByDescending { it.ppm }

        _digitizerState.update { state ->
            state.copy(
                peaks = generatedPeaks,
                selectedPeakId = null,
                hasUnanalyzedChanges = true
            )
        }
        analyzeSpectrum()
    }

    fun importBitmap(bitmap: Bitmap) {
        _spectrumBitmap.value = bitmap
    }

    // --- Peak Spectral Matching & Analysis ---

    fun analyzeSpectrum() {
        val state = _digitizerState.value
        val tol = state.tolerancePpm

        val matches = state.peaks.map { peak ->
            val matchingShifts = nmrDatabase.filter { ref ->
                peak.ppm >= (ref.minPpm - tol) && peak.ppm <= (ref.maxPpm + tol)
            }
            Carbon13PeakMatch(peak, matchingShifts)
        }

        _digitizerState.update {
            it.copy(
                peakMatches = matches,
                hasUnanalyzedChanges = false,
                isAnalyzing = false
            )
        }
    }

    fun generateReport(): String {
        val state = _digitizerState.value
        val cal = _calibration.value

        val sb = StringBuilder()
        sb.appendLine("13C-NMR SPECTRAL DIGITIZER REPORT")
        sb.appendLine("=================================")
        sb.appendLine("Calibration Range: ${cal.startAnchor.ppm} ppm -> ${cal.endAnchor.ppm} ppm")
        sb.appendLine("Tolerance Window: ±${state.tolerancePpm} ppm")
        sb.appendLine("Digitized Peaks Count: ${state.peaks.size}")
        sb.appendLine()

        state.peakMatches.forEachIndexed { index, match ->
            val p = match.peak
            val typeStr = if (p.carbonType != CarbonType.UNASSIGNED) " (${p.carbonType.code})" else ""
            sb.appendLine("[Peak ${index + 1}] δ ${String.format("%.1f", p.ppm)} ppm$typeStr")
            sb.appendLine("  Classification: ${p.carbonType.label} - ${p.carbonType.deptHint}")
            if (match.matchedShifts.isEmpty()) {
                sb.appendLine("  No database shift match within ±${state.tolerancePpm} ppm.")
            } else {
                sb.appendLine("  Matched Functional Environments (${match.matchedShifts.size}):")
                match.matchedShifts.forEach { ref ->
                    sb.appendLine("   • ${ref.carbonEnvironment} (${ref.functionalGroup}, ${ref.minPpm} - ${ref.maxPpm} ppm)")
                    sb.appendLine("     Note: ${ref.notes}")
                }
            }
            sb.appendLine()
        }

        return sb.toString()
    }

    // --- Chemical Shift Library Actions ---

    fun updateInput(input: String) {
        _inputShift.value = input
        filterResults(input, _selectedCategory.value)
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
        filterResults(_inputShift.value, category)
    }

    private fun filterResults(input: String, category: String) {
        val shift = input.trim().toDoubleOrNull()
        val tolerance = 5.0 // 13C standard tolerance window ±5.0 ppm

        val categoryFiltered = if (category == "All") {
            nmrDatabase
        } else {
            nmrDatabase.filter { it.category.equals(category, ignoreCase = true) }
        }

        if (shift == null) {
            _searchResults.value = categoryFiltered
            return
        }

        val filteredList = categoryFiltered.filter { peak ->
            shift >= (peak.minPpm - tolerance) && shift <= (peak.maxPpm + tolerance)
        }

        _searchResults.value = filteredList
    }
}
