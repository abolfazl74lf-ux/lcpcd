package com.example.ui.calculators.carbonnmr

import java.util.UUID

/**
 * 13C-NMR Carbon Substitution & DEPT Signal Classification.
 *
 * In standard 1H-decoupled 13C spectra, resonances appear as singlets.
 * Multiplicity/Substitution is elucidated via DEPT experiments:
 * - DEPT-45: CH, CH2, CH3 appear positive.
 * - DEPT-90: Only CH (methine) appears positive.
 * - DEPT-135: CH and CH3 appear positive; CH2 (methylene) appears inverted/negative.
 * - Quaternary carbons (Cq) do not appear in any DEPT experiment.
 */
enum class CarbonType(val code: String, val label: String, val deptHint: String) {
    UNASSIGNED("Unassigned", "Unassigned", "No DEPT assigned"),
    QUATERNARY("C (Quat)", "Quaternary", "No DEPT (Quaternary Cq)"),
    METHINE("CH", "Methine", "DEPT-90 & DEPT-135 (+)"),
    METHYLENE("CH₂", "Methylene", "DEPT-135 (-) inverted"),
    METHYL("CH₃", "Methyl", "DEPT-135 (+)"),
    CARBONYL("C=O", "Carbonyl", "C=O resonance (160–220 ppm)"),
    AROMATIC_OLEFINIC("Arom / Olef", "Aromatic/Alkene", "sp² Carbon (100–160 ppm)");

    companion object {
        fun fromCode(code: String): CarbonType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UNASSIGNED
    }
}

/**
 * Digitized 13C-NMR peak model.
 * Holds exact chemical shift (ppm with 1 decimal precision), assigned carbon/DEPT type,
 * and canvas normalized coordinates.
 */
data class Carbon13Peak(
    val id: String = UUID.randomUUID().toString(),
    val ppm: Double,
    val carbonType: CarbonType = CarbonType.UNASSIGNED,
    val normalizedX: Float = 0f,
    val isSelected: Boolean = false
)

/**
 * Reference chemical shift entry in the 13C-NMR database.
 */
data class CarbonNmrPeak(
    val minPpm: Double,
    val maxPpm: Double,
    val carbonEnvironment: String,
    val functionalGroup: String,
    val notes: String,
    val category: String = "Alkyl"
)

/**
 * Pair of a digitized 13C peak and its matched reference shifts within tolerance.
 */
data class Carbon13PeakMatch(
    val peak: Carbon13Peak,
    val matchedShifts: List<CarbonNmrPeak>
)

/**
 * Calibration anchor point for 13C-NMR spectrum axis.
 */
data class CarbonNmrCalibrationAnchor(
    val normalizedX: Float,
    val ppm: Double
)

enum class CarbonNmrCalibrationPinType {
    START, // Left anchor (downfield, default 220.0 ppm)
    MID,   // Piecewise split anchor (optional)
    END    // Right anchor (upfield, default 0.0 ppm TMS)
}

/**
 * Calibration axis state for 13C-NMR plots (standard left-to-right descending ppm).
 */
data class CarbonNmrCalibrationAxis(
    val startAnchor: CarbonNmrCalibrationAnchor = CarbonNmrCalibrationAnchor(normalizedX = 0.08f, ppm = 220.0),
    val endAnchor: CarbonNmrCalibrationAnchor = CarbonNmrCalibrationAnchor(normalizedX = 0.95f, ppm = 0.0),
    val midAnchor: CarbonNmrCalibrationAnchor? = null,
    val axisY: Float = 0.86f
)

/**
 * UI State for the 13C-NMR Digitizer and Peak Analyzer.
 */
data class CarbonNmrDigitizerUiState(
    val peaks: List<Carbon13Peak> = emptyList(),
    val peakMatches: List<Carbon13PeakMatch> = emptyList(),
    val selectedPeakId: String? = null,
    val selectedCalibrationPin: CarbonNmrCalibrationPinType? = null,
    val hasUnanalyzedChanges: Boolean = false,
    val isAnalyzing: Boolean = false,
    val tolerancePpm: Double = 5.0
)
