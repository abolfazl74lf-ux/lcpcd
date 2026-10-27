package com.example.ui.calculators.eds

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

class EdsViewModel : ViewModel() {

    private val _inputEnergy = MutableStateFlow("")
    val inputEnergy: StateFlow<String> = _inputEnergy.asStateFlow()

    private val _tolerance = MutableStateFlow("0.15")
    val tolerance: StateFlow<String> = _tolerance.asStateFlow()

    private val _filteredLines = MutableStateFlow<List<EdsLine>>(emptyList())
    val filteredLines: StateFlow<List<EdsLine>> = _filteredLines.asStateFlow()

    fun updateInputEnergy(value: String) {
        _inputEnergy.value = value
        filterLines()
    }

    fun updateTolerance(value: String) {
        _tolerance.value = value
        filterLines()
    }

    private fun filterLines() {
        val energy = _inputEnergy.value.toDoubleOrNull()
        val tol = _tolerance.value.toDoubleOrNull()

        if (energy != null && tol != null) {
            val results = edsDatabase.filter {
                abs(it.energyKeV - energy) <= tol
            }.sortedBy {
                abs(it.energyKeV - energy)
            }
            _filteredLines.value = results
        } else {
            _filteredLines.value = emptyList()
        }
    }

    private val edsDatabase = listOf(
        // K-alpha lines
        EdsLine(4, "Be", "Beryllium", "Kα", 0.109),
        EdsLine(5, "B", "Boron", "Kα", 0.183),
        EdsLine(6, "C", "Carbon", "Kα", 0.277),
        EdsLine(7, "N", "Nitrogen", "Kα", 0.392),
        EdsLine(8, "O", "Oxygen", "Kα", 0.525),
        EdsLine(9, "F", "Fluorine", "Kα", 0.677),
        EdsLine(10, "Ne", "Neon", "Kα", 0.848),
        EdsLine(11, "Na", "Sodium", "Kα", 1.041),
        EdsLine(12, "Mg", "Magnesium", "Kα", 1.253),
        EdsLine(13, "Al", "Aluminum", "Kα", 1.486),
        EdsLine(14, "Si", "Silicon", "Kα", 1.739),
        EdsLine(15, "P", "Phosphorus", "Kα", 2.013),
        EdsLine(16, "S", "Sulfur", "Kα", 2.307),
        EdsLine(17, "Cl", "Chlorine", "Kα", 2.621),
        EdsLine(18, "Ar", "Argon", "Kα", 2.956),
        EdsLine(19, "K", "Potassium", "Kα", 3.312),
        EdsLine(20, "Ca", "Calcium", "Kα", 3.690),
        EdsLine(21, "Sc", "Scandium", "Kα", 4.088),
        EdsLine(22, "Ti", "Titanium", "Kα", 4.508),
        EdsLine(23, "V", "Vanadium", "Kα", 4.949),
        EdsLine(24, "Cr", "Chromium", "Kα", 5.411),
        EdsLine(25, "Mn", "Manganese", "Kα", 5.894),
        EdsLine(26, "Fe", "Iron", "Kα", 6.400),
        EdsLine(27, "Co", "Cobalt", "Kα", 6.924),
        EdsLine(28, "Ni", "Nickel", "Kα", 7.478),
        EdsLine(29, "Cu", "Copper", "Kα", 8.040),
        EdsLine(30, "Zn", "Zinc", "Kα", 8.630),
        EdsLine(31, "Ga", "Gallium", "Kα", 9.241),
        EdsLine(32, "Ge", "Germanium", "Kα", 9.871),

        // L-alpha lines
        EdsLine(29, "Cu", "Copper", "Lα", 0.930),
        EdsLine(30, "Zn", "Zinc", "Lα", 1.012),
        EdsLine(31, "Ga", "Gallium", "Lα", 1.098),
        EdsLine(32, "Ge", "Germanium", "Lα", 1.188),
        EdsLine(33, "As", "Arsenic", "Lα", 1.282),
        EdsLine(34, "Se", "Selenium", "Lα", 1.379),
        EdsLine(35, "Br", "Bromine", "Lα", 1.480),
        EdsLine(37, "Rb", "Rubidium", "Lα", 1.694),
        EdsLine(38, "Sr", "Strontium", "Lα", 1.806),
        EdsLine(39, "Y", "Yttrium", "Lα", 1.922),
        EdsLine(40, "Zr", "Zirconium", "Lα", 2.042),
        EdsLine(41, "Nb", "Niobium", "Lα", 2.166),
        EdsLine(42, "Mo", "Molybdenum", "Lα", 2.293),
        EdsLine(44, "Ru", "Ruthenium", "Lα", 2.558),
        EdsLine(45, "Rh", "Rhodium", "Lα", 2.696),
        EdsLine(46, "Pd", "Palladium", "Lα", 2.838),
        EdsLine(47, "Ag", "Silver", "Lα", 2.984),
        EdsLine(48, "Cd", "Cadmium", "Lα", 3.133),
        EdsLine(49, "In", "Indium", "Lα", 3.286),
        EdsLine(50, "Sn", "Tin", "Lα", 3.443),
        EdsLine(51, "Sb", "Antimony", "Lα", 3.604),
        EdsLine(52, "Te", "Tellurium", "Lα", 3.769),
        EdsLine(53, "I", "Iodine", "Lα", 3.937),
        EdsLine(56, "Ba", "Barium", "Lα", 4.465),
        EdsLine(74, "W", "Tungsten", "Lα", 8.396),
        EdsLine(78, "Pt", "Platinum", "Lα", 9.441),
        EdsLine(79, "Au", "Gold", "Lα", 9.712),
        EdsLine(82, "Pb", "Lead", "Lα", 10.550),

        // M-alpha lines
        EdsLine(74, "W", "Tungsten", "Mα", 1.774),
        EdsLine(78, "Pt", "Platinum", "Mα", 2.049),
        EdsLine(79, "Au", "Gold", "Mα", 2.122),
        EdsLine(82, "Pb", "Lead", "Mα", 2.342)
    )
}
