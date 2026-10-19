package com.example.ui.calculators.raman

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ir.CalibrationAnchor
import com.example.data.ir.CalibrationPinType
import com.example.data.ir.IrCalibrationAxis
import com.example.data.ir.IrCalibrationEngine
import com.example.data.ir.IrMarker
import com.example.data.ir.NormalizedPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

data class RamanPeak(
    val minWavenumber: Int,
    val maxWavenumber: Int,
    val bond: String,
    val functionalGroup: String,
    val intensity: String
)

class RamanAnalyzerViewModel : ViewModel() {

    // Tab Selection: 0 = Raman Digitizer, 1 = Raman Library
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // --- Raman Digitizer State ---
    private val _spectrumBitmap = MutableStateFlow<Bitmap?>(null)
    val spectrumBitmap: StateFlow<Bitmap?> = _spectrumBitmap.asStateFlow()

    // Default Raman Calibration: Left Anchor 0 cm⁻¹ (normalizedX = 0.08f), Right Anchor 3500 cm⁻¹ (normalizedX = 0.95f)
    private val _calibration = MutableStateFlow(
        IrCalibrationAxis(
            startAnchor = CalibrationAnchor(normalizedX = 0.08f, wavenumber = 0f),
            endAnchor = CalibrationAnchor(normalizedX = 0.95f, wavenumber = 3500f),
            midAnchor = null,
            axisY = 0.86f
        )
    )
    val calibration: StateFlow<IrCalibrationAxis> = _calibration.asStateFlow()

    private val _digitizerUiState = MutableStateFlow(RamanDigitizerUiState())
    val digitizerUiState: StateFlow<RamanDigitizerUiState> = _digitizerUiState.asStateFlow()

    // Database
    val ramanDatabase = listOf(
        // Polymer & Biopolymer Specific
        RamanPeak(500, 540, "S-S stretch", "Disulfides (Proteins, Cross-linking)", "Strong"),
        RamanPeak(600, 700, "C-S stretch", "Thioethers, Cysteine", "Medium"),
        RamanPeak(800, 900, "O-O stretch", "Peroxides (Initiators)", "Strong"),
        RamanPeak(1050, 1150, "C-O-C stretch", "Glycosidic Linkages (Alginate, Chitosan, PEG)", "Strong"),
        RamanPeak(1000, 1100, "C-C alicyclic/aliphatic chain", "Polymer Backbones", "Medium-Strong"),
        RamanPeak(1620, 1680, "C=C stretch", "Alkenes (Unsaturated polymers, Monomers)", "Strong"),
        RamanPeak(1580, 1620, "C=C stretch", "Aromatic rings (Polystyrene, Lignin)", "Strong"),
        
        // Proteins & Amino Acids
        RamanPeak(1630, 1680, "Amide I (C=O stretch)", "Proteins / Peptides", "Medium-Strong"),
        RamanPeak(1510, 1580, "Amide II (N-H bend, C-N stretch)", "Proteins / Peptides", "Weak"),
        RamanPeak(1250, 1350, "Amide III (C-N stretch, N-H bend)", "Proteins / Peptides", "Medium"),
        RamanPeak(1000, 1005, "Phenyl ring breathing", "Phenylalanine (Very sharp)", "Very Strong"),
        RamanPeak(830, 850, "Tyrosine doublet", "Tyrosine", "Medium"),
        RamanPeak(750, 760, "Indole ring breathing", "Tryptophan", "Strong"),
        
        // Nucleotides & Phosphates
        RamanPeak(1080, 1100, "PO2- symmetric stretch", "DNA/RNA Backbone", "Strong"),
        RamanPeak(950, 980, "PO4 3- symmetric stretch", "Phosphates", "Strong"),
        RamanPeak(780, 800, "O-P-O stretch", "Nucleic Acids", "Medium"),
        
        // Common Organic & Aliphatic
        RamanPeak(2100, 2260, "C≡C stretch", "Alkynes", "Very Strong"),
        RamanPeak(2220, 2260, "C≡N stretch", "Nitriles", "Strong"),
        RamanPeak(1400, 1450, "N=N stretch", "Azo compounds", "Strong"),
        RamanPeak(2550, 2600, "S-H stretch", "Thiols", "Strong"),
        RamanPeak(2850, 2950, "C-H stretch", "Aliphatic (Symmetric & Asymmetric)", "Strong"),
        RamanPeak(3000, 3100, "C-H stretch", "Aromatic & Alkene", "Medium"),
        RamanPeak(3200, 3600, "O-H stretch", "Water, Alcohols (Broad & Weak in Raman)", "Weak/Broad"),
        RamanPeak(3300, 3500, "N-H stretch", "Amines, Amides", "Medium"),
        RamanPeak(1650, 1750, "C=O stretch", "Carbonyls (Esters, Ketones)", "Medium-Strong"),
        RamanPeak(1440, 1465, "CH2 / CH3 deformation", "Aliphatic bending", "Medium-Strong"),
        RamanPeak(1370, 1390, "CH3 symmetric deformation", "Alkyl groups", "Medium"),
        
        // Inorganic & Metal-Ligands
        RamanPeak(400, 600, "M-O stretch", "Metal-Oxygen bounds", "Strong"),
        RamanPeak(200, 400, "M-N stretch", "Metal-Nitrogen (Coordination complexes)", "Medium"),
        RamanPeak(300, 400, "M-S stretch", "Metal-Sulfur", "Strong"),
        
        // Halogens & Specialized Rings
        RamanPeak(550, 750, "C-Cl stretch", "Alkyl chlorides", "Strong"),
        RamanPeak(500, 600, "C-Br stretch", "Alkyl bromides", "Strong"),
        RamanPeak(450, 500, "C-I stretch", "Alkyl iodides", "Strong"),
        RamanPeak(1000, 1400, "C-F stretch", "Fluorocarbons", "Medium"),
        RamanPeak(450, 550, "Si-O-Si stretch", "Siloxanes (PDMS)", "Strong"),
        RamanPeak(700, 800, "C-Si stretch", "Silanes, Silicones", "Strong"),
        RamanPeak(1300, 1370, "N-O symmetric stretch", "Nitro compounds", "Strong"),
        RamanPeak(1030, 1060, "S=O stretch", "Sulfoxides", "Strong"),
        RamanPeak(1120, 1160, "SO2 symmetric stretch", "Sulfones", "Strong"),
        RamanPeak(1050, 1250, "C=S stretch", "Thiocarbonyls", "Strong"),
        RamanPeak(990, 1010, "Pyridine ring breathing", "Pyridine derivatives", "Very Strong"),
        RamanPeak(1330, 1350, "Imidazolium ring breathing", "Ionic liquids, Histidine", "Strong"),
        RamanPeak(1250, 1260, "Epoxide ring breathing", "Epoxies, Cross-linkers", "Medium-Strong")
    )

    // --- Search & Library State ---
    private val _inputWavenumber = MutableStateFlow("")
    val inputWavenumber: StateFlow<String> = _inputWavenumber.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    val categories = listOf(
        "All",
        "Polymers & Backbone",
        "Proteins & Amino Acids",
        "Nucleic Acids",
        "C-H & Aliphatic",
        "Double & Triple Bonds",
        "Inorganic & Rings"
    )

    private val _searchResults = MutableStateFlow<List<RamanPeak>>(ramanDatabase)
    val searchResults: StateFlow<List<RamanPeak>> = _searchResults.asStateFlow()

    fun setTab(index: Int) {
        _selectedTab.value = index
    }

    fun setBitmap(bitmap: Bitmap?) {
        _spectrumBitmap.value = bitmap
    }

    fun loadSampleSpectrum() {
        val bitmap = RamanSampleSpectrumGenerator.generateSampleSpectrumBitmap()
        _spectrumBitmap.value = bitmap

        // Standard Raman calibration: 0 cm⁻¹ at left, 3500 cm⁻¹ at right
        val cal = IrCalibrationAxis(
            startAnchor = CalibrationAnchor(normalizedX = 0.08f, wavenumber = 0f),
            endAnchor = CalibrationAnchor(normalizedX = 0.95f, wavenumber = 3500f),
            midAnchor = null,
            axisY = 0.86f
        )
        _calibration.value = cal

        // Pre-drop pins for characteristic peaks: 1002 cm⁻¹ (Phenyl), 1602 cm⁻¹ (Aromatic C=C), 2920 cm⁻¹ (C-H)
        val p1 = IrCalibrationEngine.createMarker(
            normalizedX = IrCalibrationEngine.calculateNormalizedX(1002f, cal),
            calibration = cal
        )
        val p2 = IrCalibrationEngine.createMarker(
            normalizedX = IrCalibrationEngine.calculateNormalizedX(1602f, cal),
            calibration = cal
        )
        val p3 = IrCalibrationEngine.createMarker(
            normalizedX = IrCalibrationEngine.calculateNormalizedX(2920f, cal),
            calibration = cal
        )
        val initialMarkers = listOf(p1, p2, p3)

        val initialMatches = initialMarkers.map { marker ->
            val matched = findMatchingPeaks(marker.wavenumber, _digitizerUiState.value.toleranceCm)
            RamanPeakMatch(marker, matched)
        }.sortedBy { it.marker.wavenumber }

        _digitizerUiState.update { current ->
            current.copy(
                markers = initialMarkers,
                peakMatches = initialMatches,
                selectedMarkerId = p1.id,
                selectedPeakId = p1.id,
                hasUnanalyzedChanges = false
            )
        }
    }

    fun clearImage() {
        _spectrumBitmap.value = null
        _digitizerUiState.update { current ->
            current.copy(
                markers = emptyList(),
                peakMatches = emptyList(),
                selectedMarkerId = null,
                selectedPeakId = null,
                hasUnanalyzedChanges = false
            )
        }
    }

    fun updateCalibration(axis: IrCalibrationAxis) {
        _calibration.value = axis
        _digitizerUiState.update { current ->
            val updated = current.markers.map { marker ->
                IrCalibrationEngine.updateMarkerWavenumber(marker, axis)
            }
            current.copy(
                markers = updated,
                hasUnanalyzedChanges = current.markers.isNotEmpty()
            )
        }
    }

    fun onMarkerDrag(markerId: String, newNormalizedX: Float) {
        val cal = _calibration.value
        _digitizerUiState.update { current ->
            var markerFound = false
            val updated = current.markers.map { marker ->
                if (marker.id == markerId) {
                    markerFound = true
                    IrCalibrationEngine.updateMarkerPosition(marker, newNormalizedX, cal)
                } else {
                    marker
                }
            }
            if (markerFound) {
                current.copy(
                    markers = updated,
                    hasUnanalyzedChanges = true
                )
            } else {
                current
            }
        }
    }

    fun addMarker(point: NormalizedPoint) {
        val cal = _calibration.value
        val newMarker = IrCalibrationEngine.createMarker(
            normalizedX = point.x,
            calibration = cal,
            isSelected = true
        )
        _digitizerUiState.update { current ->
            val updated = current.markers.map { it.copy(isSelected = false) } + newMarker
            current.copy(
                markers = updated,
                selectedMarkerId = newMarker.id,
                selectedPeakId = newMarker.id,
                hasUnanalyzedChanges = true
            )
        }
    }

    fun selectMarker(markerId: String?) {
        val cleanId = markerId?.takeIf { it.isNotBlank() }
        _digitizerUiState.update { current ->
            val updated = current.markers.map { marker ->
                marker.copy(isSelected = marker.id == cleanId)
            }
            current.copy(
                markers = updated,
                selectedMarkerId = cleanId,
                selectedPeakId = cleanId,
                selectedCalibrationPin = if (cleanId != null) null else current.selectedCalibrationPin
            )
        }
    }

    fun selectCalibrationPin(pinType: CalibrationPinType?) {
        _digitizerUiState.update { current ->
            val updatedMarkers = if (pinType != null) {
                current.markers.map { it.copy(isSelected = false) }
            } else {
                current.markers
            }
            current.copy(
                selectedCalibrationPin = pinType,
                selectedMarkerId = if (pinType != null) null else current.selectedMarkerId,
                selectedPeakId = if (pinType != null) null else current.selectedPeakId,
                markers = updatedMarkers
            )
        }
    }

    fun nudgeCalibrationPin(pinType: CalibrationPinType, delta: Int) {
        val currentCal = _calibration.value
        val step = 0.001f * delta
        val newCal = when (pinType) {
            CalibrationPinType.START -> {
                val maxLimit = (currentCal.midAnchor?.normalizedX ?: currentCal.endAnchor.normalizedX) - 0.01f
                val newNormX = (currentCal.startAnchor.normalizedX + step).coerceIn(0.001f, maxLimit)
                currentCal.copy(startAnchor = currentCal.startAnchor.copy(normalizedX = newNormX))
            }
            CalibrationPinType.END -> {
                val minLimit = (currentCal.midAnchor?.normalizedX ?: currentCal.startAnchor.normalizedX) + 0.01f
                val newNormX = (currentCal.endAnchor.normalizedX + step).coerceIn(minLimit, 0.999f)
                currentCal.copy(endAnchor = currentCal.endAnchor.copy(normalizedX = newNormX))
            }
            CalibrationPinType.MID -> {
                val mid = currentCal.midAnchor ?: return
                val minLimit = currentCal.startAnchor.normalizedX + 0.01f
                val maxLimit = currentCal.endAnchor.normalizedX - 0.01f
                val newNormX = (mid.normalizedX + step).coerceIn(minLimit, maxLimit)
                currentCal.copy(midAnchor = mid.copy(normalizedX = newNormX))
            }
        }
        updateCalibration(newCal)
    }

    fun nudgeMarkerWavenumber(markerId: String, deltaCm: Float) {
        val cal = _calibration.value
        val minWn = minOf(cal.startAnchor.wavenumber, cal.endAnchor.wavenumber)
        val maxWn = maxOf(cal.startAnchor.wavenumber, cal.endAnchor.wavenumber)
        _digitizerUiState.update { current ->
            var markerFound = false
            val updated = current.markers.map { marker ->
                if (marker.id == markerId) {
                    markerFound = true
                    val currentWn = marker.wavenumber
                    val newWn = (currentWn + deltaCm).coerceIn(minWn, maxWn)
                    val newNormX = IrCalibrationEngine.calculateNormalizedX(newWn, cal)
                    marker.copy(
                        normalizedX = newNormX.coerceIn(0f, 1f),
                        wavenumber = newWn
                    )
                } else {
                    marker
                }
            }
            if (markerFound) {
                current.copy(
                    markers = updated,
                    hasUnanalyzedChanges = true
                )
            } else {
                current
            }
        }
    }

    fun deleteMarker(markerId: String) {
        _digitizerUiState.update { current ->
            val remaining = current.markers.filterNot { it.id == markerId }
            val isCurrentSelected = (current.selectedMarkerId == markerId || current.selectedPeakId == markerId)
            val newSelectedId = if (isCurrentSelected) null else current.selectedMarkerId
            val filteredMatches = current.peakMatches.filterNot { it.marker.id == markerId }
            current.copy(
                markers = remaining,
                peakMatches = filteredMatches,
                selectedMarkerId = newSelectedId,
                selectedPeakId = newSelectedId,
                hasUnanalyzedChanges = remaining.isNotEmpty()
            )
        }
    }

    fun clearAllMarkers() {
        _digitizerUiState.update { current ->
            current.copy(
                markers = emptyList(),
                peakMatches = emptyList(),
                selectedMarkerId = null,
                selectedPeakId = null,
                hasUnanalyzedChanges = false
            )
        }
    }

    fun setTolerance(tolerance: Float) {
        val clamped = tolerance.coerceIn(5f, 100f)
        _digitizerUiState.update { current ->
            current.copy(
                toleranceCm = clamped,
                hasUnanalyzedChanges = current.markers.isNotEmpty()
            )
        }
    }

    fun analyzeIdentifiedPeaks() {
        val state = _digitizerUiState.value
        val activeMarkers = state.markers
        val tol = state.toleranceCm

        if (activeMarkers.isEmpty()) {
            _digitizerUiState.update { it.copy(peakMatches = emptyList(), hasUnanalyzedChanges = false) }
            return
        }

        val matches = activeMarkers.map { marker ->
            val matched = findMatchingPeaks(marker.wavenumber, tol)
            RamanPeakMatch(marker = marker, matchedPeaks = matched)
        }.sortedBy { it.marker.wavenumber }

        _digitizerUiState.update { current ->
            current.copy(
                peakMatches = matches,
                hasUnanalyzedChanges = false
            )
        }
    }

    private fun findMatchingPeaks(wavenumber: Float, tolerance: Float): List<RamanPeak> {
        return ramanDatabase.filter { peak ->
            wavenumber >= (peak.minWavenumber - tolerance) &&
            wavenumber <= (peak.maxWavenumber + tolerance)
        }
    }

    // --- Search in Library from Digitizer ---
    fun searchInLibrary(wavenumber: Float) {
        val rounded = wavenumber.roundToInt().toString()
        _inputWavenumber.value = rounded
        filterResults(rounded, _selectedCategory.value)
        _selectedTab.value = 1 // Switch to library tab
    }

    fun pinToDigitizer(wavenumber: Float) {
        val cal = _calibration.value
        val normX = IrCalibrationEngine.calculateNormalizedX(wavenumber, cal)
        addMarker(NormalizedPoint(normX, cal.axisY))
        _selectedTab.value = 0 // Switch to digitizer tab
    }

    fun updateInput(input: String) {
        _inputWavenumber.value = input
        filterResults(input, _selectedCategory.value)
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
        filterResults(_inputWavenumber.value, category)
    }

    private fun filterResults(input: String, category: String) {
        var list = ramanDatabase

        if (category != "All") {
            list = when (category) {
                "Polymers & Backbone" -> list.filter { it.functionalGroup.contains("Polymer") || it.functionalGroup.contains("Disulfide") || it.functionalGroup.contains("Linkage") }
                "Proteins & Amino Acids" -> list.filter { it.functionalGroup.contains("Protein") || it.functionalGroup.contains("Peptide") || it.functionalGroup.contains("Phenylalanine") || it.functionalGroup.contains("Tyrosine") || it.functionalGroup.contains("Tryptophan") }
                "Nucleic Acids" -> list.filter { it.functionalGroup.contains("DNA") || it.functionalGroup.contains("RNA") || it.functionalGroup.contains("Phosphate") || it.functionalGroup.contains("Nucleic") }
                "C-H & Aliphatic" -> list.filter { it.bond.contains("C-H") || it.functionalGroup.contains("Aliphatic") || it.functionalGroup.contains("Alkyl") }
                "Double & Triple Bonds" -> list.filter { it.bond.contains("C=C") || it.bond.contains("C≡C") || it.bond.contains("C≡N") || it.bond.contains("C=O") || it.bond.contains("N=N") }
                "Inorganic & Rings" -> list.filter { it.bond.startsWith("M-") || it.functionalGroup.contains("Pyridine") || it.functionalGroup.contains("Imidazolium") || it.functionalGroup.contains("Epox") || it.bond.contains("Cl") || it.bond.contains("Br") || it.bond.contains("I") || it.bond.contains("Si") }
                else -> list
            }
        }

        val trimmed = input.trim()
        if (trimmed.isNotBlank()) {
            val wavenumber = trimmed.toIntOrNull()
            list = if (wavenumber != null) {
                val tolerance = 25
                list.filter { peak ->
                    wavenumber >= (peak.minWavenumber - tolerance) &&
                    wavenumber <= (peak.maxWavenumber + tolerance)
                }
            } else {
                list.filter { peak ->
                    peak.bond.contains(trimmed, ignoreCase = true) ||
                    peak.functionalGroup.contains(trimmed, ignoreCase = true) ||
                    peak.intensity.contains(trimmed, ignoreCase = true)
                }
            }
        }

        _searchResults.value = list
    }

    fun generateReportText(): String {
        val matches = _digitizerUiState.value.peakMatches
        val cal = _calibration.value
        val tol = _digitizerUiState.value.toleranceCm
        return buildString {
            appendLine("=== RAMAN PEAK ANALYZER REPORT ===")
            appendLine("Calibration Baseline: ${cal.startAnchor.wavenumber.roundToInt()} cm⁻¹ -> ${cal.endAnchor.wavenumber.roundToInt()} cm⁻¹")
            if (cal.midAnchor != null) {
                appendLine("Piecewise Split Point: ${cal.midAnchor.wavenumber.roundToInt()} cm⁻¹")
            }
            appendLine("Tolerance Window: ±${tol.roundToInt()} cm⁻¹")
            appendLine("Total Pins Detected: ${_digitizerUiState.value.markers.size}")
            appendLine("Analyzed Peaks: ${matches.size}")
            appendLine()
            if (matches.isEmpty()) {
                if (_digitizerUiState.value.markers.isEmpty()) {
                    appendLine("No peak pins placed on the Raman spectrum canvas.")
                } else {
                    appendLine("Peak pins placed (${_digitizerUiState.value.markers.size} pins). Tap 'Analyze Spectrum' to calculate matches.")
                    _digitizerUiState.value.markers.forEachIndexed { i, m ->
                        appendLine("Pin #${i + 1}: ${m.wavenumber.roundToInt()} cm⁻¹")
                    }
                }
            } else {
                matches.forEachIndexed { index, match ->
                    appendLine("Peak #${index + 1}: ${match.marker.wavenumber.roundToInt()} cm⁻¹")
                    if (match.matchedPeaks.isEmpty()) {
                        appendLine("  • Unassigned Raman band")
                    } else {
                        match.matchedPeaks.forEach { peak ->
                            appendLine("  • ${peak.bond} (${peak.functionalGroup}) [${peak.minWavenumber}-${peak.maxWavenumber} cm⁻¹] Intensity: ${peak.intensity}")
                        }
                    }
                    appendLine()
                }
            }
        }
    }
}
