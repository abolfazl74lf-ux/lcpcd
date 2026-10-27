package com.example.ui.calculators.universalstoichiometry

import java.util.UUID

enum class MassUnit(val label: String, val factorToGrams: Double) {
    GRAMS("g", 1.0),
    MILLIGRAMS("mg", 1e-3),
    KILOGRAMS("kg", 1e3),
    MICROGRAMS("µg", 1e-6),
    POUNDS("lb", 453.59237),
    OUNCES("oz", 28.349523125)
}

enum class MolarUnit(val label: String, val factorToMol: Double) {
    MOLES("mol", 1.0),
    MILLIMOLES("mmol", 1e-3),
    MICROMOLES("µmol", 1e-6),
    KILOMOLES("kmol", 1e3)
}

enum class ParticleMode(val label: String) {
    MOLECULES("Molecules / Formula Units"),
    TOTAL_ATOMS("Total Atoms")
}

enum class GasCondition(val label: String) {
    STP("STP (0°C, 1 atm)"),
    RTP("RTP (25°C, 1 atm)"),
    CUSTOM("Custom (P, T)")
}

enum class GasVolumeUnit(val label: String, val factorToLiters: Double) {
    LITERS("L", 1.0),
    MILLILITERS("mL", 1e-3),
    CUBIC_METERS("m³", 1000.0),
    CUBIC_CENTIMETERS("cm³", 1e-3)
}

enum class PressureUnit(val label: String, val factorToAtm: Double) {
    ATM("atm", 1.0),
    KPA("kPa", 0.00986923267),
    BAR("bar", 0.986923267),
    MMHG("mmHg / Torr", 1.0 / 760.0)
}

enum class TemperatureUnit(val label: String) {
    CELSIUS("°C"),
    KELVIN("K")
}

enum class SolutionCardMode(val label: String) {
    SOLUTION_CONCENTRATION("Solution Molarity (M, mM)"),
    PURE_LIQUID("Pure Liquid Volume & Density")
}

enum class ConcentrationUnit(val label: String, val factorToMolar: Double) {
    MOLAR("M", 1.0),
    MILLIMOLAR("mM", 1e-3)
}

enum class SolutionVolumeUnit(val label: String, val factorToLiters: Double) {
    MILLILITERS("mL", 1e-3),
    LITERS("L", 1.0),
    MICROLITERS("µL", 1e-6)
}

data class ElementBreakdownItem(
    val symbol: String,
    val name: String,
    val count: Int,
    val atomicWeight: Double,
    val massPercentage: Double,
    val massGrams: Double,
    val atomCount: Double
)

data class ChemicalPreset(
    val name: String,
    val formula: String,
    val description: String
)

object UniversalStoichiometryData {
    const val AVOGADRO_CONSTANT = 6.02214076e23
    const val GAS_CONSTANT_R = 0.082057366080960 // L * atm / (mol * K)

    val PRESETS = listOf(
        ChemicalPreset("Water", "H2O", "Universal polar solvent"),
        ChemicalPreset("Sodium Chloride", "NaCl", "Table salt"),
        ChemicalPreset("Sulfuric Acid", "H2SO4", "Strong diprotic mineral acid"),
        ChemicalPreset("Glucose", "C6H12O6", "Simple carbohydrate / dextrose"),
        ChemicalPreset("Sodium Hydroxide", "NaOH", "Caustic soda base"),
        ChemicalPreset("Ethanol", "C2H5OH", "Common alcohol / reagent solvent"),
        ChemicalPreset("Hydrochloric Acid", "HCl", "Monoprotic acid"),
        ChemicalPreset("Calcium Carbonate", "CaCO3", "Limestone / antacid"),
        ChemicalPreset("Methane", "CH4", "Alkanic gas"),
        ChemicalPreset("Ammonia", "NH3", "Volatile amine gas"),
        ChemicalPreset("Carbon Dioxide", "CO2", "Greenhouse gas / dry ice"),
        ChemicalPreset("Acetone", "C3H6O", "Laboratory cleaning solvent")
    )
}
