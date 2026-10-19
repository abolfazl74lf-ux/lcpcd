package com.example.ui.calculators.phstrip

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.annotation.ColorInt
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel managing calibration state, sample photos, interactive ROIs, and prediction
 * for 4-row pH indicator strips.
 */
class PhAnalyzerViewModel @JvmOverloads constructor(
    application: android.app.Application,
    val numRows: Int = 4
) : androidx.lifecycle.AndroidViewModel(application) {

    private val engine = PhAnalyzerEngine(numRows = numRows)

    private val _references = MutableStateFlow<List<PhReference>>(emptyList())
    val references: StateFlow<List<PhReference>> = _references.asStateFlow()

    private val _sampleColors = MutableStateFlow<List<RgbColor>>(emptyList())
    val sampleColors: StateFlow<List<RgbColor>> = _sampleColors.asStateFlow()

    private val _predictionResult = MutableStateFlow<PhPredictionResult?>(null)
    val predictionResult: StateFlow<PhPredictionResult?> = _predictionResult.asStateFlow()

    private val _isCalibrated = MutableStateFlow(false)
    val isCalibrated: StateFlow<Boolean> = _isCalibrated.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Sample Image and Interactive ROIs
    private val _sampleBitmap = MutableStateFlow<Bitmap?>(null)
    val sampleBitmap: StateFlow<Bitmap?> = _sampleBitmap.asStateFlow()

    private val _sampleRois = MutableStateFlow<List<Rect>>(emptyList())
    val sampleRois: StateFlow<List<Rect>> = _sampleRois.asStateFlow()

    // Calibration custom range
    private val _calibStartPh = MutableStateFlow("0")
    val calibStartPh: StateFlow<String> = _calibStartPh.asStateFlow()

    private val _calibEndPh = MutableStateFlow("14")
    val calibEndPh: StateFlow<String> = _calibEndPh.asStateFlow()

    // Interactive Step-by-Step Calibration Session State
    private val _calibrationBitmap = MutableStateFlow<Bitmap?>(null)
    val calibrationBitmap: StateFlow<Bitmap?> = _calibrationBitmap.asStateFlow()

    private val _calibrationTargetPh = MutableStateFlow<Double>(7.0)
    val calibrationTargetPh: StateFlow<Double> = _calibrationTargetPh.asStateFlow()

    private val _calibrationCurrentRowIndex = MutableStateFlow<Int>(0)
    val calibrationCurrentRowIndex: StateFlow<Int> = _calibrationCurrentRowIndex.asStateFlow()

    private val _calibrationRowColors = MutableStateFlow<List<RgbColor?>>(listOf(null, null, null, null))
    val calibrationRowColors: StateFlow<List<RgbColor?>> = _calibrationRowColors.asStateFlow()

    private val _lastExtractedColor = MutableStateFlow<RgbColor?>(null)
    val lastExtractedColor: StateFlow<RgbColor?> = _lastExtractedColor.asStateFlow()

    private val _calibrationMessage = MutableStateFlow<String?>(null)
    val calibrationMessage: StateFlow<String?> = _calibrationMessage.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val dao = com.example.data.db.DatabaseProvider.getDatabase(application).phCalibrationDao()
            dao.getAllCalibrationPoints().collectLatest { entities ->
                val converter = PhReferenceTypeConverters()
                val loadedRefs = entities.mapNotNull { entity ->
                    val labArrays = converter.toList(entity.colorsLabJson) ?: return@mapNotNull null
                    val labColors = labArrays
                    PhReference(entity.phValue, labColors)
                }
                
                if (loadedRefs.isNotEmpty()) {
                    engine.setReferences(loadedRefs)
                    _references.value = engine.references
                    _isCalibrated.value = true
                } else {
                    loadPresetUniversalStripCalibration()
                }
                
                // Pre-load a demo strip for instant interaction
                if (_sampleBitmap.value == null) {
                    loadDemoSample(targetPh = 7.4)
                }
                if (_calibrationBitmap.value == null) {
                    loadDemoCalibrationChart()
                }
            }
        }
    }

    fun setCalibRange(start: String, end: String) {
        _calibStartPh.value = start
        _calibEndPh.value = end
    }

    fun setSampleBitmap(bitmap: Bitmap?) {
        _sampleBitmap.value = bitmap
        _predictionResult.value = null
        _errorMessage.value = null
        if (bitmap != null) {
            // Auto-place initial default ROIs centered along vertical axis of image
            createDefaultRois(bitmap)
        } else {
            _sampleRois.value = emptyList()
            _sampleColors.value = emptyList()
        }
    }

    /**
     * Creates default vertically aligned ROIs on the bitmap suitable for 4-pad strips.
     */
    fun createDefaultRois(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        val roiSize = minOf(w, h) / 7
        val centerX = w / 2

        val startY = (h * 0.18f).toInt()
        val spacingY = (h * 0.16f).toInt()

        val rois = (0 until numRows).map { i ->
            val cy = startY + i * spacingY
            val half = roiSize / 2
            Rect(
                (centerX - half).coerceIn(0, w),
                (cy - half).coerceIn(0, h),
                (centerX + half).coerceIn(0, w),
                (cy + half).coerceIn(0, h)
            )
        }
        _sampleRois.value = rois
        extractSampleColorsFromCurrentRois()
    }

    fun updateSampleRoi(index: Int, newRect: Rect) {
        val current = _sampleRois.value.toMutableList()
        if (index in current.indices) {
            current[index] = newRect
            _sampleRois.value = current
            extractSampleColorsFromCurrentRois()
        }
    }

    fun addSampleRoi(rect: Rect) {
        if (_sampleRois.value.size < numRows) {
            val current = _sampleRois.value.toMutableList()
            current.add(rect)
            _sampleRois.value = current
            extractSampleColorsFromCurrentRois()
        }
    }

    fun resetSampleRois() {
        val bmp = _sampleBitmap.value
        if (bmp != null) {
            createDefaultRois(bmp)
        } else {
            _sampleRois.value = emptyList()
            _sampleColors.value = emptyList()
        }
        _predictionResult.value = null
    }

    private fun extractSampleColorsFromCurrentRois() {
        val bmp = _sampleBitmap.value ?: return
        val rois = _sampleRois.value
        if (rois.size >= numRows) {
            val extracted = rois.take(numRows).mapNotNull { rect ->
                PhColorMath.extractAverageRgb(bmp, rect)
            }
            if (extracted.size == numRows) {
                _sampleColors.value = extracted
            }
        }
    }

    fun loadDemoSample(targetPh: Double) {
        val demoBitmap = PhDemoUtils.createDemoStripBitmap(targetPh)
        setSampleBitmap(demoBitmap)
    }

    fun setCalibrationBitmap(bitmap: Bitmap?) {
        _calibrationBitmap.value = bitmap
        _calibrationMessage.value = if (bitmap != null) "Position the target box over each pad to calibrate." else null
    }

    fun loadDemoCalibrationChart() {
        val chart = PhDemoUtils.createDemoCalibrationChartBitmap()
        setCalibrationBitmap(chart)
    }

    fun setCalibrationTargetPh(ph: Double) {
        _calibrationTargetPh.value = ph
        resetCalibrationDraft()
    }

    fun setCalibrationCurrentRowIndex(index: Int) {
        if (index in 0 until numRows) {
            _calibrationCurrentRowIndex.value = index
        }
    }

    /**
     * Saves the extracted color for the current active row.
     * Converts to LAB and updates draft.
     * If all 4 rows are completed for the target pH, automatically commits to calibration references.
     * Returns true if all rows are complete and saved.
     */
    fun saveExtractedRowColor(rowIndex: Int, color: RgbColor): Boolean {
        _lastExtractedColor.value = color
        val draft = _calibrationRowColors.value.toMutableList()
        if (rowIndex in draft.indices) {
            draft[rowIndex] = color
            _calibrationRowColors.value = draft
        }

        // Check if all rows for current pH are completed
        val isComplete = draft.size == numRows && draft.all { it != null }
        if (isComplete) {
            val fullRowColors = draft.filterNotNull()
            addReference(_calibrationTargetPh.value, fullRowColors)
            _calibrationMessage.value = "Calibrated pH ${String.format(java.util.Locale.US, "%.1f", _calibrationTargetPh.value)}! All 4 rows registered."
            return true
        } else {
            // Advance to next uncompleted row
            val nextRow = (rowIndex + 1).coerceAtMost(numRows - 1)
            _calibrationCurrentRowIndex.value = nextRow
            _calibrationMessage.value = "Row ${rowIndex + 1} extracted. Now place box on Row ${nextRow + 1}."
            return false
        }
    }

    fun resetCalibrationDraft() {
        _calibrationRowColors.value = listOf(null, null, null, null)
        _calibrationCurrentRowIndex.value = 0
        _lastExtractedColor.value = null
        _calibrationMessage.value = null
    }

    /**
     * Adds a reference calibration point for a specific pH with known row colors.
     */
    fun addReference(ph: Double, rowColors: List<RgbColor>) {
        if (rowColors.size < numRows) {
            _errorMessage.value = "Expected $numRows row colors, but received ${rowColors.size}"
            return
        }
        engine.addReference(ph, rowColors.take(numRows))
        _references.value = engine.references
        _isCalibrated.value = engine.references.isNotEmpty()
        _errorMessage.value = null
        
        // Save to DB
        viewModelScope.launch(Dispatchers.IO) {
            val dao = com.example.data.db.DatabaseProvider.getDatabase(getApplication()).phCalibrationDao()
            val refs = engine.references
            val entities = refs.map { ref ->
                val labArrays = ref.rowColorsLab
                PhReferenceEntity(ref.phValue, PhReferenceTypeConverters().fromList(labArrays) ?: "[]")
            }
            dao.insertCalibration(entities)
        }
    }

    fun deleteReference(ph: Double) {
        val current = _references.value.filter { it.phValue != ph }
        engine.setReferences(current)
        _references.value = engine.references
        _isCalibrated.value = engine.references.isNotEmpty()
        
        // Full sync to DB
        viewModelScope.launch(Dispatchers.IO) {
            val dao = com.example.data.db.DatabaseProvider.getDatabase(getApplication()).phCalibrationDao()
            dao.deleteAll()
            val refs = engine.references
            if (refs.isNotEmpty()) {
                val entities = refs.map { ref ->
                    val labArrays = ref.rowColorsLab
                    PhReferenceEntity(ref.phValue, PhReferenceTypeConverters().fromList(labArrays) ?: "[]")
                }
                dao.insertCalibration(entities)
            }
        }
    }

    /**
     * Adds a reference calibration point using packed ColorInts.
     */
    fun addReferenceFromInts(ph: Double, @ColorInt rowColors: List<Int>) {
        addReference(ph, rowColors.map { RgbColor.fromColorInt(it) })
    }

    /**
     * Extracts row colors from specified ROIs on an image bitmap and registers as a pH reference.
     */
    fun extractAndAddReference(bitmap: Bitmap, rois: List<Rect>, ph: Double) {
        if (rois.size < numRows) {
            _errorMessage.value = "Please define ROIs for all $numRows rows."
            return
        }
        val colors = rois.take(numRows).mapNotNull { rect ->
            PhColorMath.extractAverageRgb(bitmap, rect)
        }
        if (colors.size < numRows) {
            _errorMessage.value = "ROI out of bounds. Please tap inside the image."
            return
        }
        addReference(ph, colors)
    }

    /**
     * Sets the measured sample colors from the test strip.
     */
    fun setSampleColors(colors: List<RgbColor>) {
        _sampleColors.value = colors.take(numRows)
        _errorMessage.value = null
    }

    fun predict(colors: List<RgbColor>, k: Int = 3): PhPredictionResult? {
        setSampleColors(colors)
        if (!_isCalibrated.value || _references.value.isEmpty()) {
            _errorMessage.value = "Not calibrated. Please calibrate or load preset reference values."
            return null
        }
        if (_sampleColors.value.size < numRows) {
            _errorMessage.value = "Please ensure all $numRows strip rows have valid colors."
            return null
        }

        val result = engine.predict(_sampleColors.value, k = k)
        if (result == null) {
            _errorMessage.value = "Prediction failed. Check that sample and references have matching rows."
        } else {
            _errorMessage.value = null
        }
        _predictionResult.value = result
        return result
    }

    /**
     * Performs pH prediction using the current sample colors and stored calibration references.
     *
     * @param k Number of nearest neighbors to interpolate (default: 3)
     */
    fun analyze(k: Int = 3): PhPredictionResult? {
        extractSampleColorsFromCurrentRois()

        if (!_isCalibrated.value || _references.value.isEmpty()) {
            _errorMessage.value = "Not calibrated. Please calibrate or load preset reference values."
            return null
        }
        if (_sampleColors.value.size < numRows) {
            _errorMessage.value = "Please ensure all $numRows strip rows have valid colors."
            return null
        }

        val result = engine.predict(_sampleColors.value, k = k)
        if (result == null) {
            _errorMessage.value = "Prediction failed. Check that sample and references have matching rows."
        } else {
            _errorMessage.value = null
        }
        _predictionResult.value = result
        return result
    }

    /**
     * Clears all stored calibration references.
     */
    fun clearReferences() {
        engine.clearReferences()
        _references.value = emptyList()
        _isCalibrated.value = false
        _predictionResult.value = null
    }

    /**
     * Clears current sample and prediction.
     */
    fun clearSample() {
        _sampleBitmap.value = null
        _sampleRois.value = emptyList()
        _sampleColors.value = emptyList()
        _predictionResult.value = null
        _errorMessage.value = null
    }

    /**
     * Loads standard preset 4-pad universal pH strip calibration data (pH 0.0 to 14.0)
     * as an out-of-the-box reference dataset for laboratory testing.
     */
    fun loadPresetUniversalStripCalibration() {
        clearReferences()
        for ((ph, colors) in PhDemoUtils.UNIVERSAL_PRESETS) {
            addReference(ph, colors)
        }
    }
}
