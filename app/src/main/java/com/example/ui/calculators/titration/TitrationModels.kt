package com.example.ui.calculators.titration

/**
 * Titration Suite Operating Modes
 */
enum class TitrationMode(val title: String, val shortTitle: String) {
    UNIVERSAL("Universal Titration", "Universal"),
    ASSAY_PURITY("Assay & Sample Purity", "Assay / Purity"),
    STANDARD_PRESETS("Standard Lab Presets", "Lab Presets"),
    BACK_TITRATION("Back-Titration", "Back-Titration")
}

/**
 * Volume Units
 */
enum class VolUnit(val label: String, val toMilliLiters: Double) {
    Microliters("µL", 0.001),
    Milliliters("mL", 1.0),
    Liters("L", 1000.0)
}

/**
 * Concentration Units
 */
enum class ConcUnit(val label: String, val toMolar: Double) {
    Molar("M", 1.0),
    Millimolar("mM", 0.001),
    Normal("N", 1.0)
}

/**
 * Mass Units
 */
enum class MassUnit(val label: String, val toGrams: Double) {
    Grams("g", 1.0),
    Milligrams("mg", 0.001)
}

/**
 * Sample Physical State for Assay / Purity calculations
 */
enum class SampleInputType(val label: String) {
    SOLID_WEIGHT("Weighed Solid Sample"),
    LIQUID_VOLUME("Liquid Sample Volume")
}

/**
 * Pre-configured Chemical Compound with known Molecular Weight
 */
data class CompoundPreset(
    val name: String,
    val formula: String,
    val molarMass: Double,
    val category: String
)

/**
 * Pre-configured Standard Industry / Lab Titration Protocols
 */
data class StandardLabPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val reactionEquation: String,
    val titrantName: String,
    val defaultTitrantConc: Double,
    val titrantConcUnit: ConcUnit,
    val defaultTitrantVol: Double,
    val analyteName: String,
    val analyteMw: Double,
    val ratioA: Double, // Titrant stoichiometric factor
    val ratioB: Double, // Analyte stoichiometric factor
    val defaultSampleType: SampleInputType,
    val defaultSampleAmount: Double,
    val indicator: String,
    val description: String,
    val outputMetricLabels: List<String>
)

object TitrationReferenceData {
    val commonCompounds: List<CompoundPreset> = listOf(
        CompoundPreset("Acetic Acid", "CH₃COOH", 60.052, "Acids"),
        CompoundPreset("Acetylsalicylic Acid (Aspirin)", "C₉H₈O₄", 180.157, "Pharmaceuticals"),
        CompoundPreset("Ascorbic Acid (Vitamin C)", "C₆H₈O₆", 176.124, "Vitamins / Redox"),
        CompoundPreset("Benzoic Acid", "C₆H₅COOH", 122.12, "Acids"),
        CompoundPreset("Calcium Carbonate", "CaCO₃", 100.086, "Minerals / Hardness"),
        CompoundPreset("Citric Acid", "C₆H₈O₇", 192.124, "Acids"),
        CompoundPreset("Hydrochloric Acid", "HCl", 36.461, "Mineral Acids"),
        CompoundPreset("Hydrogen Peroxide", "H₂O₂", 34.015, "Peroxides / Redox"),
        CompoundPreset("Iron (Fe)", "Fe", 55.845, "Metals"),
        CompoundPreset("L-Lactic Acid", "C₃H₆O₃", 90.078, "Acids"),
        CompoundPreset("Oxalic Acid Dihydrate", "H₂C₂O₄·2H₂O", 126.065, "Primary Standards"),
        CompoundPreset("Potassium Hydrogen Phthalate (KHP)", "KHC₈H₄O₄", 204.221, "Primary Standards"),
        CompoundPreset("Sodium Bicarbonate", "NaHCO₃", 84.007, "Bases"),
        CompoundPreset("Sodium Carbonate", "Na₂CO₃", 105.988, "Bases"),
        CompoundPreset("Sodium Chloride", "NaCl", 58.443, "Salts"),
        CompoundPreset("Sodium Hydroxide", "NaOH", 39.997, "Bases"),
        CompoundPreset("Sulfuric Acid", "H₂SO₄", 98.079, "Mineral Acids"),
        CompoundPreset("Tartaric Acid", "C₄H₆O₆", 150.087, "Acids")
    )

    val standardPresets: List<StandardLabPreset> = listOf(
        StandardLabPreset(
            id = "h2o2_kmno4",
            title = "H₂O₂ Assay by KMnO₄",
            subtitle = "Redox Permanganometry",
            reactionEquation = "2 MnO₄⁻ + 5 H₂O₂ + 6 H⁺ → 2 Mn²⁺ + 5 O₂ + 8 H₂O",
            titrantName = "KMnO₄ (Potassium Permanganate)",
            defaultTitrantConc = 0.02,
            titrantConcUnit = ConcUnit.Molar,
            defaultTitrantVol = 18.5,
            analyteName = "Hydrogen Peroxide (H₂O₂)",
            analyteMw = 34.015,
            ratioA = 2.0,
            ratioB = 5.0,
            defaultSampleType = SampleInputType.LIQUID_VOLUME,
            defaultSampleAmount = 1.0, // 1 mL sample
            indicator = "Self-indicating (persistent faint pink endpoint)",
            description = "Direct redox titration in acidic medium (H₂SO₄). Highly sensitive assay for pharmaceutical and industrial grade peroxides.",
            outputMetricLabels = listOf("% (w/v) H₂O₂", "% (w/w) H₂O₂", "Volume Strength (Vol = M × 5.6)")
        ),
        StandardLabPreset(
            id = "water_hardness_edta",
            title = "Total Water Hardness by EDTA",
            subtitle = "Complexometric Chelation",
            reactionEquation = "Ca²⁺/Mg²⁺ + EDTA⁴⁻ → [Ca/Mg-EDTA]²⁻ (1:1)",
            titrantName = "Na₂EDTA",
            defaultTitrantConc = 0.01,
            titrantConcUnit = ConcUnit.Molar,
            defaultTitrantVol = 14.2,
            analyteName = "Calcium Carbonate (CaCO₃ equivalent)",
            analyteMw = 100.086,
            ratioA = 1.0,
            ratioB = 1.0,
            defaultSampleType = SampleInputType.LIQUID_VOLUME,
            defaultSampleAmount = 50.0, // 50 mL tap/ground water
            indicator = "Erichrome Black T (EBT) at pH 10 (Wine-red to Pure Blue)",
            description = "Quantifies total dissolved polyvalent cations (Ca²⁺, Mg²⁺) expressed as calcium carbonate equivalent.",
            outputMetricLabels = listOf("ppm CaCO₃ (mg/L)", "°dH (German Degrees)", "Grains/Gal (gpg)", "Water Hardness Class")
        ),
        StandardLabPreset(
            id = "vinegar_naoh",
            title = "Vinegar Acidity (% Acetic Acid)",
            subtitle = "Acid-Base Neutralization",
            reactionEquation = "CH₃COOH + NaOH → CH₃COONa + H₂O",
            titrantName = "Standard NaOH",
            defaultTitrantConc = 0.1,
            titrantConcUnit = ConcUnit.Molar,
            defaultTitrantVol = 21.4,
            analyteName = "Acetic Acid (CH₃COOH)",
            analyteMw = 60.052,
            ratioA = 1.0,
            ratioB = 1.0,
            defaultSampleType = SampleInputType.LIQUID_VOLUME,
            defaultSampleAmount = 5.0, // 5 mL commercial vinegar
            indicator = "Phenolphthalein (Colorless to persistent faint pink, pH ~8.2)",
            description = "Standard USP/AOAC protocol to verify commercial food vinegar compliance (typically 4.0% - 6.0% w/v).",
            outputMetricLabels = listOf("% (w/v) Acetic Acid", "Total Acidity (g/100 mL)", "Commercial Grade Status")
        ),
        StandardLabPreset(
            id = "vit_c_iodine",
            title = "Vitamin C by Iodine / DCPIP",
            subtitle = "Iodometric Redox Titration",
            reactionEquation = "C₆H₈O₆ + I₂ → C₆H₆O₆ + 2 I⁻ + 2 H⁺",
            titrantName = "Iodine Solution (I₂ / KI)",
            defaultTitrantConc = 0.005,
            titrantConcUnit = ConcUnit.Molar,
            defaultTitrantVol = 16.8,
            analyteName = "Ascorbic Acid (C₆H₈O₆)",
            analyteMw = 176.124,
            ratioA = 1.0,
            ratioB = 1.0,
            defaultSampleType = SampleInputType.SOLID_WEIGHT,
            defaultSampleAmount = 500.0, // 500 mg tablet crushed
            indicator = "Starch indicator (Colorless to persistent deep blue-black)",
            description = "Quantitative determination of ascorbic acid in citrus juice, functional beverages, or dietary pharmaceutical tablets.",
            outputMetricLabels = listOf("mg Ascorbic Acid", "% (w/w) Vitamin C", "mg per Tablet / 100 mL")
        ),
        StandardLabPreset(
            id = "chloride_argentometry",
            title = "Chloride by Argentometry (Mohr)",
            subtitle = "Precipitation Titration",
            reactionEquation = "Ag⁺ + Cl⁻ → AgCl(s) ↓ ; Indicator: 2 Ag⁺ + CrO₄²⁻ → Ag₂CrO₄(s) (Red-brown)",
            titrantName = "Silver Nitrate (AgNO₃)",
            defaultTitrantConc = 0.1,
            titrantConcUnit = ConcUnit.Molar,
            defaultTitrantVol = 12.3,
            analyteName = "Chloride (Cl⁻) / NaCl",
            analyteMw = 35.453, // Cl-
            ratioA = 1.0,
            ratioB = 1.0,
            defaultSampleType = SampleInputType.LIQUID_VOLUME,
            defaultSampleAmount = 25.0, // 25 mL sample
            indicator = "Potassium Chromate (K₂CrO₄) (White precipitate to brick-red Ag₂CrO₄)",
            description = "Mohr titration for chloride ions in saline solutions, food samples, brackish groundwater, or physiological saline.",
            outputMetricLabels = listOf("ppm Chloride (mg/L Cl⁻)", "% (w/v) NaCl", "g/L NaCl")
        ),
        StandardLabPreset(
            id = "iron_redox",
            title = "Iron (Fe²⁺) by Dichromate / KMnO₄",
            subtitle = "Redox Permanganometry / Dichromate",
            reactionEquation = "MnO₄⁻ + 5 Fe²⁺ + 8 H⁺ → Mn²⁺ + 5 Fe³⁺ + 4 H₂O",
            titrantName = "KMnO₄ (1:5) or K₂Cr₂O₇ (1:6)",
            defaultTitrantConc = 0.02,
            titrantConcUnit = ConcUnit.Molar,
            defaultTitrantVol = 15.0,
            analyteName = "Iron (Fe)",
            analyteMw = 55.845,
            ratioA = 1.0,
            ratioB = 5.0,
            defaultSampleType = SampleInputType.SOLID_WEIGHT,
            defaultSampleAmount = 1.25, // 1.25 g iron ore / alloy
            indicator = "Self-indicating KMnO₄ or Diphenylamine sulfonate for Dichromate",
            description = "Determination of ferrous iron in digested ore minerals, dietary iron supplements, or industrial galvanic plating baths.",
            outputMetricLabels = listOf("Mass of Fe (mg)", "% (w/w) Iron", "Fe Concentration (mg/L)")
        )
    )
}
