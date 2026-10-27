package com.example.ui.calculators.ph

import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

object PHCalculatorEngine {

    /**
     * Auto-compute Kw and pKw based on Temperature (°C).
     * Strictly 14.00 (Kw = 1.0e-14) at 25.0°C standard conditions.
     */
    fun getKwAtTemperature(tempC: Double = 25.0): Pair<Double, Double> {
        if (abs(tempC - 25.0) < 0.05) {
            return Pair(1.0e-14, 14.00)
        }
        val T = (tempC + 273.15).coerceAtLeast(1.0) // Kelvin
        val T0 = 298.15 // 25.0 °C reference in Kelvin
        val pKwFromTemp = 14.00 + 4470.99 * ((1.0 / T) - (1.0 / T0)) + 0.01706 * (T - T0)
        val Kw = 10.0.pow(-pKwFromTemp)
        val pKw = -log10(Kw)
        return Pair(Kw, pKw)
    }

    fun pow10(exponent: Double): Double {
        return 10.0.pow(exponent)
    }

    /**
     * Convert from pH to pOH, [H+], [OH-] at given temperature (pKw = 14.00 at 25°C)
     * pOH = pKw - pH
     * [H+] = 10^(-pH)
     * [OH-] = 10^(-pOH)
     */
    fun fromPH(pH: Double, tempC: Double = 25.0): PHConversionResult {
        val (Kw, pKw) = getKwAtTemperature(tempC)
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
     * Convert from pOH to pH, [H+], [OH-] at given temperature (pKw = 14.00 at 25°C)
     * pH = pKw - pOH
     * [H+] = 10^(-pH)
     * [OH-] = 10^(-pOH)
     */
    fun fromPOH(pOH: Double, tempC: Double = 25.0): PHConversionResult {
        val (Kw, pKw) = getKwAtTemperature(tempC)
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
     * Convert from [H+] to pH, pOH, [OH-] at given temperature (pKw = 14.00 at 25°C)
     * pH = -log10([H+])
     * pOH = pKw - pH
     * [OH-] = 10^(-pOH)
     */
    fun fromHConcentration(hConc: Double, tempC: Double = 25.0): PHConversionResult {
        val (Kw, pKw) = getKwAtTemperature(tempC)
        val pH = if (hConc > 0.0) -log10(hConc) else pKw
        val pOH = pKw - pH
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
     * Convert from [OH-] to pH, pOH, [H+] at given temperature (pKw = 14.00 at 25°C)
     * pOH = -log10([OH-])
     * pH = pKw - pOH
     * [H+] = 10^(-pH)
     */
    fun fromOHConcentration(ohConc: Double, tempC: Double = 25.0): PHConversionResult {
        val (Kw, pKw) = getKwAtTemperature(tempC)
        val pOH = if (ohConc > 0.0) -log10(ohConc) else pKw
        val pH = pKw - pOH
        val hConc = 10.0.pow(-pH)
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
     * Strong Acid calculation:
     * 1. [H+] = n * Concentration (C)
     * 2. pH = -log10([H+])
     * 3. pOH = pKw - pH (14.00 - pH at 25°C)
     * 4. [OH-] = 10^(-pOH)
     */
    fun calculateStrongAcid(concentration: Double, proticity: Int, tempC: Double = 25.0): PHConversionResult {
        val (_, pKw) = getKwAtTemperature(tempC)
        val ca = concentration * proticity
        val hConc = if (ca > 0.0) ca else 10.0.pow(-pKw / 2.0)
        val pH = if (hConc > 0.0) -log10(hConc) else pKw / 2.0
        val pOH = pKw - pH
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
     * Strong Base calculation:
     * 1. [OH-] = n * Concentration (C)
     * 2. pOH = -log10([OH-])
     * 3. pH = pKw - pOH (14.00 - pOH at 25°C)
     * 4. [H+] = 10^(-pH)
     */
    fun calculateStrongBase(concentration: Double, basicity: Int, tempC: Double = 25.0): PHConversionResult {
        val (_, pKw) = getKwAtTemperature(tempC)
        val cb = concentration * basicity
        val ohConc = if (cb > 0.0) cb else 10.0.pow(-pKw / 2.0)
        val pOH = if (ohConc > 0.0) -log10(ohConc) else pKw / 2.0
        val pH = pKw - pOH
        val hConc = 10.0.pow(-pH)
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
        val pH = if (hConc > 0.0) -log10(hConc) else pKw / 2.0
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
        val pOH = if (ohConc > 0.0) -log10(ohConc) else pKw / 2.0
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
            String.format(Locale.US, "%.4e", value).replace("e-0", "e-").replace("e+0", "e+")
        } else {
            String.format(Locale.US, "%.5f", value).trimEnd('0').trimEnd('.')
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

    /**
     * Calculate stock volume required to adjust solution to a target pH using a strong acid or base.
     * Uses stoichiometry: V1 * M1 = V2 * M2
     */
    fun calculateStrongTargetAdjustment(
        targetPh: Double,
        targetVolumeMl: Double,
        stockMolarity: Double,
        proticity: Int,
        isAcid: Boolean,
        tempC: Double = 25.0
    ): StrongTargetPhResult? {
        if (targetVolumeMl <= 0.0 || stockMolarity <= 0.0 || proticity <= 0) return null
        val (_, pKw) = getKwAtTemperature(tempC)
        val neutralPH = pKw / 2.0

        var warning: String? = null
        val stockVolumeMl: Double

        if (isAcid) {
            if (targetPh >= neutralPH) {
                warning = "Target pH (${String.format("%.2f", targetPh)}) is neutral or basic. Adding a strong acid in water cannot raise pH above neutral."
            }
            val targetHConc = 10.0.pow(-targetPh)
            val stockEffectiveHConc = stockMolarity * proticity
            stockVolumeMl = (targetVolumeMl * targetHConc) / stockEffectiveHConc
        } else {
            if (targetPh <= neutralPH) {
                warning = "Target pH (${String.format("%.2f", targetPh)}) is neutral or acidic. Adding a strong base in water cannot lower pH below neutral."
            }
            val targetPOH = (pKw - targetPh).coerceAtLeast(0.0)
            val targetOHConc = 10.0.pow(-targetPOH)
            val stockEffectiveOHConc = stockMolarity * proticity
            stockVolumeMl = (targetVolumeMl * targetOHConc) / stockEffectiveOHConc
        }

        if (stockVolumeMl > targetVolumeMl) {
            warning = "Required stock volume (${String.format("%.1f", stockVolumeMl)} mL) exceeds target volume (${String.format("%.1f", targetVolumeMl)} mL). Use a higher stock molarity."
        }

        val waterVolumeMl = (targetVolumeMl - stockVolumeMl).coerceAtLeast(0.0)

        return StrongTargetPhResult(
            targetPh = targetPh,
            targetVolumeMl = targetVolumeMl,
            stockMolarity = stockMolarity,
            proticity = proticity,
            stockVolumeMl = stockVolumeMl,
            waterVolumeMl = waterVolumeMl,
            isAcid = isAcid,
            warningMessage = warning
        )
    }

    /**
     * Calculate volumes of stock acid and stock conjugate base to create a buffer at a target pH.
     * Uses the Henderson-Hasselbalch equation: pH = pKa + log10([Base] / [Acid])
     */
    fun calculateBufferBuilder(
        targetPh: Double,
        pKa: Double,
        targetVolumeMl: Double,
        bufferConcentrationM: Double,
        stockAcidMolarity: Double,
        stockBaseMolarity: Double
    ): BufferBuilderResult? {
        if (targetVolumeMl <= 0.0 || bufferConcentrationM <= 0.0 || stockAcidMolarity <= 0.0 || stockBaseMolarity <= 0.0) return null

        val delta = targetPh - pKa
        val ratioBaseToAcid = 10.0.pow(delta)
        val fractionBase = ratioBaseToAcid / (1.0 + ratioBaseToAcid)
        val fractionAcid = 1.0 / (1.0 + ratioBaseToAcid)

        val totalMoles = bufferConcentrationM * (targetVolumeMl / 1000.0)
        val molesAcid = totalMoles * fractionAcid
        val molesBase = totalMoles * fractionBase

        val acidVolumeMl = (molesAcid / stockAcidMolarity) * 1000.0
        val baseVolumeMl = (molesBase / stockBaseMolarity) * 1000.0
        val waterVolumeMl = (targetVolumeMl - acidVolumeMl - baseVolumeMl).coerceAtLeast(0.0)

        var warning: String? = null
        if (kotlin.math.abs(delta) > 1.0) {
            warning = "Target pH is outside the optimal buffer range (pKa ± 1.0 = ${String.format("%.2f", pKa - 1.0)} to ${String.format("%.2f", pKa + 1.0)}). Buffer capacity will be reduced."
        }
        if (acidVolumeMl + baseVolumeMl > targetVolumeMl) {
            warning = "Total stock volumes (${String.format("%.1f", acidVolumeMl + baseVolumeMl)} mL) exceed target volume (${String.format("%.1f", targetVolumeMl)} mL). Increase stock concentrations."
        }

        return BufferBuilderResult(
            targetPh = targetPh,
            pKa = pKa,
            ratioBaseToAcid = ratioBaseToAcid,
            targetVolumeMl = targetVolumeMl,
            bufferConcentrationM = bufferConcentrationM,
            acidVolumeMl = acidVolumeMl,
            baseVolumeMl = baseVolumeMl,
            waterVolumeMl = waterVolumeMl,
            warningMessage = warning
        )
    }
}

data class StrongTargetPhResult(
    val targetPh: Double,
    val targetVolumeMl: Double,
    val stockMolarity: Double,
    val proticity: Int,
    val stockVolumeMl: Double,
    val waterVolumeMl: Double,
    val isAcid: Boolean,
    val warningMessage: String? = null
)

data class BufferBuilderResult(
    val targetPh: Double,
    val pKa: Double,
    val ratioBaseToAcid: Double,
    val targetVolumeMl: Double,
    val bufferConcentrationM: Double,
    val acidVolumeMl: Double,
    val baseVolumeMl: Double,
    val waterVolumeMl: Double,
    val warningMessage: String? = null
)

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
