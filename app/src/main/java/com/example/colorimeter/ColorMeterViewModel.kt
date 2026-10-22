package com.example.colorimeter

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.ColorMeasurementDao
import com.example.data.db.ColorMeasurementEntity
import com.example.data.db.DatabaseProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

enum class CameraLensOption(val displayName: String, val description: String) {
    BACK_STANDARD("Standard (1x)", "Primary rear sensor with standard field of view"),
    BACK_WIDE("Ultra-Wide (0.5x)", "Wide-angle lens for larger observation fields"),
    FRONT("Front Camera", "Front sensor for reflection or bench inspection"),
    MACRO("Close-Up / Macro", "High-detail close focus for small test samples")
}

data class ColorCorrectionFactors(
    val factorR: Double = 1.0,
    val factorG: Double = 1.0,
    val factorB: Double = 1.0,
    val referenceR: Int = 255,
    val referenceG: Int = 255,
    val referenceB: Int = 255,
    val isCalibrated: Boolean = false,
    val timestamp: Long = 0L
) {
    fun calibrateRgb(rawR: Int, rawG: Int, rawB: Int): Triple<Int, Int, Int> {
        val calR = (rawR * factorR + 1e-9).roundToInt().coerceIn(0, 255)
        val calG = (rawG * factorG + 1e-9).roundToInt().coerceIn(0, 255)
        val calB = (rawB * factorB + 1e-9).roundToInt().coerceIn(0, 255)
        return Triple(calR, calG, calB)
    }

    fun calibrateColor(rawColor: Color): Color {
        val rawR = (rawColor.red * 255f).roundToInt()
        val rawG = (rawColor.green * 255f).roundToInt()
        val rawB = (rawColor.blue * 255f).roundToInt()
        val (calR, calG, calB) = calibrateRgb(rawR, rawG, rawB)
        return Color(calR, calG, calB, (rawColor.alpha * 255f).roundToInt().coerceIn(0, 255))
    }
}

data class CameraCalibrationSettings(
    val selectedLens: CameraLensOption = CameraLensOption.BACK_STANDARD,
    val brightness: Float = 0f, // -2.0 EV to +2.0 EV
    val contrast: Float = 1.0f, // Legacy compatibility
    val colorTemperature: Float = 5500f, // Legacy compatibility
    val applySoftwareNormalization: Boolean = false,
    val isAeAwbLocked: Boolean = false,
    val correctionFactors: ColorCorrectionFactors = ColorCorrectionFactors()
)

class ColorMeterViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs: SharedPreferences = application.getSharedPreferences("camera_colorimeter_calibration", Context.MODE_PRIVATE)
    private val preferencesRepo = ColorimeterPreferencesRepository(application)

    private val dao: ColorMeasurementDao = DatabaseProvider.getDatabase(application).colorMeasurementDao()

    val savedMeasurements: StateFlow<List<ColorMeasurementEntity>> = dao.getAllMeasurements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Auto-incrementing sample counter for sequential naming (sample_1.jpg, sample_2.jpg, etc.)
    private val _sampleCounter = MutableStateFlow(1)
    val sampleCounter: StateFlow<Int> = _sampleCounter.asStateFlow()

    // Unified DataStore preferences state flow
    private val _preferences = MutableStateFlow(ColorimeterPreferences())
    val preferences: StateFlow<ColorimeterPreferences> = _preferences.asStateFlow()

    init {
        viewModelScope.launch {
            savedMeasurements.collect { list ->
                if (list.isNotEmpty()) {
                    _sampleCounter.value = max(_sampleCounter.value, list.size + 1)
                }
            }
        }
        viewModelScope.launch {
            preferencesRepo.preferencesFlow.collect { prefs ->
                _preferences.value = prefs
                // Synchronize activeRoi with restored reticle shape and size
                val currentCenter = _activeRoi.value.center
                _activeRoi.value = when (prefs.reticleShape) {
                    ReticleShape.POINT -> RoiConfiguration.Circle(center = currentCenter, radius = 0.025f)
                    ReticleShape.CIRCLE -> RoiConfiguration.Circle(center = currentCenter, radius = prefs.reticleSize)
                    ReticleShape.BOX -> RoiConfiguration.Rectangle(
                        center = currentCenter,
                        dimensions = androidx.compose.ui.geometry.Size(prefs.reticleSize * 2, prefs.reticleSize * 2)
                    )
                    ReticleShape.FREEHAND -> RoiConfiguration.Freehand(center = currentCenter)
                }
            }
        }
    }

    // Hoisted ROI and Sampling Size state preserved across recompositions
    private val _activeRoi = MutableStateFlow<RoiConfiguration>(RoiConfiguration.Circle(radius = 0.12f))
    val activeRoi: StateFlow<RoiConfiguration> = _activeRoi.asStateFlow()

    // Camera Calibration & Hardware Settings state with persistent storage
    private val _calibrationSettings = MutableStateFlow(loadStoredCalibration())
    val calibrationSettings: StateFlow<CameraCalibrationSettings> = _calibrationSettings.asStateFlow()

    // Real-time tracking of the latest raw sensor reading from camera/gallery ROI
    private val _latestRawColor = MutableStateFlow<ColorAnalysisResult?>(null)
    val latestRawColor: StateFlow<ColorAnalysisResult?> = _latestRawColor.asStateFlow()

    fun updateLatestRawColor(result: ColorAnalysisResult) {
        _latestRawColor.value = result
    }

    fun updateSelectedLens(lens: CameraLensOption) {
        _calibrationSettings.update { it.copy(selectedLens = lens) }
        saveCalibrationToPrefs(_calibrationSettings.value)
    }

    fun updateBrightness(brightness: Float) {
        _calibrationSettings.update { it.copy(brightness = brightness) }
        saveCalibrationToPrefs(_calibrationSettings.value)
    }

    fun updateContrast(contrast: Float) {
        _calibrationSettings.update { it.copy(contrast = contrast) }
        saveCalibrationToPrefs(_calibrationSettings.value)
    }

    fun updateColorTemperature(colorTemp: Float) {
        _calibrationSettings.update { it.copy(colorTemperature = colorTemp) }
        saveCalibrationToPrefs(_calibrationSettings.value)
    }

    fun setSoftwareNormalization(enabled: Boolean) {
        _calibrationSettings.update { it.copy(applySoftwareNormalization = enabled) }
        saveCalibrationToPrefs(_calibrationSettings.value)
    }

    fun setAeAwbLocked(locked: Boolean) {
        _calibrationSettings.update { it.copy(isAeAwbLocked = locked) }
        saveCalibrationToPrefs(_calibrationSettings.value)
    }

    /**
     * Calculates device-agnostic correction factors based on a blank/white reference target:
     * factor_R = 255.0 / R_ref
     * factor_G = 255.0 / G_ref
     * factor_B = 255.0 / B_ref
     *
     * Automatically enables [applySoftwareNormalization], locks AE/AWB, and commits to SharedPreferences.
     */
    fun captureWhiteReference(rRef: Int, gRef: Int, bRef: Int) {
        val clampedR = max(1, rRef.coerceIn(0, 255))
        val clampedG = max(1, gRef.coerceIn(0, 255))
        val clampedB = max(1, bRef.coerceIn(0, 255))

        val factorR = 255.0 / clampedR
        val factorG = 255.0 / clampedG
        val factorB = 255.0 / clampedB

        val factors = ColorCorrectionFactors(
            factorR = factorR,
            factorG = factorG,
            factorB = factorB,
            referenceR = clampedR,
            referenceG = clampedG,
            referenceB = clampedB,
            isCalibrated = true,
            timestamp = System.currentTimeMillis()
        )

        _calibrationSettings.update {
            it.copy(
                correctionFactors = factors,
                applySoftwareNormalization = true,
                isAeAwbLocked = true
            )
        }
        saveCalibrationToPrefs(_calibrationSettings.value)
    }

    /**
     * Captures white reference from the active camera ROI reading, or from the provided
     * simulated white swatch if no camera frame is currently available.
     */
    fun captureWhiteReferenceFromCurrent(fallbackWhiteRgb: Triple<Int, Int, Int>? = null) {
        val raw = _latestRawColor.value
        if (raw != null) {
            val (r, g, b) = raw.rgb
            captureWhiteReference(r, g, b)
        } else if (fallbackWhiteRgb != null) {
            captureWhiteReference(fallbackWhiteRgb.first, fallbackWhiteRgb.second, fallbackWhiteRgb.third)
        } else {
            captureWhiteReference(224, 224, 224)
        }
    }

    /**
     * Applies device-agnostic normalization to a raw [ColorAnalysisResult] if software normalization is enabled.
     */
    fun applyNormalizationIfEnabled(rawResult: ColorAnalysisResult): ColorAnalysisResult {
        val settings = _calibrationSettings.value
        if (!settings.applySoftwareNormalization || !settings.correctionFactors.isCalibrated) {
            return rawResult
        }
        val (rawR, rawG, rawB) = rawResult.rgb
        val (calR, calG, calB) = settings.correctionFactors.calibrateRgb(rawR, rawG, rawB)
        return ColorSpaceConverter.fromRgb(calR, calG, calB)
    }

    /**
     * Resets hardware sliders and mathematical normalization factors, and clears persistence.
     */
    fun resetCalibration() {
        val defaultSettings = CameraCalibrationSettings()
        _calibrationSettings.value = defaultSettings
        prefs.edit().clear().apply()
        _preferences.value = ColorimeterPreferences()
        savePreferencesAsync()
    }

    private fun loadStoredCalibration(): CameraCalibrationSettings {
        val lensName = prefs.getString("selected_lens", CameraLensOption.BACK_STANDARD.name)
        val lens = try {
            CameraLensOption.valueOf(lensName ?: CameraLensOption.BACK_STANDARD.name)
        } catch (_: Exception) {
            CameraLensOption.BACK_STANDARD
        }
        val brightness = prefs.getFloat("brightness", 0f)
        val contrast = prefs.getFloat("contrast", 1.0f)
        val colorTemp = prefs.getFloat("color_temperature", 5500f)
        val applyNorm = prefs.getBoolean("apply_normalization", false)
        val aeAwbLocked = prefs.getBoolean("ae_awb_locked", false)
        val isCalibrated = prefs.getBoolean("is_calibrated", false)
        val factorR = prefs.getFloat("factor_r", 1.0f).toDouble()
        val factorG = prefs.getFloat("factor_g", 1.0f).toDouble()
        val factorB = prefs.getFloat("factor_b", 1.0f).toDouble()
        val refR = prefs.getInt("ref_r", 255)
        val refG = prefs.getInt("ref_g", 255)
        val refB = prefs.getInt("ref_b", 255)
        val timestamp = prefs.getLong("cal_timestamp", 0L)

        val factors = ColorCorrectionFactors(
            factorR = factorR,
            factorG = factorG,
            factorB = factorB,
            referenceR = refR,
            referenceG = refG,
            referenceB = refB,
            isCalibrated = isCalibrated,
            timestamp = timestamp
        )

        return CameraCalibrationSettings(
            selectedLens = lens,
            brightness = brightness,
            contrast = contrast,
            colorTemperature = colorTemp,
            applySoftwareNormalization = applyNorm,
            isAeAwbLocked = aeAwbLocked,
            correctionFactors = factors
        )
    }

    private fun saveCalibrationToPrefs(settings: CameraCalibrationSettings) {
        prefs.edit()
            .putString("selected_lens", settings.selectedLens.name)
            .putFloat("brightness", settings.brightness)
            .putFloat("contrast", settings.contrast)
            .putFloat("color_temperature", settings.colorTemperature)
            .putBoolean("apply_normalization", settings.applySoftwareNormalization)
            .putBoolean("ae_awb_locked", settings.isAeAwbLocked)
            .putBoolean("is_calibrated", settings.correctionFactors.isCalibrated)
            .putFloat("factor_r", settings.correctionFactors.factorR.toFloat())
            .putFloat("factor_g", settings.correctionFactors.factorG.toFloat())
            .putFloat("factor_b", settings.correctionFactors.factorB.toFloat())
            .putInt("ref_r", settings.correctionFactors.referenceR)
            .putInt("ref_g", settings.correctionFactors.referenceG)
            .putInt("ref_b", settings.correctionFactors.referenceB)
            .putLong("cal_timestamp", settings.correctionFactors.timestamp)
            .apply()
    }

    fun updateRoi(newRoi: RoiConfiguration) {
        _activeRoi.value = newRoi
        val shape = when (newRoi) {
            is RoiConfiguration.Circle -> {
                if (newRoi.radius <= 0.03f) ReticleShape.POINT else ReticleShape.CIRCLE
            }
            is RoiConfiguration.Rectangle -> ReticleShape.BOX
            is RoiConfiguration.Freehand -> ReticleShape.FREEHAND
        }
        val size = newRoi.samplingSize.takeIf { it > 0f } ?: _preferences.value.reticleSize
        _preferences.update { it.copy(reticleShape = shape, reticleSize = size) }
        savePreferencesAsync()
    }

    fun updateRoiCenter(newCenter: Offset) {
        _activeRoi.value = _activeRoi.value.copyWithCenter(newCenter)
    }

    fun updateSamplingSize(newSize: Float) {
        _activeRoi.value = _activeRoi.value.copyWithSize(newSize)
        _preferences.update { it.copy(reticleSize = newSize) }
        savePreferencesAsync()
    }

    fun updateReticleShape(shape: ReticleShape) {
        val currentCenter = _activeRoi.value.center
        val currentSize = _preferences.value.reticleSize
        _preferences.update { it.copy(reticleShape = shape) }
        _activeRoi.value = when (shape) {
            ReticleShape.POINT -> RoiConfiguration.Circle(center = currentCenter, radius = 0.025f)
            ReticleShape.CIRCLE -> RoiConfiguration.Circle(center = currentCenter, radius = currentSize)
            ReticleShape.BOX -> RoiConfiguration.Rectangle(
                center = currentCenter,
                dimensions = androidx.compose.ui.geometry.Size(currentSize * 2, currentSize * 2)
            )
            ReticleShape.FREEHAND -> RoiConfiguration.Freehand(center = currentCenter)
        }
        savePreferencesAsync()
    }

    fun updateReticleSize(size: Float) {
        updateSamplingSize(size)
    }

    fun updateInputMode(mode: ColorimeterInputMode) {
        _preferences.update { it.copy(inputMode = mode) }
        savePreferencesAsync()
    }

    fun updateCameraFacing(facing: CameraFacing) {
        _preferences.update { it.copy(cameraFacing = facing) }
        savePreferencesAsync()
    }

    fun toggleCameraFacing() {
        val next = if (_preferences.value.cameraFacing == CameraFacing.BACK) CameraFacing.FRONT else CameraFacing.BACK
        updateCameraFacing(next)
    }

    fun updateTorchState(enabled: Boolean) {
        _preferences.update { it.copy(torchEnabled = enabled) }
        savePreferencesAsync()
    }

    fun toggleTorch() {
        updateTorchState(!_preferences.value.torchEnabled)
    }

    fun updateExposureCompensationIndex(index: Int, ev: Float = index * 0.166667f) {
        _preferences.update { it.copy(exposureCompensationIndex = index, exposureCompensationEv = ev) }
        savePreferencesAsync()
    }

    fun updateFocusMode(mode: ColorimeterFocusMode) {
        _preferences.update { it.copy(focusMode = mode) }
        savePreferencesAsync()
    }

    /**
     * Unified type-safe updater for camera and UI settings.
     * Instantly updates UI StateFlow and asynchronously writes to DataStore.
     */
    fun <T> updateCameraSetting(setting: CameraSettingKey<T>, value: T) {
        _preferences.update { current ->
            when (setting) {
                is CameraSettingKey.Facing -> current.copy(cameraFacing = value as CameraFacing)
                is CameraSettingKey.Torch -> current.copy(torchEnabled = value as Boolean)
                is CameraSettingKey.ExposureIndex -> current.copy(exposureCompensationIndex = value as Int)
                is CameraSettingKey.ExposureEv -> current.copy(exposureCompensationEv = value as Float)
                is CameraSettingKey.Focus -> current.copy(focusMode = value as ColorimeterFocusMode)
                is CameraSettingKey.ReticleShapeSetting -> current.copy(reticleShape = value as ReticleShape)
                is CameraSettingKey.ReticleSizeSetting -> current.copy(reticleSize = value as Float)
                is CameraSettingKey.InputModeSetting -> current.copy(inputMode = value as ColorimeterInputMode)
            }
        }
        savePreferencesAsync()
    }

    /**
     * Unified string-based updater for dynamic dispatch.
     * Instantly updates UI StateFlow and asynchronously writes to DataStore.
     */
    fun updateCameraSetting(key: String, value: Any) {
        _preferences.update { current ->
            when (key.lowercase()) {
                "camerafacing", "facing" -> current.copy(
                    cameraFacing = if (value is CameraFacing) value else CameraFacing.valueOf(value.toString())
                )
                "torchenabled", "torch", "flash" -> current.copy(
                    torchEnabled = value as? Boolean ?: value.toString().toBoolean()
                )
                "exposureindex", "exposure_index" -> current.copy(
                    exposureCompensationIndex = (value as? Number)?.toInt() ?: value.toString().toIntOrNull() ?: 0
                )
                "exposureev", "exposure_ev", "exposure" -> current.copy(
                    exposureCompensationEv = (value as? Number)?.toFloat() ?: value.toString().toFloatOrNull() ?: 0f
                )
                "focusmode", "focus" -> current.copy(
                    focusMode = if (value is ColorimeterFocusMode) value else ColorimeterFocusMode.valueOf(value.toString())
                )
                "reticleshape", "shape" -> current.copy(
                    reticleShape = if (value is ReticleShape) value else ReticleShape.valueOf(value.toString())
                )
                "reticlesize", "size" -> current.copy(
                    reticleSize = (value as? Number)?.toFloat() ?: value.toString().toFloatOrNull() ?: 0.12f
                )
                "inputmode", "mode" -> current.copy(
                    inputMode = if (value is ColorimeterInputMode) value else ColorimeterInputMode.valueOf(value.toString())
                )
                else -> current
            }
        }
        savePreferencesAsync()
    }

    private fun savePreferencesAsync() {
        viewModelScope.launch {
            preferencesRepo.savePreferences(_preferences.value)
        }
    }

    /**
     * Saves measurement data alongside the safely cropped sample image file.
     * Auto-increments [sampleCounter] and returns the generated filename.
     */
    fun saveMeasurement(
        sampleName: String,
        result: ColorAnalysisResult,
        croppedBitmap: Bitmap? = null
    ): String {
        val counter = _sampleCounter.value
        val fileName = "sample_$counter.jpg"
        _sampleCounter.value = counter + 1

        var savedPath: String? = null
        if (croppedBitmap != null) {
            savedPath = SampleImageManager.saveBitmapToGalleryViaMediaStore(
                context = getApplication(),
                bitmap = croppedBitmap,
                fileName = fileName
            )
        }

        viewModelScope.launch {
            val title = sampleName.trim().ifBlank { "Sample $counter" }
            val entity = ColorMeasurementEntity(
                sampleName = title,
                hex = result.hex,
                red = result.rgb.first,
                green = result.rgb.second,
                blue = result.rgb.third,
                hue = result.hsv.first,
                saturation = result.hsv.second,
                value = result.hsv.third,
                cyan = result.cmyk.first,
                magenta = result.cmyk.second,
                yellow = result.cmyk.third,
                black = result.cmyk.fourth,
                cielabL = result.lab.first,
                cielabA = result.lab.second,
                cielabB = result.lab.third,
                timestamp = System.currentTimeMillis(),
                imagePath = savedPath
            )
            dao.insert(entity)
        }

        return fileName
    }

    fun saveCurrentReading(sampleName: String, result: ColorAnalysisResult) {
        saveMeasurement(sampleName, result, null)
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch {
            dao.deleteById(id)
        }
    }

    fun clearAllMeasurements() {
        viewModelScope.launch {
            dao.clearAll()
        }
    }
}
