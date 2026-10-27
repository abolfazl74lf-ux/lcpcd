package com.example.ui.calculators.phadjuster

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class TargetPhAdjusterUiState(
    val isBuffered: Boolean = false,
    val bufferName: String? = null,
    val bufferPkaInput: String = "7.20",
    val bufferMolarityInput: String = "0.10",
    val initialVolumeInput: String = "100.0",
    val initialPhInput: String = "7.00",
    val targetPhInput: String = "4.00",
    val stockMolarityInput: String = "1.00",
    val nominalStockMolarityInput: String = "1.00",
    val actualVolumeUsedInput: String = "",
    val actualVolumeError: String? = null,
    val calibrationInfo: StockCalibrationInfo? = null,
    val result: TargetPhAdjustmentResult? = null,
    val initialVolumeError: String? = null,
    val initialPhError: String? = null,
    val targetPhError: String? = null,
    val stockMolarityError: String? = null,
    val bufferPkaError: String? = null,
    val bufferMolarityError: String? = null
)

class TargetPhAdjusterViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(TargetPhAdjusterUiState())
    val uiState: StateFlow<TargetPhAdjusterUiState> = _uiState.asStateFlow()

    init {
        recalculate()
    }

    fun setFromNavigation(
        isBuffered: Boolean,
        bufferName: String?,
        pKa: Double?,
        initialPh: Double?,
        bufferMolarity: Double?,
        initialVolumeMl: Double?
    ) {
        _uiState.update { current ->
            current.copy(
                isBuffered = isBuffered,
                bufferName = bufferName ?: current.bufferName,
                bufferPkaInput = pKa?.let { String.format(Locale.US, "%.2f", it) } ?: current.bufferPkaInput,
                initialPhInput = initialPh?.let { String.format(Locale.US, "%.2f", it) } ?: current.initialPhInput,
                targetPhInput = initialPh?.let {
                    String.format(Locale.US, "%.2f", it + 0.20)
                } ?: current.targetPhInput,
                bufferMolarityInput = bufferMolarity?.let { String.format(Locale.US, "%.3f", it) } ?: current.bufferMolarityInput,
                initialVolumeInput = initialVolumeMl?.let {
                    if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.1f", it)
                } ?: current.initialVolumeInput
            )
        }
        recalculate()
    }

    fun onModeToggle(isBuffered: Boolean) {
        _uiState.update { it.copy(isBuffered = isBuffered, actualVolumeError = null) }
        recalculate()
    }

    fun onBufferPkaChange(input: String) {
        _uiState.update { it.copy(bufferPkaInput = input) }
        recalculate()
    }

    fun onBufferMolarityChange(input: String) {
        _uiState.update { it.copy(bufferMolarityInput = input) }
        recalculate()
    }

    fun onInitialVolumeChange(input: String) {
        _uiState.update { it.copy(initialVolumeInput = input) }
        recalculate()
    }

    fun onInitialPhChange(input: String) {
        _uiState.update { it.copy(initialPhInput = input) }
        recalculate()
    }

    fun onTargetPhChange(input: String) {
        _uiState.update { it.copy(targetPhInput = input) }
        recalculate()
    }

    fun onStockMolarityChange(input: String) {
        _uiState.update {
            it.copy(
                stockMolarityInput = input,
                nominalStockMolarityInput = input,
                calibrationInfo = null
            )
        }
        recalculate()
    }

    fun onActualVolumeUsedChange(input: String) {
        _uiState.update {
            it.copy(
                actualVolumeUsedInput = input,
                actualVolumeError = null
            )
        }
    }

    /**
     * Empirical Stock Calibration (In-situ Standardization):
     * Back-calculates the true stock concentration from the actual volume used to reach target pH,
     * updates the Stock Solution Concentration field (3 decimal places), and stores the calibration badge.
     */
    fun calibrateStockMolarity(isInputInMicroliters: Boolean? = null) {
        val state = _uiState.value
        val currentResult = state.result
        if (currentResult == null || currentResult.errorMessage != null || currentResult.volumeMl <= 0.0) {
            _uiState.update { it.copy(actualVolumeError = "Calculate a valid adjustment volume first") }
            return
        }

        val rawVal = state.actualVolumeUsedInput.trim().toDoubleOrNull()
        if (rawVal == null || rawVal <= 0.0) {
            _uiState.update { it.copy(actualVolumeError = "Enter an actual volume > 0") }
            return
        }

        val useMicroliters = isInputInMicroliters ?: (currentResult.volumeMl < 1.0)
        val actualVolumeMl = if (useMicroliters) rawVal / 1000.0 else rawVal

        val previousReferenceMolarity = state.nominalStockMolarityInput.toDoubleOrNull()
            ?: currentResult.stockMolarity

        val calibResult = TargetPhAdjusterEngine.calculateEmpiricalStockCalibration(
            currentResult = currentResult,
            actualVolumeMl = actualVolumeMl,
            referenceStockMolarity = previousReferenceMolarity
        )

        if (calibResult == null) {
            _uiState.update {
                it.copy(actualVolumeError = "Unable to calibrate with the provided volume (invalid stoichiometry).")
            }
            return
        }

        val formattedActualMolarity = String.format(Locale.US, "%.3f", calibResult.calibratedMolarity)
        val savedNominal = if (state.calibrationInfo == null) state.stockMolarityInput else state.nominalStockMolarityInput

        _uiState.update {
            it.copy(
                stockMolarityInput = formattedActualMolarity,
                nominalStockMolarityInput = savedNominal,
                calibrationInfo = calibResult,
                actualVolumeUsedInput = "",
                actualVolumeError = null
            )
        }
        recalculate()
    }

    /**
     * Resets the calibrated stock concentration back to the nominal bottle concentration
     * when switching to a fresh reagent bottle.
     */
    fun resetStockCalibration() {
        _uiState.update {
            it.copy(
                stockMolarityInput = it.nominalStockMolarityInput,
                calibrationInfo = null,
                actualVolumeUsedInput = "",
                actualVolumeError = null
            )
        }
        recalculate()
    }

    fun applyPreset(
        initialVol: Double,
        initialPh: Double,
        targetPh: Double,
        stockM: Double
    ) {
        val formattedStock = String.format(Locale.US, "%.2f", stockM)
        _uiState.update {
            it.copy(
                isBuffered = false,
                initialVolumeInput = if (initialVol % 1.0 == 0.0) initialVol.toInt().toString() else initialVol.toString(),
                initialPhInput = String.format(Locale.US, "%.2f", initialPh),
                targetPhInput = String.format(Locale.US, "%.2f", targetPh),
                stockMolarityInput = formattedStock,
                nominalStockMolarityInput = formattedStock,
                calibrationInfo = null,
                actualVolumeUsedInput = "",
                actualVolumeError = null
            )
        }
        recalculate()
    }

    fun applyBufferPreset(
        name: String,
        pKa: Double,
        initialPh: Double,
        targetPh: Double,
        bufferM: Double,
        initialVol: Double,
        stockM: Double
    ) {
        val formattedStock = String.format(Locale.US, "%.2f", stockM)
        _uiState.update {
            it.copy(
                isBuffered = true,
                bufferName = name,
                bufferPkaInput = String.format(Locale.US, "%.2f", pKa),
                initialPhInput = String.format(Locale.US, "%.2f", initialPh),
                targetPhInput = String.format(Locale.US, "%.2f", targetPh),
                bufferMolarityInput = String.format(Locale.US, "%.3f", bufferM),
                initialVolumeInput = if (initialVol % 1.0 == 0.0) initialVol.toInt().toString() else initialVol.toString(),
                stockMolarityInput = formattedStock,
                nominalStockMolarityInput = formattedStock,
                calibrationInfo = null,
                actualVolumeUsedInput = "",
                actualVolumeError = null
            )
        }
        recalculate()
    }

    fun resetDefaults() {
        _uiState.value = TargetPhAdjusterUiState()
        recalculate()
    }

    private fun recalculate() {
        val state = _uiState.value

        var volError: String? = null
        var initPhError: String? = null
        var tgtPhError: String? = null
        var stockError: String? = null
        var pkaError: String? = null
        var bufMolarityError: String? = null

        val volume = state.initialVolumeInput.toDoubleOrNull()
        if (volume == null || volume <= 0.0) {
            volError = "Enter volume > 0 mL"
        }

        val initPh = state.initialPhInput.toDoubleOrNull()
        if (initPh == null || initPh < 0.0 || initPh > 14.0) {
            initPhError = "pH must be between 0.0 and 14.0"
        }

        val targetPh = state.targetPhInput.toDoubleOrNull()
        if (targetPh == null || targetPh < 0.0 || targetPh > 14.0) {
            tgtPhError = "pH must be between 0.0 and 14.0"
        }

        val stockM = state.stockMolarityInput.toDoubleOrNull()
        if (stockM == null || stockM <= 0.0) {
            stockError = "Enter molarity > 0 M"
        }

        val bufPka = if (state.isBuffered) state.bufferPkaInput.toDoubleOrNull() else null
        if (state.isBuffered && (bufPka == null || bufPka < 0.0 || bufPka > 14.0)) {
            pkaError = "pKa must be between 0.0 and 14.0"
        }

        val bufM = if (state.isBuffered) state.bufferMolarityInput.toDoubleOrNull() else null
        if (state.isBuffered && (bufM == null || bufM <= 0.0)) {
            bufMolarityError = "Enter buffer molarity > 0 M"
        }

        val hasError = volError != null || initPhError != null || tgtPhError != null ||
            stockError != null || pkaError != null || bufMolarityError != null

        val calculatedResult = if (!hasError && volume != null && initPh != null && targetPh != null && stockM != null) {
            if (state.isBuffered && bufPka != null && bufM != null) {
                TargetPhAdjusterEngine.calculateBufferedAdjustment(
                    initialVolumeMl = volume,
                    initialPh = initPh,
                    targetPh = targetPh,
                    stockMolarity = stockM,
                    bufferPka = bufPka,
                    bufferMolarity = bufM,
                    bufferName = state.bufferName
                )
            } else {
                TargetPhAdjusterEngine.calculateAdjustment(
                    initialVolumeMl = volume,
                    initialPh = initPh,
                    targetPh = targetPh,
                    stockMolarity = stockM
                )
            }
        } else {
            null
        }

        _uiState.update {
            it.copy(
                initialVolumeError = volError,
                initialPhError = initPhError,
                targetPhError = tgtPhError,
                stockMolarityError = stockError,
                bufferPkaError = pkaError,
                bufferMolarityError = bufMolarityError,
                result = calculatedResult
            )
        }
    }
}
