package com.example.ui.safety.cleaning

class CleaningProtocolRepository {
    fun getProtocol(residue: ResidueType, labware: LabwareType): CleaningProtocol {
        val warning = mutableListOf<String>()
        val ppe = mutableListOf("Safety Glasses / Goggles", "Lab Coat", "Standard Nitrile Gloves")
        var preTreat: String? = null
        var washSteps = listOf<String>()
        var rinseDry = ""
        var disposal = ""

        when (labware) {
            LabwareType.VOLUMETRIC_GLASS -> {
                warning.add("CRITICAL: Never bake volumetric glassware above 60°C. High heat permanently ruins calibration.")
                warning.add("Avoid prolonged soaking in strongly alkaline solutions (e.g., base baths) as they etch the glass and change volume.")
                rinseDry = "Triple rinse with Deionized (DI) water. Air dry or dry in an oven strictly below 60°C."
            }
            LabwareType.QUARTZ_OPTICAL -> {
                warning.add("CRITICAL: Never use abrasive brushes, scouring pads, or strong alkaline baths on quartz cuvettes to prevent scratching/etching optical faces.")
                rinseDry = "Rinse 5x with DI water, then with spectral-grade methanol or acetone. Blow dry with clean, oil-free nitrogen or air dry. Do NOT wipe with paper towels."
            }
            LabwareType.PLASTIC_POLYOLEFIN -> {
                warning.add("Avoid prolonged exposure to halogenated solvents or strong oxidizing acids (e.g., concentrated nitric acid).")
                rinseDry = "Triple rinse with DI water. Air dry or dry at temperatures <80°C to prevent melting/warping."
            }
            LabwareType.PLASTIC_PTFE -> {
                rinseDry = "Triple rinse with DI water. Air dry or oven dry (PTFE is highly heat and chemical resistant)."
            }
            LabwareType.BOROSILICATE_GLASS -> {
                rinseDry = "Triple rinse with tap water, followed by triple rinse with DI water. Oven dry at 100-120°C."
            }
        }

        when (residue) {
            ResidueType.ORGANIC_GREASE -> {
                ppe.add("Fume Hood (for solvent use)")
                if (labware == LabwareType.VOLUMETRIC_GLASS || labware == LabwareType.QUARTZ_OPTICAL) {
                     washSteps = listOf(
                         "Rinse with a suitable volatile organic solvent (e.g., Acetone, Hexane) to dissolve bulk grease.",
                         "Wash with warm water and a mild laboratory detergent (e.g., Alconox, Neutrad).",
                         "For stubborn stains in non-volumetric glass, a brief soak in a mild base bath (KOH/Isopropanol) can be used, but minimize time."
                     )
                } else if (labware == LabwareType.PLASTIC_POLYOLEFIN) {
                    warning.add("Do not use strong non-polar solvents (like Hexane or Toluene) extensively as they can swell/degrade PP/HDPE.")
                    washSteps = listOf(
                        "Wipe excess grease with a paper towel.",
                        "Wash thoroughly with hot water and strong laboratory detergent.",
                        "Rinse with a mild solvent like Ethanol or Isopropanol if necessary."
                    )
                } else {
                    washSteps = listOf(
                        "Rinse with a suitable volatile organic solvent (e.g., Acetone or Hexane) to remove the bulk of the organics.",
                        "If grease persists, soak in a base bath (KOH in Isopropanol/Ethanol) for 2-4 hours.",
                        "Remove from base bath and carefully rinse with water.",
                        "Wash with warm water and laboratory detergent."
                    )
                }
                disposal = "Dispose of initial solvent rinses in appropriate Non-Halogenated or Halogenated Organic Waste. Wash water goes to aqueous drain (if permitted by EHS)."
            }
            ResidueType.INORGANIC_SALTS -> {
                washSteps = listOf(
                    "Rinse thoroughly with warm tap water to dissolve bulk salts.",
                    "If insoluble salts remain, soak in dilute acid (e.g., 1M HCl or 10% HNO3) for 15-30 minutes to dissolve mineral scales.",
                    "Wash with warm water and laboratory detergent."
                )
                disposal = "Aqueous acid washes must be neutralized or disposed of in Aqueous Acid Waste. Rinse water goes to aqueous drain."
            }
            ResidueType.TRACE_METALS -> {
                ppe.add("Heavy Duty Gloves (for acid handling)")
                ppe.add("Fume Hood Mandatory")
                preTreat = "Ensure labware is completely free of organic residues before acid washing to prevent violent reactions."
                washSteps = listOf(
                    "Pre-clean with standard laboratory detergent and rinse with DI water.",
                    "Soak in a 10-20% Nitric Acid (HNO3) or Hydrochloric Acid (HCl) bath for 12-24 hours.",
                    "Remove carefully from the acid bath and drain excess acid back into the bath."
                )
                rinseDry = "Rinse 5-6 times with ultra-pure Milli-Q (18.2 MΩ) water. Air dry in a clean hood to prevent airborne contamination. Do NOT use standard ovens which may introduce metal dust."
                disposal = "Spent acid from baths goes to Heavy Metal / Acid Aqueous Waste. Do NOT mix with organic waste."
            }
            ResidueType.BIOLOGICAL_PROTEIN -> {
                preTreat = "Autoclave the labware first if it contains infectious biohazards."
                washSteps = listOf(
                    "Do NOT use hot water initially, as it will coagulate proteins and bake them onto the surface.",
                    "Rinse thoroughly with cold water to remove loose biological material.",
                    "Soak in a specialized enzymatic detergent (e.g., Tergazyme) prepared with warm (not hot) water for 1-2 hours.",
                    "Scrub gently and rinse with DI water."
                )
                if (labware == LabwareType.PLASTIC_POLYOLEFIN) {
                    warning.add("Autoclaving must be done carefully. PP is autoclavable, but HDPE will melt. Ensure plastic type before heating.")
                }
                disposal = "Bleach or autoclave biohazardous waste before disposal. Enzymatic wash water goes to aqueous drain."
            }
            ResidueType.AIR_WATER_SENSITIVE -> {
                ppe.add("Flame-Resistant Lab Coat")
                ppe.add("Fume Hood Mandatory")
                warning.add("CRITICAL HAZARD: NEVER put unquenched air/water-sensitive residues directly in the sink or water bath. Risk of fire and explosion.")
                preTreat = "QUENCHING REQUIRED: In a fume hood, under an inert atmosphere (if possible), slowly add a dry, less reactive alcohol (e.g., Isopropanol or tert-Butanol) to quench unreacted reagents. Once bubbling ceases, slowly add Ethanol, then Methanol, then dropwise Water."
                washSteps = listOf(
                    "Ensure the quenching process is 100% complete and no reactivity remains.",
                    "Rinse the vessel with a suitable organic solvent to remove quenched byproducts.",
                    "Proceed with standard detergent and water washing."
                )
                disposal = "Quench solutions must be disposed of in appropriate Organic Waste containers. Ensure they are fully deactivated before tightly capping."
            }
            ResidueType.POLYMER_RESIN -> {
                ppe.add("Fume Hood (for solvent/acid use)")
                if (labware == LabwareType.PLASTIC_POLYOLEFIN) {
                    warning.add("Aggressive solvents needed for polymers may melt or dissolve plastic labware. Physical removal or discarding may be required.")
                    washSteps = listOf(
                        "Attempt to physically peel off the polymer if possible without scratching.",
                        "If solvent is needed, verify compatibility. Consider discarding cheap plasticware."
                    )
                } else {
                    washSteps = listOf(
                        "Scrape out as much bulk polymer as possible using a non-scratching spatula (e.g., Teflon or wood).",
                        "Determine a solvent that swells or dissolves the specific polymer (e.g., THF, DCM, or Toluene) and soak.",
                        "If solvent fails, use a strong oxidizing agent (e.g., Piranha solution or Base Bath) ONLY for Borosilicate glass. (WARNING: DO NOT use Piranha on plastics or if organics are not mostly removed)."
                    )
                }
                disposal = "Dispose of polymer-solvent mixtures in Organic Waste. Solid cured polymers can often go in solid waste."
            }
        }

        return CleaningProtocol(
            residueType = residue,
            labwareType = labware,
            compatibilityWarning = if (warning.isNotEmpty()) warning.joinToString("\n\n") else null,
            ppeRequirements = ppe.distinct(),
            preTreatment = preTreat,
            steps = washSteps,
            rinseAndDry = rinseDry,
            wasteDisposal = disposal
        )
    }
}
