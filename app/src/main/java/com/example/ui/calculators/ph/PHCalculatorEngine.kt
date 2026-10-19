package com.example.ui.calculators.ph

import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

object PHCalculatorEngine {

    /**
     * Auto-compute Kw and pKw based on Temperature (°C) using the Harned and Owen equation
     */
    fun getKwAtTemperature(tempC: Double): Pair<Double, Double> {
        val T = tempC + 273.15 // Kelvin
        // Harned and Owen equation approximation for water autoionization
        val logKw = -(5470.59 / T) + 15.6542 - (0.019813 * T)
        val Kw = 10.0.pow(logKw)
        val pKw = -logKw
        return Pair(Kw, pKw)
    }

    fun pow10(exponent: Double): Double {
        return 10.0.pow(exponent)
    }

    /**
     * Convert from pH to pOH, [H+], [OH-] at given temperature
     */
    fun fromPH(pH: Double, tempC: Double = 25.0): PHConversionResult {
        val (_, pKw) = getKwAtTemperature(tempC)
        val pOH = pKw - pH
        val hConc = 10.0.pow(-pH)
        val ohConc = 10.0.pow(-pOH)
        return PHConversionResult(
            pH = pH,
            pOH = pOH,
            hConcentration = hConc,
            ohConcentration = ohConc,
            pKw = pKw,
            tempC = tempC
        )
    }

    /**
     * Convert from pOH to pH, [H+], [OH-] at given temperature
     */
    fun fromPOH(pOH: Double, tempC: Double = 25.0): PHConversionResult {
        val (_, pKw) = getKwAtTemperature(tempC)
        val pH = pKw - pOH
        val hConc = 10.0.pow(-pH)
        val ohConc = 10.0.pow(-pOH)
        return PHConversionResult(
            pH = pH,
            pOH = pOH,
            hConcentration = hConc,
            ohConcentration = ohConc,
            pKw = pKw,
            tempC = tempC
        )
    }

    /**
     * Convert from [H+] to pH, pOH, [OH-] at given temperature
     */
    fun fromHConcentration(hConc: Double, tempC: Double = 25.0): PHConversionResult {
        val (Kw, pKw) = getKwAtTemperature(tempC)
        val pH = if (hConc > 0.0) -log10(hConc) else 14.0
        val pOH = pKw - pH
        val ohConc = if (hConc > 0.0) Kw / hConc else 0.0
        return PHConversionResult(
            pH = pH,
            pOH = pOH,
            hConcentration = hConc,
            ohConcentration = ohConc,
            pKw = pKw,
            tempC = tempC
        )
    }

    /**
     * Convert from [OH-] to pH, pOH, [H+] at given temperature
     */
    fun fromOHConcentration(ohConc: Double, tempC: Double = 25.0): PHConversionResult {
        val (Kw, pKw) = getKwAtTemperature(tempC)
        val pOH = if (ohConc > 0.0) -log10(ohConc) else 14.0
        val pH = pKw - pOH
        val hConc = if (ohConc > 0.0) Kw / ohConc else 0.0
        return PHConversionResult(
            pH = pH,
            pOH = pOH,
            hConcentration = hConc,
            ohConcentration = ohConc,
            pKw = pKw,
            tempC = tempC
        )
    }

    /**
     * Strong Acid calculation (species proticity n: 1 for HCl, 2 for H2SO4, 3 for H3PO4)
     * [H+] = n * C. If dilute (< 1e-6 M), water autoionization becomes relevant.
     */
    fun calculateStrongAcid(concentration: Double, proticity: Int, tempC: Double = 25.0): PHConversionResult {
        val (Kw, pKw) = getKwAtTemperature(tempC)
        val ca = concentration * proticity
        // For very dilute acids: [H+]^2 - Ca*[H+] - Kw = 0 => [H+] = (Ca + sqrt(Ca^2 + 4*Kw)) / 2
        val hConc = (ca + sqrt(ca * ca + 4.0 * Kw)) / 2.0
        val pH = -log10(hConc)
        val pOH = pKw - pH
        val ohConc = Kw / hConc
        return PHConversionResult(
            pH = pH,
            pOH = pOH,
            hConcentration = hConc,
            ohConcentration = ohConc,
            pKw = pKw,
            tempC = tempC
        )
    }

    /**
     * Strong Base calculation (species basicity n: 1 for NaOH, 2 for Ca(OH)2, etc.)
     * [OH-] = n * C.
     */
    fun calculateStrongBase(concentration: Double, basicity: Int, tempC: Double = 25.0): PHConversionResult {
        val (Kw, pKw) = getKwAtTemperature(tempC)
        val cb = concentration * basicity
        val ohConc = (cb + sqrt(cb * cb + 4.0 * Kw)) / 2.0
        val pOH = -log10(ohConc)
        val pH = pKw - pOH
        val hConc = Kw / ohConc
        return PHConversionResult(
            pH = pH,
            pOH = pOH,
            hConcentration = hConc,
            ohConcentration = ohConc,
            pKw = pKw,
            tempC = tempC
        )
    }

    /**
     * Solve quadratic equation for weak acid dissociation: [H+]^2 + Ka*[H+] - Ka*C = 0
     */
    fun calculateWeakAcid(Ka: Double, concentration: Double, tempC: Double = 25.0): WeakElectrolyteResult {
        val (_, pKw) = getKwAtTemperature(tempC)
        val discriminant = (Ka * Ka) + (4.0 * Ka * concentration)
        val hConc = (-Ka + sqrt(discriminant)) / 2.0
        val pH = if (hConc > 0.0) -log10(hConc) else 7.0
        val pOH = pKw - pH
        val ohConc = 10.0.pow(-pOH)
        val alpha = if (concentration > 0.0) (hConc / concentration) * 100.0 else 0.0
        return WeakElectrolyteResult(
            pH = pH,
            pOH = pOH,
            hConc = hConc,
            ohConc = ohConc,
            degreeOfIonizationPercent = alpha,
            pKw = pKw
        )
    }

    /**
     * Solve quadratic equation for weak base dissociation: [OH-]^2 + Kb*[OH-] - Kb*C = 0
     */
    fun calculateWeakBase(Kb: Double, concentration: Double, tempC: Double = 25.0): WeakElectrolyteResult {
        val (_, pKw) = getKwAtTemperature(tempC)
        val discriminant = (Kb * Kb) + (4.0 * Kb * concentration)
        val ohConc = (-Kb + sqrt(discriminant)) / 2.0
        val pOH = if (ohConc > 0.0) -log10(ohConc) else 7.0
        val pH = pKw - pOH
        val hConc = 10.0.pow(-pH)
        val alpha = if (concentration > 0.0) (ohConc / concentration) * 100.0 else 0.0
        return WeakElectrolyteResult(
            pH = pH,
            pOH = pOH,
            hConc = hConc,
            ohConc = ohConc,
            degreeOfIonizationPercent = alpha,
            pKw = pKw
        )
    }

    fun formatScientific(value: Double): String {
        if (value == 0.0) return "0.0"
        return if (value < 0.001 || value >= 10000.0) {
            String.format("%.4e", value).replace("e-0", "e-").replace("e+0", "e+")
        } else {
            String.format("%.5f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun classifyAcidity(pH: Double, neutralPH: Double = 7.0): Pair<String, Long> {
        return when {
            pH < 3.0 -> Pair("Strongly Acidic", 0xFFDC2626) // Deep Red
            pH < neutralPH - 0.2 -> Pair("Weakly Acidic", 0xFFEA580C) // Orange / Amber
            pH in (neutralPH - 0.2)..(neutralPH + 0.2) -> Pair("Neutral (at T °C)", 0xFF16A34A) // Green
            pH < 11.0 -> Pair("Weakly Basic", 0xFF2563EB) // Blue
            else -> Pair("Strongly Basic", 0xFF7C3AED) // Violet / Purple
        }
    }
}

data class PHConversionResult(
    val pH: Double,
    val pOH: Double,
    val hConcentration: Double,
    val ohConcentration: Double,
    val pKw: Double,
    val tempC: Double
)

data class WeakElectrolyteResult(
    val pH: Double,
    val pOH: Double,
    val hConc: Double,
    val ohConc: Double,
    val degreeOfIonizationPercent: Double,
    val pKw: Double
)

data class WeakSpeciesPreset(
    val name: String,
    val formula: String,
    val isAcid: Boolean,
    val constantVal: Double, // Ka or Kb
    val pKVal: Double
)

val COMMON_WEAK_PRESETS = listOf(
    // Weak acids
    WeakSpeciesPreset("Acetic Acid", "CH3COOH", isAcid = true, constantVal = 1.75e-5, pKVal = 4.76),
    WeakSpeciesPreset("Formic Acid", "HCOOH", isAcid = true, constantVal = 1.77e-4, pKVal = 3.75),
    WeakSpeciesPreset("Benzoic Acid", "C6H5COOH", isAcid = true, constantVal = 6.46e-5, pKVal = 4.19),
    WeakSpeciesPreset("Hydrofluoric Acid", "HF", isAcid = true, constantVal = 6.6e-4, pKVal = 3.18),
    WeakSpeciesPreset("Nitrous Acid", "HNO2", isAcid = true, constantVal = 4.0e-4, pKVal = 3.40),
    WeakSpeciesPreset("Lactic Acid", "C3H6O3", isAcid = true, constantVal = 1.38e-4, pKVal = 3.86),
    // Weak bases
    WeakSpeciesPreset("Ammonium Hydroxide / Ammonia", "NH3·H2O", isAcid = false, constantVal = 1.77e-5, pKVal = 4.75),
    WeakSpeciesPreset("Pyridine", "C5H5N", isAcid = false, constantVal = 1.7e-9, pKVal = 8.77),
    WeakSpeciesPreset("Methylamine", "CH3NH2", isAcid = false, constantVal = 4.4e-4, pKVal = 3.36),
    WeakSpeciesPreset("Aniline", "C6H5NH2", isAcid = false, constantVal = 4.3e-10, pKVal = 9.37),
    WeakSpeciesPreset("Hydrazine", "N2H4", isAcid = false, constantVal = 1.3e-6, pKVal = 5.89)
)

data class PHBenchmark(
    val label: String,
    val pH: Double,
    val description: String
)

val PH_BENCHMARKS = listOf(
    PHBenchmark("Battery Acid", 0.5, "Strong H2SO4"),
    PHBenchmark("Gastric Juice", 1.5, "Stomach HCl"),
    PHBenchmark("Lemon Juice", 2.4, "Citric acid"),
    PHBenchmark("Vinegar", 2.9, "Acetic acid ~5%"),
    PHBenchmark("Black Coffee", 5.0, "Weakly acidic"),
    PHBenchmark("Pure Water", 7.0, "Neutral at 25°C"),
    PHBenchmark("Human Blood", 7.4, "Bicarbonate buffered"),
    PHBenchmark("Seawater", 8.2, "Carbonate equilibrium"),
    PHBenchmark("Baking Soda", 9.0, "NaHCO3 solution"),
    PHBenchmark("Ammonia", 11.5, "Household NH3"),
    PHBenchmark("Bleach", 12.5, "NaOCl alkaline")
)
