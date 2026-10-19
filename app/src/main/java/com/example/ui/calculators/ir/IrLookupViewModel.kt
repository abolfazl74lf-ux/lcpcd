package com.example.ui.calculators.ir

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ir.CalibrationAnchor
import com.example.data.ir.CalibrationPinType
import com.example.data.ir.IrCalibrationAxis
import com.example.data.ir.IrCalibrationEngine
import com.example.data.ir.IrFunctionalGroup
import com.example.data.ir.IrMarker
import com.example.data.ir.IrPeakLookupRepository
import com.example.data.ir.IrPeakMatch
import com.example.data.ir.IrSampleSpectrumGenerator
import com.example.data.ir.NormalizedPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

class IrLookupViewModel @JvmOverloads constructor(
    private val repository: IrPeakLookupRepository = IrPeakLookupRepository()
) : ViewModel() {

    // Tab Selection: 0 = Spectrum Digitizer, 1 = Functional Group Library
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // --- Digitizer State ---
    private val _spectrumBitmap = MutableStateFlow<Bitmap?>(null)
    val spectrumBitmap: StateFlow<Bitmap?> = _spectrumBitmap.asStateFlow()

    // Calibration: Default 4000 cm⁻¹ at left (0.08f) and 400 cm⁻¹ at right (0.95f), axis baseline at 0.86f
    private val _calibration = MutableStateFlow(
        IrCalibrationAxis(
            startAnchor = CalibrationAnchor(normalizedX = 0.08f, wavenumber = 4000f),
            endAnchor = CalibrationAnchor(normalizedX = 0.95f, wavenumber = 400f),
            midAnchor = null,
            axisY = 0.86f
        )
    )
    val calibration: StateFlow<IrCalibrationAxis> = _calibration.asStateFlow()

    // Decoupled Digitizer State with Two-Stage Interaction
    private val _digitizerUiState = MutableStateFlow(IrDigitizerUiState())
    val digitizerUiState: StateFlow<IrDigitizerUiState> = _digitizerUiState.asStateFlow()

    // Backward compatible convenience accessors
    val markers: StateFlow<List<IrMarker>> = combine(_digitizerUiState) { it[0].markers }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val toleranceCm: StateFlow<Float> = combine(_digitizerUiState) { it[0].toleranceCm }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 25f)

    val selectedMarkerId: StateFlow<String?> = combine(_digitizerUiState) { it[0].selectedMarkerId }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedPeakId: StateFlow<String?> = combine(_digitizerUiState) { it[0].selectedPeakId }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val digitizerMatches: StateFlow<List<IrPeakMatch>> = combine(_digitizerUiState) { it[0].peakMatches }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Search & Library State ---
    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow("All")

    val categories = listOf(
        "All",
        "Carbonyl C=O",
        "O-H & N-H",
        "C-H",
        "Triple Bonds",
        "Double Bonds",
        "Fingerprint"
    )

    // Legacy uiState flow for backwards compatibility
    val uiState = combine(searchQuery) { args ->
        val query = args[0]
        val results = if (query.isBlank()) {
            irDatabase
        } else {
            val queryInt = query.toIntOrNull()
            if (queryInt != null) {
                irDatabase.filter { queryInt in it.minWavenumber..it.maxWavenumber }
            } else {
                emptyList()
            }
        }
        IrLookupUiState(query = query, results = results)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), IrLookupUiState())

    // Enhanced functional groups library flow
    val libraryGroups: StateFlow<List<IrFunctionalGroup>> = combine(
        searchQuery,
        selectedCategory
    ) { query, category ->
        val baseList = if (query.isBlank()) {
            repository.getAllFunctionalGroups()
        } else {
            val queryWn = query.toFloatOrNull()
            if (queryWn != null) {
                repository.findMatches(queryWn, toleranceCm = 30f)
            } else {
                repository.searchGroups(query)
            }
        }

        if (category == "All") {
            baseList
        } else {
            filterByCategory(baseList, category)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.getAllFunctionalGroups())

    // --- Digitizer Intent Handlers ---

    fun setTab(tabIndex: Int) {
        _selectedTab.value = tabIndex
    }

    fun setBitmap(bitmap: Bitmap?) {
        _spectrumBitmap.value = bitmap
    }

    fun loadSampleSpectrum() {
        val sample = IrSampleSpectrumGenerator.generateSampleSpectrumBitmap()
        _spectrumBitmap.value = sample
        // Set calibration matching sample spectrum ticks (0.08 to 0.95)
        _calibration.value = IrCalibrationAxis(
            startAnchor = CalibrationAnchor(normalizedX = 0.08f, wavenumber = 4000f),
            endAnchor = CalibrationAnchor(normalizedX = 0.95f, wavenumber = 400f),
            midAnchor = null,
            axisY = 0.86f
        )
        // Add characteristic peaks of Acetophenone: 1685 cm⁻¹ (C=O), 3060 cm⁻¹ (Ar-H), 2965 cm⁻¹ (CH₃)
        val cal = _calibration.value
        val p1 = IrCalibrationEngine.createMarker(
            normalizedX = IrCalibrationEngine.calculateNormalizedX(1685f, cal),
            calibration = cal,
            isSelected = true
        )
        val p2 = IrCalibrationEngine.createMarker(
            normalizedX = IrCalibrationEngine.calculateNormalizedX(3060f, cal),
            calibration = cal
        )
        val p3 = IrCalibrationEngine.createMarker(
            normalizedX = IrCalibrationEngine.calculateNormalizedX(2965f, cal),
            calibration = cal
        )
        val initialMarkers = listOf(p1, p2, p3)

        // Perform initial baseline analysis for the sample spectrum so user immediately sees results
        val initialMatches = repository.matchMarkers(initialMarkers, _digitizerUiState.value.toleranceCm)
            .sortedByDescending { it.marker.wavenumber }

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
        // Recalculate wavenumbers for all markers quickly without querying the repository
        _digitizerUiState.update { current ->
            val updatedMarkers = current.markers.map { marker ->
                IrCalibrationEngine.updateMarkerWavenumber(marker, axis)
            }
            current.copy(
                markers = updatedMarkers,
                hasUnanalyzedChanges = current.markers.isNotEmpty()
            )
        }
    }

    /**
     * Touch & Drag Optimization: Updates only the marker coordinates and wavenumber locally.
     * Sets [hasUnanalyzedChanges] = true so the user can trigger analysis at 60/120 FPS
     * without running expensive database filters or causing bottom-sheet recompositions.
     */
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

    /**
     * Alias for [onMarkerDrag] maintaining compatibility.
     */
    fun moveMarker(markerId: String, newNormalizedX: Float) {
        onMarkerDrag(markerId, newNormalizedX)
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

    fun addMarkerAtWavenumber(wavenumber: Float) {
        val cal = _calibration.value
        val normX = IrCalibrationEngine.calculateNormalizedX(wavenumber, cal)
        addMarker(NormalizedPoint(normX, cal.axisY))
        _selectedTab.value = 0 // Switch to digitizer tab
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

    /**
     * Selects a calibration pin (START = Left 4000 cm⁻¹, END = Right 400 cm⁻¹, MID = Split 2000 cm⁻¹)
     * or clears selection when null. When selected, clears active peak marker selection.
     */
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

    /**
     * Micro-nudges the selected calibration pin's X-coordinate by [delta] micro-steps (-10, -1, +1, +10).
     * Recalculates and updates the axis mapping and all marker wavenumber conversions dynamically in real-time.
     */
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

    /**
     * Selects a peak marker by ID, or clears selection when null.
     */
    fun selectPeak(peakId: String?) {
        selectMarker(peakId)
    }

    /**
     * Adjusts the selected peak's wavenumber by [delta] (e.g. -10, -1, +1, +10),
     * strictly clamped within [400f, 4000f].
     */
    fun nudgeSelectedPeak(delta: Int) {
        val selectedId = _digitizerUiState.value.selectedPeakId
            ?: _digitizerUiState.value.selectedMarkerId
            ?: return
        nudgeMarkerWavenumber(selectedId, delta.toFloat())
    }

    /**
     * Deletes the currently selected peak and clears selection state (`selectedPeakId = null`).
     */
    fun removeSelectedPeak() {
        val selectedId = _digitizerUiState.value.selectedPeakId
            ?: _digitizerUiState.value.selectedMarkerId
            ?: return
        deleteMarker(selectedId)
    }

    /**
     * Updates peak position with high-precision Float (strictly clamped between 400f and 4000f).
     */
    fun updatePeakPosition(peakId: String, newWavenumber: Float) {
        val clampedWn = newWavenumber.coerceIn(400f, 4000f)
        val cal = _calibration.value
        val newNormX = IrCalibrationEngine.calculateNormalizedX(clampedWn, cal).coerceIn(0f, 1f)
        _digitizerUiState.update { current ->
            var markerFound = false
            val updated = current.markers.map { marker ->
                if (marker.id == peakId) {
                    markerFound = true
                    marker.copy(
                        normalizedX = newNormX,
                        wavenumber = clampedWn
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

    /**
     * Micro-adjusts the selected marker's wavenumber by [deltaCm] (e.g. +1, -1, +10, -10 cm⁻¹).
     * Strictly clamps the resulting wavenumber within [400f, 4000f] cm⁻¹, recalculates the
     * normalized X coordinate with high precision, and marks [hasUnanalyzedChanges] = true.
     */
    fun nudgeMarkerWavenumber(markerId: String, deltaCm: Float) {
        val cal = _calibration.value
        _digitizerUiState.update { current ->
            var markerFound = false
            val updated = current.markers.map { marker ->
                if (marker.id == markerId) {
                    markerFound = true
                    val currentWn = marker.wavenumber
                    val newWn = (currentWn + deltaCm).coerceIn(400f, 4000f)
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
            // Also remove from peakMatches if already analyzed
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

    /**
     * Dedicated analysis method: Iterates through all active markers,
     * executes [repository.findMatches] within the selected tolerance window,
     * sorts matches descending by wavenumber, and updates [IrDigitizerUiState.peakMatches].
     */
    fun analyzeIdentifiedPeaks() {
        val state = _digitizerUiState.value
        val activeMarkers = state.markers
        val tol = state.toleranceCm

        if (activeMarkers.isEmpty()) {
            _digitizerUiState.update { it.copy(peakMatches = emptyList(), hasUnanalyzedChanges = false) }
            return
        }

        // Run repository search and sort matches descending by wavenumber
        val matches = activeMarkers.map { marker ->
            val matchedGroups = repository.findMatches(marker.wavenumber, tol)
            IrPeakMatch(marker = marker, matchedGroups = matchedGroups)
        }.sortedByDescending { it.marker.wavenumber }

        _digitizerUiState.update { current ->
            current.copy(
                peakMatches = matches,
                hasUnanalyzedChanges = false
            )
        }
    }

    fun generateReportText(): String {
        val matches = _digitizerUiState.value.peakMatches
        val cal = _calibration.value
        val tol = _digitizerUiState.value.toleranceCm
        return buildString {
            appendLine("=== FT-IR SPECTRUM DIGITIZER ANALYSIS REPORT ===")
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
                    appendLine("No peak pins placed on the spectrum canvas.")
                } else {
                    appendLine("Peak pins placed (${_digitizerUiState.value.markers.size} pins). Tap 'Analyze Spectrum' to calculate matches.")
                    _digitizerUiState.value.markers.forEachIndexed { i, m ->
                        appendLine("Pin #${i + 1}: ${m.wavenumber.roundToInt()} cm⁻¹")
                    }
                }
            } else {
                matches.forEachIndexed { index, match ->
                    appendLine("Peak #${index + 1}: ${match.marker.wavenumber.roundToInt()} cm⁻¹")
                    if (match.matchedGroups.isEmpty()) {
                        appendLine("  • Unassigned / Fingerprint region")
                    } else {
                        match.matchedGroups.forEach { group ->
                            appendLine("  • ${group.name} [${group.minWavenumber.toInt()}-${group.maxWavenumber.toInt()} cm⁻¹] (${group.intensity}): ${group.assignment}")
                        }
                    }
                    appendLine()
                }
            }
        }
    }

    private fun filterByCategory(list: List<IrFunctionalGroup>, category: String): List<IrFunctionalGroup> {
        return when (category) {
            "Carbonyl C=O" -> list.filter { it.name.contains("C=O") || it.assignment.contains("C=O") || it.minWavenumber in 1600f..1850f }
            "O-H & N-H" -> list.filter { it.name.contains("O-H") || it.name.contains("N-H") || it.name.contains("Alcohol") || it.name.contains("Amine") }
            "C-H" -> list.filter { it.name.contains("C-H") || it.assignment.contains("C-H") }
            "Triple Bonds" -> list.filter { it.name.contains("C≡C") || it.name.contains("C≡N") || it.name.contains("Nitrile") || it.name.contains("Alkyne") }
            "Double Bonds" -> list.filter { it.name.contains("C=C") || it.name.contains("Alkene") || it.name.contains("Aromatic") }
            "Fingerprint" -> list.filter { it.maxWavenumber <= 1400f }
            else -> list
        }
    }

    companion object {
        val irDatabase = IrPeakLookupRepository.defaultFunctionalGroups.map {
            IrPeak(
                functionalGroup = it.name,
                minWavenumber = it.minWavenumber.toInt(),
                maxWavenumber = it.maxWavenumber.toInt(),
                intensity = it.intensity,
                assignment = it.assignment
            )
        }
    }
}

// Aliases for user specification naming conventions
typealias IrDigitizerViewModel = IrLookupViewModel

data class IrLookupUiState(
    val query: String = "",
    val results: List<IrPeak> = emptyList()
)

data class IrPeak(
    val functionalGroup: String,
    val minWavenumber: Int,
    val maxWavenumber: Int,
    val intensity: String,
    val assignment: String
)
