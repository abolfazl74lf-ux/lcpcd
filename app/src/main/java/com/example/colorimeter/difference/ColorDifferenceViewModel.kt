package com.example.colorimeter.difference

import android.app.Application
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

data class DeltaEMeasurement(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val referenceColorHex: String,
    val sampleColorHex: String,
    val deltaEValue: Double,
    val timestamp: Long = System.currentTimeMillis()
)

data class ColorSlotState(
    val hex: String,
    val r: Int,
    val g: Int,
    val b: Int,
    val color: Color,
    val lab: Triple<Double, Double, Double>,
    val hsv: Triple<Float, Float, Float> = ColorDifferenceMath.rgbToHsv(r, g, b),
    val cmyk: com.example.colorimeter.Quad<Int, Int, Int, Int> = ColorDifferenceMath.rgbToCmyk(r, g, b)
)

class ColorDifferenceViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("delta_e_measurements_pref", Context.MODE_PRIVATE)

    // Default reference color: Baseline Blue (#4A90E2)
    private val _referenceState = MutableStateFlow(createSlotState("#4A90E2"))
    val referenceState: StateFlow<ColorSlotState> = _referenceState.asStateFlow()

    // Default sample color: Altered Sample (#509CEB)
    private val _sampleState = MutableStateFlow(createSlotState("#509CEB"))
    val sampleState: StateFlow<ColorSlotState> = _sampleState.asStateFlow()

    private val _deltaEResult = MutableStateFlow(computeDeltaE(_referenceState.value, _sampleState.value))
    val deltaEResult: StateFlow<ColorDifferenceMath.DeltaEResult> = _deltaEResult.asStateFlow()

    private val _rgbDifference = MutableStateFlow(
        ColorDifferenceMath.calculateRgbDifference(
            Triple(_referenceState.value.r, _referenceState.value.g, _referenceState.value.b),
            Triple(_sampleState.value.r, _sampleState.value.g, _sampleState.value.b)
        )
    )
    val rgbDifference: StateFlow<ColorDifferenceMath.RgbChannelDifference> = _rgbDifference.asStateFlow()

    private val _hsvDifference = MutableStateFlow(
        ColorDifferenceMath.calculateHsvDifference(_referenceState.value.hsv, _sampleState.value.hsv)
    )
    val hsvDifference: StateFlow<ColorDifferenceMath.HsvChannelDifference> = _hsvDifference.asStateFlow()

    private val _cmykDifference = MutableStateFlow(
        ColorDifferenceMath.calculateCmykDifference(_referenceState.value.cmyk, _sampleState.value.cmyk)
    )
    val cmykDifference: StateFlow<ColorDifferenceMath.CmykChannelDifference> = _cmykDifference.asStateFlow()

    private val _savedMeasurements = MutableStateFlow<List<DeltaEMeasurement>>(loadPersistedMeasurements())
    val savedMeasurements: StateFlow<List<DeltaEMeasurement>> = _savedMeasurements.asStateFlow()

    /**
     * Converts raw RGB values into HSV (Hue 0-360°, Saturation 0-100%, Value 0-100%).
     */
    fun rgbToHsv(r: Int, g: Int, b: Int): Triple<Float, Float, Float> =
        ColorDifferenceMath.rgbToHsv(r, g, b)

    /**
     * Converts raw RGB values into CMYK percentages (Cyan, Magenta, Yellow, Key/Black 0-100%).
     */
    fun rgbToCmyk(r: Int, g: Int, b: Int): com.example.colorimeter.Quad<Int, Int, Int, Int> =
        ColorDifferenceMath.rgbToCmyk(r, g, b)

    /**
     * Calculates the shortest angular distance on the 360-degree color wheel for Hue difference.
     */
    fun calculateShortestHueDiff(refHue: Float, testHue: Float): Float =
        ColorDifferenceMath.calculateShortestHueDiff(refHue, testHue)

    /**
     * Computes RGB channel difference (Test - Reference).
     */
    fun calculateRgbDifference(
        refRgb: Triple<Int, Int, Int>,
        testRgb: Triple<Int, Int, Int>
    ): ColorDifferenceMath.RgbChannelDifference =
        ColorDifferenceMath.calculateRgbDifference(refRgb, testRgb)

    /**
     * Computes HSV channel difference (Test - Reference).
     */
    fun calculateHsvDifference(
        refHsv: Triple<Float, Float, Float>,
        testHsv: Triple<Float, Float, Float>
    ): ColorDifferenceMath.HsvChannelDifference =
        ColorDifferenceMath.calculateHsvDifference(refHsv, testHsv)

    /**
     * Computes CMYK channel difference (Test - Reference).
     */
    fun calculateCmykDifference(
        refCmyk: com.example.colorimeter.Quad<Int, Int, Int, Int>,
        testCmyk: com.example.colorimeter.Quad<Int, Int, Int, Int>
    ): ColorDifferenceMath.CmykChannelDifference =
        ColorDifferenceMath.calculateCmykDifference(refCmyk, testCmyk)

    fun updateReferenceHex(newHex: String) {
        val parsed = ColorDifferenceMath.hexToRgb(newHex) ?: return
        val newState = ColorSlotState(
            hex = ColorDifferenceMath.rgbToHex(parsed.first, parsed.second, parsed.third),
            r = parsed.first,
            g = parsed.second,
            b = parsed.third,
            color = Color(parsed.first, parsed.second, parsed.third),
            lab = ColorDifferenceMath.rgbToLab(parsed.first, parsed.second, parsed.third),
            hsv = ColorDifferenceMath.rgbToHsv(parsed.first, parsed.second, parsed.third),
            cmyk = ColorDifferenceMath.rgbToCmyk(parsed.first, parsed.second, parsed.third)
        )
        _referenceState.value = newState
        recalculate()
    }

    fun updateReferenceRgb(r: Int, g: Int, b: Int) {
        val cr = r.coerceIn(0, 255)
        val cg = g.coerceIn(0, 255)
        val cb = b.coerceIn(0, 255)
        _referenceState.value = ColorSlotState(
            hex = ColorDifferenceMath.rgbToHex(cr, cg, cb),
            r = cr,
            g = cg,
            b = cb,
            color = Color(cr, cg, cb),
            lab = ColorDifferenceMath.rgbToLab(cr, cg, cb),
            hsv = ColorDifferenceMath.rgbToHsv(cr, cg, cb),
            cmyk = ColorDifferenceMath.rgbToCmyk(cr, cg, cb)
        )
        recalculate()
    }

    fun updateSampleHex(newHex: String) {
        val parsed = ColorDifferenceMath.hexToRgb(newHex) ?: return
        val newState = ColorSlotState(
            hex = ColorDifferenceMath.rgbToHex(parsed.first, parsed.second, parsed.third),
            r = parsed.first,
            g = parsed.second,
            b = parsed.third,
            color = Color(parsed.first, parsed.second, parsed.third),
            lab = ColorDifferenceMath.rgbToLab(parsed.first, parsed.second, parsed.third),
            hsv = ColorDifferenceMath.rgbToHsv(parsed.first, parsed.second, parsed.third),
            cmyk = ColorDifferenceMath.rgbToCmyk(parsed.first, parsed.second, parsed.third)
        )
        _sampleState.value = newState
        recalculate()
    }

    fun updateSampleRgb(r: Int, g: Int, b: Int) {
        val cr = r.coerceIn(0, 255)
        val cg = g.coerceIn(0, 255)
        val cb = b.coerceIn(0, 255)
        _sampleState.value = ColorSlotState(
            hex = ColorDifferenceMath.rgbToHex(cr, cg, cb),
            r = cr,
            g = cg,
            b = cb,
            color = Color(cr, cg, cb),
            lab = ColorDifferenceMath.rgbToLab(cr, cg, cb),
            hsv = ColorDifferenceMath.rgbToHsv(cr, cg, cb),
            cmyk = ColorDifferenceMath.rgbToCmyk(cr, cg, cb)
        )
        recalculate()
    }

    fun swapColors() {
        val temp = _referenceState.value
        _referenceState.value = _sampleState.value
        _sampleState.value = temp
        recalculate()
    }

    fun applyPreset(refHex: String, sampleHex: String) {
        updateReferenceHex(refHex)
        updateSampleHex(sampleHex)
    }

    fun saveCurrentReading(title: String = "Untitled Sample") {
        val ref = _referenceState.value
        val sample = _sampleState.value
        val result = _deltaEResult.value
        val measurement = DeltaEMeasurement(
            id = System.currentTimeMillis(),
            title = title.trim().ifBlank { "Sample ${_savedMeasurements.value.size + 1}" },
            referenceColorHex = ref.hex,
            sampleColorHex = sample.hex,
            deltaEValue = result.deltaE,
            timestamp = System.currentTimeMillis()
        )
        _savedMeasurements.update { listOf(measurement) + it }
        persistMeasurements(_savedMeasurements.value)
    }

    fun deleteMeasurement(id: Long) {
        _savedMeasurements.update { list -> list.filterNot { it.id == id } }
        persistMeasurements(_savedMeasurements.value)
    }

    fun updateMeasurementTitle(id: Long, newTitle: String) {
        val trimmed = newTitle.trim().ifBlank { "Untitled Sample" }
        _savedMeasurements.update { list ->
            list.map { if (it.id == id) it.copy(title = trimmed) else it }
        }
        persistMeasurements(_savedMeasurements.value)
    }

    fun loadMeasurementIntoCalculator(measurement: DeltaEMeasurement) {
        updateReferenceHex(measurement.referenceColorHex)
        updateSampleHex(measurement.sampleColorHex)
    }

    private fun recalculate() {
        val ref = _referenceState.value
        val sample = _sampleState.value
        _deltaEResult.value = computeDeltaE(ref, sample)
        _rgbDifference.value = ColorDifferenceMath.calculateRgbDifference(
            Triple(ref.r, ref.g, ref.b),
            Triple(sample.r, sample.g, sample.b)
        )
        _hsvDifference.value = ColorDifferenceMath.calculateHsvDifference(ref.hsv, sample.hsv)
        _cmykDifference.value = ColorDifferenceMath.calculateCmykDifference(ref.cmyk, sample.cmyk)
    }

    private fun computeDeltaE(ref: ColorSlotState, sample: ColorSlotState): ColorDifferenceMath.DeltaEResult {
        return ColorDifferenceMath.calculateDeltaE76(ref.lab, sample.lab)
    }

    private fun createSlotState(hex: String): ColorSlotState {
        val (r, g, b) = ColorDifferenceMath.hexToRgb(hex) ?: Triple(128, 128, 128)
        return ColorSlotState(
            hex = ColorDifferenceMath.rgbToHex(r, g, b),
            r = r,
            g = g,
            b = b,
            color = Color(r, g, b),
            lab = ColorDifferenceMath.rgbToLab(r, g, b),
            hsv = ColorDifferenceMath.rgbToHsv(r, g, b),
            cmyk = ColorDifferenceMath.rgbToCmyk(r, g, b)
        )
    }

    private fun loadPersistedMeasurements(): List<DeltaEMeasurement> {
        val json = prefs.getString("saved_measurements_json", null) ?: return emptyList()
        return try {
            val array = JSONArray(json)
            val list = mutableListOf<DeltaEMeasurement>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    DeltaEMeasurement(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        referenceColorHex = obj.getString("referenceColorHex"),
                        sampleColorHex = obj.getString("sampleColorHex"),
                        deltaEValue = obj.getDouble("deltaEValue"),
                        timestamp = obj.getLong("timestamp")
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun persistMeasurements(list: List<DeltaEMeasurement>) {
        try {
            val array = JSONArray()
            for (m in list) {
                val obj = JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("referenceColorHex", m.referenceColorHex)
                    put("sampleColorHex", m.sampleColorHex)
                    put("deltaEValue", m.deltaEValue)
                    put("timestamp", m.timestamp)
                }
                array.put(obj)
            }
            prefs.edit().putString("saved_measurements_json", array.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
