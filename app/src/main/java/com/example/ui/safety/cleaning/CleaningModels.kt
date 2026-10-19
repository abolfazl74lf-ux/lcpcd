package com.example.ui.safety.cleaning

enum class ResidueType(val displayName: String) {
    ORGANIC_GREASE("Organics, Oils & Grease"),
    INORGANIC_SALTS("Inorganic Salts & Mineral Scales"),
    TRACE_METALS("Trace Metals / Spectrometry Prep"),
    BIOLOGICAL_PROTEIN("Biologicals, Culture Media & Proteins"),
    AIR_WATER_SENSITIVE("Pyrophoric / Air-Sensitive Residues"),
    POLYMER_RESIN("Polymers, Resins & Silicone")
}

enum class LabwareType(val displayName: String) {
    BOROSILICATE_GLASS("Borosilicate Glass (Beakers, Erlenmeyers)"),
    VOLUMETRIC_GLASS("Volumetric Ware (Flasks, Pipettes, Burettes)"),
    QUARTZ_OPTICAL("Quartz / Spectrophotometer Cuvettes"),
    PLASTIC_POLYOLEFIN("Polypropylene (PP) / HDPE"),
    PLASTIC_PTFE("PTFE (Teflon) / PFA")
}

data class CleaningProtocol(
    val residueType: ResidueType,
    val labwareType: LabwareType,
    val compatibilityWarning: String?,
    val ppeRequirements: List<String>,
    val preTreatment: String?,
    val steps: List<String>,
    val rinseAndDry: String,
    val wasteDisposal: String
)
