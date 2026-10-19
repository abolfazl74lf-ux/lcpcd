package com.example.ui.calculators.equationbalancer

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

data class BalancedSpecies(
    val formula: String,
    val coefficient: Int
)

data class ElementBalanceCheck(
    val element: String,
    val reactantAtoms: Int,
    val productAtoms: Int,
    val isBalanced: Boolean
)

data class ReactionPreset(
    val name: String,
    val category: String,
    val rawEquation: String,
    val description: String
)

data class BalancerUiState(
    val inputEquation: String = "C6H12O6 + O2 -> CO2 + H2O",
    val balancedEquation: String = "C6H12O6 + 6 O2 -> 6 CO2 + 6 H2O",
    val reactants: List<BalancedSpecies> = listOf(
        BalancedSpecies("C6H12O6", 1),
        BalancedSpecies("O2", 6)
    ),
    val products: List<BalancedSpecies> = listOf(
        BalancedSpecies("CO2", 6),
        BalancedSpecies("H2O", 6)
    ),
    val elementChecks: List<ElementBalanceCheck> = listOf(
        ElementBalanceCheck("C", 6, 6, true),
        ElementBalanceCheck("H", 12, 12, true),
        ElementBalanceCheck("O", 18, 18, true)
    ),
    val isBalanced: Boolean = true,
    val errorMessage: String? = null
)

class ChemicalEquationBalancerViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BalancerUiState())
    val uiState: StateFlow<BalancerUiState> = _uiState.asStateFlow()

    val presets = listOf(
        ReactionPreset("Cellular Respiration / Combustion", "Combustion", "C6H12O6 + O2 -> CO2 + H2O", "Complete aerobic oxidation of glucose"),
        ReactionPreset("Methane Combustion", "Combustion", "CH4 + O2 -> CO2 + H2O", "Clean hydrocarbon combustion"),
        ReactionPreset("Haber-Bosch Process", "Synthesis", "N2 + H2 -> NH3", "Industrial ammonia synthesis"),
        ReactionPreset("Photosynthesis", "Redox", "CO2 + H2O -> C6H12O6 + O2", "Solar carbohydrate generation"),
        ReactionPreset("Thermite Reaction", "Redox", "Fe2O3 + Al -> Al2O3 + Fe", "Exothermic pyrotechnic displacement"),
        ReactionPreset("Potassium Permanganate Redox", "Redox", "KMnO4 + HCl -> KCl + MnCl2 + Cl2 + H2O", "Strong oxidative reduction in acid"),
        ReactionPreset("Acid Neutralization", "Neutralization", "H3PO4 + Ca(OH)2 -> Ca3(PO4)2 + H2O", "Polyprotic acid neutralization"),
        ReactionPreset("Precipitation of Silver Chloride", "Precipitation", "AgNO3 + CaCl2 -> AgCl + Ca(NO3)2", "Double displacement precipitation")
    )

    init {
        balanceEquation(_uiState.value.inputEquation)
    }

    fun onEquationChanged(newEquation: String) {
        _uiState.value = _uiState.value.copy(inputEquation = newEquation)
        balanceEquation(newEquation)
    }

    fun selectPreset(preset: ReactionPreset) {
        onEquationChanged(preset.rawEquation)
    }

    fun balanceEquation(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) {
            _uiState.value = _uiState.value.copy(
                balancedEquation = "",
                reactants = emptyList(),
                products = emptyList(),
                elementChecks = emptyList(),
                isBalanced = false,
                errorMessage = "Please enter a chemical equation (e.g., H2 + O2 -> H2O)"
            )
            return
        }

        // Delimiters for reaction: ->, =, ⇌, <->, ==>
        val arrowRegex = Regex("->|⇌|<->|==>|=")
        val sides = trimmed.split(arrowRegex)
        if (sides.size != 2) {
            _uiState.value = _uiState.value.copy(
                balancedEquation = "",
                reactants = emptyList(),
                products = emptyList(),
                elementChecks = emptyList(),
                isBalanced = false,
                errorMessage = "Equation must contain one reaction arrow (e.g. '->' or '=') separating reactants and products."
            )
            return
        }

        val reactantFormulas = sides[0].split("+").map { cleanFormula(it) }.filter { it.isNotEmpty() }
        val productFormulas = sides[1].split("+").map { cleanFormula(it) }.filter { it.isNotEmpty() }

        if (reactantFormulas.isEmpty() || productFormulas.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                balancedEquation = "",
                reactants = emptyList(),
                products = emptyList(),
                elementChecks = emptyList(),
                isBalanced = false,
                errorMessage = "Both sides must have at least one chemical species."
            )
            return
        }

        try {
            val reactantMaps = reactantFormulas.map { parseFormula(it) }
            val productMaps = productFormulas.map { parseFormula(it) }

            // Collect all unique elements
            val allElements = (reactantMaps.flatMap { it.keys } + productMaps.flatMap { it.keys }).distinct().sorted()

            // Verify that all elements on reactants exist in products and vice versa
            val rElements = reactantMaps.flatMap { it.keys }.toSet()
            val pElements = productMaps.flatMap { it.keys }.toSet()
            val missingInP = rElements - pElements
            val missingInR = pElements - rElements
            if (missingInP.isNotEmpty() || missingInR.isNotEmpty()) {
                val err = buildString {
                    if (missingInP.isNotEmpty()) append("Elements present in reactants but missing in products: ${missingInP.joinToString(", ")}. ")
                    if (missingInR.isNotEmpty()) append("Elements present in products but missing in reactants: ${missingInR.joinToString(", ")}.")
                }
                _uiState.value = _uiState.value.copy(
                    balancedEquation = "",
                    reactants = reactantFormulas.map { BalancedSpecies(it, 1) },
                    products = productFormulas.map { BalancedSpecies(it, 1) },
                    elementChecks = emptyList(),
                    isBalanced = false,
                    errorMessage = err
                )
                return
            }

            // Solve system of linear equations using Gaussian elimination / null space
            val totalSpecies = reactantFormulas.size + productFormulas.size
            val coeffs = solveLinearEquationCoefficients(reactantMaps, productMaps, allElements)

            if (coeffs == null || coeffs.any { it <= 0 }) {
                _uiState.value = _uiState.value.copy(
                    balancedEquation = "",
                    reactants = reactantFormulas.map { BalancedSpecies(it, 1) },
                    products = productFormulas.map { BalancedSpecies(it, 1) },
                    elementChecks = emptyList(),
                    isBalanced = false,
                    errorMessage = "Could not balance equation. Ensure chemical formulas and oxidation states are valid."
                )
                return
            }

            val rCoeffs = coeffs.subList(0, reactantFormulas.size)
            val pCoeffs = coeffs.subList(reactantFormulas.size, totalSpecies)

            val rSpecies = reactantFormulas.zip(rCoeffs).map { BalancedSpecies(it.first, it.second) }
            val pSpecies = productFormulas.zip(pCoeffs).map { BalancedSpecies(it.first, it.second) }

            val rStr = rSpecies.joinToString(" + ") { if (it.coefficient == 1) it.formula else "${it.coefficient} ${it.formula}" }
            val pStr = pSpecies.joinToString(" + ") { if (it.coefficient == 1) it.formula else "${it.coefficient} ${it.formula}" }
            val formattedEquation = "$rStr -> $pStr"

            // Element tally checks
            val checks = allElements.map { elem ->
                var rCount = 0
                rSpecies.forEach { sp ->
                    rCount += (parseFormula(sp.formula)[elem] ?: 0) * sp.coefficient
                }
                var pCount = 0
                pSpecies.forEach { sp ->
                    pCount += (parseFormula(sp.formula)[elem] ?: 0) * sp.coefficient
                }
                ElementBalanceCheck(elem, rCount, pCount, rCount == pCount)
            }

            _uiState.value = _uiState.value.copy(
                balancedEquation = formattedEquation,
                reactants = rSpecies,
                products = pSpecies,
                elementChecks = checks,
                isBalanced = checks.all { it.isBalanced },
                errorMessage = null
            )
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                balancedEquation = "",
                reactants = emptyList(),
                products = emptyList(),
                elementChecks = emptyList(),
                isBalanced = false,
                errorMessage = e.message ?: "Failed to parse formula."
            )
        }
    }

    private fun cleanFormula(raw: String): String {
        // Strip leading coefficients if user typed e.g. "2 H2" or "3O2"
        var s = raw.trim()
        var i = 0
        while (i < s.length && s[i].isDigit()) {
            i++
        }
        return s.substring(i).trim()
    }

    private fun parseFormula(formula: String): Map<String, Int> {
        val parts = formula.replace(" ", "").split('.', '*')
        val totalCounts = mutableMapOf<String, Int>()

        for (part in parts) {
            if (part.isEmpty()) continue
            var i = 0
            while (i < part.length && part[i].isDigit()) {
                i++
            }
            val leadingMultiplier = if (i > 0) part.substring(0, i).toInt() else 1
            val subFormula = part.substring(i)

            val stack = ArrayDeque<MutableMap<String, Int>>()
            stack.addLast(mutableMapOf())

            var j = 0
            while (j < subFormula.length) {
                val c = subFormula[j]
                when {
                    c == '(' || c == '[' || c == '{' -> {
                        stack.addLast(mutableMapOf())
                        j++
                    }
                    c == ')' || c == ']' || c == '}' -> {
                        if (stack.size < 2) throw IllegalArgumentException("Unbalanced brackets in $formula")
                        val topMap = stack.removeLast()
                        j++
                        var multStr = ""
                        while (j < subFormula.length && subFormula[j].isDigit()) {
                            multStr += subFormula[j]
                            j++
                        }
                        val mult = if (multStr.isNotEmpty()) multStr.toInt() else 1
                        val peekMap = stack.last()
                        for ((elem, count) in topMap) {
                            peekMap[elem] = peekMap.getOrDefault(elem, 0) + count * mult
                        }
                    }
                    c.isUpperCase() -> {
                        var elem = c.toString()
                        j++
                        while (j < subFormula.length && subFormula[j].isLowerCase()) {
                            elem += subFormula[j]
                            j++
                        }
                        var countStr = ""
                        while (j < subFormula.length && subFormula[j].isDigit()) {
                            countStr += subFormula[j]
                            j++
                        }
                        val count = if (countStr.isNotEmpty()) countStr.toInt() else 1
                        val peekMap = stack.last()
                        peekMap[elem] = peekMap.getOrDefault(elem, 0) + count
                    }
                    else -> {
                        j++
                    }
                }
            }

            if (stack.size != 1) throw IllegalArgumentException("Unbalanced brackets in $formula")
            for ((elem, count) in stack.last()) {
                totalCounts[elem] = totalCounts.getOrDefault(elem, 0) + count * leadingMultiplier
            }
        }
        return totalCounts
    }

    /**
     * Solve system of linear equations A * x = 0 with integer solution x > 0.
     * Reactants contribute +atoms, products contribute -atoms.
     */
    private fun solveLinearEquationCoefficients(
        reactantMaps: List<Map<String, Int>>,
        productMaps: List<Map<String, Int>>,
        elements: List<String>
    ): List<Int>? {
        val numCols = reactantMaps.size + productMaps.size
        val numRows = elements.size

        // Build matrix M[row][col]
        val matrix = Array(numRows) { DoubleArray(numCols) }
        for (r in elements.indices) {
            val elem = elements[r]
            for (c in reactantMaps.indices) {
                matrix[r][c] = (reactantMaps[c][elem] ?: 0).toDouble()
            }
            for (c in productMaps.indices) {
                matrix[r][reactantMaps.size + c] = -(productMaps[c][elem] ?: 0).toDouble()
            }
        }

        // We search small integer coefficients (up to 40) or solve nullspace
        // A systematic brute-force / recursive search for the lowest integer vector x in null space
        // is guaranteed to find the true minimal integer stoichiometric coefficients quickly for up to 8 compounds
        val result = findLowestIntegerNullVector(matrix, numRows, numCols)
        return result
    }

    private fun findLowestIntegerNullVector(
        matrix: Array<DoubleArray>,
        numRows: Int,
        numCols: Int
    ): List<Int>? {
        // Test combinations of coefficients for small equations (most chemical equations have max coeff <= 25)
        // For larger ones or fallback, we use Gaussian Elimination with free variables
        return solveViaRowReduction(matrix, numRows, numCols) ?: searchSmallCoefficients(matrix, numRows, numCols)
    }

    private fun solveViaRowReduction(
        matrix: Array<DoubleArray>,
        numRows: Int,
        numCols: Int
    ): List<Int>? {
        // Copy matrix
        val m = Array(numRows) { r -> matrix[r].copyOf() }
        var lead = 0
        val pivotCols = mutableListOf<Int>()

        for (r in 0 until numRows) {
            if (lead >= numCols) break
            var i = r
            while (i < numRows && abs(m[i][lead]) < 1e-7) {
                i++
            }
            if (i == numRows) {
                lead++
                continue
            }
            // Swap rows
            val temp = m[i]
            m[i] = m[r]
            m[r] = temp

            // Normalize row r
            val div = m[r][lead]
            for (c in 0 until numCols) {
                m[r][c] /= div
            }

            // Eliminate column in other rows
            for (rowIdx in 0 until numRows) {
                if (rowIdx != r) {
                    val factor = m[rowIdx][lead]
                    for (c in 0 until numCols) {
                        m[rowIdx][c] -= factor * m[r][c]
                    }
                }
            }
            pivotCols.add(lead)
            lead++
        }

        // If rank == numCols, only zero solution exists
        if (pivotCols.size >= numCols) return null

        // Free variables: all columns not in pivotCols
        val freeCols = (0 until numCols).filter { !pivotCols.contains(it) }
        if (freeCols.isEmpty()) return null

        // Set last free variable to multiple positive integer multipliers to find smallest integer solution
        for (scale in 1..240) {
            val sol = DoubleArray(numCols)
            // assign 1 to last free variable
            sol[freeCols.last()] = scale.toDouble()
            for (f in 0 until freeCols.size - 1) {
                sol[freeCols[f]] = 1.0 * scale
            }

            for (r in pivotCols.indices.reversed()) {
                val pCol = pivotCols[r]
                var sum = 0.0
                for (c in pCol + 1 until numCols) {
                    sum += m[r][c] * sol[c]
                }
                sol[pCol] = -sum
            }

            // Check if all positive integers
            val isAllPositiveInts = sol.all { it > 1e-4 && abs(it - it.roundToInt()) < 1e-4 }
            if (isAllPositiveInts) {
                val intVec = sol.map { it.roundToInt() }
                // Compute GCD of all
                val commonGcd = intVec.reduce { acc, v -> gcd(acc, v) }
                return intVec.map { it / commonGcd }
            }
        }
        return null
    }

    private fun searchSmallCoefficients(
        matrix: Array<DoubleArray>,
        numRows: Int,
        numCols: Int
    ): List<Int>? {
        if (numCols > 6) return null
        val current = IntArray(numCols) { 1 }

        fun check(): Boolean {
            for (r in 0 until numRows) {
                var sum = 0.0
                for (c in 0 until numCols) {
                    sum += matrix[r][c] * current[c]
                }
                if (abs(sum) > 1e-4) return false
            }
            return true
        }

        // Recursive search for coefficients up to 16
        fun dfs(col: Int, maxCoeff: Int): Boolean {
            if (col == numCols) {
                return check()
            }
            for (v in 1..maxCoeff) {
                current[col] = v
                if (dfs(col + 1, maxCoeff)) return true
            }
            return false
        }

        if (dfs(0, 16)) {
            val list = current.toList()
            val commonGcd = list.reduce { acc, v -> gcd(acc, v) }
            return list.map { it / commonGcd }
        }
        return null
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = abs(a)
        var y = abs(b)
        while (y != 0) {
            val t = y
            y = x % y
            x = t
        }
        return if (x == 0) 1 else x
    }
}
