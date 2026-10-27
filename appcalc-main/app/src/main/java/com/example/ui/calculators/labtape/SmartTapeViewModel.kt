package com.example.ui.calculators.labtape

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.calctape.CalcTapeDao
import com.example.data.calctape.CalcTapeEntity
import com.example.data.calctape.toCalculationStep
import com.example.data.calctape.toTapeStep
import com.example.data.db.DatabaseProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.objecthunter.exp4j.ExpressionBuilder
import net.objecthunter.exp4j.function.Function
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID

/**
 * Data model representing a single calculation step in the lab tape.
 */
data class TapeStep(
    val id: String = UUID.randomUUID().toString(),
    val variableName: String = "R1",
    val title: String = "",
    val expression: String = "",
    val result: Double? = null,
    val resultFormatted: String = "",
    val unit: String = "none",
    val isValid: Boolean = true,
    val errorMessage: String? = null,
    val toolMetadata: Map<String, String>? = null,
    val importedToolName: String? = null
)

/**
 * UI State for the Smart Lab Tape Calculator.
 */
data class SmartTapeUiState(
    val currentTapeId: String? = null,
    val sessionTitle: String = "Solution Preparation & Stoichiometry",
    val steps: List<TapeStep> = emptyList(),
    val currentInput: String = "",
    val livePreview: String = "",
    val activeUnit: String = "none",
    val activeStepId: String? = null, // ID of step actively being edited/drafted
    val activeStepIndex: Int? = null, // null means drafting new step, non-null means editing existing
    val isKeypadExpanded: Boolean = true,
    val showUnitPicker: Boolean = false,
    val showConstantsPicker: Boolean = false,
    val showExportDialog: Boolean = false,
    val showSavedTapesSheet: Boolean = false,
    val showSaveTapeDialog: Boolean = false,
    val toastMessage: String? = null
)

/**
 * 100% Native Jetpack Compose ViewModel for the Smart Lab Tape Calculator.
 * Evaluates mathematical expressions using exp4j with cascading variables (R1, R2...),
 * laboratory constants, and scientific functions.
 * Also manages independent saving, searching, and archiving of calculator tapes via Room [CalcTapeDao].
 */
typealias SmartLabTapeViewModel = SmartTapeViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class SmartTapeViewModel @JvmOverloads constructor(
    application: Application,
    private val savedStateHandle: SavedStateHandle? = null,
    private val calcTapeDao: CalcTapeDao = DatabaseProvider.getDatabase(application).calcTapeDao()
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(SmartTapeUiState())
    val uiState: StateFlow<SmartTapeUiState> = _uiState.asStateFlow()

    // --- Dynamic Step Tool & Input Field Routing State ---
    private val _selectedTool = MutableStateFlow(DynamicStepTool.DILUTION)
    val selectedTool: StateFlow<DynamicStepTool> = _selectedTool.asStateFlow()

    private val _activeFocusedField = MutableStateFlow("dilution_c1")
    val activeFocusedField: StateFlow<String> = _activeFocusedField.asStateFlow()

    // 0. Molarity Tool State (Mass, MW, Volume)
    val molarityMass = MutableStateFlow("1.0")
    val molarityMassUnit = MutableStateFlow("g")
    val molarityMw = MutableStateFlow("177.0")
    val molarityVolume = MutableStateFlow("1.0")
    val molarityVolumeUnit = MutableStateFlow("L")

    // 1. Dilution Tool State (C1V1 = C2V2)
    val dilutionC1 = MutableStateFlow("1.0")
    val dilutionC1Unit = MutableStateFlow("M")
    val dilutionV1 = MutableStateFlow("10")
    val dilutionV1Unit = MutableStateFlow("mL")
    val dilutionC2 = MutableStateFlow("0.1")
    val dilutionC2Unit = MutableStateFlow("M")
    val dilutionV2 = MutableStateFlow("")
    val dilutionV2Unit = MutableStateFlow("mL")
    val dilutionMw = MutableStateFlow("58.44")

    val isDilutionCrossUnit: StateFlow<Boolean> = combine(dilutionC1Unit, dilutionC2Unit) { u1, u2 ->
        val isM1 = u1 in listOf("M", "mM", "µM")
        val isM2 = u2 in listOf("M", "mM", "µM")
        isM1 != isM2
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // 2. Species Conc (Liquid Stock)
    val specLiqFormula = MutableStateFlow("CuSO4")
    val specLiqElement = MutableStateFlow("Cu")
    val specLiqTargetConc = MutableStateFlow("100")
    val specLiqTargetConcUnit = MutableStateFlow("mg/L (ppm)")
    val specLiqTargetVol = MutableStateFlow("500")
    val specLiqTargetVolUnit = MutableStateFlow("mL")
    val specLiqStockPercent = MutableStateFlow("12.5")
    val specLiqStockDensity = MutableStateFlow("1.0")

    // 3. Species Conc (Solid Salt)
    val specSolFormula = MutableStateFlow("CuSO4*5H2O")
    val specSolElement = MutableStateFlow("Cu")
    val specSolTargetConc = MutableStateFlow("100")
    val specSolTargetConcUnit = MutableStateFlow("mg/L (ppm)")
    val specSolTargetVol = MutableStateFlow("500")
    val specSolTargetVolUnit = MutableStateFlow("mL")

    // 4. Normality Calculator
    val normMass = MutableStateFlow("4.9")
    val normMassUnit = MutableStateFlow("g")
    val normEqWeight = MutableStateFlow("49.04")
    val normVol = MutableStateFlow("500")
    val normVolUnit = MutableStateFlow("mL")
    val normReagent = MutableStateFlow("H2SO4")

    // 5. Concentration Converter
    val convMass = MutableStateFlow("5.844")
    val convMassUnit = MutableStateFlow("g")
    val convVol = MutableStateFlow("500")
    val convVolUnit = MutableStateFlow("mL")
    val convMolarMass = MutableStateFlow("58.44")
    val convTargetUnit = MutableStateFlow("M")

    // 6. Salt Formation & Dissolution
    val saltMode = MutableStateFlow("ACID") // "ACID" or "BASE"
    val saltCompoundMass = MutableStateFlow("500")
    val saltCompoundMassUnit = MutableStateFlow("mg")
    val saltCompoundMolarMass = MutableStateFlow("250.0")
    val saltCompoundPka = MutableStateFlow("4.5")
    val saltEquivalents = MutableStateFlow("1.0")
    val saltAgentConc = MutableStateFlow("1.0")

    // --- Saved Tapes Archive Search & Retrieval State ---
    private val _savedTapesSearchQuery = MutableStateFlow("")
    val savedTapesSearchQuery: StateFlow<String> = _savedTapesSearchQuery.asStateFlow()

    val savedTapes: StateFlow<List<CalcTapeEntity>> = _savedTapesSearchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                calcTapeDao.getAllTapes()
            } else {
                calcTapeDao.searchTapes(query.trim())
            }
        }
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Predefined Scientific Constants
    companion object {
        val CONSTANTS = mapOf(
            "NA" to 6.02214076e23,       // Avogadro's number [mol^-1]
            "R_gas" to 0.082057,         // Ideal gas constant [L·atm/(mol·K)]
            "R_si" to 8.314462,          // Universal gas constant [J/(mol·K)]
            "F_const" to 96485.33,       // Faraday constant [C/mol]
            "h_const" to 6.62607015e-34, // Planck constant [J·s]
            "c_light" to 2.99792458e8,   // Speed of light [m/s]
            "pi" to Math.PI,
            "e" to Math.E
        )

        val UNIT_CATEGORIES = listOf(
            "Mass & Amount of Substance" to listOf("g", "mg", "µg", "kg", "g/mol", "mol", "mmol"),
            "Volume" to listOf("mL", "L", "µL", "cm³"),
            "Concentration & Solution" to listOf("M", "mM", "µM", "N", "ppm", "ppb", "% (w/v)"),
            "Temperature & Pressure" to listOf("°C", "K", "atm", "bar", "kPa", "Pa", "J", "kJ"),
            "Dimensionless & pH" to listOf("none", "%", "pH")
        )

        fun Factory(application: Application, savedStateHandle: SavedStateHandle? = null): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return SmartTapeViewModel(application, savedStateHandle) as T
                }
            }
    }

    init {
        val navTapeId: String? = savedStateHandle?.get<String>("tapeId")
        val stepLabel: String? = savedStateHandle?.get<String>("stepLabel") ?: savedStateHandle?.get<String>("toolName")
        val formula: String? = savedStateHandle?.get<String>("formula")
        val paramsJson: String? = savedStateHandle?.get<String>("paramsJson")
        val finalResult: String? = savedStateHandle?.get<String>("finalResult")

        if (!formula.isNullOrBlank()) {
            val label = stepLabel ?: "Calculation"
            importFormulaStep(label, formula)
        } else if (!stepLabel.isNullOrBlank() && !paramsJson.isNullOrBlank() && !finalResult.isNullOrBlank()) {
            importToolCalculation(stepLabel, paramsJson, finalResult)
        } else if (navTapeId == null || navTapeId == "new" || navTapeId == "active" || navTapeId.isBlank()) {
            newSession(notifyUser = false)
        } else {
            loadTapeById(navTapeId)
        }
    }

    /**
     * Appends an imported calculation step from a standalone tool, creates a TapeStep,
     * assigns the next R identifier (e.g. R3), and triggers the math evaluator.
     */
    fun addImportedStep(label: String?, formula: String, unit: String = "none") {
        val cleanLabel = label?.trim()?.ifBlank { "Calculation" } ?: "Calculation"
        val cleanFormula = formula.trim()

        if (cleanFormula.isBlank()) return

        val currentSteps = _uiState.value.steps
        val lastStep = currentSteps.lastOrNull()
        if (lastStep != null && lastStep.title == cleanLabel && lastStep.expression == cleanFormula) {
            return
        }

        val nextIndex = currentSteps.size + 1
        val variableName = "R$nextIndex"

        val newStep = TapeStep(
            variableName = variableName,
            title = cleanLabel,
            expression = cleanFormula,
            unit = unit
        )

        _uiState.update {
            it.copy(
                sessionTitle = if (it.sessionTitle.isBlank() || it.sessionTitle == "New Lab Calculation" || it.sessionTitle == "New Laboratory Session") {
                    "Lab Workflow - $cleanLabel"
                } else {
                    it.sessionTitle
                },
                steps = currentSteps + newStep,
                toastMessage = "Added $cleanLabel ($cleanFormula) as $variableName"
            )
        }
        recalculateAllSteps()
    }

    /**
     * Imports a pure mathematical formula string and label from an external lab tool (e.g. Molarity Calculator).
     * Creates a standard TapeStep with the expression set to the formula (e.g. "1 / (177 * 1)").
     * Evaluates it natively with exp4j and allows user editing via keypad.
     */
    fun importFormulaStep(stepLabel: String, formula: String, unit: String = "none") {
        addImportedStep(stepLabel, formula, unit)
    }

    /**
     * Imports a rich calculation context from an external lab tool (e.g. Molarity Calculator).
     * Populates the TapeStep with toolMetadata and assigns the numerical result to a variable (e.g. R1).
     */
    fun importToolCalculation(toolName: String, paramsJson: String, finalResult: String) {
        val decodedToolName = runCatching {
            if (toolName.contains("%")) java.net.URLDecoder.decode(toolName, "UTF-8") else toolName
        }.getOrDefault(toolName)

        val decodedParamsJson = runCatching {
            java.net.URLDecoder.decode(paramsJson, "UTF-8")
        }.getOrDefault(paramsJson)

        val decodedFinalResult = runCatching {
            if (finalResult.contains("%")) java.net.URLDecoder.decode(finalResult, "UTF-8") else finalResult
        }.getOrDefault(finalResult)

        val metadata: Map<String, String>? = runCatching {
            val type = object : TypeToken<Map<String, String>>() {}.type
            Gson().fromJson<Map<String, String>>(decodedParamsJson, type)
        }.getOrNull()

        val numResult = decodedFinalResult.toDoubleOrNull()
        val formattedResult = numResult?.let { formatNumber(it) } ?: decodedFinalResult

        val currentSteps = _uiState.value.steps
        val alreadyImported = currentSteps.any {
            it.importedToolName == decodedToolName && it.resultFormatted == formattedResult
        }
        if (alreadyImported) return

        val nextIndex = currentSteps.size + 1
        val variableName = "R$nextIndex"

        val detectedUnit = metadata?.get("Molarity")?.split(" ")?.getOrNull(1)
            ?: metadata?.get("Concentration")?.split(" ")?.getOrNull(1)
            ?: "M"

        val importedStep = TapeStep(
            variableName = variableName,
            title = "$decodedToolName Context",
            expression = "$decodedToolName ($variableName = $formattedResult)",
            result = numResult,
            resultFormatted = formattedResult,
            unit = detectedUnit,
            isValid = true,
            toolMetadata = metadata ?: emptyMap(),
            importedToolName = decodedToolName
        )

        _uiState.update {
            it.copy(
                sessionTitle = "Lab Workflow - $decodedToolName",
                steps = currentSteps + importedStep,
                toastMessage = "Imported $decodedToolName calculation into $variableName"
            )
        }
        recalculateAllSteps()
    }

    fun selectTool(tool: DynamicStepTool) {
        _selectedTool.value = tool
        _activeFocusedField.value = when (tool) {
            DynamicStepTool.FORMULA -> "formula"
            DynamicStepTool.MOLARITY -> "molarity_mass"
            DynamicStepTool.DILUTION -> "dilution_c1"
            DynamicStepTool.SPECIES_CONC_LIQUID -> "specliq_formula"
            DynamicStepTool.SPECIES_CONC_SOLID -> "specsol_formula"
            DynamicStepTool.NORMALITY -> "norm_mass"
            DynamicStepTool.CONCENTRATION_CONVERTER -> "conv_mass"
            DynamicStepTool.SALT_DISSOLUTION -> "salt_mass"
        }
    }

    fun setActiveFocusedField(field: String) {
        _activeFocusedField.value = field
    }

    fun getFieldValue(field: String): String = getFlowForField(field)?.value ?: ""

    fun parseValue(input: String): Double? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        trimmed.toDoubleOrNull()?.let { return it }
        return try {
            val scope = mutableMapOf<String, Double>()
            scope.putAll(CONSTANTS)
            _uiState.value.steps.forEach { step ->
                step.result?.let { scope[step.variableName] = it }
            }
            evaluateWithScope(trimmed, scope)
        } catch (_: Exception) {
            null
        }
    }

    private fun getFlowForField(field: String): MutableStateFlow<String>? {
        return when (field) {
            "molarity_mass" -> molarityMass
            "molarity_mw" -> molarityMw
            "molarity_volume" -> molarityVolume
            "dilution_c1" -> dilutionC1
            "dilution_v1" -> dilutionV1
            "dilution_c2" -> dilutionC2
            "dilution_v2" -> dilutionV2
            "dilution_mw" -> dilutionMw
            "specliq_formula" -> specLiqFormula
            "specliq_element" -> specLiqElement
            "specliq_targetconc" -> specLiqTargetConc
            "specliq_targetvol" -> specLiqTargetVol
            "specliq_stockpercent" -> specLiqStockPercent
            "specliq_density" -> specLiqStockDensity
            "specsol_formula" -> specSolFormula
            "specsol_element" -> specSolElement
            "specsol_targetconc" -> specSolTargetConc
            "specsol_targetvol" -> specSolTargetVol
            "norm_mass" -> normMass
            "norm_eqweight" -> normEqWeight
            "norm_volume" -> normVol
            "conv_mass" -> convMass
            "conv_volume" -> convVol
            "conv_mw" -> convMolarMass
            "salt_mass" -> saltCompoundMass
            "salt_mm" -> saltCompoundMolarMass
            "salt_pka" -> saltCompoundPka
            "salt_eq" -> saltEquivalents
            "salt_conc" -> saltAgentConc
            else -> null
        }
    }

    fun handleKeypadToken(token: String) {
        if (_selectedTool.value == DynamicStepTool.FORMULA) {
            appendToken(token)
            return
        }
        val field = _activeFocusedField.value
        val flow = getFlowForField(field) ?: return
        flow.value = flow.value + token
    }

    fun handleKeypadBackspace() {
        if (_selectedTool.value == DynamicStepTool.FORMULA) {
            backspace()
            return
        }
        val field = _activeFocusedField.value
        val flow = getFlowForField(field) ?: return
        val current = flow.value
        if (current.isNotEmpty()) {
            flow.value = current.dropLast(1)
        }
    }

    fun handleKeypadClear() {
        if (_selectedTool.value == DynamicStepTool.FORMULA) {
            clearInput()
            return
        }
        val field = _activeFocusedField.value
        val flow = getFlowForField(field) ?: return
        flow.value = ""
    }

    fun handleKeypadNegate() {
        if (_selectedTool.value == DynamicStepTool.FORMULA) {
            toggleNegate()
            return
        }
        val field = _activeFocusedField.value
        val flow = getFlowForField(field) ?: return
        val current = flow.value
        flow.value = if (current.startsWith("-")) current.removePrefix("-") else "-$current"
    }

    fun handleKeypadAns() {
        val lastStep = _uiState.value.steps.lastOrNull()
        val token = lastStep?.resultFormatted ?: lastStep?.variableName ?: "0"
        if (_selectedTool.value == DynamicStepTool.FORMULA) {
            appendToken(lastStep?.variableName ?: "R1")
        } else {
            handleKeypadToken(token)
        }
    }

    fun calculateAndAddCurrentToolStep() {
        when (_selectedTool.value) {
            DynamicStepTool.FORMULA -> calculate()
            DynamicStepTool.MOLARITY -> calculateAndAddMolarityStep()
            DynamicStepTool.DILUTION -> calculateAndAddDilutionStep()
            DynamicStepTool.SPECIES_CONC_LIQUID -> calculateAndAddSpeciesLiquidStep()
            DynamicStepTool.SPECIES_CONC_SOLID -> calculateAndAddSpeciesSolidStep()
            DynamicStepTool.NORMALITY -> calculateAndAddNormalityStep()
            DynamicStepTool.CONCENTRATION_CONVERTER -> calculateAndAddConcentrationConverterStep()
            DynamicStepTool.SALT_DISSOLUTION -> calculateAndAddSaltDissolutionStep()
        }
    }

    fun calculateAndAddMolarityStep() {
        val massVal = parseValue(molarityMass.value) ?: 1.0
        val massU = molarityMassUnit.value
        val mwVal = parseValue(molarityMw.value) ?: 177.0
        val volVal = parseValue(molarityVolume.value) ?: 1.0
        val volU = molarityVolumeUnit.value

        val massG = when (massU) {
            "mg" -> massVal * 1e-3
            "kg" -> massVal * 1000.0
            else -> massVal
        }

        val volL = when (volU) {
            "mL" -> volVal * 0.001
            "µL" -> volVal * 1e-6
            else -> volVal
        }

        val molarity = if (mwVal > 0.0 && volL > 0.0) massG / (mwVal * volL) else 0.0
        val formula = "$massVal / ($mwVal * $volVal)"

        addStepToTape(
            title = "Molarity",
            expression = formula,
            result = molarity,
            unit = "M"
        )
    }

    fun addStepToTape(title: String, expression: String, result: Double, unit: String) {
        val currentSteps = _uiState.value.steps
        val nextIndex = currentSteps.size + 1
        val varName = "R$nextIndex"

        val newStep = TapeStep(
            variableName = varName,
            title = title,
            expression = expression,
            result = result,
            resultFormatted = formatNumber(result),
            unit = unit,
            isValid = true
        )

        _uiState.update {
            it.copy(
                steps = currentSteps + newStep,
                toastMessage = "Added $varName | $title"
            )
        }
        recalculateAllSteps()
    }

    fun calculateAndAddDilutionStep() {
        val c1 = parseValue(dilutionC1.value)
        val v1 = parseValue(dilutionV1.value)
        val c2 = parseValue(dilutionC2.value)
        val v2 = parseValue(dilutionV2.value)
        val c1u = dilutionC1Unit.value
        val c2u = dilutionC2Unit.value
        val v1u = dilutionV1Unit.value
        val v2u = dilutionV2Unit.value
        val mw = parseValue(dilutionMw.value) ?: 1.0

        val emptyCount = listOf(c1, v1, c2, v2).count { it == null }
        if (emptyCount != 1) {
            _uiState.update { it.copy(toastMessage = "Leave exactly 1 field empty (C1, V1, C2, or V2)") }
            return
        }

        fun toBase(c: Double, unit: String): Double = when (unit) {
            "M" -> c * mw
            "mM" -> c * 1e-3 * mw
            "µM" -> c * 1e-6 * mw
            "% (w/v)" -> c * 10.0
            "g/L" -> c
            "mg/L", "ppm" -> c * 1e-3
            else -> c
        }

        fun fromBase(base: Double, unit: String): Double = when (unit) {
            "M" -> base / mw
            "mM" -> (base / mw) * 1000.0
            "µM" -> (base / mw) * 1e6
            "% (w/v)" -> base / 10.0
            "g/L" -> base
            "mg/L", "ppm" -> base * 1000.0
            else -> base
        }

        fun toLiters(v: Double, unit: String): Double = if (unit == "mL") v * 0.001 else v
        fun fromLiters(l: Double, unit: String): Double = if (unit == "mL") l * 1000.0 else l

        var solvedVal = 0.0
        var solvedUnit = ""
        var formulaExpr = ""

        when {
            c1 == null -> {
                val v1L = toLiters(v1!!, v1u)
                val v2L = toLiters(v2!!, v2u)
                val c2B = toBase(c2!!, c2u)
                val c1B = (c2B * v2L) / v1L
                solvedVal = fromBase(c1B, c1u)
                solvedUnit = c1u
                formulaExpr = "($c2 $c2u * $v2 $v2u) / ($v1 $v1u)"
            }
            v1 == null -> {
                val c1B = toBase(c1!!, c1u)
                val c2B = toBase(c2!!, c2u)
                val v2L = toLiters(v2!!, v2u)
                val v1L = (c2B * v2L) / c1B
                solvedVal = fromLiters(v1L, v1u)
                solvedUnit = v1u
                formulaExpr = "($c2 $c2u * $v2 $v2u) / ($c1 $c1u)"
            }
            c2 == null -> {
                val c1B = toBase(c1!!, c1u)
                val v1L = toLiters(v1!!, v1u)
                val v2L = toLiters(v2!!, v2u)
                val c2B = (c1B * v1L) / v2L
                solvedVal = fromBase(c2B, c2u)
                solvedUnit = c2u
                formulaExpr = "($c1 $c1u * $v1 $v1u) / ($v2 $v2u)"
            }
            v2 == null -> {
                val c1B = toBase(c1!!, c1u)
                val c2B = toBase(c2!!, c2u)
                val v1L = toLiters(v1!!, v1u)
                val v2L = (c1B * v1L) / c2B
                solvedVal = fromLiters(v2L, v2u)
                solvedUnit = v2u
                formulaExpr = "($c1 $c1u * $v1 $v1u) / ($c2 $c2u)"
            }
        }

        addStepToTape(
            title = "Dilution",
            expression = formulaExpr,
            result = solvedVal,
            unit = solvedUnit
        )
    }

    fun calculateAndAddSpeciesLiquidStep() {
        val formula = specLiqFormula.value.trim().ifEmpty { "CuSO4" }
        val targetElem = specLiqElement.value.trim().ifEmpty { "Cu" }
        val targetConcVal = parseValue(specLiqTargetConc.value) ?: 100.0
        val targetConcUnit = specLiqTargetConcUnit.value
        val targetVolVal = parseValue(specLiqTargetVol.value) ?: 500.0
        val targetVolUnit = specLiqTargetVolUnit.value
        val stockPercent = parseValue(specLiqStockPercent.value) ?: 12.5
        val stockDensity = parseValue(specLiqStockDensity.value) ?: 1.0

        val counts = com.example.ui.calculators.speciesconcentration.ChemicalFormulaParser.parseFormula(formula)
        var totalMm = 0.0
        for ((el, c) in counts) {
            val aw = com.example.ui.calculators.speciesconcentration.ChemicalFormulaParser.PERIODIC_TABLE[el] ?: 0.0
            totalMm += aw * c
        }
        if (totalMm <= 0.0) totalMm = 159.609

        val elemCount = counts[targetElem] ?: 1
        val elemAw = com.example.ui.calculators.speciesconcentration.ChemicalFormulaParser.PERIODIC_TABLE[targetElem] ?: 63.546
        val massFraction = (elemCount * elemAw) / totalMm

        val concGPerL = when (targetConcUnit) {
            "mg/L (ppm)", "µg/mL" -> targetConcVal * 1e-3
            "g/L" -> targetConcVal
            "% w/v" -> targetConcVal * 10.0
            "M" -> targetConcVal * elemAw
            "mM" -> targetConcVal * 1e-3 * elemAw
            "µM" -> targetConcVal * 1e-6 * elemAw
            else -> targetConcVal * 1e-3
        }
        val volL = when (targetVolUnit) {
            "mL" -> targetVolVal * 0.001
            "L" -> targetVolVal
            "µL" -> targetVolVal * 1e-6
            else -> targetVolVal * 0.001
        }

        val targetMassG = concGPerL * volL
        val stockConcGPerL = (stockPercent / 100.0) * (stockDensity * 1000.0)
        val stockSpeciesConcGPerL = stockConcGPerL * massFraction
        val pipetteMl = if (stockSpeciesConcGPerL > 0.0) (targetMassG / stockSpeciesConcGPerL) * 1000.0 else 0.0

        val expr = "$targetElem in $formula: $targetConcVal $targetConcUnit in $targetVolVal $targetVolUnit (Stock $stockPercent% d=$stockDensity)"
        addStepToTape(
            title = "Species Conc (Liquid)",
            expression = expr,
            result = pipetteMl,
            unit = "mL"
        )
    }

    fun calculateAndAddSpeciesSolidStep() {
        val formula = specSolFormula.value.trim().ifEmpty { "CuSO4*5H2O" }
        val targetElem = specSolElement.value.trim().ifEmpty { "Cu" }
        val targetConcVal = parseValue(specSolTargetConc.value) ?: 100.0
        val targetConcUnit = specSolTargetConcUnit.value
        val targetVolVal = parseValue(specSolTargetVol.value) ?: 500.0
        val targetVolUnit = specSolTargetVolUnit.value

        val counts = com.example.ui.calculators.speciesconcentration.ChemicalFormulaParser.parseFormula(formula)
        var totalMm = 0.0
        for ((el, c) in counts) {
            val aw = com.example.ui.calculators.speciesconcentration.ChemicalFormulaParser.PERIODIC_TABLE[el] ?: 0.0
            totalMm += aw * c
        }
        if (totalMm <= 0.0) totalMm = 249.68

        val elemCount = counts[targetElem] ?: 1
        val elemAw = com.example.ui.calculators.speciesconcentration.ChemicalFormulaParser.PERIODIC_TABLE[targetElem] ?: 63.546
        val massFraction = if (totalMm > 0.0) (elemCount * elemAw) / totalMm else 1.0

        val concGPerL = when (targetConcUnit) {
            "mg/L (ppm)", "µg/mL" -> targetConcVal * 1e-3
            "g/L" -> targetConcVal
            "% w/v" -> targetConcVal * 10.0
            "M" -> targetConcVal * elemAw
            "mM" -> targetConcVal * 1e-3 * elemAw
            "µM" -> targetConcVal * 1e-6 * elemAw
            else -> targetConcVal * 1e-3
        }
        val volL = when (targetVolUnit) {
            "mL" -> targetVolVal * 0.001
            "L" -> targetVolVal
            "µL" -> targetVolVal * 1e-6
            else -> targetVolVal * 0.001
        }

        val targetMassG = concGPerL * volL
        val requiredCompoundMassG = if (massFraction > 0.0) targetMassG / massFraction else targetMassG

        val expr = "$targetElem in $formula: $targetConcVal $targetConcUnit in $targetVolVal $targetVolUnit (MW=${String.format(Locale.US, "%.2f", totalMm)})"
        addStepToTape(
            title = "Species Conc (Solid)",
            expression = expr,
            result = requiredCompoundMassG,
            unit = "g"
        )
    }

    fun calculateAndAddNormalityStep() {
        val massVal = parseValue(normMass.value) ?: 4.9
        val massU = normMassUnit.value
        val eqW = parseValue(normEqWeight.value) ?: 49.04
        val volVal = parseValue(normVol.value) ?: 500.0
        val volU = normVolUnit.value
        val reagent = normReagent.value.ifEmpty { "Reagent" }

        val massG = if (massU == "mg") massVal * 1e-3 else if (massU == "kg") massVal * 1000.0 else massVal
        val volL = if (volU == "mL") volVal * 1e-3 else volVal
        val nVal = if (eqW > 0.0 && volL > 0.0) massG / (eqW * volL) else 0.0

        val expr = "$reagent: $massVal $massU / ($eqW g/eq * $volVal $volU)"
        addStepToTape(
            title = "Normality",
            expression = expr,
            result = nVal,
            unit = "N"
        )
    }

    fun calculateAndAddConcentrationConverterStep() {
        val massVal = parseValue(convMass.value) ?: 5.844
        val massU = convMassUnit.value
        val volVal = parseValue(convVol.value) ?: 500.0
        val volU = convVolUnit.value
        val mm = parseValue(convMolarMass.value) ?: 58.44
        val targetU = convTargetUnit.value

        val massG = if (massU == "mg") massVal * 1e-3 else massVal
        val volL = if (volU == "mL") volVal * 1e-3 else volVal

        val molarity = if (mm > 0.0 && volL > 0.0) massG / (mm * volL) else 0.0
        val percentWv = if (volL > 0.0) (massG / (volL * 1000.0)) * 100.0 else 0.0
        val gPerL = if (volL > 0.0) massG / volL else 0.0
        val mgPerL = gPerL * 1000.0
        val mM = molarity * 1000.0

        val (resVal, unitStr) = when (targetU) {
            "M" -> Pair(molarity, "M")
            "% (w/v)" -> Pair(percentWv, "% (w/v)")
            "g/L" -> Pair(gPerL, "g/L")
            "mg/L" -> Pair(mgPerL, "mg/L")
            "mM" -> Pair(mM, "mM")
            else -> Pair(molarity, "M")
        }

        val expr = "$massVal $massU (MW=$mm) in $volVal $volU"
        addStepToTape(
            title = "Concentration Converter",
            expression = expr,
            result = resVal,
            unit = unitStr
        )
    }

    fun calculateAndAddSaltDissolutionStep() {
        val mode = saltMode.value
        val compMassVal = parseValue(saltCompoundMass.value) ?: 500.0
        val compMassU = saltCompoundMassUnit.value
        val mm = parseValue(saltCompoundMolarMass.value) ?: 250.0
        val pka = parseValue(saltCompoundPka.value) ?: 4.5
        val eq = parseValue(saltEquivalents.value) ?: 1.0
        val agentConcVal = parseValue(saltAgentConc.value) ?: 1.0

        val massG = if (compMassU == "mg") compMassVal * 1e-3 else compMassVal
        val molesComp = if (mm > 0.0) massG / mm else 0.0
        val molesAgent = molesComp * eq
        val volMl = if (agentConcVal > 0.0) (molesAgent / agentConcVal) * 1000.0 else 0.0
        val targetPh = if (mode == "ACID") pka + 2.0 else pka - 2.0
        val agentName = if (mode == "ACID") "NaOH" else "HCl"

        val expr = "Dissolve ${if (mode == "ACID") "Acid" else "Base"}: $compMassVal $compMassU (MW=$mm, pKa=$pka) with $eq eq $agentConcVal M $agentName"
        addStepToTape(
            title = "Salt Dissolution",
            expression = expr,
            result = volMl,
            unit = "mL (pH ${String.format(Locale.US, "%.1f", targetPh)})"
        )
    }

    private fun loadDefaultSession() {
        val initialSteps = listOf(
            TapeStep(
                variableName = "R1",
                title = "Molarity",
                expression = "1 / (177 * 1)",
                result = 1.0 / 177.0,
                resultFormatted = formatNumber(1.0 / 177.0),
                unit = "M"
            ),
            TapeStep(
                variableName = "R2",
                title = "Dilution",
                expression = "C1=1.0 M, V1=10 mL, C2=0.1 M -> (1.0 * 10) / 0.1",
                result = 100.0,
                resultFormatted = formatNumber(100.0),
                unit = "mL"
            ),
            TapeStep(
                variableName = "R3",
                title = "Species Conc (Solid)",
                expression = "Cu in CuSO4: 100 mg/L in 500 mL (MW=159.6)",
                result = 0.1256,
                resultFormatted = formatNumber(0.1256),
                unit = "g"
            )
        )
        _uiState.update { it.copy(steps = initialSteps) }
        recalculateAllSteps()
    }

    // =========================================================================
    // Saved Tape Operations (Room Database Archive)
    // =========================================================================

    fun searchSavedTapes(query: String) {
        _savedTapesSearchQuery.value = query
    }

    fun setSavedTapesSearchQuery(query: String) {
        _savedTapesSearchQuery.value = query
    }

    fun loadSavedTape(tape: CalcTapeEntity) {
        loadTape(tape)
    }

    fun openSavedTapes() {
        _uiState.update { it.copy(showSavedTapesSheet = true) }
    }

    fun closeSavedTapes() {
        _uiState.update { it.copy(showSavedTapesSheet = false) }
    }

    fun promptSaveTape() {
        _uiState.update { it.copy(showSaveTapeDialog = true) }
    }

    fun dismissSavePrompt() {
        _uiState.update { it.copy(showSaveTapeDialog = false) }
    }

    fun saveCurrentTape(title: String) {
        val trimmedTitle = title.trim().ifBlank { _uiState.value.sessionTitle }
        val currentSteps = _uiState.value.steps.map { it.toCalculationStep() }
        val tapeId = _uiState.value.currentTapeId ?: UUID.randomUUID().toString()

        viewModelScope.launch(Dispatchers.IO) {
            val tape = CalcTapeEntity(
                id = tapeId,
                title = trimmedTitle,
                timestamp = System.currentTimeMillis(),
                steps = currentSteps
            )
            calcTapeDao.insertTape(tape)
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        sessionTitle = trimmedTitle,
                        currentTapeId = tapeId,
                        showSaveTapeDialog = false,
                        toastMessage = "Calculations saved successfully"
                    )
                }
            }
        }
    }

    fun loadTapeById(tapeId: String) {
        if (tapeId == "active") {
            return
        }
        if (tapeId == "new" || tapeId.isBlank()) {
            newSession(notifyUser = false)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val tape = calcTapeDao.getTapeById(tapeId)
            withContext(Dispatchers.Main) {
                if (tape != null) {
                    loadTape(tape)
                } else {
                    newSession(notifyUser = false)
                }
            }
        }
    }

    fun loadTape(tape: CalcTapeEntity) {
        val loadedSteps = tape.steps.map { it.toTapeStep() }
        _uiState.update {
            it.copy(
                sessionTitle = tape.title,
                currentTapeId = tape.id,
                steps = loadedSteps,
                currentInput = "",
                livePreview = "",
                activeStepId = null,
                activeStepIndex = null,
                showSavedTapesSheet = false,
                toastMessage = "Session \"${tape.title}\" loaded"
            )
        }
        recalculateAllSteps()
    }

    fun deleteSavedTape(tapeId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            calcTapeDao.deleteTapeById(tapeId)
            withContext(Dispatchers.Main) {
                if (_uiState.value.currentTapeId == tapeId) {
                    _uiState.update { it.copy(currentTapeId = null) }
                }
            }
        }
    }

    // =========================================================================
    // Core Calculator Actions
    // =========================================================================

    fun appendToken(token: String) {
        val state = _uiState.value
        val steps = state.steps.toMutableList()
        val activeId = state.activeStepId
        val activeIdx = state.activeStepIndex

        val targetIndex: Int
        val targetStep: TapeStep

        if (activeId != null && activeIdx != null && activeIdx in steps.indices && steps[activeIdx].id == activeId) {
            targetIndex = activeIdx
            targetStep = steps[targetIndex]
        } else if (activeId != null && steps.any { it.id == activeId }) {
            targetIndex = steps.indexOfFirst { it.id == activeId }
            targetStep = steps[targetIndex]
        } else if (activeIdx != null && activeIdx in steps.indices) {
            targetIndex = activeIdx
            targetStep = steps[targetIndex]
        } else {
            // No step currently active: create a new active draft step card in the list
            val newVarName = "R${steps.size + 1}"
            val newStep = TapeStep(
                id = UUID.randomUUID().toString(),
                variableName = newVarName,
                title = "",
                expression = "",
                unit = if (state.activeUnit != "none") state.activeUnit else "none"
            )
            steps.add(newStep)
            targetIndex = steps.size - 1
            targetStep = newStep
        }

        val updatedExpr = targetStep.expression + token
        steps[targetIndex] = targetStep.copy(expression = updatedExpr)

        _uiState.update {
            it.copy(
                steps = steps,
                activeStepId = steps[targetIndex].id,
                activeStepIndex = targetIndex,
                currentInput = updatedExpr
            )
        }
        recalculateAllSteps()
    }

    fun backspace() {
        val state = _uiState.value
        val steps = state.steps.toMutableList()
        val activeId = state.activeStepId
        val activeIdx = state.activeStepIndex

        val targetIndex = when {
            activeId != null && activeIdx != null && activeIdx in steps.indices && steps[activeIdx].id == activeId -> activeIdx
            activeId != null -> steps.indexOfFirst { it.id == activeId }
            activeIdx != null && activeIdx in steps.indices -> activeIdx
            else -> -1
        }

        if (targetIndex < 0 || targetIndex !in steps.indices) return

        val targetStep = steps[targetIndex]
        if (targetStep.expression.isEmpty()) return

        val updatedExpr = targetStep.expression.dropLast(1)
        steps[targetIndex] = targetStep.copy(expression = updatedExpr)

        _uiState.update {
            it.copy(
                steps = steps,
                currentInput = updatedExpr
            )
        }
        recalculateAllSteps()
    }

    fun clearInput() {
        val state = _uiState.value
        val steps = state.steps.toMutableList()
        val activeId = state.activeStepId
        val activeIdx = state.activeStepIndex

        val targetIndex = when {
            activeId != null && activeIdx != null && activeIdx in steps.indices && steps[activeIdx].id == activeId -> activeIdx
            activeId != null -> steps.indexOfFirst { it.id == activeId }
            activeIdx != null && activeIdx in steps.indices -> activeIdx
            else -> -1
        }

        if (targetIndex in steps.indices) {
            val targetStep = steps[targetIndex]
            steps[targetIndex] = targetStep.copy(expression = "")
            _uiState.update {
                it.copy(
                    steps = steps,
                    currentInput = "",
                    livePreview = ""
                )
            }
            recalculateAllSteps()
        } else {
            _uiState.update { it.copy(currentInput = "", livePreview = "") }
        }
    }

    fun toggleNegate() {
        val state = _uiState.value
        val steps = state.steps.toMutableList()
        val activeId = state.activeStepId
        val activeIdx = state.activeStepIndex

        val targetIndex = when {
            activeId != null && activeIdx != null && activeIdx in steps.indices && steps[activeIdx].id == activeId -> activeIdx
            activeId != null -> steps.indexOfFirst { it.id == activeId }
            activeIdx != null && activeIdx in steps.indices -> activeIdx
            else -> -1
        }

        if (targetIndex in steps.indices) {
            val targetStep = steps[targetIndex]
            val current = targetStep.expression
            val updatedExpr = when {
                current.isEmpty() -> "-"
                current.startsWith("-") -> current.removePrefix("-")
                else -> "-$current"
            }
            steps[targetIndex] = targetStep.copy(expression = updatedExpr)
            _uiState.update {
                it.copy(
                    steps = steps,
                    currentInput = updatedExpr
                )
            }
            recalculateAllSteps()
        } else {
            appendToken("-")
        }
    }

    fun calculate() {
        val state = _uiState.value
        val steps = state.steps.toMutableList()
        val activeId = state.activeStepId
        val activeIdx = state.activeStepIndex

        val targetIndex = when {
            activeId != null && activeIdx != null && activeIdx in steps.indices && steps[activeIdx].id == activeId -> activeIdx
            activeId != null -> steps.indexOfFirst { it.id == activeId }
            activeIdx != null && activeIdx in steps.indices -> activeIdx
            else -> -1
        }

        if (targetIndex in steps.indices) {
            val targetStep = steps[targetIndex]
            val rawExpr = targetStep.expression.trim()
            if (rawExpr.isEmpty()) {
                _uiState.update {
                    it.copy(
                        activeStepId = null,
                        activeStepIndex = null,
                        currentInput = "",
                        livePreview = ""
                    )
                }
                return
            }

            // Recalculate and finalize
            recalculateAllSteps()

            val finalizedSteps = _uiState.value.steps
            val finalizedStep = finalizedSteps.getOrNull(targetIndex)
            val varName = finalizedStep?.variableName ?: "R${targetIndex + 1}"

            _uiState.update {
                it.copy(
                    activeStepId = null,
                    activeStepIndex = null,
                    currentInput = "",
                    livePreview = "",
                    toastMessage = "Step $varName calculated"
                )
            }
        } else {
            val rawExpr = state.currentInput.trim()
            if (rawExpr.isNotEmpty()) {
                val nextVarName = "R${steps.size + 1}"
                val newStep = TapeStep(
                    variableName = nextVarName,
                    title = "",
                    expression = rawExpr,
                    unit = if (state.activeUnit != "none") state.activeUnit else "none"
                )
                _uiState.update {
                    it.copy(
                        steps = steps + newStep,
                        activeStepId = null,
                        activeStepIndex = null,
                        currentInput = "",
                        livePreview = "",
                        toastMessage = "Step $nextVarName calculated"
                    )
                }
                recalculateAllSteps()
            }
        }
    }

    fun selectStepForEditing(index: Int) {
        val state = _uiState.value
        if (index in state.steps.indices) {
            val step = state.steps[index]
            _uiState.update {
                it.copy(
                    activeStepId = step.id,
                    activeStepIndex = index,
                    currentInput = step.expression,
                    livePreview = step.resultFormatted,
                    activeUnit = step.unit
                )
            }
        }
    }

    fun selectStepForEditingById(stepId: String) {
        val state = _uiState.value
        val index = state.steps.indexOfFirst { it.id == stepId }
        if (index >= 0) {
            selectStepForEditing(index)
        }
    }

    fun cancelEditing() {
        _uiState.update {
            it.copy(
                activeStepId = null,
                activeStepIndex = null,
                currentInput = "",
                livePreview = ""
            )
        }
    }

    fun deleteStep(index: Int) {
        val state = _uiState.value
        if (index in state.steps.indices) {
            val removed = state.steps[index]
            val updatedList = state.steps.toMutableList().apply { removeAt(index) }
            _uiState.update {
                it.copy(
                    steps = updatedList,
                    activeStepId = null,
                    activeStepIndex = null,
                    currentInput = "",
                    livePreview = "",
                    toastMessage = "Step ${removed.variableName} deleted"
                )
            }
            recalculateAllSteps()
        }
    }

    fun updateStepTitle(index: Int, newTitle: String) {
        _uiState.update { state ->
            if (index !in state.steps.indices) return@update state
            val updatedList = state.steps.toMutableList()
            updatedList[index] = updatedList[index].copy(title = newTitle)
            state.copy(steps = updatedList)
        }
    }

    fun updateStepUnit(index: Int, newUnit: String) {
        _uiState.update { state ->
            if (index !in state.steps.indices) return@update state
            val updatedList = state.steps.toMutableList()
            updatedList[index] = updatedList[index].copy(unit = newUnit)
            state.copy(steps = updatedList, activeUnit = newUnit)
        }
    }

    fun setActiveUnit(unit: String) {
        _uiState.update { it.copy(activeUnit = unit, showUnitPicker = false) }
        val editIdx = _uiState.value.activeStepIndex
        if (editIdx != null) {
            updateStepUnit(editIdx, unit)
        }
    }

    fun insertConstant(constKey: String) {
        appendToken(constKey)
        _uiState.update { it.copy(showConstantsPicker = false) }
    }

    fun setSessionTitle(title: String) {
        _uiState.update { it.copy(sessionTitle = title) }
    }

    fun toggleKeypad() {
        _uiState.update { it.copy(isKeypadExpanded = !it.isKeypadExpanded) }
    }

    fun openUnitPicker() {
        _uiState.update { it.copy(showUnitPicker = true) }
    }

    fun closeUnitPicker() {
        _uiState.update { it.copy(showUnitPicker = false) }
    }

    fun openConstantsPicker() {
        _uiState.update { it.copy(showConstantsPicker = true) }
    }

    fun closeConstantsPicker() {
        _uiState.update { it.copy(showConstantsPicker = false) }
    }

    fun openExportDialog() {
        _uiState.update { it.copy(showExportDialog = true) }
    }

    fun closeExportDialog() {
        _uiState.update { it.copy(showExportDialog = false) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun newSession(notifyUser: Boolean = true) {
        _uiState.update {
            it.copy(
                currentTapeId = null,
                sessionTitle = "New Laboratory Session",
                steps = emptyList(),
                currentInput = "",
                livePreview = "",
                activeStepId = null,
                activeStepIndex = null,
                toastMessage = if (notifyUser) "New session created" else null
            )
        }
    }

    fun clearAll() {
        _uiState.update {
            it.copy(
                steps = emptyList(),
                currentInput = "",
                livePreview = "",
                activeStepId = null,
                activeStepIndex = null,
                toastMessage = "All calculation steps cleared"
            )
        }
    }

    // =========================================================================
    // Math Evaluation Engine using exp4j
    // =========================================================================

    private fun recalculateAllSteps() {
        val state = _uiState.value
        val steps = state.steps
        val activeId = state.activeStepId
        val activeIdx = state.activeStepIndex
        val cumulativeScope = mutableMapOf<String, Double>()
        cumulativeScope.putAll(CONSTANTS)

        val updatedSteps = steps.mapIndexed { idx, step ->
            val varName = "R${idx + 1}"
            val expr = step.expression.trim()
            val isActive = (step.id == activeId) || (activeIdx == idx)

            if (expr.isEmpty()) {
                step.copy(
                    variableName = varName,
                    result = null,
                    resultFormatted = "—",
                    isValid = true,
                    errorMessage = null
                )
            } else if (step.toolMetadata != null && step.result != null && !isActive) {
                // If it's an imported tool context with pre-calculated result, retain it in scope
                cumulativeScope[varName] = step.result
                cumulativeScope[varName.lowercase(Locale.ROOT)] = step.result
                step.copy(
                    variableName = varName,
                    isValid = true,
                    errorMessage = null
                )
            } else {
                try {
                    val evaluated = evaluateWithScope(expr, cumulativeScope)
                    cumulativeScope[varName] = evaluated
                    cumulativeScope[varName.lowercase(Locale.ROOT)] = evaluated
                    step.copy(
                        variableName = varName,
                        result = evaluated,
                        resultFormatted = formatNumber(evaluated),
                        isValid = true,
                        errorMessage = null
                    )
                } catch (e: Exception) {
                    if (isActive) {
                        // User is actively in-place typing an equation (e.g., partial operator)
                        step.copy(
                            variableName = varName,
                            result = null,
                            resultFormatted = "...",
                            isValid = true,
                            errorMessage = null
                        )
                    } else if (step.result != null) {
                        // Pre-calculated result from dynamic tools with descriptive formulas/units
                        cumulativeScope[varName] = step.result
                        cumulativeScope[varName.lowercase(Locale.ROOT)] = step.result
                        step.copy(
                            variableName = varName,
                            isValid = true,
                            errorMessage = null
                        )
                    } else {
                        step.copy(
                            variableName = varName,
                            result = null,
                            resultFormatted = "Error",
                            isValid = false,
                            errorMessage = e.message
                        )
                    }
                }
            }
        }

        val activeStep = updatedSteps.find { it.id == activeId }
            ?: (if (activeIdx != null && activeIdx in updatedSteps.indices) updatedSteps[activeIdx] else null)
        val currentInput = activeStep?.expression ?: state.currentInput
        val livePreview = if (activeStep != null && activeStep.result != null) {
            activeStep.resultFormatted
        } else {
            ""
        }

        _uiState.update {
            it.copy(
                steps = updatedSteps,
                currentInput = currentInput,
                livePreview = livePreview
            )
        }
    }

    private fun evaluateLivePreview(input: String, existingSteps: List<TapeStep>): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""

        val cumulativeScope = mutableMapOf<String, Double>()
        cumulativeScope.putAll(CONSTANTS)
        existingSteps.forEachIndexed { idx, s ->
            s.result?.let {
                cumulativeScope["R${idx + 1}"] = it
                cumulativeScope["r${idx + 1}"] = it
            }
        }

        return try {
            val res = evaluateWithScope(trimmed, cumulativeScope)
            "= ${formatNumber(res)}"
        } catch (_: Exception) {
            "..."
        }
    }

    private fun evaluateWithScope(expressionStr: String, scope: Map<String, Double>): Double {
        // Normalize scientific and display characters
        val sanitized = expressionStr
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace("π", "pi")

        // Custom Functions
        val lnFunc = object : Function("ln", 1) {
            override fun apply(vararg args: Double): Double = Math.log(args[0])
        }
        val logFunc = object : Function("log", 1) {
            override fun apply(vararg args: Double): Double = Math.log10(args[0])
        }

        // Identify which variables are actually present in the expression
        val activeVariables = scope.keys.filter { varKey ->
            sanitized.contains(varKey, ignoreCase = false)
        }.toSet()

        val builder = ExpressionBuilder(sanitized)
            .functions(lnFunc, logFunc)

        if (activeVariables.isNotEmpty()) {
            builder.variables(activeVariables)
        }

        val expression = builder.build()

        activeVariables.forEach { key ->
            scope[key]?.let { value ->
                expression.setVariable(key, value)
            }
        }

        return expression.evaluate()
    }

    private fun formatNumber(value: Double): String {
        if (value.isNaN()) return "NaN"
        if (value.isInfinite()) return if (value > 0) "∞" else "-∞"
        if (value == 0.0) return "0"

        val abs = Math.abs(value)
        return if (abs >= 1e9 || abs < 1e-4) {
            String.format(Locale.US, "%.5e", value)
                .replace("e+0", "e")
                .replace("e+", "e")
        } else {
            BigDecimal.valueOf(value)
                .setScale(6, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
        }
    }
}
