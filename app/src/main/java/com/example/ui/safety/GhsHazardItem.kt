package com.example.ui.safety

enum class GhsSignalWord {
    DANGER,
    WARNING
}

data class GhsHazardItem(
    val id: String,
    val titleEn: String,
    val code: String, // e.g., GHS01
    val signalWord: GhsSignalWord,
    val overviewEn: String,
    val hazardClasses: List<String>,
    val precautionaryActions: List<String>,
    val iconType: GhsIconType
) {
    val title: String get() = titleEn
    val overview: String get() = overviewEn
}

enum class GhsIconType {
    FLAME,                  // GHS02
    FLAME_OVER_CIRCLE,      // GHS03 Oxidizer
    CORROSIVE,              // GHS05
    EXPLODING_BOMB,         // GHS01 Explosive
    HEALTH_HAZARD,          // GHS08 Carcinogen / Systemic
    SKULL_CROSSBONES,       // GHS06 Acute Toxicity
    GAS_CYLINDER,           // GHS04 Gas Under Pressure
    EXCLAMATION_MARK,       // GHS07 Irritant / Narcotic
    ENVIRONMENT             // GHS09 Aquatic Toxicity
}

val standardGhsHazardItems = listOf(
    GhsHazardItem(
        id = "ghs01_exploding_bomb",
        titleEn = "Exploding Bomb",
        code = "GHS01",
        signalWord = GhsSignalWord.DANGER,
        overviewEn = "Unstable explosives, self-reactive substances, and organic peroxides that can detonate or deflagrate rapidly.",
        hazardClasses = listOf(
            "Unstable Explosives (Divisions 1.1, 1.2, 1.3, 1.4)",
            "Self-Reactive Substances & Mixtures (Types A, B)",
            "Organic Peroxides (Types A, B)"
        ),
        precautionaryActions = listOf(
            "Obtain special instructions before handling.",
            "Keep away from heat, hot surfaces, sparks, open flames, friction, and shock.",
            "Wear face shield and personal blast protection.",
            "Store in dedicated explosion-proof magazine storage."
        ),
        iconType = GhsIconType.EXPLODING_BOMB
    ),
    GhsHazardItem(
        id = "ghs02_flame",
        titleEn = "Flammable",
        code = "GHS02",
        signalWord = GhsSignalWord.DANGER,
        overviewEn = "Flammable gases, aerosols, liquids, and solids; self-heating substances, and pyrophorics.",
        hazardClasses = listOf(
            "Flammable Gases (Category 1, 2) & Aerosols (Cat 1, 2)",
            "Flammable Liquids (Cat 1, 2, 3) & Solids (Cat 1, 2)",
            "Pyrophoric Liquids & Solids (Cat 1)",
            "Self-Heating Substances (Cat 1, 2)",
            "Emits Flammable Gases in Contact with Water (Cat 1, 2, 3)"
        ),
        precautionaryActions = listOf(
            "Keep away from heat, sparks, open flames, and hot surfaces — No smoking.",
            "Ground/bond container and receiving equipment.",
            "Use explosion-proof electrical, ventilating, and lighting equipment.",
            "In case of fire: Use dry chemical, alcohol-resistant foam, or CO2 to extinguish."
        ),
        iconType = GhsIconType.FLAME
    ),
    GhsHazardItem(
        id = "ghs03_flame_over_circle",
        titleEn = "Oxidizing",
        code = "GHS03",
        signalWord = GhsSignalWord.DANGER,
        overviewEn = "Oxidizing gases, liquids, and solids which may cause or intensify fires, or cause explosions when mixed with combustibles.",
        hazardClasses = listOf(
            "Oxidizing Gases (Category 1)",
            "Oxidizing Liquids (Categories 1, 2, 3)",
            "Oxidizing Solids (Categories 1, 2, 3)"
        ),
        precautionaryActions = listOf(
            "Keep/Store away from clothing, reducing agents, and combustible materials.",
            "Take all precautions to avoid mixing with combustibles.",
            "Wear fire/flame resistant clothing and neoprene gloves.",
            "In case of major fire: Evacuate area; fight fire remotely due to explosion risk."
        ),
        iconType = GhsIconType.FLAME_OVER_CIRCLE
    ),
    GhsHazardItem(
        id = "ghs04_gas_cylinder",
        titleEn = "Gas Under Pressure",
        code = "GHS04",
        signalWord = GhsSignalWord.WARNING,
        overviewEn = "Compressed, liquefied, dissolved, or refrigerated liquefied gases. May explode if heated or cause cryogenic burns.",
        hazardClasses = listOf(
            "Compressed Gas",
            "Liquefied Gas",
            "Refrigerated Liquefied Gas (Cryogenic)",
            "Dissolved Gas"
        ),
        precautionaryActions = listOf(
            "Protect cylinders from direct sunlight and store in well-ventilated areas below 52°C (125°F).",
            "Secure cylinders firmly in upright position with safety chains or brackets.",
            "Use approved regulators and pressure-relief valves only.",
            "Wear insulated cold-protecting gloves when handling cryogenic liquids."
        ),
        iconType = GhsIconType.GAS_CYLINDER
    ),
    GhsHazardItem(
        id = "ghs05_corrosive",
        titleEn = "Corrosive",
        code = "GHS05",
        signalWord = GhsSignalWord.DANGER,
        overviewEn = "Causes severe skin burns, permanent eye damage, and irreversibly corrodes metals.",
        hazardClasses = listOf(
            "Skin Corrosion/Irritation (Category 1A, 1B, 1C)",
            "Serious Eye Damage (Category 1)",
            "Corrosive to Metals (Category 1)"
        ),
        precautionaryActions = listOf(
            "Do not breathe dusts, fumes, mists, or vapors.",
            "Wear heavy butyl/nitrile gloves, splash goggles, and face shield.",
            "IF ON SKIN (or hair): Take off immediately all contaminated clothing. Rinse with water/shower for 15+ min.",
            "IF IN EYES: Rinse cautiously with water for several minutes. Remove contact lenses immediately."
        ),
        iconType = GhsIconType.CORROSIVE
    ),
    GhsHazardItem(
        id = "ghs06_skull_crossbones",
        titleEn = "Acute Toxicity (Fatal/Toxic)",
        code = "GHS06",
        signalWord = GhsSignalWord.DANGER,
        overviewEn = "Fatal or toxic substances if swallowed, absorbed through skin, or inhaled in low doses.",
        hazardClasses = listOf(
            "Acute Toxicity Oral (Categories 1, 2, 3)",
            "Acute Toxicity Dermal (Categories 1, 2, 3)",
            "Acute Toxicity Inhalation (Categories 1, 2, 3)"
        ),
        precautionaryActions = listOf(
            "Do not eat, drink, or smoke when using this product. Wash hands thoroughly after handling.",
            "Always handle inside a certified chemical fume hood.",
            "IF SWALLOWED: Immediately call a POISON CENTER or doctor/physician. Rinse mouth.",
            "Store locked up in restricted access hazardous cabinets."
        ),
        iconType = GhsIconType.SKULL_CROSSBONES
    ),
    GhsHazardItem(
        id = "ghs07_exclamation_mark",
        titleEn = "Harmful / Irritant",
        code = "GHS07",
        signalWord = GhsSignalWord.WARNING,
        overviewEn = "Causes skin/eye irritation, skin sensitization, respiratory tract irritation, or narcotic effects.",
        hazardClasses = listOf(
            "Acute Toxicity Harmful (Category 4)",
            "Skin Irritation (Cat 2) & Eye Irritation (Cat 2A)",
            "Skin Sensitization (Cat 1)",
            "Specific Target Organ Toxicity Single Exposure (Cat 3 - Respiratory/Narcotic)"
        ),
        precautionaryActions = listOf(
            "Avoid breathing mist, vapors, or spray. Use only outdoors or in well-ventilated space.",
            "Wear protective nitrile gloves and safety glasses.",
            "IF INHALED: Remove victim to fresh air and keep comfortable for breathing.",
            "Dispose of contents/container according to chemical waste regulations."
        ),
        iconType = GhsIconType.EXCLAMATION_MARK
    ),
    GhsHazardItem(
        id = "ghs08_health_hazard",
        titleEn = "Health Hazard / Carcinogen",
        code = "GHS08",
        signalWord = GhsSignalWord.DANGER,
        overviewEn = "Known or suspected human carcinogens, respiratory sensitizers, germ cell mutagens, reproductive toxins, and target organ toxicants.",
        hazardClasses = listOf(
            "Respiratory Sensitizer (Category 1)",
            "Germ Cell Mutagenicity (Categories 1A, 1B, 2)",
            "Carcinogenicity (Categories 1A, 1B, 2)",
            "Reproductive Toxicity (Categories 1A, 1B, 2)",
            "STOT Single/Repeated Exposure (Cat 1, 2) & Aspiration Hazard"
        ),
        precautionaryActions = listOf(
            "Obtain special safety instructions before use; handle only if trained.",
            "Use personal protective equipment including approved organic/particulate respirator.",
            "IF exposed or concerned: Get immediate medical advice/attention.",
            "Restrict access to authorized laboratory personnel only."
        ),
        iconType = GhsIconType.HEALTH_HAZARD
    ),
    GhsHazardItem(
        id = "ghs09_environment",
        titleEn = "Environmental Hazard",
        code = "GHS09",
        signalWord = GhsSignalWord.WARNING,
        overviewEn = "Acute and chronic toxicity to aquatic ecosystems with long-lasting detrimental effects.",
        hazardClasses = listOf(
            "Aquatic Acute Toxicity (Category 1)",
            "Aquatic Chronic Toxicity (Categories 1, 2)"
        ),
        precautionaryActions = listOf(
            "Avoid release to the environment; never pour down laboratory sinks.",
            "Collect and neutralize spillage immediately using appropriate absorbent booms.",
            "Dispose of contents as dedicated hazardous chemical waste in labeled containers.",
            "Comply with EPA and local environmental discharge standards."
        ),
        iconType = GhsIconType.ENVIRONMENT
    )
)
