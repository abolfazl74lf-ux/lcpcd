package com.example.ui.calculators.sheet

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateMapOf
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
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Data structure representing a saved spreadsheet session.
 */
data class LabSheetSession(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val cellsData: Map<String, String>,
    val lastModified: Long = System.currentTimeMillis()
)

/**
 * Real-time summary statistics for currently selected cells.
 */
data class QuickStats(
    val selectedCount: Int,
    val numericCount: Int,
    val sum: Double?,
    val average: Double?,
    val min: Double?,
    val max: Double?
)

class LabCalcSheetViewModel @JvmOverloads constructor(
    application: Application = Application(),
    private val savedStateHandle: SavedStateHandle? = null
) : AndroidViewModel(application) {

    companion object {
        val COLUMNS = listOf('A', 'B', 'C', 'D', 'E', 'F')
        const val TOTAL_ROWS = 30
        val ALL_COL_NAMES = COLUMNS.map { it.toString() }

        fun formatNumber(value: Double): String {
            if (value.isNaN() || value.isInfinite()) return "#ERROR!"
            val absVal = abs(value)
            if (absVal >= 1_000_000.0 || (absVal < 0.0001 && absVal > 0.0)) {
                val symbols = DecimalFormatSymbols(Locale.US)
                return DecimalFormat("0.###E0", symbols).format(value)
            }
            if (value % 1.0 == 0.0 && absVal < 1e12) {
                return value.toLong().toString()
            }
            val symbols = DecimalFormatSymbols(Locale.US)
            val df = DecimalFormat("#,##0.####", symbols)
            return df.format(value)
        }
    }

    private val prefs: SharedPreferences? by lazy {
        try {
            getApplication<Application>().getSharedPreferences("lab_calc_sheets_prefs", Context.MODE_PRIVATE)
        } catch (_: Exception) {
            null
        }
    }
    private val gson = Gson()

    // Grid state: Key is cell ID (e.g. "A1", "C12"), Value is raw input string
    val rawCells = mutableStateMapOf<String, String>()

    // Selection State Management
    private val _selectedCells = MutableStateFlow<Set<String>>(emptySet())
    val selectedCells: StateFlow<Set<String>> = _selectedCells.asStateFlow()

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    // Saved Sessions Persistence
    private val _savedSheets = MutableStateFlow<List<LabSheetSession>>(emptyList())
    val savedSheets: StateFlow<List<LabSheetSession>> = _savedSheets.asStateFlow()

    private val _currentSheetName = MutableStateFlow<String?>("Sample Assay")
    val currentSheetName: StateFlow<String?> = _currentSheetName.asStateFlow()

    init {
        loadSavedSheetsFromDisk()

        val navSheetId: String? = savedStateHandle?.get<String>("sheetId")
        if (navSheetId == null || navSheetId == "new" || navSheetId.isBlank()) {
            clearAll()
        } else {
            val session = _savedSheets.value.find { it.id == navSheetId }
            if (session != null) {
                loadSheet(session)
            } else {
                clearAll()
            }
        }
    }

    fun refreshSavedSheets() {
        loadSavedSheetsFromDisk()
    }

    fun getSheetById(sheetId: String): LabSheetSession? {
        return _savedSheets.value.find { it.id == sheetId }
    }

    // =========================================================================
    // Cell Data Management
    // =========================================================================

    fun getRawValue(cellId: String): String {
        return rawCells[cellId] ?: ""
    }

    fun updateCell(cellId: String, value: String) {
        val normalizedId = cellId.uppercase().trim()
        if (value.isEmpty()) {
            rawCells.remove(normalizedId)
        } else {
            rawCells[normalizedId] = value
        }
    }

    fun clearAll() {
        rawCells.clear()
        _selectedCells.value = emptySet()
        _currentSheetName.value = null
    }

    fun loadSampleLabData() {
        rawCells.clear()
        _selectedCells.value = emptySet()
        _currentSheetName.value = "Sample Assay"

        // Header Row
        rawCells["A1"] = "Assay Standard"
        rawCells["B1"] = "Rep 1 (Abs)"
        rawCells["C1"] = "Rep 2 (Abs)"
        rawCells["D1"] = "Rep 3 (Abs)"
        rawCells["E1"] = "Total"
        rawCells["F1"] = "Mean"

        // Row 2: Standard 1 (10 ug/mL)
        rawCells["A2"] = "Std 1 (10 ug)"
        rawCells["B2"] = "0.125"
        rawCells["C2"] = "0.128"
        rawCells["D2"] = "0.122"
        rawCells["E2"] = "=SUM(B2:D2)"
        rawCells["F2"] = "=AVERAGE(B2:D2)"

        // Row 3: Standard 2 (20 ug/mL)
        rawCells["A3"] = "Std 2 (20 ug)"
        rawCells["B3"] = "0.245"
        rawCells["C3"] = "0.241"
        rawCells["D3"] = "0.249"
        rawCells["E3"] = "=SUM(B3:D3)"
        rawCells["F3"] = "=AVERAGE(B3:D3)"

        // Row 4: Standard 3 (40 ug/mL)
        rawCells["A4"] = "Std 3 (40 ug)"
        rawCells["B4"] = "0.485"
        rawCells["C4"] = "0.492"
        rawCells["D4"] = "0.488"
        rawCells["E4"] = "=SUM(B4:D4)"
        rawCells["F4"] = "=AVERAGE(B4:D4)"

        // Row 5: Standard 4 (80 ug/mL)
        rawCells["A5"] = "Std 4 (80 ug)"
        rawCells["B5"] = "0.950"
        rawCells["C5"] = "0.945"
        rawCells["D5"] = "0.955"
        rawCells["E5"] = "=SUM(B5:D5)"
        rawCells["F5"] = "=AVERAGE(B5:D5)"

        // Row 6: Summary Row
        rawCells["A6"] = "Overall Mean"
        rawCells["B6"] = "=AVERAGE(B2:B5)"
        rawCells["C6"] = "=AVERAGE(C2:C5)"
        rawCells["D6"] = "=AVERAGE(D2:D5)"
        rawCells["E6"] = "=SUM(E2:E5)"
        rawCells["F6"] = "=AVERAGE(F2:F5)"
    }

    // =========================================================================
    // Advanced Selection Mechanics
    // =========================================================================

    fun toggleSelectionMode() {
        _isSelectionMode.value = !_isSelectionMode.value
    }

    fun setSelectionMode(enabled: Boolean) {
        _isSelectionMode.value = enabled
    }

    fun toggleCellSelection(cellId: String) {
        val normalized = cellId.uppercase().trim()
        val current = _selectedCells.value
        _selectedCells.value = if (current.contains(normalized)) {
            current - normalized
        } else {
            current + normalized
        }
    }

    fun selectSingleCell(cellId: String) {
        _selectedCells.value = setOf(cellId.uppercase().trim())
    }

    fun selectRange(startCellId: String, endCellId: String) {
        val range = resolveRange(startCellId, endCellId)
        if (range != null) {
            _selectedCells.value = range.toSet()
        }
    }

    fun clearSelection() {
        _selectedCells.value = emptySet()
    }

    /**
     * Computes real-time quick summary statistics (Count, Sum, Avg, Min, Max)
     * for all currently selected cells.
     */
    fun calculateQuickStats(): QuickStats? {
        val selected = _selectedCells.value
        if (selected.isEmpty()) return null

        val numericValues = selected.mapNotNull { cellId ->
            val eval = getEvaluatedValue(cellId)
            eval.toDoubleOrNull()
        }

        return QuickStats(
            selectedCount = selected.size,
            numericCount = numericValues.size,
            sum = if (numericValues.isNotEmpty()) numericValues.sum() else null,
            average = if (numericValues.isNotEmpty()) numericValues.average() else null,
            min = numericValues.minOrNull(),
            max = numericValues.maxOrNull()
        )
    }

    // =========================================================================
    // Formula Parser & Evaluator
    // =========================================================================

    /**
     * Returns the evaluated display string for a cell.
     * If raw input starts with '=', it evaluates the formula; otherwise returns raw input.
     */
    fun getEvaluatedValue(cellId: String): String {
        return evaluateCell(cellId.uppercase().trim(), emptySet())
    }

    private fun evaluateCell(cellId: String, visited: Set<String>): String {
        val raw = rawCells[cellId] ?: return ""
        if (!raw.startsWith("=")) {
            return raw
        }

        // Circular reference detection
        if (visited.contains(cellId)) {
            return "#CIRCULAR!"
        }

        val formulaBody = raw.substring(1).trim()
        if (formulaBody.isEmpty()) {
            return ""
        }

        return try {
            evaluateFormula(formulaBody, visited + cellId)
        } catch (e: ArithmeticException) {
            "#DIV/0!"
        } catch (e: Exception) {
            "#ERROR!"
        }
    }

    private fun evaluateFormula(formula: String, visited: Set<String>): String {
        var expr = formula

        // 1. Process Range Functions: SUM(range) and AVERAGE(range)
        // Matches e.g. SUM(A1:A5) or AVERAGE(B2:D4)
        val funcRegex = Regex("(?i)\\b(SUM|AVERAGE|AVG)\\s*\\(\\s*([A-Za-z]+[0-9]+)\\s*:\\s*([A-Za-z]+[0-9]+)\\s*\\)")
        expr = funcRegex.replace(expr) { match ->
            val funcName = match.groupValues[1].uppercase(Locale.US)
            val startCell = match.groupValues[2].uppercase(Locale.US)
            val endCell = match.groupValues[3].uppercase(Locale.US)

            val cellList = resolveRange(startCell, endCell) ?: return@replace "#ERROR!"

            val numericValues = mutableListOf<Double>()
            for (c in cellList) {
                val eval = evaluateCell(c, visited)
                if (eval.startsWith("#")) {
                    return@replace eval // Propagate error
                }
                val num = eval.toDoubleOrNull()
                if (num != null) {
                    numericValues.add(num)
                }
            }

            when (funcName) {
                "SUM" -> {
                    val sum = numericValues.sum()
                    sum.toString()
                }
                "AVERAGE", "AVG" -> {
                    if (numericValues.isEmpty()) {
                        "#DIV/0!"
                    } else {
                        numericValues.average().toString()
                    }
                }
                else -> "#ERROR!"
            }
        }

        if (expr.startsWith("#")) {
            return expr
        }

        // 2. Process Cell References (e.g. A1, B2, C15)
        val cellRefRegex = Regex("(?i)\\b([A-Fa-f][1-9]|[A-Fa-f][1-2][0-9]|[A-Fa-f]30)\\b")
        expr = cellRefRegex.replace(expr) { match ->
            val refId = match.groupValues[1].uppercase(Locale.US)
            val eval = evaluateCell(refId, visited)
            if (eval.startsWith("#")) {
                return@replace eval
            }
            if (eval.isEmpty()) {
                "0"
            } else {
                val num = eval.toDoubleOrNull()
                num?.toString() ?: return@replace "#VALUE!"
            }
        }

        if (expr.startsWith("#")) {
            return expr
        }

        // 3. Evaluate the remaining pure arithmetic expression (+, -, *, /, parentheses)
        val result = ExpressionParser(expr).parse()
        return formatNumber(result)
    }

    /**
     * Resolves a range like "A1" to "C3" into all cells inside the rectangle:
     * [A1, A2, A3, B1, B2, B3, C1, C2, C3].
     */
    fun resolveRange(start: String, end: String): List<String>? {
        val startPair = parseCellCoordinate(start) ?: return null
        val endPair = parseCellCoordinate(end) ?: return null

        val colStart = min(startPair.first.code, endPair.first.code).toChar()
        val colEnd = max(startPair.first.code, endPair.first.code).toChar()

        val rowStart = min(startPair.second, endPair.second)
        val rowEnd = max(startPair.second, endPair.second)

        val result = mutableListOf<String>()
        for (c in colStart..colEnd) {
            for (r in rowStart..rowEnd) {
                result.add("$c$r")
            }
        }
        return result
    }

    private fun parseCellCoordinate(str: String): Pair<Char, Int>? {
        val match = Regex("^([A-Za-z])([0-9]{1,2})$").matchEntire(str.trim()) ?: return null
        val col = match.groupValues[1].uppercase(Locale.US)[0]
        val row = match.groupValues[2].toIntOrNull() ?: return null
        if (col !in 'A'..'F' || row !in 1..30) return null
        return Pair(col, row)
    }

    // =========================================================================
    // Persistence: Save, Load, and Manage Sheets
    // =========================================================================

    private fun loadSavedSheetsFromDisk() {
        val json = prefs?.getString("saved_lab_sheets_list", null) ?: return
        runCatching {
            val type = object : TypeToken<List<LabSheetSession>>() {}.type
            val list: List<LabSheetSession>? = gson.fromJson(json, type)
            if (list != null) {
                _savedSheets.value = list
            }
        }.onFailure {
            it.printStackTrace()
        }
    }

    private fun persistSheetsToDisk(sheets: List<LabSheetSession>) {
        prefs?.edit()?.putString("saved_lab_sheets_list", gson.toJson(sheets))?.apply()
    }

    fun saveCurrentSheet(name: String): Boolean {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return false

        val currentData = rawCells.toMap()
        val navSheetId: String? = savedStateHandle?.get<String>("sheetId")
        val existingSession = _savedSheets.value.find { it.id == navSheetId || it.name == cleanName }
        val idToUse = if (navSheetId != null && navSheetId != "new") navSheetId else (existingSession?.id ?: UUID.randomUUID().toString())

        val session = LabSheetSession(
            id = idToUse,
            name = cleanName,
            cellsData = currentData,
            lastModified = System.currentTimeMillis()
        )

        val updated = listOf(session) + _savedSheets.value.filter { it.id != idToUse && it.name != cleanName }
        _savedSheets.value = updated
        persistSheetsToDisk(updated)
        _currentSheetName.value = cleanName
        return true
    }

    fun loadSheet(session: LabSheetSession) {
        rawCells.clear()
        rawCells.putAll(session.cellsData)
        _selectedCells.value = emptySet()
        _currentSheetName.value = session.name
    }

    fun deleteSheet(sessionId: String) {
        val updated = _savedSheets.value.filter { it.id != sessionId }
        _savedSheets.value = updated
        persistSheetsToDisk(updated)
    }

    // =========================================================================
    // CSV Export Integration
    // =========================================================================

    /**
     * Constructs a standard comma-separated CSV string representing all evaluated
     * grid values for Rows 1..30 and Cols A..F.
     */
    fun exportToCsvString(): String {
        val builder = StringBuilder()
        // Top header row with column labels
        builder.append(COLUMNS.joinToString(",")).append("\n")

        for (row in 1..TOTAL_ROWS) {
            val rowValues = COLUMNS.map { col ->
                val cellId = "$col$row"
                escapeCsv(getEvaluatedValue(cellId))
            }
            builder.append(rowValues.joinToString(",")).append("\n")
        }
        return builder.toString()
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    // =========================================================================
    // Arithmetic Expression Recursive-Descent Parser
    // =========================================================================

    private class ExpressionParser(private val text: String) {
        private var pos = 0

        fun parse(): Double {
            pos = 0
            val result = parseExpression()
            skipWhitespace()
            if (pos < text.length) {
                throw IllegalArgumentException("Unexpected symbol: ${text[pos]}")
            }
            return result
        }

        private fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                skipWhitespace()
                if (pos >= text.length) break
                when (text[pos]) {
                    '+' -> {
                        pos++
                        value += parseTerm()
                    }
                    '-' -> {
                        pos++
                        value -= parseTerm()
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                skipWhitespace()
                if (pos >= text.length) break
                when (text[pos]) {
                    '*' -> {
                        pos++
                        value *= parseFactor()
                    }
                    '/' -> {
                        pos++
                        val divisor = parseFactor()
                        if (abs(divisor) < 1e-15) {
                            throw ArithmeticException("Division by zero")
                        }
                        value /= divisor
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parseFactor(): Double {
            skipWhitespace()
            if (pos >= text.length) {
                throw IllegalArgumentException("Unexpected end of expression")
            }

            // Unary + or -
            if (text[pos] == '+') {
                pos++
                return parseFactor()
            }
            if (text[pos] == '-') {
                pos++
                return -parseFactor()
            }

            // Parentheses
            if (text[pos] == '(') {
                pos++
                val value = parseExpression()
                skipWhitespace()
                if (pos >= text.length || text[pos] != ')') {
                    throw IllegalArgumentException("Missing closing parenthesis")
                }
                pos++
                return value
            }

            // Number (Integer or Float, optionally scientific)
            val start = pos
            while (pos < text.length && (text[pos].isDigit() || text[pos] == '.')) {
                pos++
            }
            if (start == pos) {
                throw IllegalArgumentException("Expected number at position $pos")
            }
            val numStr = text.substring(start, pos)
            return numStr.toDoubleOrNull()
                ?: throw IllegalArgumentException("Invalid number: $numStr")
        }

        private fun skipWhitespace() {
            while (pos < text.length && text[pos].isWhitespace()) {
                pos++
            }
        }
    }
}
