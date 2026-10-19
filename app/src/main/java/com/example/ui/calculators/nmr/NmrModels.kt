package com.example.ui.calculators.nmr

import java.util.UUID

/**
 * 1H-NMR Splitting Multiplicity (J-coupling pattern).
 */
enum class Multiplicity(val code: String, val label: String) {
    SINGLET("s", "Singlet"),
    DOUBLET("d", "Doublet"),
    TRIPLET("t", "Triplet"),
    QUARTET("q", "Quartet"),
    QUINTET("quin", "Quintet"),
    SEXTET("sex", "Sextet"),
    MULTIPLET("m", "Multiplet"),
    DOUBLET_OF_DOUBLETS("dd", "Doublet of doublets"),
    BROAD_SINGLET("br s", "Broad singlet");

    companion object {
        fun fromCode(code: String): Multiplicity =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SINGLET
    }
}

/**
 * Digitized 1H-NMR peak model.
 * Holds exact chemical shift (ppm), assigned multiplicity, and canvas normalized coordinates.
 */
data class NmrPeak(
    val id: String = UUID.randomUUID().toString(),
    val ppm: Double,
    val multiplicity: Multiplicity = Multiplicity.SINGLET,
    val normalizedX: Float = 0f,
    val isSelected: Boolean = false
)

/**
 * Reference chemical shift entry in the 1H-NMR database.
 */
data class NmrReferenceShift(
    val minPpm: Double,
    val maxPpm: Double,
    val protonEnvironment: String,
    val functionalGroup: String,
    val notes: String
)

/**
 * Pair of a digitized peak and its matched reference shifts within tolerance.
 */
data class NmrPeakMatch(
    val peak: NmrPeak,
    val matchedShifts: List<NmrReferenceShift>
)

/**
 * Calibration anchor point for NMR spectrum axis.
 */
data class NmrCalibrationAnchor(
    val normalizedX: Float,
    val ppm: Double
)

enum class NmrCalibrationPinType {
    START, // Left anchor (downfield, e.g. 12.0 ppm)
    MID,   // Piecewise split anchor
    END    // Right anchor (upfield, e.g. 0.0 ppm TMS)
}

/**
 * Calibration axis state for 1H-NMR plots (standard left-to-right descending ppm).
 */
data class NmrCalibrationAxis(
    val startAnchor: NmrCalibrationAnchor = NmrCalibrationAnchor(normalizedX = 0.08f, ppm = 12.0),
    val endAnchor: NmrCalibrationAnchor = NmrCalibrationAnchor(normalizedX = 0.95f, ppm = 0.0),
    val midAnchor: NmrCalibrationAnchor? = null,
    val axisY: Float = 0.86f
)

/**
 * UI State for the 1H-NMR Digitizer and Peak Analyzer.
 */
data class NmrDigitizerUiState(
    val peaks: List<NmrPeak> = emptyList(),
    val peakMatches: List<NmrPeakMatch> = emptyList(),
    val selectedPeakId: String? = null,
    val selectedCalibrationPin: NmrCalibrationPinType? = null,
    val hasUnanalyzedChanges: Boolean = false,
    val isAnalyzing: Boolean = false,
    val tolerancePpm: Double = 0.20
)
