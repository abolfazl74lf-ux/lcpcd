package com.example.ui.calculators.percentyield

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

class PercentYieldViewModel : ViewModel() {

    private val _reactants = MutableStateFlow<List<ReactantItemState>>(
        listOf(
            ReactantItemState(
                id = UUID.randomUUID().toString(),
                name = "Reactant A",
                stoichCoeff = "1",
                molarMass = "138.12",
                quantityType = ReactantQuantityType.MASS,
                massValue = "2.00",
                massUnit = MassUnit.GRAMS
            ),
            ReactantItemState(
                id = UUID.randomUUID().toString(),
                name = "Reactant B",
                stoichCoeff = "1",
                molarMass = "102.09",
                quantityType = ReactantQuantityType.VOLUME,
                volumeValue = "5.0",
                densityValue = "1.082",
                purityValue = "100.0"
            )
        )
    )
    val reactants: StateFlow<List<ReactantItemState>> = _reactants.asStateFlow()

    private val _product = MutableStateFlow(
        ProductItemState(
            name = "Target Product",
            stoichCoeff = "1",
            molarMass = "180.16",
            actualYieldValue = "2.25",
            actualYieldUnit = ActualYieldUnit.GRAMS
        )
    )
    val product: StateFlow<ProductItemState> = _product.asStateFlow()

    val result: StateFlow<ReactionYieldResult> = combine(_reactants, _product) { rList, p ->
        calculateYield(rList, p)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, calculateYield(_reactants.value, _product.value))

    fun addReactant() {
        val current = _reactants.value.toMutableList()
        val nextLetter = ('A' + current.size)
        current.add(
            ReactantItemState(
                id = UUID.randomUUID().toString(),
                name = "Reactant $nextLetter",
                stoichCoeff = "1",
                molarMass = "",
                quantityType = ReactantQuantityType.MASS,
                massValue = "",
                massUnit = MassUnit.GRAMS
            )
        )
        _reactants.value = current
    }

    fun removeReactant(id: String) {
        val current = _reactants.value
        if (current.size > 1) {
            _reactants.value = current.filter { it.id != id }
        }
    }

    fun updateReactant(id: String, transform: (ReactantItemState) -> ReactantItemState) {
        _reactants.value = _reactants.value.map {
            if (it.id == id) transform(it) else it
        }
    }

    fun updateProduct(transform: (ProductItemState) -> ProductItemState) {
        _product.value = transform(_product.value)
    }

    fun reset() {
        _reactants.value = listOf(
            ReactantItemState(
                id = UUID.randomUUID().toString(),
                name = "Reactant A",
                stoichCoeff = "1",
                molarMass = "",
                quantityType = ReactantQuantityType.MASS,
                massValue = "",
                massUnit = MassUnit.GRAMS
            ),
            ReactantItemState(
                id = UUID.randomUUID().toString(),
                name = "Reactant B",
                stoichCoeff = "1",
                molarMass = "",
                quantityType = ReactantQuantityType.MASS,
                massValue = "",
                massUnit = MassUnit.GRAMS
            )
        )
        _product.value = ProductItemState(
            name = "Target Product",
            stoichCoeff = "1",
            molarMass = "",
            actualYieldValue = "",
            actualYieldUnit = ActualYieldUnit.GRAMS
        )
    }

    fun loadPreset(preset: ReactionPreset) {
        _reactants.value = preset.reactants
        _product.value = preset.product
    }

    fun calculateMmol(reactant: ReactantItemState): Double? {
        val mw = reactant.molarMass.toDoubleOrNull() ?: return null
        if (mw <= 0.0) return null

        return when (reactant.quantityType) {
            ReactantQuantityType.MASS -> {
                val mass = reactant.massValue.toDoubleOrNull() ?: return null
                if (mass < 0.0) return null
                val massInG = mass * reactant.massUnit.toGrams
                (massInG * 1000.0) / mw
            }
            ReactantQuantityType.VOLUME -> {
                val vol = reactant.volumeValue.toDoubleOrNull() ?: return null
                val density = reactant.densityValue.toDoubleOrNull() ?: 1.0
                val purity = (reactant.purityValue.toDoubleOrNull() ?: 100.0) / 100.0
                if (vol < 0.0 || density <= 0.0 || purity <= 0.0) return null
                val pureMassInG = vol * density * purity
                (pureMassInG * 1000.0) / mw
            }
            ReactantQuantityType.MOLES -> {
                val moles = reactant.molesValue.toDoubleOrNull() ?: return null
                if (moles < 0.0) return null
                moles * reactant.molesUnit.toMmol
            }
        }
    }

    fun calculateMassGrams(reactant: ReactantItemState): Double? {
        val mw = reactant.molarMass.toDoubleOrNull() ?: return null
        if (mw <= 0.0) return null

        return when (reactant.quantityType) {
            ReactantQuantityType.MASS -> {
                val mass = reactant.massValue.toDoubleOrNull() ?: return null
                if (mass < 0.0) return null
                mass * reactant.massUnit.toGrams
            }
            ReactantQuantityType.VOLUME -> {
                val vol = reactant.volumeValue.toDoubleOrNull() ?: return null
                val density = reactant.densityValue.toDoubleOrNull() ?: 1.0
                val purity = (reactant.purityValue.toDoubleOrNull() ?: 100.0) / 100.0
                if (vol < 0.0 || density <= 0.0 || purity <= 0.0) return null
                vol * density * purity
            }
            ReactantQuantityType.MOLES -> {
                val moles = reactant.molesValue.toDoubleOrNull() ?: return null
                if (moles < 0.0) return null
                val mmol = moles * reactant.molesUnit.toMmol
                (mmol * mw) / 1000.0
            }
        }
    }

    fun calculateYield(
        reactantList: List<ReactantItemState>,
        prod: ProductItemState
    ): ReactionYieldResult {
        if (reactantList.isEmpty()) {
            return ReactionYieldResult(isValid = false, errorMessage = "At least one reactant is required")
        }

        val prodCoeff = prod.stoichCoeff.toDoubleOrNull()
        val prodMw = prod.molarMass.toDoubleOrNull()

        if (prodCoeff == null || prodCoeff <= 0.0) {
            return ReactionYieldResult(isValid = false, errorMessage = "Product stoichiometric coefficient must be > 0")
        }
        if (prodMw == null || prodMw <= 0.0) {
            return ReactionYieldResult(isValid = false, errorMessage = "Enter a valid Product Molecular Weight (Mw > 0)")
        }

        // Validate each reactant
        var minStoichRatio = Double.MAX_VALUE
        var limitingIndex = -1
        val reactantMmols = mutableListOf<Double>()
        val reactantGrams = mutableListOf<Double>()
        val reactantCoeffs = mutableListOf<Double>()
        val reactantMws = mutableListOf<Double>()

        for ((idx, r) in reactantList.withIndex()) {
            val coeff = r.stoichCoeff.toDoubleOrNull()
            val mw = r.molarMass.toDoubleOrNull()

            if (coeff == null || coeff <= 0.0) {
                return ReactionYieldResult(isValid = false, errorMessage = "Invalid stoichiometric coefficient for ${r.name}")
            }
            if (mw == null || mw <= 0.0) {
                return ReactionYieldResult(isValid = false, errorMessage = "Enter Molecular Weight (Mw) for ${r.name}")
            }

            val mmol = calculateMmol(r)
            val grams = calculateMassGrams(r)
            if (mmol == null || grams == null) {
                return ReactionYieldResult(isValid = false, errorMessage = "Enter valid amount for ${r.name}")
            }

            reactantMmols.add(mmol)
            reactantGrams.add(grams)
            reactantCoeffs.add(coeff)
            reactantMws.add(mw)

            // Stoichiometric equivalent = mmol / coeff
            val stoichRatio = mmol / coeff
            if (stoichRatio < minStoichRatio) {
                minStoichRatio = stoichRatio
                limitingIndex = idx
            }
        }

        if (limitingIndex == -1 || minStoichRatio == Double.MAX_VALUE) {
            return ReactionYieldResult(isValid = false, errorMessage = "Could not identify limiting reagent")
        }

        val limitingName = reactantList[limitingIndex].name

        // Theoretical Yield
        val theoYieldMmol = minStoichRatio * prodCoeff
        val theoYieldGrams = (theoYieldMmol * prodMw) / 1000.0

        // Actual Yield
        val actualVal = prod.actualYieldValue.toDoubleOrNull()
        var actualGrams = 0.0
        var actualMmol = 0.0
        var percentYield = 0.0

        if (actualVal != null && actualVal >= 0.0) {
            when (prod.actualYieldUnit) {
                ActualYieldUnit.GRAMS -> {
                    actualGrams = actualVal
                    actualMmol = (actualGrams * 1000.0) / prodMw
                }
                ActualYieldUnit.MILLIGRAMS -> {
                    actualGrams = actualVal / 1000.0
                    actualMmol = (actualGrams * 1000.0) / prodMw
                }
                ActualYieldUnit.KILOGRAMS -> {
                    actualGrams = actualVal * 1000.0
                    actualMmol = (actualGrams * 1000.0) / prodMw
                }
                ActualYieldUnit.MILLIMOLES -> {
                    actualMmol = actualVal
                    actualGrams = (actualMmol * prodMw) / 1000.0
                }
            }

            if (theoYieldGrams > 0.0) {
                percentYield = (actualGrams / theoYieldGrams) * 100.0
            }
        }

        // Excess reagents analysis
        val excessList = mutableListOf<ExcessReagentAnalysis>()
        for (i in reactantList.indices) {
            val isLim = (i == limitingIndex)
            val coeff = reactantCoeffs[i]
            val mw = reactantMws[i]
            val initMmol = reactantMmols[i]
            val initGrams = reactantGrams[i]

            val consumedMmol = minStoichRatio * coeff
            val consumedGrams = (consumedMmol * mw) / 1000.0
            val remMmol = maxOf(0.0, initMmol - consumedMmol)
            val remGrams = maxOf(0.0, initGrams - consumedGrams)

            val pctExcess = if (consumedMmol > 0.0 && !isLim) {
                (remMmol / consumedMmol) * 100.0
            } else 0.0

            excessList.add(
                ExcessReagentAnalysis(
                    reactantId = reactantList[i].id,
                    reactantName = reactantList[i].name,
                    initialMmol = initMmol,
                    consumedMmol = consumedMmol,
                    remainingMmol = remMmol,
                    initialGrams = initGrams,
                    consumedGrams = consumedGrams,
                    remainingGrams = remGrams,
                    percentExcess = pctExcess,
                    isLimiting = isLim
                )
            )
        }

        // Yield status & diagnostic tip
        val status = when {
            percentYield > 100.05 -> YieldStatus.EXCEEDS_100
            percentYield >= 75.0 -> YieldStatus.OPTIMAL
            percentYield >= 40.0 -> YieldStatus.ACCEPTABLE
            else -> YieldStatus.LOW
        }

        val diagnosticTip = when (status) {
            YieldStatus.EXCEEDS_100 -> "Yield exceeds 100%! Check for solvent residue, wet product, inorganic salts, or incomplete drying."
            YieldStatus.OPTIMAL -> "Optimal laboratory yield. High conversion and efficient isolation."
            YieldStatus.ACCEPTABLE -> "Acceptable synthetic yield. Review workup extraction or recrystallization losses."
            YieldStatus.LOW -> "Low isolated yield. Potential incomplete conversion, side reactions, or isolation losses."
        }

        // Green Chemistry Metrics
        val totalReactantGrams = reactantGrams.sum()
        var sumCoeffMwReactants = 0.0
        for (i in reactantList.indices) {
            sumCoeffMwReactants += reactantCoeffs[i] * reactantMws[i]
        }
        val atomEconomy = if (sumCoeffMwReactants > 0.0) {
            ((prodCoeff * prodMw) / sumCoeffMwReactants) * 100.0
        } else 0.0

        val rme = if (totalReactantGrams > 0.0) {
            (actualGrams / totalReactantGrams) * 100.0
        } else 0.0

        val eFactor = if (actualGrams > 0.0) {
            maxOf(0.0, (totalReactantGrams - actualGrams) / actualGrams)
        } else 0.0

        return ReactionYieldResult(
            isValid = true,
            limitingReactantIndex = limitingIndex,
            limitingReactantName = limitingName,
            limitingStoichMmol = minStoichRatio,
            theoreticalYieldMmol = theoYieldMmol,
            theoreticalYieldGrams = theoYieldGrams,
            actualYieldMmol = actualMmol,
            actualYieldGrams = actualGrams,
            percentYield = percentYield,
            yieldStatus = status,
            diagnosticTip = diagnosticTip,
            excessAnalysis = excessList,
            totalReactantMassGrams = totalReactantGrams,
            atomEconomyPercent = atomEconomy,
            reactionMassEfficiencyPercent = rme,
            eFactor = eFactor
        )
    }

    fun generateShareSummary(): String {
        val r = result.value
        val sb = StringBuilder()
        sb.appendLine("REACTION YIELD & STOICHIOMETRY REPORT")
        sb.appendLine("=====================================")
        sb.appendLine("Target Product: ${_product.value.name}")
        sb.appendLine("Product Mw: ${_product.value.molarMass} g/mol (Coeff: ${_product.value.stoichCoeff})")
        sb.appendLine()

        if (r.isValid) {
            sb.appendLine("• Percent Yield: ${String.format("%.2f", r.percentYield)}% (${r.yieldStatus.name})")
            sb.appendLine("• Theoretical Yield: ${String.format("%.3f", r.theoreticalYieldGrams)} g (${String.format("%.2f", r.theoreticalYieldMmol)} mmol)")
            sb.appendLine("• Actual Isolated Yield: ${String.format("%.3f", r.actualYieldGrams)} g (${String.format("%.2f", r.actualYieldMmol)} mmol)")
            sb.appendLine("• Limiting Reagent: ${r.limitingReactantName} (${String.format("%.3f", r.limitingStoichMmol)} mmol eq)")
            sb.appendLine()

            sb.appendLine("--- Reactants & Excess Analysis ---")
            for (ex in r.excessAnalysis) {
                if (ex.isLimiting) {
                    sb.appendLine("• ${ex.reactantName}: [LIMITING] - 100% consumed (${String.format("%.2f", ex.initialMmol)} mmol / ${String.format("%.3f", ex.initialGrams)} g)")
                } else {
                    sb.appendLine("• ${ex.reactantName}: [EXCESS +${String.format("%.1f", ex.percentExcess)}%]")
                    sb.appendLine("    Consumed: ${String.format("%.2f", ex.consumedMmol)} mmol (${String.format("%.3f", ex.consumedGrams)} g)")
                    sb.appendLine("    Remaining: ${String.format("%.2f", ex.remainingMmol)} mmol (${String.format("%.3f", ex.remainingGrams)} g)")
                }
            }
            sb.appendLine()

            sb.appendLine("--- Green Chemistry Metrics ---")
            sb.appendLine("• Atom Economy (AE): ${String.format("%.1f", r.atomEconomyPercent)}%")
            sb.appendLine("• Reaction Mass Efficiency (RME): ${String.format("%.1f", r.reactionMassEfficiencyPercent)}%")
            sb.appendLine("• E-Factor: ${String.format("%.2f", r.eFactor)} kg waste/kg product")
        } else {
            sb.appendLine("Status: Incomplete inputs - ${r.errorMessage ?: ""}")
        }
        return sb.toString()
    }
}
