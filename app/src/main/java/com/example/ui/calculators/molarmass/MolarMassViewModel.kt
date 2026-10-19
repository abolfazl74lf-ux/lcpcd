package com.example.ui.calculators.molarmass

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MolarMassViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MolarMassState())
    val uiState: StateFlow<MolarMassState> = _uiState.asStateFlow()

    fun updateFormula(newFormula: String) {
        if (newFormula.isBlank()) {
            _uiState.value = _uiState.value.copy(
                formula = newFormula,
                isError = false,
                errorMessage = "",
                totalMass = 0.0,
                elements = emptyList()
            )
            return
        }

        try {
            val counts = parseFormula(newFormula)
            var totalMass = 0.0
            
            // Calculate total mass
            counts.forEach { (symbol, count) ->
                totalMass += (PERIODIC_TABLE[symbol] ?: 0.0) * count
            }

            // Create breakdown
            val elements = counts.map { (symbol, count) ->
                val atomicWeight = PERIODIC_TABLE[symbol] ?: 0.0
                val mass = atomicWeight * count
                val percentage = if (totalMass > 0) (mass / totalMass) * 100 else 0.0
                ElementBreakdown(symbol, ELEMENT_NAMES[symbol] ?: "Unknown", count, atomicWeight, mass, percentage)
            }.sortedByDescending { it.percentage }

            _uiState.value = _uiState.value.copy(
                formula = newFormula,
                isError = false,
                errorMessage = "",
                totalMass = totalMass,
                elements = elements
            )
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                formula = newFormula,
                isError = true,
                errorMessage = e.message ?: "Invalid formula",
                totalMass = 0.0,
                elements = emptyList()
            )
        }
    }

    fun fetchIupacName(smiles: String) {
        if (smiles.isBlank()) {
            _uiState.value = _uiState.value.copy(iupacName = "")
            return
        }
        _uiState.value = _uiState.value.copy(iupacName = "Fetching...")
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val encodedSmiles = java.net.URLEncoder.encode(smiles, "UTF-8")
                val urlStr = "https://pubchem.ncbi.nlm.nih.gov/rest/pug/compound/smiles/$encodedSmiles/property/IUPACName/TXT"
                val url = java.net.URL(urlStr)
                val connection = url.openConnection() as java.net.HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                if (connection.responseCode == 200) {
                    val reader = java.io.BufferedReader(java.io.InputStreamReader(connection.inputStream))
                    val name = reader.readLine()?.trim() ?: "Unknown"
                    reader.close()
                    _uiState.value = _uiState.value.copy(iupacName = name)
                } else {
                    _uiState.value = _uiState.value.copy(iupacName = "Not found")
                }
                connection.disconnect()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(iupacName = "Network Error")
            }
        }
    }

    private fun parseFormula(formula: String): Map<String, Int> {
        // Strip whitespace and split by hydrate indicators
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
                        if (stack.size < 2) throw IllegalArgumentException("Unbalanced brackets")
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
                        var multStr = ""
                        while (j < subFormula.length && subFormula[j].isDigit()) {
                            multStr += subFormula[j]
                            j++
                        }
                        val mult = if (multStr.isNotEmpty()) multStr.toInt() else 1
                        
                        if (!PERIODIC_TABLE.containsKey(elem)) {
                            throw IllegalArgumentException("Unknown element: $elem")
                        }
                        
                        val peekMap = stack.last()
                        peekMap[elem] = peekMap.getOrDefault(elem, 0) + mult
                    }
                    else -> {
                        throw IllegalArgumentException("Invalid character: $c")
                    }
                }
            }
            if (stack.size != 1) throw IllegalArgumentException("Unbalanced brackets")
            
            val partMap = stack.removeLast()
            for ((elem, count) in partMap) {
                totalCounts[elem] = totalCounts.getOrDefault(elem, 0) + count * leadingMultiplier
            }
        }
        
        return totalCounts
    }

    companion object {
        val ELEMENT_NAMES = mapOf(
            "H" to "Hydrogen", "He" to "Helium", "Li" to "Lithium", "Be" to "Beryllium", "B" to "Boron", "C" to "Carbon", "N" to "Nitrogen",
            "O" to "Oxygen", "F" to "Fluorine", "Ne" to "Neon", "Na" to "Sodium", "Mg" to "Magnesium", "Al" to "Aluminum", "Si" to "Silicon",
            "P" to "Phosphorus", "S" to "Sulfur", "Cl" to "Chlorine", "Ar" to "Argon", "K" to "Potassium", "Ca" to "Calcium", "Sc" to "Scandium",
            "Ti" to "Titanium", "V" to "Vanadium", "Cr" to "Chromium", "Mn" to "Manganese", "Fe" to "Iron", "Co" to "Cobalt", "Ni" to "Nickel",
            "Cu" to "Copper", "Zn" to "Zinc", "Ga" to "Gallium", "Ge" to "Germanium", "As" to "Arsenic", "Se" to "Selenium", "Br" to "Bromine",
            "Kr" to "Krypton", "Rb" to "Rubidium", "Sr" to "Strontium", "Y" to "Yttrium", "Zr" to "Zirconium", "Nb" to "Niobium", "Mo" to "Molybdenum",
            "Tc" to "Technetium", "Ru" to "Ruthenium", "Rh" to "Rhodium", "Pd" to "Palladium", "Ag" to "Silver", "Cd" to "Cadmium", "In" to "Indium",
            "Sn" to "Tin", "Sb" to "Antimony", "Te" to "Tellurium", "I" to "Iodine", "Xe" to "Xenon", "Cs" to "Cesium", "Ba" to "Barium",
            "La" to "Lanthanum", "Ce" to "Cerium", "Pr" to "Praseodymium", "Nd" to "Neodymium", "Pm" to "Promethium", "Sm" to "Samarium", "Eu" to "Europium",
            "Gd" to "Gadolinium", "Tb" to "Terbium", "Dy" to "Dysprosium", "Ho" to "Holmium", "Er" to "Erbium", "Tm" to "Thulium", "Yb" to "Ytterbium",
            "Lu" to "Lutetium", "Hf" to "Hafnium", "Ta" to "Tantalum", "W" to "Tungsten", "Re" to "Rhenium", "Os" to "Osmium", "Ir" to "Iridium",
            "Pt" to "Platinum", "Au" to "Gold", "Hg" to "Mercury", "Tl" to "Thallium", "Pb" to "Lead", "Bi" to "Bismuth", "Po" to "Polonium",
            "At" to "Astatine", "Rn" to "Radon", "Fr" to "Francium", "Ra" to "Radium", "Ac" to "Actinium", "Th" to "Thorium", "Pa" to "Protactinium",
            "U" to "Uranium", "Np" to "Neptunium", "Pu" to "Plutonium", "Am" to "Americium", "Cm" to "Curium", "Bk" to "Berkelium", "Cf" to "Californium",
            "Es" to "Einsteinium", "Fm" to "Fermium", "Md" to "Mendelevium", "No" to "Nobelium", "Lr" to "Lawrencium", "Rf" to "Rutherfordium", "Db" to "Dubnium",
            "Sg" to "Seaborgium", "Bh" to "Bohrium", "Hs" to "Hassium", "Mt" to "Meitnerium", "Ds" to "Darmstadtium", "Rg" to "Roentgenium", "Cn" to "Copernicium",
            "Nh" to "Nihonium", "Fl" to "Flerovium", "Mc" to "Moscovium", "Lv" to "Livermorium", "Ts" to "Tennessine", "Og" to "Oganesson"
        )

        val PERIODIC_TABLE = mapOf(
            "H" to 1.008, "He" to 4.0026, "Li" to 6.94, "Be" to 9.0122, "B" to 10.81, "C" to 12.011, "N" to 14.007,
            "O" to 15.999, "F" to 18.998, "Ne" to 20.180, "Na" to 22.990, "Mg" to 24.305, "Al" to 26.982, "Si" to 28.085,
            "P" to 30.974, "S" to 32.06, "Cl" to 35.45, "Ar" to 39.95, "K" to 39.098, "Ca" to 40.078, "Sc" to 44.956,
            "Ti" to 47.867, "V" to 50.942, "Cr" to 51.996, "Mn" to 54.938, "Fe" to 55.845, "Co" to 58.933, "Ni" to 58.693,
            "Cu" to 63.546, "Zn" to 65.38, "Ga" to 69.723, "Ge" to 72.630, "As" to 74.922, "Se" to 78.971, "Br" to 79.904,
            "Kr" to 83.798, "Rb" to 85.468, "Sr" to 87.62, "Y" to 88.906, "Zr" to 91.224, "Nb" to 92.906, "Mo" to 95.95,
            "Tc" to 98.0, "Ru" to 101.07, "Rh" to 102.91, "Pd" to 106.42, "Ag" to 107.87, "Cd" to 112.41, "In" to 114.82,
            "Sn" to 118.71, "Sb" to 121.76, "Te" to 127.60, "I" to 126.90, "Xe" to 131.29, "Cs" to 132.91, "Ba" to 137.33,
            "La" to 138.91, "Ce" to 140.12, "Pr" to 140.91, "Nd" to 144.24, "Pm" to 145.0, "Sm" to 150.36, "Eu" to 151.96,
            "Gd" to 157.25, "Tb" to 158.93, "Dy" to 162.50, "Ho" to 164.93, "Er" to 167.26, "Tm" to 168.93, "Yb" to 173.05,
            "Lu" to 174.97, "Hf" to 178.49, "Ta" to 180.95, "W" to 183.84, "Re" to 186.21, "Os" to 190.23, "Ir" to 192.22,
            "Pt" to 195.08, "Au" to 196.97, "Hg" to 200.59, "Tl" to 204.38, "Pb" to 207.2, "Bi" to 208.98, "Po" to 209.0,
            "At" to 210.0, "Rn" to 222.0, "Fr" to 223.0, "Ra" to 226.0, "Ac" to 227.0, "Th" to 232.04, "Pa" to 231.04,
            "U" to 238.03, "Np" to 237.0, "Pu" to 244.0, "Am" to 243.0, "Cm" to 247.0, "Bk" to 247.0, "Cf" to 251.0,
            "Es" to 252.0, "Fm" to 257.0, "Md" to 258.0, "No" to 259.0, "Lr" to 266.0, "Rf" to 267.0, "Db" to 268.0,
            "Sg" to 269.0, "Bh" to 270.0, "Hs" to 277.0, "Mt" to 278.0, "Ds" to 281.0, "Rg" to 282.0, "Cn" to 285.0,
            "Nh" to 286.0, "Fl" to 289.0, "Mc" to 290.0, "Lv" to 293.0, "Ts" to 294.0, "Og" to 294.0
        )
    }
}

data class ElementBreakdown(
    val symbol: String,
    val name: String,
    val count: Int,
    val atomicWeight: Double,
    val mass: Double,
    val percentage: Double
)

data class MolarMassState(
    val formula: String = "",
    val isError: Boolean = false,
    val errorMessage: String = "",
    val totalMass: Double = 0.0,
    val iupacName: String = "",
    val elements: List<ElementBreakdown> = emptyList()
)
