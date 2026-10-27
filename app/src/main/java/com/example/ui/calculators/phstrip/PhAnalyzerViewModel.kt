package com.example.ui.calculators.phstrip

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import androidx.annotation.ColorInt
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * ViewModel managing pH Strip Profiles, dynamic N-point calibration references,
 * sample photos, interactive ROIs, and k-NN CIELAB prediction for 4-row pH indicator strips.
 */
class PhAnalyzerViewModel @JvmOverloads constructor(
    application: android.app.Application,
    val numRows: Int = 4
) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("ph_strip_profiles_prefs", Context.MODE_PRIVATE)
    private val engine = PhAnalyzerEngine(numRows = numRows)

    // Profile-Based State
    val profiles: SnapshotStateList<PhStripProfile> = mutableStateListOf()

    private val _activeProfileId = MutableStateFlow<String?>(null)
    val activeProfileId: StateFlow<String?> = _activeProfileId.asStateFlow()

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
        loadProfilesFromPrefs()
        viewModelScope.launch(Dispatchers.Default) {
            if (_sampleBitmap.value == null) {
                loadDemoSample(targetPh = 7.4)
            }
            if (_calibrationBitmap.value == null) {
                loadDemoCalibrationChart()
            }
        }
    }

    private fun buildDefaultProfiles(): List<PhStripProfile> {
        val universalPoints = mutableStateListOf<CalibrationPoint>().apply {
            PhDemoUtils.UNIVERSAL_PRESETS.entries.sortedBy { it.key }.forEach { (ph, colors) ->
                if (colors.size >= 4) {
                    add(
                        CalibrationPoint(
                            phValue = ph.toFloat(),
                            r0 = colors[0].toComposeColor(),
                            r1 = colors[1].toComposeColor(),
                            r2 = colors[2].toComposeColor(),
                            r3 = colors[3].toComposeColor()
                        )
                    )
                }
            }
        }

        val acidicRangePoints = mutableStateListOf<CalibrationPoint>().apply {
            PhDemoUtils.UNIVERSAL_PRESETS.entries
                .filter { it.key in 0.0..7.0 }
                .sortedBy { it.key }
                .forEach { (ph, colors) ->
                    if (colors.size >= 4) {
                        add(
                            CalibrationPoint(
                                phValue = ph.toFloat(),
                                r0 = colors[0].toComposeColor(),
                                r1 = colors[1].toComposeColor(),
                                r2 = colors[2].toComposeColor(),
                                r3 = colors[3].toComposeColor()
                            )
                        )
                    }
                }
        }

        return listOf(
            PhStripProfile(
                id = "default_universal_0_14",
                name = "Default Universal 0-14",
                calibrationPoints = universalPoints,
                savedMeasurements = mutableStateListOf()
            ),
            PhStripProfile(
                id = "custom_brand_0_7",
                name = "My Custom Brand 0-7",
                calibrationPoints = acidicRangePoints,
                savedMeasurements = mutableStateListOf()
            )
        )
    }

    fun loadProfilesFromPrefs() {
        val rawJson = prefs.getString("saved_profiles_json", null)
        if (rawJson.isNullOrBlank()) {
            profiles.clear()
            profiles.addAll(buildDefaultProfiles())
            saveProfilesToPrefs()
            syncEngineWithProfile(profiles.first())
            return
        }

        try {
            val arr = JSONArray(rawJson)
            val loaded = mutableListOf<PhStripProfile>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", UUID.randomUUID().toString())
                val name = obj.optString("name", "Profile ${i + 1}")

                val pointsArr = obj.optJSONArray("calibrationPoints") ?: JSONArray()
                val pointsList = mutableStateListOf<CalibrationPoint>()
                for (j in 0 until pointsArr.length()) {
                    val pObj = pointsArr.getJSONObject(j)
                    pointsList.add(
                        CalibrationPoint(
                            phValue = pObj.optDouble("phValue", 7.0).toFloat(),
                            r0 = Color(pObj.optInt("r0", android.graphics.Color.GRAY)),
                            r1 = Color(pObj.optInt("r1", android.graphics.Color.GRAY)),
                            r2 = Color(pObj.optInt("r2", android.graphics.Color.GRAY)),
                            r3 = Color(pObj.optInt("r3", android.graphics.Color.GRAY))
                        )
                    )
                }

                val measArr = obj.optJSONArray("savedMeasurements") ?: JSONArray()
                val measList = mutableStateListOf<Float>()
                for (k in 0 until measArr.length()) {
                    measList.add(measArr.optDouble(k, 7.0).toFloat())
                }

                loaded.add(
                    PhStripProfile(
                        id = id,
                        name = name,
                        calibrationPoints = pointsList,
                        savedMeasurements = measList
                    )
                )
            }

            if (loaded.isEmpty()) {
                loaded.addAll(buildDefaultProfiles())
            }
            profiles.clear()
            profiles.addAll(loaded)
            syncEngineWithProfile(profiles.first())
        } catch (e: Exception) {
            profiles.clear()
            profiles.addAll(buildDefaultProfiles())
            syncEngineWithProfile(profiles.first())
        }
    }

    fun saveProfilesToPrefs() {
        try {
            val arr = JSONArray()
            profiles.forEach { profile ->
                val obj = JSONObject()
                obj.put("id", profile.id)
                obj.put("name", profile.name)

                val pointsArr = JSONArray()
                profile.calibrationPoints.forEach { pt ->
                    val pObj = JSONObject()
                    pObj.put("phValue", pt.phValue.toDouble())
                    pObj.put("r0", pt.r0.toArgb())
                    pObj.put("r1", pt.r1.toArgb())
                    pObj.put("r2", pt.r2.toArgb())
                    pObj.put("r3", pt.r3.toArgb())
                    pointsArr.put(pObj)
                }
                obj.put("calibrationPoints", pointsArr)

                val measArr = JSONArray()
                profile.savedMeasurements.forEach { m ->
                    measArr.put(m.toDouble())
                }
                obj.put("savedMeasurements", measArr)

                arr.put(obj)
            }
            prefs.edit().putString("saved_profiles_json", arr.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun selectProfile(profile: PhStripProfile?) {
        _activeProfileId.value = profile?.id
        _predictionResult.value = null
        _errorMessage.value = null
        if (profile != null) {
            syncEngineWithProfile(profile)
        }
    }

    fun createEmptyProfile(name: String): PhStripProfile {
        val cleanName = name.trim().ifEmpty { "Custom Profile ${profiles.size + 1}" }
        val newProfile = PhStripProfile(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            calibrationPoints = mutableStateListOf(),
            savedMeasurements = mutableStateListOf()
        )
        profiles.add(0, newProfile)
        saveProfilesToPrefs()
        return newProfile
    }

    fun deleteProfile(profileId: String) {
        profiles.removeAll { it.id == profileId }
        if (_activeProfileId.value == profileId) {
            _activeProfileId.value = null
        }
        saveProfilesToPrefs()
    }

    fun upsertCalibrationPoint(profile: PhStripProfile, point: CalibrationPoint) {
        val existingIdx = profile.calibrationPoints.indexOfFirst {
            kotlin.math.abs(it.phValue - point.phValue) < 0.001f
        }
        if (existingIdx >= 0) {
            profile.calibrationPoints[existingIdx] = point
        } else {
            profile.calibrationPoints.add(point)
        }
        val sorted = profile.calibrationPoints.sortedBy { it.phValue }
        profile.calibrationPoints.clear()
        profile.calibrationPoints.addAll(sorted)

        syncEngineWithProfile(profile)
        saveProfilesToPrefs()
    }

    fun deleteCalibrationPoint(profile: PhStripProfile, phValue: Float) {
        profile.calibrationPoints.removeAll {
            kotlin.math.abs(it.phValue - phValue) < 0.001f
        }
        syncEngineWithProfile(profile)
        saveProfilesToPrefs()
    }

    fun saveMeasurementToProfile(profile: PhStripProfile, phValue: Float) {
        profile.savedMeasurements.add(phValue)
        saveProfilesToPrefs()
    }

    fun syncEngineWithProfile(profile: PhStripProfile) {
        val refs = profile.calibrationPoints
            .sortedBy { it.phValue }
            .map { point ->
                PhReference(
                    phValue = point.phValue.toDouble(),
                    rowColorsLab = point.toRgbColors().map { it.toLab() }
                )
            }
        engine.setReferences(refs)
        _references.value = engine.references
        _isCalibrated.value = refs.isNotEmpty()
    }

    fun predictForProfile(
        colors: List<RgbColor>,
        profile: PhStripProfile,
        k: Int = 2
    ): PhPredictionResult? {
        syncEngineWithProfile(profile)
        return predict(colors, k = k)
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
            createDefaultRois(bitmap)
        } else {
            _sampleRois.value = emptyList()
            _sampleColors.value = emptyList()
        }
    }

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

    fun saveExtractedRowColor(rowIndex: Int, color: RgbColor): Boolean {
        _lastExtractedColor.value = color
        val draft = _calibrationRowColors.value.toMutableList()
        if (rowIndex in draft.indices) {
            draft[rowIndex] = color
            _calibrationRowColors.value = draft
        }

        val isComplete = draft.size == numRows && draft.all { it != null }
        if (isComplete) {
            val fullRowColors = draft.filterNotNull()
            addReference(_calibrationTargetPh.value, fullRowColors)
            _calibrationMessage.value = "Calibrated pH ${String.format(java.util.Locale.US, "%.1f", _calibrationTargetPh.value)}! All 4 rows registered."
            return true
        } else {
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

    fun addReference(ph: Double, rowColors: List<RgbColor>) {
        if (rowColors.size < numRows) {
            _errorMessage.value = "Expected $numRows row colors, but received ${rowColors.size}"
            return
        }
        engine.addReference(ph, rowColors.take(numRows))
        _references.value = engine.references
        _isCalibrated.value = engine.references.isNotEmpty()
        _errorMessage.value = null

        // Also update active profile if one is selected
        val activeId = _activeProfileId.value
        val activeProf = profiles.find { it.id == activeId } ?: profiles.firstOrNull()
        if (activeProf != null && rowColors.size >= 4) {
            val newPoint = CalibrationPoint(
                phValue = ph.toFloat(),
                r0 = rowColors[0].toComposeColor(),
                r1 = rowColors[1].toComposeColor(),
                r2 = rowColors[2].toComposeColor(),
                r3 = rowColors[3].toComposeColor()
            )
            upsertCalibrationPoint(activeProf, newPoint)
        }
    }

    fun deleteReference(ph: Double) {
        val current = _references.value.filter { it.phValue != ph }
        engine.setReferences(current)
        _references.value = engine.references
        _isCalibrated.value = engine.references.isNotEmpty()

        val activeId = _activeProfileId.value
        val activeProf = profiles.find { it.id == activeId }
        if (activeProf != null) {
            deleteCalibrationPoint(activeProf, ph.toFloat())
        }
    }

    fun addReferenceFromInts(ph: Double, @ColorInt rowColors: List<Int>) {
        addReference(ph, rowColors.map { RgbColor.fromColorInt(it) })
    }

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

    fun setSampleColors(colors: List<RgbColor>) {
        _sampleColors.value = colors.take(numRows)
        _errorMessage.value = null
    }

    fun predict(colors: List<RgbColor>, k: Int = 3): PhPredictionResult? {
        setSampleColors(colors)
        if (!_isCalibrated.value || _references.value.isEmpty()) {
            _errorMessage.value = "Not calibrated. Please add calibration points first."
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

    fun analyze(k: Int = 3): PhPredictionResult? {
        extractSampleColorsFromCurrentRois()

        if (!_isCalibrated.value || _references.value.isEmpty()) {
            _errorMessage.value = "Not calibrated. Please add calibration points first."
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

    fun clearReferences() {
        engine.clearReferences()
        _references.value = emptyList()
        _isCalibrated.value = false
        _predictionResult.value = null
    }

    fun clearSample() {
        _sampleBitmap.value = null
        _sampleRois.value = emptyList()
        _sampleColors.value = emptyList()
        _predictionResult.value = null
        _errorMessage.value = null
    }

    fun loadPresetUniversalStripCalibration() {
        clearReferences()
        for ((ph, colors) in PhDemoUtils.UNIVERSAL_PRESETS) {
            engine.addReference(ph, colors)
        }
        _references.value = engine.references
        _isCalibrated.value = engine.references.isNotEmpty()
    }
}
