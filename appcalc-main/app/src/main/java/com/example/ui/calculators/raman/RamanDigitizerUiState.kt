package com.example.ui.calculators.raman

import com.example.data.ir.CalibrationAnchor
import com.example.data.ir.CalibrationPinType
import com.example.data.ir.FtIrPeak
import com.example.data.ir.IrCalibrationAxis
import com.example.data.ir.IrMarker

/**
 * Matched Raman Peak linking a digitizer pin to matched Raman assignments from the database.
 */
data class RamanPeakMatch(
    val marker: IrMarker,
    val matchedPeaks: List<RamanPeak>
)

/**
 * UI State for the Raman Spectrum Digitizer & Peak Analyzer.
 */
data class RamanDigitizerUiState(
    val markers: List<IrMarker> = emptyList(),
    val peakMatches: List<RamanPeakMatch> = emptyList(),
    val selectedMarkerId: String? = null,
    val selectedPeakId: String? = null,
    val selectedCalibrationPin: CalibrationPinType? = null,
    val hasUnanalyzedChanges: Boolean = false,
    val isAnalyzing: Boolean = false,
    val toleranceCm: Float = 25f
) {
    val peaks: List<FtIrPeak>
        get() = markers.map { FtIrPeak(id = it.id, wavenumber = it.wavenumber, transmission = it.transmission) }
}
