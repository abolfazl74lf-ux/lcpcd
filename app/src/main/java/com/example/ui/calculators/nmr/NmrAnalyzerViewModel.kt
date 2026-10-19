package com.example.ui.calculators.nmr

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class NmrAnalyzerViewModel : ViewModel() {

    // --- Tab Selection (0: NMR Digitizer, 1: Chemical Shift Library) ---
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    fun setSelectedTab(tabIndex: Int) {
        _selectedTab.value = tabIndex
    }

    // --- Spectrum Image State ---
    private val _spectrumBitmap = MutableStateFlow<Bitmap?>(null)
    val spectrumBitmap: StateFlow<Bitmap?> = _spectrumBitmap.asStateFlow()

    // --- Calibration Axis State (Default: Left 12.0 ppm down to Right 0.0 ppm TMS) ---
    private val _calibration = MutableStateFlow(
        NmrCalibrationAxis(
            startAnchor = NmrCalibrationAnchor(normalizedX = 0.08f, ppm = 12.0),
            endAnchor = NmrCalibrationAnchor(normalizedX = 0.95f, ppm = 0.0),
            midAnchor = null,
            axisY = 0.86f
        )
    )
    val calibration: StateFlow<NmrCalibrationAxis> = _calibration.asStateFlow()

    // --- Digitizer State ---
    private val _digitizerUiState = MutableStateFlow(NmrDigitizerUiState())
    val digitizerUiState: StateFlow<NmrDigitizerUiState> = _digitizerUiState.asStateFlow()

    // --- Database of 1H-NMR Reference Shifts ---
    val nmrDatabase: List<NmrReferenceShift> = listOf(
        // Aliphatic (Standard)
        NmrReferenceShift(0.8, 1.2, "-CH3", "Primary Alkyl", "Typically a triplet if adjacent to CH2 (J ~ 7 Hz)"),
        NmrReferenceShift(1.2, 1.5, "-CH2-", "Secondary Alkyl", "Multiplets common in long chains"),
        NmrReferenceShift(1.5, 1.8, "-CH<", "Tertiary Alkyl", "Complex multiplet, heavily split by adjacent protons"),

        // Allylic, Benzylic, and Alpha-Carbonyl
        NmrReferenceShift(1.6, 2.6, "C=C-CH", "Allylic", "Protons adjacent to double bonds"),
        NmrReferenceShift(2.2, 3.0, "Ar-CH", "Benzylic", "Protons adjacent to aromatic ring, characteristic Quartet/Multiplet"),
        NmrReferenceShift(2.0, 2.7, "-CO-CH", "Alpha to Carbonyl", "Ketones, esters, aldehydes alpha-protons. Singlet or multiplet"),

        // Alkynes & Heteroatoms
        NmrReferenceShift(1.7, 3.1, "C≡C-H", "Terminal Alkyne", "Relatively shielded due to diamagnetic anisotropy"),
        NmrReferenceShift(2.5, 4.0, "-CH-X", "Alkyl Halide", "Shift increases with halogen electronegativity (I < Br < Cl < F)"),
        NmrReferenceShift(3.3, 4.5, "-CH-O-", "Ether / Alcohol", "Deshielded by oxygen. Very common in PEGs, carbohydrates"),
        NmrReferenceShift(2.2, 2.9, "-CH-N-", "Amine", "Adjacent to amine nitrogen"),

        // Vinylic and Aromatic
        NmrReferenceShift(4.5, 6.5, "C=C-H", "Vinylic", "Double bond protons. Coupling constants specify cis (J ~ 10 Hz) / trans (J ~ 16 Hz)"),
        NmrReferenceShift(6.5, 8.5, "Ar-H", "Aromatic", "Highly deshielded by aromatic ring current. Multiplet/Doublet"),

        // Aldehydes and Acids
        NmrReferenceShift(9.0, 10.0, "R-CHO", "Aldehyde", "Typically a sharp singlet or doublet, highly deshielded (9-10 ppm)"),
        NmrReferenceShift(10.0, 13.0, "R-COOH", "Carboxylic Acid", "Very broad, downfield singlet, exchanges with D2O"),

        // Exchangeable Protons (O-H, N-H, S-H)
        NmrReferenceShift(0.5, 5.0, "R-OH", "Alcohol", "Broad singlet, position concentration/solvent dependent. D2O exchangeable"),
        NmrReferenceShift(4.0, 7.0, "Ar-OH", "Phenol", "Broader and further downfield than aliphatic alcohols"),
        NmrReferenceShift(1.0, 5.0, "R-NH2", "Amine (Primary/Secondary)", "Broad singlet, D2O exchangeable"),
        NmrReferenceShift(5.0, 9.0, "R-CO-NH", "Amide", "Often broad, downfield from amines (5.5 - 8.5 ppm)"),
        NmrReferenceShift(1.0, 2.0, "R-SH", "Thiol", "Does not hydrogen bond strongly, relatively narrow shift range"),

        // Polymer & Biopolymer Specifics
        NmrReferenceShift(1.9, 2.2, "N-Ac CH3", "N-acetyl methyl", "Common in Chitosan, Hyaluronic Acid. Sharp singlet"),
        NmrReferenceShift(3.2, 4.3, "Ring Protons", "Saccharides", "Bulk ring protons in cellulose, alginate, chitosan. Overlapping multiplets"),
        NmrReferenceShift(4.5, 5.5, "H-1 (Anomeric)", "Saccharides / Glycosides", "Anomeric proton. Alpha/beta configuration changes coupling (J)"),
        NmrReferenceShift(2.8, 3.2, "H-2 (Amine adj.)", "Chitosan / Glucosamine", "Proton on carbon 2 adjacent to primary amine in deacetylated units"),
        NmrReferenceShift(3.5, 3.7, "-CH2-CH2-O-", "Polyethylene Glycol (PEG)", "Intense, dominant singlet from the repeating backbone"),
        NmrReferenceShift(3.5, 4.5, "Ar-CH2-Ar", "Phenolic Resins", "Methylene bridge in novolacs/resols"),
        NmrReferenceShift(6.5, 7.5, "Ar-H (Polymer)", "Polystyrene / Lignin", "Broad bands rather than sharp multiplets due to polymeric relaxation"),
        NmrReferenceShift(2.5, 3.5, "Epoxide ring H", "Epoxy Resins", "Characteristic upfield shift due to 3-membered ring strain"),

        // Sensors, Ligands & Specialty
        NmrReferenceShift(10.0, 12.0, "C=N-OH", "Oxime -OH", "Metal chelators (e.g., dimethylglyoxime). Broad, highly deshielded"),
        NmrReferenceShift(7.5, 8.5, "Ar-H", "Pyridine/Bipyridine", "Protons ortho to nitrogen are heavily deshielded"),
        NmrReferenceShift(8.5, 9.5, "Ar-H (Alpha)", "Pyridine/Bipyridine", "Alpha protons on coordinated or free pyridine rings"),
        NmrReferenceShift(1.5, 2.5, "Ac-CH3", "Acetate/Acetyl", "Methyl group of acetate esters or metal acetates"),
        NmrReferenceShift(3.8, 4.0, "Ar-OCH3", "Methoxy on Aryl", "Common in lignin models (guaiacyl/syringyl units)"),
        NmrReferenceShift(12.0, 15.0, "Enol -OH", "Hydrogen-bonded Enol", "Beta-diketones (e.g., acetylacetone). Extremely deshielded singlet"),
        NmrReferenceShift(4.0, 5.0, "Cp-H", "Cyclopentadienyl", "Metallocenes (e.g., Ferrocene). Typically a sharp singlet around 4.15 ppm"),
        NmrReferenceShift(7.5, 8.5, "N-H (Pyrrole)", "Porphyrins / Pyrroles", "Can appear highly shielded (negative ppm) or downfield depending on macrocycle")
    )

    // --- Library Search & Filter State ---
    private val _inputShift = MutableStateFlow("")
    val inputShift: StateFlow<String> = _inputShift.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchResults = MutableStateFlow<List<NmrReferenceShift>>(nmrDatabase)
    val searchResults: StateFlow<List<NmrReferenceShift>> = _searchResults.asStateFlow()

    init {
        // Automatically initialize sample peaks and spectrum
        initSamplePeaks()
        loadSampleSpectrum()
    }

    // --- Image & Sample Loading ---

    fun initSamplePeaks() {
        // Reset calibration to standard 12.0 -> 0.0 ppm
        val defaultCal = NmrCalibrationAxis(
            startAnchor = NmrCalibrationAnchor(normalizedX = 0.08f, ppm = 12.0),
            endAnchor = NmrCalibrationAnchor(normalizedX = 0.95f, ppm = 0.0),
            midAnchor = null,
            axisY = 0.86f
        )
        _calibration.value = defaultCal

        // Initialize with sample peak markers:
        // 1. Primary Methyl -CH3 at 1.25 ppm (t)
        // 2. Methylene -CH2- at 2.65 ppm (q)
        // 3. Aromatic Ar-H at 7.25 ppm (m)
        // 4. TMS reference at 0.00 ppm (s)
        val samplePeaks = listOf(
            NmrPeak(
                id = UUID.randomUUID().toString(),
                ppm = 1.25,
                multiplicity = Multiplicity.TRIPLET,
                normalizedX = NmrCalibrationEngine.calculateNormalizedX(1.25, defaultCal),
                isSelected = true
            ),
            NmrPeak(
                id = UUID.randomUUID().toString(),
                ppm = 2.65,
                multiplicity = Multiplicity.QUARTET,
                normalizedX = NmrCalibrationEngine.calculateNormalizedX(2.65, defaultCal),
                isSelected = false
            ),
            NmrPeak(
                id = UUID.randomUUID().toString(),
                ppm = 7.25,
                multiplicity = Multiplicity.MULTIPLET,
                normalizedX = NmrCalibrationEngine.calculateNormalizedX(7.25, defaultCal),
                isSelected = false
            ),
            NmrPeak(
                id = UUID.randomUUID().toString(),
                ppm = 0.00,
                multiplicity = Multiplicity.SINGLET,
                normalizedX = NmrCalibrationEngine.calculateNormalizedX(0.00, defaultCal),
                isSelected = false
            )
        )

        _digitizerUiState.update {
            it.copy(
                peaks = samplePeaks,
                selectedPeakId = samplePeaks.first().id,
                selectedCalibrationPin = null,
                hasUnanalyzedChanges = false
            )
        }

        analyzeSpectrum()
    }

    fun loadSampleSpectrum() {
        initSamplePeaks()
        viewModelScope.launch {
            val bmp = try {
                NmrSampleSpectrumGenerator.generateSampleSpectrumBitmap()
            } catch (e: Throwable) {
                null
            }
            _spectrumBitmap.value = bmp
        }
    }

    fun importBitmap(bitmap: Bitmap) {
        _spectrumBitmap.value = bitmap
    }

    // --- Calibration Controls ---

    fun updateCalibration(newCal: NmrCalibrationAxis) {
        _calibration.value = newCal
        // Update ppm values of all existing peaks based on new calibration
        _digitizerUiState.update { state ->
            val updatedPeaks = state.peaks.map { peak ->
                NmrCalibrationEngine.updatePeakPpm(peak, newCal)
            }
            state.copy(peaks = updatedPeaks, hasUnanalyzedChanges = true)
        }
    }

    fun setAnchorPpm(pinType: NmrCalibrationPinType, ppm: Double) {
        val current = _calibration.value
        val updated = when (pinType) {
            NmrCalibrationPinType.START -> current.copy(startAnchor = current.startAnchor.copy(ppm = ppm))
            NmrCalibrationPinType.END -> current.copy(endAnchor = current.endAnchor.copy(ppm = ppm))
            NmrCalibrationPinType.MID -> {
                val mid = current.midAnchor
                if (mid != null) current.copy(midAnchor = mid.copy(ppm = ppm)) else current
            }
        }
        updateCalibration(updated)
    }

    fun toggleSplitAnchor() {
        val current = _calibration.value
        if (current.midAnchor == null) {
            // Enable 3-point split anchor at midpoint (approx 6.0 ppm)
            val midX = (current.startAnchor.normalizedX + current.endAnchor.normalizedX) / 2f
            val midPpm = (current.startAnchor.ppm + current.endAnchor.ppm) / 2.0
            val updated = current.copy(
                midAnchor = NmrCalibrationAnchor(normalizedX = midX, ppm = NmrCalibrationEngine.roundToTwoDecimals(midPpm))
            )
            updateCalibration(updated)
            selectCalibrationPin(NmrCalibrationPinType.MID)
        } else {
            // Remove split anchor
            val updated = current.copy(midAnchor = null)
            updateCalibration(updated)
            clearCalibrationPinSelection()
        }
    }

    fun nudgeCalibrationPin(pinType: NmrCalibrationPinType, deltaPx: Int, canvasWidthPx: Float = 1200f) {
        val current = _calibration.value
        val deltaNorm = deltaPx / canvasWidthPx

        val updated = when (pinType) {
            NmrCalibrationPinType.START -> {
                val maxLim = (current.midAnchor?.normalizedX ?: current.endAnchor.normalizedX) - 0.01f
                val newX = (current.startAnchor.normalizedX + deltaNorm).coerceIn(0.001f, maxLim)
                current.copy(startAnchor = current.startAnchor.copy(normalizedX = newX))
            }
            NmrCalibrationPinType.END -> {
                val minLim = (current.midAnchor?.normalizedX ?: current.startAnchor.normalizedX) + 0.01f
                val newX = (current.endAnchor.normalizedX + deltaNorm).coerceIn(minLim, 0.999f)
                current.copy(endAnchor = current.endAnchor.copy(normalizedX = newX))
            }
            NmrCalibrationPinType.MID -> {
                val mid = current.midAnchor
                if (mid != null) {
                    val minLim = current.startAnchor.normalizedX + 0.01f
                    val maxLim = current.endAnchor.normalizedX - 0.01f
                    val newX = (mid.normalizedX + deltaNorm).coerceIn(minLim, maxLim)
                    current.copy(midAnchor = mid.copy(normalizedX = newX))
                } else current
            }
        }
        updateCalibration(updated)
    }

    fun selectCalibrationPin(pinType: NmrCalibrationPinType) {
        _digitizerUiState.update {
            it.copy(
                selectedCalibrationPin = pinType,
                selectedPeakId = null,
                peaks = it.peaks.map { p -> p.copy(isSelected = false) }
            )
        }
    }

    fun clearCalibrationPinSelection() {
        _digitizerUiState.update { it.copy(selectedCalibrationPin = null) }
    }

    // --- Peak Management ---

    fun addPeak(normalizedX: Float) {
        val newPeak = NmrCalibrationEngine.createPeak(
            normalizedX = normalizedX,
            calibration = _calibration.value,
            multiplicity = Multiplicity.SINGLET,
            isSelected = true
        )

        _digitizerUiState.update { state ->
            val deselected = state.peaks.map { it.copy(isSelected = false) }
            state.copy(
                peaks = deselected + newPeak,
                selectedPeakId = newPeak.id,
                selectedCalibrationPin = null,
                hasUnanalyzedChanges = true
            )
        }
    }

    fun pinToDigitizer(ppm: Double, multiplicity: Multiplicity = Multiplicity.SINGLET) {
        val normX = NmrCalibrationEngine.calculateNormalizedX(ppm, _calibration.value)
        val newPeak = NmrPeak(
            id = UUID.randomUUID().toString(),
            ppm = ppm,
            multiplicity = multiplicity,
            normalizedX = normX,
            isSelected = true
        )

        _digitizerUiState.update { state ->
            val deselected = state.peaks.map { it.copy(isSelected = false) }
            state.copy(
                peaks = deselected + newPeak,
                selectedPeakId = newPeak.id,
                selectedCalibrationPin = null,
                hasUnanalyzedChanges = true
            )
        }
        _selectedTab.value = 0 // Switch to Digitizer
    }

    fun movePeak(peakId: String, newNormalizedX: Float) {
        _digitizerUiState.update { state ->
            val updated = state.peaks.map { peak ->
                if (peak.id == peakId) {
                    NmrCalibrationEngine.updatePeakPosition(peak, newNormalizedX, _calibration.value)
                } else peak
            }
            state.copy(peaks = updated, hasUnanalyzedChanges = true)
        }
    }

    fun selectPeak(peakId: String) {
        _digitizerUiState.update { state ->
            state.copy(
                selectedPeakId = peakId,
                selectedCalibrationPin = null,
                peaks = state.peaks.map { it.copy(isSelected = it.id == peakId) }
            )
        }
    }

    fun clearPeakSelection() {
        _digitizerUiState.update { state ->
            state.copy(
                selectedPeakId = null,
                peaks = state.peaks.map { it.copy(isSelected = false) }
            )
        }
    }

    fun nudgePeakPpm(deltaPpm: Double) {
        val activeId = _digitizerUiState.value.selectedPeakId ?: return
        val currentPeak = _digitizerUiState.value.peaks.firstOrNull { it.id == activeId } ?: return

        val newPpm = NmrCalibrationEngine.roundToTwoDecimals(currentPeak.ppm + deltaPpm).coerceIn(0.0, 15.0)
        val newNormX = NmrCalibrationEngine.calculateNormalizedX(newPpm, _calibration.value)

        _digitizerUiState.update { state ->
            val updated = state.peaks.map { peak ->
                if (peak.id == activeId) {
                    peak.copy(ppm = newPpm, normalizedX = newNormX)
                } else peak
            }
            state.copy(peaks = updated, hasUnanalyzedChanges = true)
        }
    }

    fun setPeakMultiplicity(peakId: String, multiplicity: Multiplicity) {
        _digitizerUiState.update { state ->
            val updated = state.peaks.map { peak ->
                if (peak.id == peakId) {
                    peak.copy(multiplicity = multiplicity)
                } else peak
            }
            state.copy(peaks = updated, hasUnanalyzedChanges = true)
        }
    }

    fun deletePeak(peakId: String) {
        _digitizerUiState.update { state ->
            val remaining = state.peaks.filterNot { it.id == peakId }
            state.copy(
                peaks = remaining,
                selectedPeakId = if (state.selectedPeakId == peakId) null else state.selectedPeakId,
                hasUnanalyzedChanges = true
            )
        }
    }

    fun clearAllPeaks() {
        _digitizerUiState.update {
            it.copy(
                peaks = emptyList(),
                peakMatches = emptyList(),
                selectedPeakId = null,
                hasUnanalyzedChanges = false
            )
        }
    }

    fun setTolerancePpm(tolerance: Double) {
        _digitizerUiState.update { it.copy(tolerancePpm = tolerance, hasUnanalyzedChanges = true) }
    }

    // --- Spectrum Analysis & Library Matching ---

    fun analyzeSpectrum() {
        val state = _digitizerUiState.value
        val tolerance = state.tolerancePpm

        val matches = state.peaks.map { peak ->
            val matchedEntries = nmrDatabase.filter { ref ->
                peak.ppm >= (ref.minPpm - tolerance) && peak.ppm <= (ref.maxPpm + tolerance)
            }
            NmrPeakMatch(peak = peak, matchedShifts = matchedEntries)
        }

        _digitizerUiState.update {
            it.copy(
                peakMatches = matches,
                hasUnanalyzedChanges = false
            )
        }
    }

    fun searchInLibraryForPeak(ppm: Double) {
        _inputShift.value = String.format("%.2f", ppm)
        filterResults(_inputShift.value, _selectedCategory.value)
        _selectedTab.value = 1 // Switch to Chemical Shift Library tab
    }

    // --- Library Tab Search & Filtering ---

    fun updateInput(input: String) {
        _inputShift.value = input
        filterResults(input, _selectedCategory.value)
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
        filterResults(_inputShift.value, category)
    }

    private fun filterResults(input: String, category: String) {
        val query = input.trim()
        val shift = query.toDoubleOrNull()

        var filtered = nmrDatabase

        // Category filter
        if (category != "All") {
            filtered = filtered.filter { peak ->
                when (category) {
                    "Alkyl" -> peak.functionalGroup.contains("Alkyl", ignoreCase = true)
                    "Allylic & Carbonyl" -> peak.functionalGroup.contains("Allylic", ignoreCase = true) || peak.functionalGroup.contains("Carbonyl", ignoreCase = true)
                    "Aromatic & Vinylic" -> peak.functionalGroup.contains("Aromatic", ignoreCase = true) || peak.functionalGroup.contains("Vinylic", ignoreCase = true)
                    "Heteroatoms & Halides" -> peak.functionalGroup.contains("Halide", ignoreCase = true) || peak.functionalGroup.contains("Amine", ignoreCase = true) || peak.functionalGroup.contains("Ether", ignoreCase = true)
                    "Exchangeable (OH/NH)" -> peak.functionalGroup.contains("Alcohol", ignoreCase = true) || peak.functionalGroup.contains("Phenol", ignoreCase = true) || peak.functionalGroup.contains("Amide", ignoreCase = true) || peak.functionalGroup.contains("Acid", ignoreCase = true)
                    "Polymers" -> peak.notes.contains("Polymer", ignoreCase = true) || peak.functionalGroup.contains("PEG", ignoreCase = true) || peak.functionalGroup.contains("Saccharide", ignoreCase = true)
                    else -> true
                }
            }
        }

        // Shift or text filter
        if (query.isNotEmpty()) {
            if (shift != null) {
                val tolerance = 0.20
                filtered = filtered.filter { peak ->
                    shift >= (peak.minPpm - tolerance) && shift <= (peak.maxPpm + tolerance)
                }
            } else {
                filtered = filtered.filter { peak ->
                    peak.protonEnvironment.contains(query, ignoreCase = true) ||
                            peak.functionalGroup.contains(query, ignoreCase = true) ||
                            peak.notes.contains(query, ignoreCase = true)
                }
            }
        }

        _searchResults.value = filtered
    }

    // --- Report Generator ---

    fun generateReport(): String {
        val state = _digitizerUiState.value
        val cal = _calibration.value

        return buildString {
            appendLine("=== 1H-NMR SPECTRUM ANALYSIS REPORT ===")
            appendLine("Scale Range: ${cal.startAnchor.ppm} ppm to ${cal.endAnchor.ppm} ppm")
            if (cal.midAnchor != null) {
                appendLine("Piecewise Split: ${cal.midAnchor.ppm} ppm")
            }
            appendLine("Search Window: ±${String.format("%.2f", state.tolerancePpm)} ppm")
            appendLine("Total Peaks Digitized: ${state.peaks.size}")
            appendLine("----------------------------------------")

            if (state.peakMatches.isEmpty()) {
                state.peaks.forEachIndexed { i, p ->
                    appendLine("#${i + 1}: δ ${String.format("%.2f", p.ppm)} ppm (${p.multiplicity.code} - ${p.multiplicity.label})")
                }
            } else {
                state.peakMatches.forEachIndexed { i, match ->
                    val p = match.peak
                    appendLine("#${i + 1}: δ ${String.format("%.2f", p.ppm)} ppm [${p.multiplicity.code} - ${p.multiplicity.label}]")
                    if (match.matchedShifts.isEmpty()) {
                        appendLine("   - No database matches within tolerance window.")
                    } else {
                        match.matchedShifts.forEach { ref ->
                            appendLine("   • ${ref.protonEnvironment} (${ref.functionalGroup}) | Range: ${ref.minPpm} - ${ref.maxPpm} ppm")
                            appendLine("     Notes: ${ref.notes}")
                        }
                    }
                    appendLine()
                }
            }
            appendLine("Generated by 1H-NMR Spectrum Suite")
        }
    }
}
