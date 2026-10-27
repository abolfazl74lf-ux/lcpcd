package com.example.ui.calculators.phadjuster

import java.util.Locale
import kotlin.math.pow

enum class PhAdjustmentAgentType(val label: String) {
    ACID("Acid"),
    BASE("Base"),
    NONE("None")
}

data class TargetPhAdjustmentResult(
    val initialVolumeMl: Double,
    val initialPh: Double,
    val targetPh: Double,
    val stockMolarity: Double,
    val agentType: PhAdjustmentAgentType,
    val volumeLiters: Double,
    val volumeMl: Double,
    val volumeUl: Double,
    val finalVolumeMl: Double,
    val targetIonConcentration: Double,
    val initialIonConcentration: Double,
    val errorMessage: String? = null,
    // Buffered solution details
    val isBuffered: Boolean = false,
    val bufferName: String? = null,
    val bufferPka: Double? = null,
    val bufferMolarity: Double? = null,
    val molesTitrantAdded: Double = 0.0,
    val initialMolesHa: Double = 0.0,
    val initialMolesA: Double = 0.0,
    val isOutsideOptimalBufferingRange: Boolean = false,
    val bufferCapacityWarning: String? = null
) {
    fun getFormattedVolume(): String {
        return when {
            volumeMl <= 0.0 -> "0.0 mL"
            volumeMl < 1.0 -> String.format(Locale.US, "%.2f µL (%.4f mL)", volumeUl, volumeMl)
            else -> String.format(Locale.US, "%.3f mL", volumeMl)
        }
    }

    fun getShortVolume(): String {
        return when {
            volumeMl <= 0.0 -> "0.0 mL"
            volumeMl < 1.0 -> String.format(Locale.US, "%.2f µL", volumeUl)
            else -> String.format(Locale.US, "%.3f mL", volumeMl)
        }
    }
}

object TargetPhAdjusterEngine {

    /**
     * Calculates the exact volume of strong acid or base required to adjust an UNBUFFERED solution
     * to a target pH based on total charge/mass balance of acidity and alkalinity.
     */
    fun calculateAdjustment(
        initialVolumeMl: Double,
        initialPh: Double,
        targetPh: Double,
        stockMolarity: Double
    ): TargetPhAdjustmentResult? {
        if (initialVolumeMl <= 0.0 || stockMolarity <= 0.0) return null

        val vInitialLiters = initialVolumeMl / 1000.0
        val cStock = stockMolarity

        val hInitial = 10.0.pow(-initialPh)
        val ohInitial = 10.0.pow(-(14.0 - initialPh))
        val hTarget = 10.0.pow(-targetPh)
        val ohTarget = 10.0.pow(-(14.0 - targetPh))

        if (targetPh == initialPh) {
            return TargetPhAdjustmentResult(
                initialVolumeMl = initialVolumeMl,
                initialPh = initialPh,
                targetPh = targetPh,
                stockMolarity = stockMolarity,
                agentType = PhAdjustmentAgentType.NONE,
                volumeLiters = 0.0,
                volumeMl = 0.0,
                volumeUl = 0.0,
                finalVolumeMl = initialVolumeMl,
                targetIonConcentration = hTarget,
                initialIonConcentration = hInitial,
                isBuffered = false
            )
        }

        if (targetPh < initialPh) {
            // Adding Acid: Lowering pH requires neutralizing existing [OH-] and establishing target [H+]
            val numerator = (hTarget - ohTarget) - (hInitial - ohInitial)
            val netTargetAcidity = hTarget - ohTarget
            val denominator = cStock - netTargetAcidity

            if (denominator <= 0.0) {
                return TargetPhAdjustmentResult(
                    initialVolumeMl = initialVolumeMl,
                    initialPh = initialPh,
                    targetPh = targetPh,
                    stockMolarity = stockMolarity,
                    agentType = PhAdjustmentAgentType.ACID,
                    volumeLiters = 0.0,
                    volumeMl = 0.0,
                    volumeUl = 0.0,
                    finalVolumeMl = initialVolumeMl,
                    targetIonConcentration = hTarget,
                    initialIonConcentration = hInitial,
                    errorMessage = String.format(
                        Locale.US,
                        "Stock acid concentration (%.2f M) is insufficient to reach net target acidity (%.4f M). Use a more concentrated stock solution.",
                        cStock,
                        netTargetAcidity
                    ),
                    isBuffered = false
                )
            }

            val vAddedLiters = vInitialLiters * (numerator / denominator)
            val vAddedMl = vAddedLiters * 1000.0
            val vAddedUl = vAddedMl * 1000.0

            return TargetPhAdjustmentResult(
                initialVolumeMl = initialVolumeMl,
                initialPh = initialPh,
                targetPh = targetPh,
                stockMolarity = stockMolarity,
                agentType = PhAdjustmentAgentType.ACID,
                volumeLiters = vAddedLiters,
                volumeMl = vAddedMl,
                volumeUl = vAddedUl,
                finalVolumeMl = initialVolumeMl + vAddedMl,
                targetIonConcentration = hTarget,
                initialIonConcentration = hInitial,
                isBuffered = false
            )
        } else {
            // Adding Base: Raising pH requires neutralizing existing [H+] and establishing target [OH-]
            val numerator = (ohTarget - hTarget) - (ohInitial - hInitial)
            val netTargetBasicity = ohTarget - hTarget
            val denominator = cStock - netTargetBasicity

            if (denominator <= 0.0) {
                return TargetPhAdjustmentResult(
                    initialVolumeMl = initialVolumeMl,
                    initialPh = initialPh,
                    targetPh = targetPh,
                    stockMolarity = stockMolarity,
                    agentType = PhAdjustmentAgentType.BASE,
                    volumeLiters = 0.0,
                    volumeMl = 0.0,
                    volumeUl = 0.0,
                    finalVolumeMl = initialVolumeMl,
                    targetIonConcentration = ohTarget,
                    initialIonConcentration = ohInitial,
                    errorMessage = String.format(
                        Locale.US,
                        "Stock base concentration (%.2f M) is insufficient to reach net target basicity (%.4f M). Use a more concentrated stock solution.",
                        cStock,
                        netTargetBasicity
                    ),
                    isBuffered = false
                )
            }

            val vAddedLiters = vInitialLiters * (numerator / denominator)
            val vAddedMl = vAddedLiters * 1000.0
            val vAddedUl = vAddedMl * 1000.0

            return TargetPhAdjustmentResult(
                initialVolumeMl = initialVolumeMl,
                initialPh = initialPh,
                targetPh = targetPh,
                stockMolarity = stockMolarity,
                agentType = PhAdjustmentAgentType.BASE,
                volumeLiters = vAddedLiters,
                volumeMl = vAddedMl,
                volumeUl = vAddedUl,
                finalVolumeMl = initialVolumeMl + vAddedMl,
                targetIonConcentration = ohTarget,
                initialIonConcentration = ohInitial,
                isBuffered = false
            )
        }
    }

    /**
     * Calculates the exact volume of strong acid or base required to adjust a BUFFERED solution
     * to a target pH, strictly accounting for buffer capacity and weak acid/conjugate base equilibrium.
     *
     * Let:
     *   V_init = Initial Volume in Liters (initialVolume_mL / 1000.0)
     *   C_buf = Buffer Molarity (M)
     *   n_total = C_buf * V_init (Total moles of buffer species)
     *   C_stock = Stock Acid/Base Concentration (M)
     *
     * Step A:
     *   ratio_init = 10^(initialpH - pKa)
     *   n_HA_init = n_total / (1.0 + ratio_init)
     *   n_A_init = n_total - n_HA_init
     *
     * Step B:
     *   ratio_target = 10^(targetpH - pKa)
     *   If Target pH > Initial pH (Adding Strong Base like NaOH):
     *     n_added = (ratio_target * n_HA_init - n_A_init) / (1.0 + ratio_target)
     *     Check: if n_added >= n_HA_init, exceeds buffer capacity!
     *
     *   If Target pH < Initial pH (Adding Strong Acid like HCl):
     *     n_added = (n_A_init - ratio_target * n_HA_init) / (1.0 + ratio_target)
     *     Check: if n_added >= n_A_init, exceeds buffer capacity!
     *
     * Step C:
     *   vAddedLiters = n_added / C_stock
     */
    fun calculateBufferedAdjustment(
        initialVolumeMl: Double,
        initialPh: Double,
        targetPh: Double,
        stockMolarity: Double,
        bufferPka: Double,
        bufferMolarity: Double,
        bufferName: String? = null
    ): TargetPhAdjustmentResult? {
        if (initialVolumeMl <= 0.0 || stockMolarity <= 0.0 || bufferMolarity <= 0.0) return null

        val vInitLiters = initialVolumeMl / 1000.0
        val cBuf = bufferMolarity
        val nTotal = cBuf * vInitLiters
        val cStock = stockMolarity

        // Step A: Initial equilibrium moles of HA and A-
        val ratioInit = 10.0.pow(initialPh - bufferPka)
        val nHaInit = nTotal / (1.0 + ratioInit)
        val nAInit = nTotal - nHaInit

        val isOutsideOptimal = targetPh < (bufferPka - 1.0) || targetPh > (bufferPka + 1.0)
        val optimalRangeWarning = if (isOutsideOptimal) {
            "Note: Target pH is outside the optimal buffering range (pKa ± 1). Buffering capacity will be weak."
        } else null

        if (targetPh == initialPh) {
            return TargetPhAdjustmentResult(
                initialVolumeMl = initialVolumeMl,
                initialPh = initialPh,
                targetPh = targetPh,
                stockMolarity = stockMolarity,
                agentType = PhAdjustmentAgentType.NONE,
                volumeLiters = 0.0,
                volumeMl = 0.0,
                volumeUl = 0.0,
                finalVolumeMl = initialVolumeMl,
                targetIonConcentration = 10.0.pow(-targetPh),
                initialIonConcentration = 10.0.pow(-initialPh),
                isBuffered = true,
                bufferName = bufferName,
                bufferPka = bufferPka,
                bufferMolarity = bufferMolarity,
                molesTitrantAdded = 0.0,
                initialMolesHa = nHaInit,
                initialMolesA = nAInit,
                isOutsideOptimalBufferingRange = isOutsideOptimal,
                bufferCapacityWarning = optimalRangeWarning
            )
        }

        val ratioTarget = 10.0.pow(targetPh - bufferPka)

        if (targetPh > initialPh) {
            // Adding Strong Base (e.g. NaOH)
            val nAdded = (ratioTarget * nHaInit - nAInit) / (1.0 + ratioTarget)

            if (nAdded >= nHaInit || (nHaInit - nAdded) <= 1e-5) {
                return TargetPhAdjustmentResult(
                    initialVolumeMl = initialVolumeMl,
                    initialPh = initialPh,
                    targetPh = targetPh,
                    stockMolarity = stockMolarity,
                    agentType = PhAdjustmentAgentType.BASE,
                    volumeLiters = 0.0,
                    volumeMl = 0.0,
                    volumeUl = 0.0,
                    finalVolumeMl = initialVolumeMl,
                    targetIonConcentration = 10.0.pow(-(14.0 - targetPh)),
                    initialIonConcentration = 10.0.pow(-(14.0 - initialPh)),
                    errorMessage = "Target pH exceeds buffer capacity (all weak acid is neutralized).",
                    isBuffered = true,
                    bufferName = bufferName,
                    bufferPka = bufferPka,
                    bufferMolarity = bufferMolarity,
                    molesTitrantAdded = nAdded,
                    initialMolesHa = nHaInit,
                    initialMolesA = nAInit,
                    isOutsideOptimalBufferingRange = isOutsideOptimal,
                    bufferCapacityWarning = optimalRangeWarning
                )
            }

            val vAddedLiters = nAdded / cStock
            val vAddedMl = vAddedLiters * 1000.0
            val vAddedUl = vAddedMl * 1000.0

            return TargetPhAdjustmentResult(
                initialVolumeMl = initialVolumeMl,
                initialPh = initialPh,
                targetPh = targetPh,
                stockMolarity = stockMolarity,
                agentType = PhAdjustmentAgentType.BASE,
                volumeLiters = vAddedLiters,
                volumeMl = vAddedMl,
                volumeUl = vAddedUl,
                finalVolumeMl = initialVolumeMl + vAddedMl,
                targetIonConcentration = 10.0.pow(-(14.0 - targetPh)),
                initialIonConcentration = 10.0.pow(-(14.0 - initialPh)),
                isBuffered = true,
                bufferName = bufferName,
                bufferPka = bufferPka,
                bufferMolarity = bufferMolarity,
                molesTitrantAdded = nAdded,
                initialMolesHa = nHaInit,
                initialMolesA = nAInit,
                isOutsideOptimalBufferingRange = isOutsideOptimal,
                bufferCapacityWarning = optimalRangeWarning
            )
        } else {
            // Adding Strong Acid (e.g. HCl)
            val nAdded = (nAInit - ratioTarget * nHaInit) / (1.0 + ratioTarget)

            if (nAdded >= nAInit || (nAInit - nAdded) <= 1e-5) {
                return TargetPhAdjustmentResult(
                    initialVolumeMl = initialVolumeMl,
                    initialPh = initialPh,
                    targetPh = targetPh,
                    stockMolarity = stockMolarity,
                    agentType = PhAdjustmentAgentType.ACID,
                    volumeLiters = 0.0,
                    volumeMl = 0.0,
                    volumeUl = 0.0,
                    finalVolumeMl = initialVolumeMl,
                    targetIonConcentration = 10.0.pow(-targetPh),
                    initialIonConcentration = 10.0.pow(-initialPh),
                    errorMessage = "Target pH exceeds buffer capacity (all conjugate base is neutralized).",
                    isBuffered = true,
                    bufferName = bufferName,
                    bufferPka = bufferPka,
                    bufferMolarity = bufferMolarity,
                    molesTitrantAdded = nAdded,
                    initialMolesHa = nHaInit,
                    initialMolesA = nAInit,
                    isOutsideOptimalBufferingRange = isOutsideOptimal,
                    bufferCapacityWarning = optimalRangeWarning
                )
            }

            val vAddedLiters = nAdded / cStock
            val vAddedMl = vAddedLiters * 1000.0
            val vAddedUl = vAddedMl * 1000.0

            return TargetPhAdjustmentResult(
                initialVolumeMl = initialVolumeMl,
                initialPh = initialPh,
                targetPh = targetPh,
                stockMolarity = stockMolarity,
                agentType = PhAdjustmentAgentType.ACID,
                volumeLiters = vAddedLiters,
                volumeMl = vAddedMl,
                volumeUl = vAddedUl,
                finalVolumeMl = initialVolumeMl + vAddedMl,
                targetIonConcentration = 10.0.pow(-targetPh),
                initialIonConcentration = 10.0.pow(-initialPh),
                isBuffered = true,
                bufferName = bufferName,
                bufferPka = bufferPka,
                bufferMolarity = bufferMolarity,
                molesTitrantAdded = nAdded,
                initialMolesHa = nHaInit,
                initialMolesA = nAInit,
                isOutsideOptimalBufferingRange = isOutsideOptimal,
                bufferCapacityWarning = optimalRangeWarning
            )
        }
    }

    /**
     * Empirical Stock Calibration (In-situ Standardization):
     * Back-calculates the true molarity of the stock acid or base when the user experimentally
     * uses a volume (actualVolumeMl) different from the theoretical volume to reach the target pH.
     *
     * - Buffered Mode:
     *   C_actual = C_current_stock * (V_calculated / V_actual)
     *
     * - Unbuffered Mode (exact mass/charge balance accounting for actual added volume V_actual_Liters):
     *   If Adding Acid (targetpH < initialpH):
     *     C_actual = ((V_initial_Liters / V_actual_Liters) * ((hTarget - ohTarget) - (hInitial - ohInitial))) + (hTarget - ohTarget)
     *   If Adding Base (targetpH > initialpH):
     *     C_actual = ((V_initial_Liters / V_actual_Liters) * ((ohTarget - hTarget) - (ohInitial - hInitial))) + (ohTarget - hTarget)
     */
    fun calculateEmpiricalStockCalibration(
        currentResult: TargetPhAdjustmentResult,
        actualVolumeMl: Double,
        referenceStockMolarity: Double = currentResult.stockMolarity
    ): StockCalibrationInfo? {
        if (actualVolumeMl <= 0.0 || currentResult.volumeMl <= 0.0 || currentResult.agentType == PhAdjustmentAgentType.NONE) {
            return null
        }

        val cCurrentStock = currentResult.stockMolarity
        val vInitialLiters = currentResult.initialVolumeMl / 1000.0
        val vActualLiters = actualVolumeMl / 1000.0

        val cActual = if (currentResult.isBuffered) {
            cCurrentStock * (currentResult.volumeMl / actualVolumeMl)
        } else {
            val initialpH = currentResult.initialPh
            val targetpH = currentResult.targetPh
            val hInitial = 10.0.pow(-initialpH)
            val ohInitial = 10.0.pow(-(14.0 - initialpH))
            val hTarget = 10.0.pow(-targetpH)
            val ohTarget = 10.0.pow(-(14.0 - targetpH))

            if (targetpH < initialpH) {
                // Adding Acid
                ((vInitialLiters / vActualLiters) * ((hTarget - ohTarget) - (hInitial - ohInitial))) + (hTarget - ohTarget)
            } else if (targetpH > initialpH) {
                // Adding Base
                ((vInitialLiters / vActualLiters) * ((ohTarget - hTarget) - (ohInitial - hInitial))) + (ohTarget - hTarget)
            } else {
                return null
            }
        }

        if (cActual <= 0.0 || cActual.isNaN() || cActual.isInfinite()) {
            return null
        }

        val cPrevious = if (referenceStockMolarity > 0.0) referenceStockMolarity else cCurrentStock
        val factor = cActual / cPrevious

        return StockCalibrationInfo(
            calibratedMolarity = cActual,
            previousMolarity = cPrevious,
            correctionFactor = factor,
            actualVolumeMl = actualVolumeMl
        )
    }
}

data class StockCalibrationInfo(
    val calibratedMolarity: Double,
    val previousMolarity: Double,
    val correctionFactor: Double,
    val actualVolumeMl: Double
) {
    fun getFormattedBadgeText(): String {
        return String.format(
            Locale.US,
            "Calibrated (Actual: %.3f M | Factor: %.2fx)",
            calibratedMolarity,
            correctionFactor
        )
    }
}

