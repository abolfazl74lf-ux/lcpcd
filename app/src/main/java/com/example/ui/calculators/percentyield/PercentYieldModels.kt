package com.example.ui.calculators.percentyield

import java.util.UUID

enum class ReactantQuantityType(val label: String) {
    MASS("Mass"),
    VOLUME("Liquid Volume"),
    MOLES("Moles")
}

enum class MassUnit(val label: String, val toGrams: Double) {
    GRAMS("g", 1.0),
    MILLIGRAMS("mg", 0.001),
    KILOGRAMS("kg", 1000.0)
}

enum class MolesUnit(val label: String, val toMmol: Double) {
    MILLIMOLES("mmol", 1.0),
    MOLES("mol", 1000.0)
}

enum class ActualYieldUnit(val label: String) {
    GRAMS("g"),
    MILLIGRAMS("mg"),
    KILOGRAMS("kg"),
    MILLIMOLES("mmol")
}

data class ReactantItemState(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Reactant",
    val stoichCoeff: String = "1",
    val molarMass: String = "",
    val quantityType: ReactantQuantityType = ReactantQuantityType.MASS,
    val massValue: String = "",
    val massUnit: MassUnit = MassUnit.GRAMS,
    val volumeValue: String = "",
    val densityValue: String = "1.0",
    val purityValue: String = "100.0",
    val molesValue: String = "",
    val molesUnit: MolesUnit = MolesUnit.MILLIMOLES
)

data class ProductItemState(
    val name: String = "Target Product",
    val stoichCoeff: String = "1",
    val molarMass: String = "",
    val actualYieldValue: String = "",
    val actualYieldUnit: ActualYieldUnit = ActualYieldUnit.GRAMS
)

data class ExcessReagentAnalysis(
    val reactantId: String,
    val reactantName: String,
    val initialMmol: Double,
    val consumedMmol: Double,
    val remainingMmol: Double,
    val initialGrams: Double,
    val consumedGrams: Double,
    val remainingGrams: Double,
    val percentExcess: Double,
    val isLimiting: Boolean
)

enum class YieldStatus {
    OPTIMAL,      // 75% - 100%
    ACCEPTABLE,   // 40% - 75%
    LOW,          // < 40%
    EXCEEDS_100   // > 100%
}

data class ReactionYieldResult(
    val isValid: Boolean = false,
    val errorMessage: String? = null,
    val limitingReactantIndex: Int = -1,
    val limitingReactantName: String = "",
    val limitingStoichMmol: Double = 0.0,
    val theoreticalYieldMmol: Double = 0.0,
    val theoreticalYieldGrams: Double = 0.0,
    val actualYieldMmol: Double = 0.0,
    val actualYieldGrams: Double = 0.0,
    val percentYield: Double = 0.0,
    val yieldStatus: YieldStatus = YieldStatus.OPTIMAL,
    val diagnosticTip: String = "",
    val excessAnalysis: List<ExcessReagentAnalysis> = emptyList(),
    val totalReactantMassGrams: Double = 0.0,
    val atomEconomyPercent: Double = 0.0,
    val reactionMassEfficiencyPercent: Double = 0.0,
    val eFactor: Double = 0.0
)

data class ReactionPreset(
    val id: String,
    val title: String,
    val equation: String,
    val description: String,
    val reactants: List<ReactantItemState>,
    val product: ProductItemState
)

object ReactionPresetsData {
    val presets = listOf(
        ReactionPreset(
            id = "aspirin",
            title = "Aspirin Synthesis",
            equation = "C₇H₆O₃ + C₄H₆O₃ → C₉H₈O₄ + C₂H₄O₂",
            description = "Salicylic acid + Acetic anhydride → Acetylsalicylic acid (Aspirin) + Acetic acid",
            reactants = listOf(
                ReactantItemState(
                    id = "r1",
                    name = "Salicylic Acid",
                    stoichCoeff = "1",
                    molarMass = "138.12",
                    quantityType = ReactantQuantityType.MASS,
                    massValue = "2.00",
                    massUnit = MassUnit.GRAMS
                ),
                ReactantItemState(
                    id = "r2",
                    name = "Acetic Anhydride",
                    stoichCoeff = "1",
                    molarMass = "102.09",
                    quantityType = ReactantQuantityType.VOLUME,
                    volumeValue = "5.0",
                    densityValue = "1.082",
                    purityValue = "100.0"
                )
            ),
            product = ProductItemState(
                name = "Acetylsalicylic Acid (Aspirin)",
                stoichCoeff = "1",
                molarMass = "180.16",
                actualYieldValue = "2.25",
                actualYieldUnit = ActualYieldUnit.GRAMS
            )
        ),
        ReactionPreset(
            id = "ethyl_acetate",
            title = "Fischer Esterification (Ethyl Acetate)",
            equation = "CH₃COOH + C₂H₅OH ⇌ CH₃COOC₂H₅ + H₂O",
            description = "Acetic acid + Ethanol → Ethyl acetate + Water",
            reactants = listOf(
                ReactantItemState(
                    id = "r1",
                    name = "Acetic Acid",
                    stoichCoeff = "1",
                    molarMass = "60.05",
                    quantityType = ReactantQuantityType.VOLUME,
                    volumeValue = "10.0",
                    densityValue = "1.049",
                    purityValue = "99.5"
                ),
                ReactantItemState(
                    id = "r2",
                    name = "Ethanol",
                    stoichCoeff = "1",
                    molarMass = "46.07",
                    quantityType = ReactantQuantityType.VOLUME,
                    volumeValue = "15.0",
                    densityValue = "0.789",
                    purityValue = "99.8"
                )
            ),
            product = ProductItemState(
                name = "Ethyl Acetate",
                stoichCoeff = "1",
                molarMass = "88.11",
                actualYieldValue = "11.20",
                actualYieldUnit = ActualYieldUnit.GRAMS
            )
        ),
        ReactionPreset(
            id = "paracetamol",
            title = "Paracetamol (Acetaminophen) Synthesis",
            equation = "C₆H₇NO + C₄H₆O₃ → C₈H₉NO₂ + C₂H₄O₂",
            description = "4-Aminophenol + Acetic anhydride → Paracetamol + Acetic acid",
            reactants = listOf(
                ReactantItemState(
                    id = "r1",
                    name = "4-Aminophenol",
                    stoichCoeff = "1",
                    molarMass = "109.13",
                    quantityType = ReactantQuantityType.MASS,
                    massValue = "2.18",
                    massUnit = MassUnit.GRAMS
                ),
                ReactantItemState(
                    id = "r2",
                    name = "Acetic Anhydride",
                    stoichCoeff = "1",
                    molarMass = "102.09",
                    quantityType = ReactantQuantityType.VOLUME,
                    volumeValue = "2.5",
                    densityValue = "1.082",
                    purityValue = "100.0"
                )
            ),
            product = ProductItemState(
                name = "Paracetamol",
                stoichCoeff = "1",
                molarMass = "151.16",
                actualYieldValue = "2.65",
                actualYieldUnit = ActualYieldUnit.GRAMS
            )
        ),
        ReactionPreset(
            id = "haber_bosch",
            title = "Ammonia Synthesis (Haber-Bosch)",
            equation = "N₂ + 3 H₂ → 2 NH₃",
            description = "Nitrogen + Hydrogen → Ammonia (2:3:1 Stoichiometry)",
            reactants = listOf(
                ReactantItemState(
                    id = "r1",
                    name = "Nitrogen (N₂)",
                    stoichCoeff = "1",
                    molarMass = "28.014",
                    quantityType = ReactantQuantityType.MOLES,
                    molesValue = "10.0",
                    molesUnit = MolesUnit.MOLES
                ),
                ReactantItemState(
                    id = "r2",
                    name = "Hydrogen (H₂)",
                    stoichCoeff = "3",
                    molarMass = "2.016",
                    quantityType = ReactantQuantityType.MOLES,
                    molesValue = "25.0",
                    molesUnit = MolesUnit.MOLES
                )
            ),
            product = ProductItemState(
                name = "Ammonia (NH₃)",
                stoichCoeff = "2",
                molarMass = "17.031",
                actualYieldValue = "250.0",
                actualYieldUnit = ActualYieldUnit.GRAMS
            )
        )
    )
}
