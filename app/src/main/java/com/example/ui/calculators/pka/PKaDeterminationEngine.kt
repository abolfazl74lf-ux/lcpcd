package com.example.ui.calculators.pka

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow

object PKaDeterminationEngine {

    const val GAS_CONSTANT_KJ = 8.314462618e-3 // kJ / (mol * K)
    const val STANDARD_PKW_25C = 14.00
    const val STANDARD_KW_25C = 1.0e-14

    /**
     * Compute Kw and pKw at temperature (°C).
     * Strictly pKw = 14.00 (Kw = 1.0e-14, pKw = -log10(Kw)) at 25.0 °C standard conditions.
     */
    fun getKwAtTemperature(tempC: Double = 25.0): Pair<Double, Double> {
        if (abs(tempC - 25.0) < 0.05) {
            return Pair(STANDARD_KW_25C, STANDARD_PKW_25C)
        }
        val T = (tempC + 273.15).coerceAtLeast(1.0) // Kelvin
        val T0 = 298.15 // 25.0 °C reference in Kelvin
        // Temperature-dependent empirical relation anchored at pKw(25.0 °C) = 14.00:
        val pKwFromTemp = STANDARD_PKW_25C + 4470.99 * ((1.0 / T) - (1.0 / T0)) + 0.01706 * (T - T0)
        val Kw = 10.0.pow(-pKwFromTemp)
        val pKw = -log10(Kw)
        return Pair(Kw, pKw)
    }

    fun pow10(exponent: Double): Double = 10.0.pow(exponent)

    fun formatScientific(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "N/A"
        if (value == 0.0) return "0.0"
        return if (value < 0.001 || value >= 10000.0) {
            String.format(Locale.US, "%.4e", value).replace("e-0", "e-").replace("e+0", "e+")
        } else {
            String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    // ==========================================
    // 1. Direct Equilibrium & pH Method
    // ==========================================
    data class DirectPHResult(
        val Ka: Double,
        val pKa: Double,
        val pKb: Double,
        val hConc: Double,
        val ionizationDegreePct: Double,
        val pKw: Double
    )

    fun calcPkaFromPH(
        initialConcentration: Double,
        measuredPH: Double,
        tempC: Double = 25.0
    ): Result<DirectPHResult> {
        if (initialConcentration <= 0.0) {
            return Result.failure(IllegalArgumentException("Initial concentration must be greater than 0."))
        }
        val hConc = 10.0.pow(-measuredPH)
        if (hConc >= initialConcentration) {
            return Result.failure(
                IllegalArgumentException("Measured [H⁺] (${formatScientific(hConc)} M) exceeds or equals initial concentration ($initialConcentration M). The acid appears fully dissociated or concentration is too low.")
            )
        }
        val Ka = (hConc * hConc) / (initialConcentration - hConc)
        val pKa = -log10(Ka)
        val (_, pKw) = getKwAtTemperature(tempC)
        val pKb = pKw - pKa
        val alphaPct = (hConc / initialConcentration) * 100.0

        return Result.success(
            DirectPHResult(
                Ka = Ka,
                pKa = pKa,
                pKb = pKb,
                hConc = hConc,
                ionizationDegreePct = alphaPct,
                pKw = pKw
            )
        )
    }

    // ==========================================
    // 1b. Titration Half-Neutralization Point Helper
    // ==========================================
    data class TitrationHalfPointResult(
        val halfVolume: Double,
        val pKa: Double,
        val Ka: Double,
        val pKb: Double,
        val pKw: Double = STANDARD_PKW_25C
    )

    fun calcPkaFromTitrationHalfPoint(
        vEquiv: Double,
        halfV_pH: Double,
        tempC: Double = 25.0
    ): Result<TitrationHalfPointResult> {
        if (vEquiv <= 0.0) {
            return Result.failure(IllegalArgumentException("Equivalence volume must be greater than 0 mL."))
        }
        val halfVolume = vEquiv / 2.0
        val pKa = halfV_pH
        val Ka = 10.0.pow(-pKa)
        val (_, pKw) = getKwAtTemperature(tempC)
        val pKb = pKw - pKa

        return Result.success(
            TitrationHalfPointResult(
                halfVolume = halfVolume,
                pKa = pKa,
                Ka = Ka,
                pKb = pKb,
                pKw = pKw
            )
        )
    }

    // ==========================================
    // 2. Spectrophotometric (UV-Vis) Method
    // Formula: pKa = pH - log10((A - A_HA) / (A_A_minus - A))
    // ==========================================
    data class UVVisResult(
        val pKa: Double,
        val Ka: Double,
        val pKb: Double,
        val logRatio: Double,
        val alphaPct: Double,
        val pKw: Double = STANDARD_PKW_25C
    )

    fun calcPkaFromSpectrophotometry(
        pH: Double,
        absorbanceHA: Double,
        absorbanceAminus: Double,
        absorbanceIntermediate: Double,
        tempC: Double = 25.0
    ): Result<UVVisResult> {
        val num = absorbanceIntermediate - absorbanceHA
        val den = absorbanceAminus - absorbanceIntermediate

        if (absorbanceHA == absorbanceAminus) {
            return Result.failure(IllegalArgumentException("A_HA and A_A⁻ cannot be identical (no spectral difference)."))
        }

        // Must be in intermediate range: either A_HA < A < A_A- or A_A- < A < A_HA
        if ((num * den) <= 0.0) {
            return Result.failure(
                IllegalArgumentException(
                    "Intermediate absorbance ($absorbanceIntermediate) must strictly lie between pure HA ($absorbanceHA) and pure A⁻ ($absorbanceAminus)."
                )
            )
        }

        val ratio = num / den
        val logRatio = log10(ratio)
        val pKa = pH - logRatio
        val Ka = 10.0.pow(-pKa)
        val (_, pKw) = getKwAtTemperature(tempC)
        val pKb = pKw - pKa
        val totalDelta = absorbanceAminus - absorbanceHA
        val alphaPct = ((absorbanceIntermediate - absorbanceHA) / totalDelta).coerceIn(0.0, 1.0) * 100.0

        return Result.success(
            UVVisResult(
                pKa = pKa,
                Ka = Ka,
                pKb = pKb,
                logRatio = logRatio,
                alphaPct = alphaPct,
                pKw = pKw
            )
        )
    }

    // ==========================================
    // 3. Conductometric Method (Ostwald Dilution Law)
    // alpha = Lambda_m / Lambda_m0
    // Ka = (C * alpha^2) / (1 - alpha)
    // ==========================================
    data class ConductometryResult(
        val alpha: Double,
        val dissociationPercent: Double,
        val Ka: Double,
        val pKa: Double,
        val pKb: Double,
        val pKw: Double = STANDARD_PKW_25C
    )

    fun calcPkaFromConductivity(
        concentration: Double,
        molarConductivity: Double,
        limitingConductivity: Double,
        tempC: Double = 25.0
    ): Result<ConductometryResult> {
        if (concentration <= 0.0) {
            return Result.failure(IllegalArgumentException("Concentration must be greater than 0."))
        }
        if (molarConductivity <= 0.0 || limitingConductivity <= 0.0) {
            return Result.failure(IllegalArgumentException("Conductivity values must be positive numbers."))
        }
        if (molarConductivity >= limitingConductivity) {
            return Result.failure(
                IllegalArgumentException("Molar conductivity (Λm = $molarConductivity) must be strictly less than limiting molar conductivity (Λ₀ = $limitingConductivity).")
            )
        }

        val alpha = molarConductivity / limitingConductivity
        val Ka = (concentration * alpha * alpha) / (1.0 - alpha)
        val pKa = -log10(Ka)
        val (_, pKw) = getKwAtTemperature(tempC)
        val pKb = pKw - pKa

        return Result.success(
            ConductometryResult(
                alpha = alpha,
                dissociationPercent = alpha * 100.0,
                Ka = Ka,
                pKa = pKa,
                pKb = pKb,
                pKw = pKw
            )
        )
    }

    // ==========================================
    // 4. Thermodynamic Method (Standard Gibbs Free Energy)
    // DeltaG° = -RT ln(Ka) = 2.303 * R * T * pKa
    // pKa = DeltaG° / (2.303 * R * T)
    // ==========================================
    data class ThermodynamicResult(
        val pKa: Double,
        val Ka: Double,
        val pKb: Double,
        val tKelvin: Double,
        val pKw: Double = STANDARD_PKW_25C
    )

    fun calcPkaFromThermodynamics(
        deltaG_kJ: Double,
        tempC: Double = 25.0
    ): Result<ThermodynamicResult> {
        val tKelvin = tempC + 273.15
        if (tKelvin <= 0.0) {
            return Result.failure(IllegalArgumentException("Temperature in Kelvin must be > 0 K."))
        }

        // pKa = DeltaG° / (ln(10) * R * T)
        val pKa = deltaG_kJ / (ln(10.0) * GAS_CONSTANT_KJ * tKelvin)
        val Ka = 10.0.pow(-pKa)
        val (_, pKw) = getKwAtTemperature(tempC)
        val pKb = pKw - pKa

        return Result.success(
            ThermodynamicResult(
                pKa = pKa,
                Ka = Ka,
                pKb = pKb,
                tKelvin = tKelvin,
                pKw = pKw
            )
        )
    }
}

// Preset and benchmark models
data class PKaPreset(
    val name: String,
    val formula: String,
    val description: String,
    val expectedPka: Double
)

val PKA_REFERENCE_PRESETS = listOf(
    PKaPreset("Hydrochloric Acid", "HCl", "Strong mineral acid", -6.3),
    PKaPreset("Trifluoroacetic Acid", "CF3COOH", "Strong organic acid", 0.23),
    PKaPreset("Phosphoric Acid (pK1)", "H3PO4", "Triprotic inorganic acid", 2.15),
    PKaPreset("Formic Acid", "HCOOH", "Simple carboxylic acid", 3.75),
    PKaPreset("Lactic Acid", "C3H6O3", "Alpha-hydroxy carboxylic acid", 3.86),
    PKaPreset("Benzoic Acid", "C6H5COOH", "Aromatic carboxylic acid", 4.19),
    PKaPreset("Acetic Acid", "CH3COOH", "Standard weak carboxylic acid", 4.76),
    PKaPreset("Carbonic Acid (pK1)", "H2CO3", "Bicarbonate equilibrium", 6.35),
    PKaPreset("4-Nitrophenol", "O2N-C6H4-OH", "Chromophoric phenol", 7.15),
    PKaPreset("Phenol Red (pK)", "C19H14O5S", "Triarylmethane pH indicator", 7.90),
    PKaPreset("Ammonium (pK_a)", "NH4+", "Conjugate acid of ammonia", 9.25),
    PKaPreset("Phenol", "C6H5OH", "Aromatic weak acid", 9.99),
    PKaPreset("Water", "H2O", "Amphoteric solvent autoionization", 14.00)
)
