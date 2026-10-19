package com.example.ui.calculators.calibration

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow

class CalibrationViewModel @JvmOverloads constructor(
    application: Application = Application(),
    private val savedStateHandle: SavedStateHandle? = null
) : AndroidViewModel(application) {

    private val appContext: Context? = application.applicationContext
    private val prefs: SharedPreferences? by lazy {
        appContext?.getSharedPreferences("calibration_sessions_prefs", Context.MODE_PRIVATE)
    }
    private val gson = Gson()

    private val _standardPoints = MutableStateFlow<List<DataPoint>>(emptyList())
    val standardPoints: StateFlow<List<DataPoint>> = _standardPoints.asStateFlow()

    private val _unknownSamples = MutableStateFlow<List<UnknownSample>>(emptyList())
    val unknownSamples: StateFlow<List<UnknownSample>> = _unknownSamples.asStateFlow()

    private val _regressionResult = MutableStateFlow<RegressionResult?>(null)
    val regressionResult: StateFlow<RegressionResult?> = _regressionResult.asStateFlow()

    // Non-linear fit type (Linear, Quadratic, Exponential)
    private val _fitType = MutableStateFlow(FitType.LINEAR)
    val fitType: StateFlow<FitType> = _fitType.asStateFlow()

    // Axis transformations (Log10 scale)
    private val _transformX = MutableStateFlow(false)
    val transformX: StateFlow<Boolean> = _transformX.asStateFlow()

    private val _transformY = MutableStateFlow(false)
    val transformY: StateFlow<Boolean> = _transformY.asStateFlow()

    // Saved Sessions for Local Persistence
    private val _savedSessions = MutableStateFlow<List<CalibrationSession>>(emptyList())
    val savedSessions: StateFlow<List<CalibrationSession>> = _savedSessions.asStateFlow()

    private val _inputPointX = MutableStateFlow("")
    val inputPointX: StateFlow<String> = _inputPointX.asStateFlow()

    private val _inputPointY = MutableStateFlow("")
    val inputPointY: StateFlow<String> = _inputPointY.asStateFlow()

    private val _inputUnknownY = MutableStateFlow("")
    val inputUnknownY: StateFlow<String> = _inputUnknownY.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _sessionNotice = MutableStateFlow<String?>(null)
    val sessionNotice: StateFlow<String?> = _sessionNotice.asStateFlow()

    init {
        loadSavedSessionsFromDisk()

        // Read passed ID from navigation arguments via SavedStateHandle
        val navSessionId: String? = savedStateHandle?.get<String>("sessionId")
        if (navSessionId == null || navSessionId == "new" || navSessionId.isBlank()) {
            clearAll()
        } else {
            val session = _savedSessions.value.find { it.id == navSessionId }
            if (session != null) {
                loadSession(session)
            } else {
                clearAll()
                _errorMessage.value = "Calibration session not found."
            }
        }
    }

    /**
     * Clears all points, unknowns, fit settings, and inputs to provide a fresh, blank calculator.
     */
    fun clearAll() {
        _standardPoints.value = emptyList()
        _unknownSamples.value = emptyList()
        _fitType.value = FitType.LINEAR
        _transformX.value = false
        _transformY.value = false
        _inputPointX.value = ""
        _inputPointY.value = ""
        _inputUnknownY.value = ""
        _errorMessage.value = null
        _regressionResult.value = null
        _sessionNotice.value = null
    }

    fun refreshSavedSessions() {
        loadSavedSessionsFromDisk()
    }

    fun getSessionById(sessionId: String): CalibrationSession? {
        return _savedSessions.value.find { it.id == sessionId }
    }

    // =========================================================================
    // Configuration & Toggles
    // =========================================================================

    fun setFitType(type: FitType) {
        if (_fitType.value != type) {
            _fitType.value = type
            recalculate()
        }
    }

    fun setTransformX(enabled: Boolean) {
        if (_transformX.value != enabled) {
            _transformX.value = enabled
            recalculate()
        }
    }

    fun setTransformY(enabled: Boolean) {
        if (_transformY.value != enabled) {
            _transformY.value = enabled
            recalculate()
        }
    }

    fun clearSessionNotice() {
        _sessionNotice.value = null
    }

    // =========================================================================
    // Standard Points Input Management
    // =========================================================================

    fun setInputPointX(value: String) {
        if (value.isEmpty() || value.matches(Regex("^-?\\d*\\.?\\d*$"))) {
            _inputPointX.value = value
            _errorMessage.value = null
        }
    }

    fun setInputPointY(value: String) {
        if (value.isEmpty() || value.matches(Regex("^-?\\d*\\.?\\d*$"))) {
            _inputPointY.value = value
            _errorMessage.value = null
        }
    }

    fun setInputUnknownY(value: String) {
        if (value.isEmpty() || value.matches(Regex("^-?\\d*\\.?\\d*$"))) {
            _inputUnknownY.value = value
            _errorMessage.value = null
        }
    }

    fun addPointFromInput() {
        val xVal = _inputPointX.value.toDoubleOrNull()
        val yVal = _inputPointY.value.toDoubleOrNull()

        if (xVal == null || yVal == null) {
            _errorMessage.value = "Please enter valid numbers for both X and Y."
            return
        }

        addStandardPoint(xVal, yVal)
        _inputPointX.value = ""
        _inputPointY.value = ""
        _errorMessage.value = null
    }

    fun addStandardPoint(x: Double, y: Double) {
        val updated = _standardPoints.value + DataPoint(x = x, y = y)
        // Sort points by concentration (X) for cleaner table & graph traversal
        _standardPoints.value = updated.sortedBy { it.x }
        recalculate()
    }

    fun removeStandardPoint(id: String) {
        _standardPoints.value = _standardPoints.value.filter { it.id != id }
        recalculate()
    }

    fun clearStandardPoints() {
        _standardPoints.value = emptyList()
        recalculate()
    }

    fun resetToNewCalibration() {
        clearAll()
        _sessionNotice.value = "Started fresh calibration curve."
    }

    // =========================================================================
    // Unknown Samples
    // =========================================================================

    fun addUnknownSampleFromInput() {
        val yVal = _inputUnknownY.value.toDoubleOrNull()
        if (yVal == null) {
            _errorMessage.value = "Please enter a valid response (Y) value."
            return
        }

        addUnknownSample(yVal)
        _inputUnknownY.value = ""
        _errorMessage.value = null
    }

    fun addUnknownSample(responseY: Double) {
        val regression = _regressionResult.value
        val calculatedX = calculateConcentrationFromResponse(responseY, regression)

        _unknownSamples.value = _unknownSamples.value + UnknownSample(
            responseY = responseY,
            calculatedX = calculatedX
        )
    }

    fun removeUnknownSample(id: String) {
        _unknownSamples.value = _unknownSamples.value.filter { it.id != id }
    }

    fun clearUnknownSamples() {
        _unknownSamples.value = emptyList()
    }

    fun loadExampleData() {
        // Standard protein assay calibration curve (e.g. BSA at 595 nm)
        val examplePoints = listOf(
            DataPoint(x = 10.0, y = 0.125),
            DataPoint(x = 20.0, y = 0.235),
            DataPoint(x = 40.0, y = 0.420),
            DataPoint(x = 60.0, y = 0.615),
            DataPoint(x = 80.0, y = 0.810),
            DataPoint(x = 100.0, y = 0.995)
        )
        _standardPoints.value = examplePoints.sortedBy { it.x }

        // Example unknowns
        _unknownSamples.value = listOf(
            UnknownSample(responseY = 0.315),
            UnknownSample(responseY = 0.710)
        )

        _fitType.value = FitType.LINEAR
        _transformX.value = false
        _transformY.value = false
        _errorMessage.value = null

        recalculate()
    }

    // =========================================================================
    // Regression Calculation Logic (Linear, Quadratic 2nd Order, Exponential)
    // =========================================================================

    private fun recalculate() {
        val rawPoints = _standardPoints.value
        val fit = _fitType.value
        val logX = _transformX.value
        val logY = _transformY.value

        val minPointsNeeded = if (fit == FitType.QUADRATIC) 3 else 2
        if (rawPoints.size < minPointsNeeded) {
            _regressionResult.value = null
            updateUnknownsWithRegression(null)
            return
        }

        // Apply Log10 Transformations if active
        var hasLogIssue = false
        val transformedPoints = mutableListOf<DataPoint>()

        for (p in rawPoints) {
            val tx = if (logX) {
                if (p.x <= 0.0) {
                    hasLogIssue = true
                    null
                } else log10(p.x)
            } else p.x

            val ty = if (logY) {
                if (p.y <= 0.0) {
                    hasLogIssue = true
                    null
                } else log10(p.y)
            } else p.y

            if (tx != null && ty != null) {
                transformedPoints.add(DataPoint(id = p.id, x = tx, y = ty))
            }
        }

        if (hasLogIssue) {
            _errorMessage.value = "Log10 requires values > 0. Non-positive points were excluded from curve fit."
        } else {
            _errorMessage.value = null
        }

        if (transformedPoints.size < minPointsNeeded) {
            _regressionResult.value = null
            updateUnknownsWithRegression(null)
            return
        }

        val result = when (fit) {
            FitType.LINEAR -> calculateLinearFit(transformedPoints, logX, logY)
            FitType.QUADRATIC -> calculateQuadraticFit(transformedPoints, logX, logY)
            FitType.EXPONENTIAL -> calculateExponentialFit(transformedPoints, logX, logY)
        }

        _regressionResult.value = result
        updateUnknownsWithRegression(result)
    }

    private fun calculateLinearFit(points: List<DataPoint>, logX: Boolean, logY: Boolean): RegressionResult? {
        val n = points.size.toDouble()
        val meanX = points.map { it.x }.average()
        val meanY = points.map { it.y }.average()

        var ssXX = 0.0
        var ssYY = 0.0
        var ssXY = 0.0

        for (p in points) {
            val dx = p.x - meanX
            val dy = p.y - meanY
            ssXX += dx * dx
            ssYY += dy * dy
            ssXY += dx * dy
        }

        if (ssXX == 0.0) return null

        val slope = ssXY / ssXX
        val intercept = meanY - (slope * meanX)

        val rSquared = if (ssXX > 0.0 && ssYY > 0.0) {
            val r = (ssXY * ssXY) / (ssXX * ssYY)
            r.coerceIn(0.0, 1.0)
        } else if (ssYY == 0.0) 1.0 else 0.0

        val slopeStr = formatNumber(slope, 4)
        val sign = if (intercept >= 0) "+" else "-"
        val absIntercept = formatNumber(abs(intercept), 4)

        val yVar = if (logY) "log(y)" else "y"
        val xVar = if (logX) "log(x)" else "x"
        val eqString = "$yVar = ${slopeStr}$xVar $sign $absIntercept"

        return RegressionResult(
            fitType = FitType.LINEAR,
            slope = slope,
            intercept = intercept,
            quadraticA = 0.0,
            rSquared = rSquared,
            count = points.size,
            equationString = eqString,
            transformX = logX,
            transformY = logY
        )
    }

    private fun calculateQuadraticFit(points: List<DataPoint>, logX: Boolean, logY: Boolean): RegressionResult? {
        val n = points.size.toDouble()
        var sumX = 0.0
        var sumX2 = 0.0
        var sumX3 = 0.0
        var sumX4 = 0.0
        var sumY = 0.0
        var sumXY = 0.0
        var sumX2Y = 0.0

        for (p in points) {
            val x = p.x
            val y = p.y
            val x2 = x * x
            sumX += x
            sumX2 += x2
            sumX3 += x2 * x
            sumX4 += x2 * x2
            sumY += y
            sumXY += x * y
            sumX2Y += x2 * y
        }

        // 3x3 Normal Equation Matrix:
        // [ sumX4  sumX3  sumX2 ] [ a ]   [ sumX2Y ]
        // [ sumX3  sumX2  sumX  ] [ b ] = [ sumXY  ]
        // [ sumX2  sumX   n     ] [ c ]   [ sumY   ]
        fun det3(
            a11: Double, a12: Double, a13: Double,
            a21: Double, a22: Double, a23: Double,
            a31: Double, a32: Double, a33: Double
        ): Double {
            return a11 * (a22 * a33 - a23 * a32) -
                    a12 * (a21 * a33 - a23 * a31) +
                    a13 * (a21 * a32 - a22 * a31)
        }

        val d = det3(sumX4, sumX3, sumX2, sumX3, sumX2, sumX, sumX2, sumX, n)
        if (abs(d) < 1e-13) {
            // Fallback to linear if determinant is zero
            return calculateLinearFit(points, logX, logY)
        }

        val da = det3(sumX2Y, sumX3, sumX2, sumXY, sumX2, sumX, sumY, sumX, n)
        val db = det3(sumX4, sumX2Y, sumX2, sumX3, sumXY, sumX, sumX2, sumY, n)
        val dc = det3(sumX4, sumX3, sumX2Y, sumX3, sumX2, sumXY, sumX2, sumX, sumY)

        val a = da / d
        val b = db / d
        val c = dc / d

        val meanY = points.map { it.y }.average()
        var ssTot = 0.0
        var ssRes = 0.0

        for (p in points) {
            val yPred = a * p.x * p.x + b * p.x + c
            ssTot += (p.y - meanY) * (p.y - meanY)
            ssRes += (p.y - yPred) * (p.y - yPred)
        }

        val rSquared = if (ssTot > 0.0) {
            (1.0 - (ssRes / ssTot)).coerceIn(0.0, 1.0)
        } else 1.0

        val yVar = if (logY) "log(y)" else "y"
        val xVar = if (logX) "log(x)" else "x"
        val aStr = formatNumber(a, 4)
        val bSign = if (b >= 0) "+" else "-"
        val bStr = formatNumber(abs(b), 4)
        val cSign = if (c >= 0) "+" else "-"
        val cStr = formatNumber(abs(c), 4)
        val eqString = "$yVar = ${aStr}${xVar}² $bSign ${bStr}${xVar} $cSign $cStr"

        return RegressionResult(
            fitType = FitType.QUADRATIC,
            slope = b,
            intercept = c,
            quadraticA = a,
            rSquared = rSquared,
            count = points.size,
            equationString = eqString,
            transformX = logX,
            transformY = logY
        )
    }

    private fun calculateExponentialFit(points: List<DataPoint>, logX: Boolean, logY: Boolean): RegressionResult? {
        // Fit y = a * exp(b * x) -> ln(y) = ln(a) + b * x
        val validPoints = points.filter { it.y > 0.0 }
        if (validPoints.size < 2) {
            _errorMessage.value = "Exponential fit requires response Y > 0."
            return null
        }

        val n = validPoints.size.toDouble()
        val meanX = validPoints.map { it.x }.average()
        val meanLnY = validPoints.map { ln(it.y) }.average()

        var ssXX = 0.0
        var ssXY = 0.0

        for (p in validPoints) {
            val dx = p.x - meanX
            val dLnY = ln(p.y) - meanLnY
            ssXX += dx * dx
            ssXY += dx * dLnY
        }

        if (ssXX == 0.0) return null

        val b = ssXY / ssXX
        val lnA = meanLnY - (b * meanX)
        val a = kotlin.math.exp(lnA)

        val meanY = validPoints.map { it.y }.average()
        var ssTot = 0.0
        var ssRes = 0.0

        for (p in validPoints) {
            val yPred = a * kotlin.math.exp(b * p.x)
            ssTot += (p.y - meanY) * (p.y - meanY)
            ssRes += (p.y - yPred) * (p.y - yPred)
        }

        val rSquared = if (ssTot > 0.0) {
            (1.0 - (ssRes / ssTot)).coerceIn(0.0, 1.0)
        } else 1.0

        val yVar = if (logY) "log(y)" else "y"
        val xVar = if (logX) "log(x)" else "x"
        val aStr = formatNumber(a, 4)
        val bStr = formatNumber(b, 4)
        val eqString = "$yVar = $aStr · e^(${bStr}$xVar)"

        return RegressionResult(
            fitType = FitType.EXPONENTIAL,
            slope = b,
            intercept = a,
            quadraticA = 0.0,
            rSquared = rSquared,
            count = validPoints.size,
            equationString = eqString,
            transformX = logX,
            transformY = logY
        )
    }

    private fun calculateConcentrationFromResponse(responseY: Double, regression: RegressionResult?): Double? {
        if (regression == null) return null

        // If response is log10-transformed
        val inputY = if (regression.transformY) {
            if (responseY <= 0.0) return null
            log10(responseY)
        } else responseY

        val points = _standardPoints.value
        val minX = if (regression.transformX) {
            points.filter { it.x > 0 }.minOfOrNull { log10(it.x) } ?: 0.0
        } else {
            points.minOfOrNull { it.x } ?: 0.0
        }
        val maxX = if (regression.transformX) {
            points.filter { it.x > 0 }.maxOfOrNull { log10(it.x) } ?: 10.0
        } else {
            points.maxOfOrNull { it.x } ?: 100.0
        }

        val solvedTransformedX = regression.solveX(inputY, minX, maxX) ?: return null

        // If concentration X was log10-transformed, invert using 10^X
        return if (regression.transformX) {
            10.0.pow(solvedTransformedX)
        } else {
            solvedTransformedX
        }
    }

    private fun updateUnknownsWithRegression(regression: RegressionResult?) {
        val currentUnknowns = _unknownSamples.value
        _unknownSamples.value = currentUnknowns.map { unknown ->
            val calcX = calculateConcentrationFromResponse(unknown.responseY, regression)
            unknown.copy(calculatedX = calcX)
        }
    }

    // =========================================================================
    // Session Save & Load (Local Persistence)
    // =========================================================================

    private fun loadSavedSessionsFromDisk() {
        val json = prefs?.getString("saved_curve_sessions", null) ?: return
        runCatching {
            val listType = object : TypeToken<List<CalibrationSession>>() {}.type
            val list: List<CalibrationSession>? = gson.fromJson(json, listType)
            if (list != null) {
                _savedSessions.value = list
            }
        }.onFailure {
            it.printStackTrace()
        }
    }

    private fun persistSessionsToDisk(sessions: List<CalibrationSession>) {
        prefs?.edit()?.putString("saved_curve_sessions", gson.toJson(sessions))?.apply()
    }

    fun saveCurrentSession(name: String): Boolean {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            _errorMessage.value = "Please provide a valid session name."
            return false
        }

        val session = CalibrationSession(
            name = cleanName,
            points = _standardPoints.value,
            fitType = _fitType.value,
            transformX = _transformX.value,
            transformY = _transformY.value,
            timestamp = System.currentTimeMillis()
        )

        val updated = listOf(session) + _savedSessions.value.filter { it.name != cleanName }
        _savedSessions.value = updated
        persistSessionsToDisk(updated)
        _sessionNotice.value = "Saved curve \"$cleanName\" successfully!"
        return true
    }

    fun loadSession(session: CalibrationSession) {
        _standardPoints.value = session.points.sortedBy { it.x }
        _fitType.value = session.fitType
        _transformX.value = session.transformX
        _transformY.value = session.transformY
        _errorMessage.value = null
        recalculate()
        _sessionNotice.value = "Loaded curve \"${session.name}\""
    }

    fun deleteSession(sessionId: String) {
        val updated = _savedSessions.value.filter { it.id != sessionId }
        _savedSessions.value = updated
        persistSessionsToDisk(updated)
        _sessionNotice.value = "Curve deleted."
    }

    companion object {
        fun formatNumber(value: Double, decimals: Int = 4): String {
            val absVal = abs(value)
            val symbols = DecimalFormatSymbols(Locale.US)
            return if ((absVal >= 10000.0 || (absVal < 0.001 && absVal > 0.0))) {
                DecimalFormat("0.###E0", symbols).format(value)
            } else {
                val pattern = "#,##0." + "#".repeat(decimals)
                DecimalFormat(pattern, symbols).format(value)
            }
        }
    }
}
