package com.example.ui.calculators.normality

enum class ReagentCategory(val label: String) {
    ACID("Acids"),
    BASE("Bases"),
    REDOX_OXIDANT("Redox Oxidants"),
    REDOX_REDUCTANT("Redox Reductants"),
    SALT_PRECIPITATION("Salts / Precipitation")
}

data class ReagentPreset(
    val id: String,
    val name: String,
    val formula: String,
    val category: ReagentCategory,
    val molarMass: Double, // g/mol
    val nFactor: Int, // equivalents per mole
    val equivalentWeight: Double, // g/eq
    val reactionContext: String? = null
)

object ChemicalEquivalentDB {
    val COMMON_REAGENTS: List<ReagentPreset> = listOf(
        // ACIDS
        ReagentPreset(
            id = "hcl",
            name = "Hydrochloric Acid",
            formula = "HCl",
            category = ReagentCategory.ACID,
            molarMass = 36.461,
            nFactor = 1,
            equivalentWeight = 36.461,
            reactionContext = "Monoprotic acid (1 H+ donated)"
        ),
        ReagentPreset(
            id = "h2so4",
            name = "Sulfuric Acid",
            formula = "H2SO4",
            category = ReagentCategory.ACID,
            molarMass = 98.079,
            nFactor = 2,
            equivalentWeight = 49.0395,
            reactionContext = "Diprotic acid (2 H+ donated)"
        ),
        ReagentPreset(
            id = "hno3",
            name = "Nitric Acid",
            formula = "HNO3",
            category = ReagentCategory.ACID,
            molarMass = 63.012,
            nFactor = 1,
            equivalentWeight = 63.012,
            reactionContext = "Monoprotic acid (1 H+ donated)"
        ),
        ReagentPreset(
            id = "oxalic_dihydrate",
            name = "Oxalic Acid Dihydrate",
            formula = "H2C2O4·2H2O",
            category = ReagentCategory.ACID,
            molarMass = 126.07,
            nFactor = 2,
            equivalentWeight = 63.035,
            reactionContext = "Diprotic acid primary standard (2 H+)"
        ),
        ReagentPreset(
            id = "khp",
            name = "Potassium Hydrogen Phthalate (KHP)",
            formula = "KHC8H4O4",
            category = ReagentCategory.ACID,
            molarMass = 204.22,
            nFactor = 1,
            equivalentWeight = 204.22,
            reactionContext = "Primary standard monobasic acid (1 H+)"
        ),
        ReagentPreset(
            id = "h3po4_2",
            name = "Phosphoric Acid (to dibasic)",
            formula = "H3PO4",
            category = ReagentCategory.ACID,
            molarMass = 97.994,
            nFactor = 2,
            equivalentWeight = 48.997,
            reactionContext = "Titration to phenolphthalein endpoint (2 H+ neutralized)"
        ),

        // BASES
        ReagentPreset(
            id = "naoh",
            name = "Sodium Hydroxide",
            formula = "NaOH",
            category = ReagentCategory.BASE,
            molarMass = 39.997,
            nFactor = 1,
            equivalentWeight = 39.997,
            reactionContext = "Monoacidic base (1 OH- accepted)"
        ),
        ReagentPreset(
            id = "koh",
            name = "Potassium Hydroxide",
            formula = "KOH",
            category = ReagentCategory.BASE,
            molarMass = 56.106,
            nFactor = 1,
            equivalentWeight = 56.106,
            reactionContext = "Monoacidic base (1 OH- accepted)"
        ),
        ReagentPreset(
            id = "ca_oh_2",
            name = "Calcium Hydroxide",
            formula = "Ca(OH)2",
            category = ReagentCategory.BASE,
            molarMass = 74.093,
            nFactor = 2,
            equivalentWeight = 37.0465,
            reactionContext = "Diacidic base (2 OH- accepted)"
        ),
        ReagentPreset(
            id = "na2co3_acid",
            name = "Sodium Carbonate (to CO2)",
            formula = "Na2CO3",
            category = ReagentCategory.BASE,
            molarMass = 105.99,
            nFactor = 2,
            equivalentWeight = 52.995,
            reactionContext = "Methyl orange endpoint: CO3(2-) + 2 H+ -> CO2 + H2O"
        ),

        // REDOX REAGENTS
        ReagentPreset(
            id = "kmno4_acidic",
            name = "Potassium Permanganate (Acidic)",
            formula = "KMnO4",
            category = ReagentCategory.REDOX_OXIDANT,
            molarMass = 158.034,
            nFactor = 5,
            equivalentWeight = 31.6068,
            reactionContext = "Mn(VII) -> Mn(II) in acidic medium (+5 e-)"
        ),
        ReagentPreset(
            id = "kmno4_neutral",
            name = "Potassium Permanganate (Neutral/Basic)",
            formula = "KMnO4",
            category = ReagentCategory.REDOX_OXIDANT,
            molarMass = 158.034,
            nFactor = 3,
            equivalentWeight = 52.678,
            reactionContext = "Mn(VII) -> Mn(IV) / MnO2 in neutral/basic (+3 e-)"
        ),
        ReagentPreset(
            id = "k2cr2o7",
            name = "Potassium Dichromate",
            formula = "K2Cr2O7",
            category = ReagentCategory.REDOX_OXIDANT,
            molarMass = 294.185,
            nFactor = 6,
            equivalentWeight = 49.0308,
            reactionContext = "Cr2O7(2-) + 14 H+ + 6 e- -> 2 Cr(3+) + 7 H2O"
        ),
        ReagentPreset(
            id = "na2s2o3_5h2o",
            name = "Sodium Thiosulfate Pentahydrate",
            formula = "Na2S2O3·5H2O",
            category = ReagentCategory.REDOX_REDUCTANT,
            molarMass = 248.18,
            nFactor = 1,
            equivalentWeight = 248.18,
            reactionContext = "Iodometry: 2 S2O3(2-) -> S4O6(2-) + 2 e- (1 e-/mol S2O3)"
        ),
        ReagentPreset(
            id = "i2",
            name = "Iodine",
            formula = "I2",
            category = ReagentCategory.REDOX_OXIDANT,
            molarMass = 253.808,
            nFactor = 2,
            equivalentWeight = 126.904,
            reactionContext = "I2 + 2 e- -> 2 I(-) (+2 e- per mol I2)"
        ),
        ReagentPreset(
            id = "feso4_7h2o",
            name = "Ferrous Sulfate Heptahydrate",
            formula = "FeSO4·7H2O",
            category = ReagentCategory.REDOX_REDUCTANT,
            molarMass = 278.01,
            nFactor = 1,
            equivalentWeight = 278.01,
            reactionContext = "Fe(II) -> Fe(III) + e- (1 e- transferred)"
        ),

        // SALTS & PRECIPITATION / COMPLEXATION
        ReagentPreset(
            id = "agno3",
            name = "Silver Nitrate",
            formula = "AgNO3",
            category = ReagentCategory.SALT_PRECIPITATION,
            molarMass = 169.87,
            nFactor = 1,
            equivalentWeight = 169.87,
            reactionContext = "Argentometry: Ag+ + Cl- -> AgCl(s) (1 eq/mol)"
        ),
        ReagentPreset(
            id = "edta_disodium",
            name = "EDTA Disodium Dihydrate",
            formula = "C10H14N2Na2O8·2H2O",
            category = ReagentCategory.SALT_PRECIPITATION,
            molarMass = 372.24,
            nFactor = 2,
            equivalentWeight = 186.12,
            reactionContext = "Complexometric standard (2 replaceable Na+/H+)"
        )
    )
}
