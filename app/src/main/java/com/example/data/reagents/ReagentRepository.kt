package com.example.data.reagents

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class ReagentRepository {

    val reagents = listOf(
        // Reductions
        ChemicalReagent(
            id = "nabh4",
            name = "Sodium Borohydride",
            formula = "NaBH4",
            activeSpecies = "Nucleophilic H⁻",
            primaryFunction = "Mild reducing agent",
            reactionMechanism = "Hydride transfer to electrophilic carbonyl carbon",
            compatibleTargetGroups = listOf("Aldehydes", "Ketones", "Acid Chlorides"),
            unreactiveGroups = listOf("Esters", "Amides", "Carboxylic Acids", "Nitriles"),
            recommendedSolvents = listOf("Methanol", "Ethanol", "Water"),
            keyAdvantages = "Mild, easy to handle, chemoselective for aldehydes/ketones in presence of esters.",
            safetyHazards = listOf("Reacts with water/acids to release flammable hydrogen gas"),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Reduction of ketones and aldehydes to alcohols.",
                "Demercuration of organomercury compounds."
            ),
            labConditions = listOf(
                "Handling & Weighing: Relatively safe and easy to handle compared to LAH. Can be weighed in open air.",
                "Solvent Compatibility: Reacts slowly with water and methanol/ethanol, which are often used as solvents for the reaction.",
                "Acid Incompatibility: Avoid contact with strong acids, as this rapidly generates flammable hydrogen gas and diborane.",
                "Workup: Workup is simply quenched with dilute acid or water."
            )
        ),
        ChemicalReagent(
            id = "lialh4",
            name = "Lithium Aluminum Hydride (LAH)",
            formula = "LiAlH4",
            commonName = "LAH / Lithium Tetrahydridoaluminate",
            activeSpecies = "Nucleophilic Hydride [AlH4- / H-]",
            primaryFunction = "Extremely powerful, non-selective hydride reducing agent for carbonyls, carboxylic acid derivatives, and polar pi bonds",
            reactionMechanism = "Direct nucleophilic hydride addition into carbonyl or nitrile pi* orbital; aluminum coordinates to oxygen, stabilizing tetrahedral intermediate before collapse or protonation upon aqueous quench.",
            compatibleTargetGroups = listOf("Esters (to Primary Alcohols)", "Carboxylic Acids (to Primary Alcohols)", "Amides (to Amines)", "Nitriles (to Primary Amines)", "Ketones/Aldehydes (to Alcohols)", "Epoxides (Ring Opening)"),
            unreactiveGroups = listOf("Isolated Alkenes", "Isolated Alkynes", "Alkanes"),
            recommendedSolvents = listOf("Anhydrous Diethyl Ether", "Anhydrous THF"),
            keyAdvantages = "Universally powerful reduction capable of reducing even stubborn carboxylic acids and amides where NaBH4 fails completely.",
            safetyHazards = listOf(
                "EXTREMELY DANGEROUS IF EXPOSED TO MOISTURE; reacts explosively releasing hydrogen gas",
                "Pyrophoric gray powder in humid air; flammable ethereal solvent vapors",
                "Violent exotherm upon quenching; requires controlled Fieser workup"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Reduction of esters and carboxylic acids to primary alcohols.",
                "Reduction of amides, nitriles, and azides to amines.",
                "Reduction of ketones and aldehydes to alcohols.",
                "Nucleophilic ring-opening of epoxides."
            ),
            labConditions = listOf(
                "Extreme Moisture Danger: EXTREMELY DANGEROUS IF EXPOSED TO MOISTURE. Reacts violently and explosively with water or even ambient humidity to release flammable hydrogen gas.",
                "Inert Atmosphere: Must be weighed and handled under strict inert atmosphere (Argon/N2) using absolutely anhydrous ethereal solvents (dry THF or diethyl ether).",
                "Fieser Quench Protocol: Quenching LAH reactions requires extreme caution, classically using the Fieser method (x mL water, x mL 15% NaOH, 3x mL water per x grams of LAH) to form a granular, easily filterable aluminum salt.",
                "Exotherm Moderation: Cool reaction flask in an ice bath (0 °C) before adding quench reagents dropwise with vigorous stirring."
            )
        ),
        ChemicalReagent(
            id = "dibal-h",
            name = "Diisobutylaluminum Hydride",
            formula = "[(CH3)2CHCH2]2AlH",
            commonName = "DIBAL-H",
            activeSpecies = "Electrophilic/Nucleophilic H⁻ delivery",
            primaryFunction = "Selective reducing agent",
            reactionMechanism = "Coordination of Al to carbonyl oxygen, followed by intramolecular hydride transfer",
            compatibleTargetGroups = listOf("Esters (to aldehydes)", "Nitriles (to aldehydes)", "Lactones (to lactols)"),
            unreactiveGroups = listOf(),
            recommendedSolvents = listOf("Toluene", "Hexane", "DCM (at -78 °C)"),
            keyAdvantages = "Can reduce esters and nitriles to aldehydes at low temperatures (-78 °C) without over-reduction.",
            safetyHazards = listOf("Pyrophoric", "Reacts violently with water"),
            category = ReagentCategory.Reduction
        ),
        ChemicalReagent(
            id = "stab",
            name = "Sodium Triacetoxyborohydride",
            formula = "NaBH(OAc)3",
            commonName = "STAB",
            activeSpecies = "Nucleophilic H⁻",
            primaryFunction = "Reductive amination",
            reactionMechanism = "Hydride transfer to iminium ion intermediate",
            compatibleTargetGroups = listOf("Imines", "Iminium ions"),
            unreactiveGroups = listOf("Aldehydes (slow)", "Ketones (very slow)"),
            recommendedSolvents = listOf("DCE", "THF", "DCM"),
            keyAdvantages = "Mild, selective for imines over aldehydes/ketones, perfect for one-pot reductive amination.",
            safetyHazards = listOf("Reacts with water to release hydrogen"),
            category = ReagentCategory.Reduction
        ),
        ChemicalReagent(
            id = "nabh3cn",
            name = "Sodium Cyanoborohydride",
            formula = "NaBH3CN",
            activeSpecies = "Nucleophilic H⁻",
            primaryFunction = "Reductive amination at acidic pH",
            reactionMechanism = "Hydride transfer",
            compatibleTargetGroups = listOf("Imines", "Iminium ions"),
            unreactiveGroups = listOf("Aldehydes/Ketones at neutral pH"),
            recommendedSolvents = listOf("Methanol", "THF (with mild acid)"),
            keyAdvantages = "Stable in slightly acidic aqueous solutions, allowing reduction of iminium ions formed in situ.",
            safetyHazards = listOf("Highly toxic (cyanide)", "Releases HCN gas with strong acids"),
            category = ReagentCategory.Reduction
        ),

        // Oxidations
        ChemicalReagent(
            id = "dmp",
            name = "Dess-Martin Periodinane",
            formula = "C13H13IO8",
            commonName = "DMP",
            activeSpecies = "Hypervalent Iodine(V)",
            primaryFunction = "Mild oxidation of alcohols",
            reactionMechanism = "Ligand exchange with alcohol, followed by alpha-proton abstraction and elimination",
            compatibleTargetGroups = listOf("Primary Alcohols (to Aldehydes)", "Secondary Alcohols (to Ketones)"),
            unreactiveGroups = listOf("Double bonds", "Sensitive protective groups"),
            recommendedSolvents = listOf("DCM"),
            keyAdvantages = "Very mild, avoids over-oxidation to carboxylic acids, occurs at room temperature, neutral conditions.",
            safetyHazards = listOf("Potentially explosive under heavy impact or heating >130 °C"),
            category = ReagentCategory.Oxidation
        ),
        ChemicalReagent(
            id = "mcpba",
            name = "meta-Chloroperoxybenzoic Acid",
            formula = "C7H5ClO3",
            commonName = "m-CPBA",
            activeSpecies = "Electrophilic Oxygen",
            primaryFunction = "Epoxidation and Baeyer-Villiger Oxidation",
            reactionMechanism = "Concerted oxygen transfer to double bond (butterfly mechanism)",
            compatibleTargetGroups = listOf("Alkenes (to Epoxides)", "Ketones (to Esters)"),
            unreactiveGroups = listOf("Alkanes", "Aromatics (usually)"),
            recommendedSolvents = listOf("DCM", "Chloroform"),
            keyAdvantages = "Reliable, chemoselective epoxidation, solid reagent.",
            safetyHazards = listOf("Shock-sensitive explosive if pure, usually sold as ~70% w/w with water/acid to stabilize"),
            category = ReagentCategory.Oxidation
        ),
        ChemicalReagent(
            id = "swern",
            name = "Swern Oxidation Reagents",
            formula = "(COCl)2 + DMSO",
            activeSpecies = "Alkoxysulfonium ylide",
            primaryFunction = "Oxidation of alcohols",
            reactionMechanism = "Activation of DMSO by oxalyl chloride, alcohol addition, base-promoted elimination",
            compatibleTargetGroups = listOf("Primary Alcohols (to Aldehydes)", "Secondary Alcohols (to Ketones)"),
            unreactiveGroups = listOf(),
            recommendedSolvents = listOf("DCM (at -78 °C)"),
            keyAdvantages = "No over-oxidation to carboxylic acids, avoids toxic heavy metals (like Cr).",
            safetyHazards = listOf("Evolves toxic CO and CO2 gases", "Produces malodorous dimethyl sulfide (DMS)"),
            category = ReagentCategory.Oxidation
        ),
        ChemicalReagent(
            id = "pcc",
            name = "Pyridinium Chlorochromate",
            formula = "[C5H5NH]+[CrO3Cl]-",
            commonName = "PCC",
            activeSpecies = "Chromium(VI)",
            primaryFunction = "Oxidation of primary alcohols to aldehydes",
            reactionMechanism = "Formation of chromate ester followed by elimination",
            compatibleTargetGroups = listOf("Primary Alcohols", "Secondary Alcohols"),
            unreactiveGroups = listOf(),
            recommendedSolvents = listOf("DCM"),
            keyAdvantages = "Avoids over-oxidation to carboxylic acids (in anhydrous conditions).",
            safetyHazards = listOf("Highly toxic", "Carcinogenic (Cr(VI))", "Environmentally hazardous"),
            category = ReagentCategory.Oxidation
        ),
        ChemicalReagent(
            id = "jones",
            name = "Jones Reagent",
            formula = "CrO3 + H2SO4 + H2O",
            activeSpecies = "Chromic acid (H2CrO4)",
            primaryFunction = "Strong oxidation",
            reactionMechanism = "Formation of chromate ester, elimination, hydration of aldehyde, second oxidation",
            compatibleTargetGroups = listOf("Primary Alcohols (to Carboxylic Acids)", "Secondary Alcohols (to Ketones)"),
            unreactiveGroups = listOf(),
            recommendedSolvents = listOf("Acetone"),
            keyAdvantages = "Rapid and robust oxidation, specifically drives primary alcohols all the way to carboxylic acids.",
            safetyHazards = listOf("Highly toxic", "Carcinogenic", "Strongly acidic"),
            category = ReagentCategory.Oxidation
        ),

        // CC Coupling
        ChemicalReagent(
            id = "grignard",
            name = "Grignard Reagents",
            formula = "R-MgX",
            activeSpecies = "Nucleophilic Carbon (Carbanion-like)",
            primaryFunction = "Nucleophilic addition to electrophiles",
            reactionMechanism = "Nucleophilic attack of carbanion equivalent on electrophilic center",
            compatibleTargetGroups = listOf("Aldehydes", "Ketones", "Esters", "Epoxides", "CO2"),
            unreactiveGroups = listOf("Protic groups (must be protected)"),
            recommendedSolvents = listOf("Diethyl Ether", "THF"),
            keyAdvantages = "Versatile C-C bond formation, widely accessible.",
            safetyHazards = listOf("Reacts violently with water", "Highly flammable solvents required"),
            category = ReagentCategory.CC_Coupling
        ),
        ChemicalReagent(
            id = "organolithium",
            name = "Organolithium Reagents",
            formula = "R-Li",
            activeSpecies = "Strongly nucleophilic and basic Carbon",
            primaryFunction = "Strong nucleophile, strong base",
            reactionMechanism = "Nucleophilic addition, deprotonation",
            compatibleTargetGroups = listOf("Carbonyls", "Epoxides", "Halides (halogen-metal exchange)"),
            unreactiveGroups = listOf("Protic groups"),
            recommendedSolvents = listOf("Hexane", "THF", "Diethyl Ether"),
            keyAdvantages = "More reactive than Grignard reagents, useful for demanding additions or strong deprotonation (e.g., n-BuLi, t-BuLi).",
            safetyHazards = listOf("Highly pyrophoric (especially t-BuLi)", "Reacts explosively with water"),
            category = ReagentCategory.CC_Coupling
        ),
        ChemicalReagent(
            id = "wittig",
            name = "Wittig Reagents",
            formula = "Ph3P=C(R)(R')",
            commonName = "Phosphonium Ylides",
            activeSpecies = "Nucleophilic Carbon on Ylide",
            primaryFunction = "Olefin synthesis",
            reactionMechanism = "[2+2] cycloaddition to form oxaphosphetane, followed by retro-[2+2] to give alkene and phosphine oxide",
            compatibleTargetGroups = listOf("Aldehydes", "Ketones"),
            unreactiveGroups = listOf("Esters", "Amides"),
            recommendedSolvents = listOf("THF", "Ether", "Toluene"),
            keyAdvantages = "Predictable regiochemistry of the double bond. Unstabilized ylides give Z-alkenes; stabilized give E-alkenes.",
            safetyHazards = listOf("Reagents used to generate ylide (e.g., n-BuLi) are dangerous"),
            category = ReagentCategory.CC_Coupling
        ),

        // Halogenation & Protection
        ChemicalReagent(
            id = "nbs",
            name = "N-Bromosuccinimide",
            formula = "C4H4BrNO2",
            commonName = "NBS",
            activeSpecies = "Electrophilic Bromine (Br+) or Bromine radical (Br•)",
            primaryFunction = "Allylic/Benzylic bromination or Electrophilic bromination",
            reactionMechanism = "Radical chain mechanism (Wohl-Ziegler) or provides low steady-state concentration of Br2",
            compatibleTargetGroups = listOf("Allylic/Benzylic positions", "Alkenes (for bromohydrin formation)", "Aromatics"),
            unreactiveGroups = listOf(),
            recommendedSolvents = listOf("CCl4 (radical)", "DMSO/H2O (bromohydrin)"),
            keyAdvantages = "Convenient solid source of bromine, allows highly regioselective radical bromination.",
            safetyHazards = listOf("Corrosive", "Toxic"),
            category = ReagentCategory.Halogenation
        ),
        ChemicalReagent(
            id = "socl2",
            name = "Thionyl Chloride",
            formula = "SOCl2",
            activeSpecies = "Electrophilic Sulfur",
            primaryFunction = "Conversion of alcohols/acids to chlorides",
            reactionMechanism = "Formation of chlorosulfite intermediate, followed by SN2 or SNi displacement by chloride",
            compatibleTargetGroups = listOf("Primary/Secondary Alcohols (to Alkyl Chlorides)", "Carboxylic Acids (to Acid Chlorides)"),
            unreactiveGroups = listOf(),
            recommendedSolvents = listOf("DCM", "Neat", "Pyridine (as base)"),
            keyAdvantages = "Byproducts (SO2, HCl) are gases, driving the reaction to completion and simplifying purification.",
            safetyHazards = listOf("Highly corrosive", "Reacts violently with water", "Toxic gases"),
            category = ReagentCategory.Halogenation
        ),
        ChemicalReagent(
            id = "tbscl",
            name = "tert-Butyldimethylsilyl Chloride",
            formula = "t-BuMe2SiCl",
            commonName = "TBSCl or TBDMSCl",
            activeSpecies = "Electrophilic Silicon",
            primaryFunction = "Protection of alcohols",
            reactionMechanism = "Nucleophilic attack of alcohol oxygen on silicon, displaced chloride",
            compatibleTargetGroups = listOf("Primary Alcohols", "Secondary Alcohols (slower)"),
            unreactiveGroups = listOf("Tertiary Alcohols (steric hindrance)"),
            recommendedSolvents = listOf("DMF", "DCM"),
            keyAdvantages = "Very stable protective group (resists bases, mild acids, nucleophiles), removed selectively with fluoride (e.g., TBAF).",
            safetyHazards = listOf("Corrosive", "Moisture sensitive"),
            category = ReagentCategory.Protection
        ),
        ChemicalReagent(
            id = "boc2o",
            name = "Di-tert-butyl dicarbonate",
            formula = "(t-BuOCO)2O",
            commonName = "Boc2O or Boc Anhydride",
            activeSpecies = "Electrophilic Carbonyl",
            primaryFunction = "Protection of amines",
            reactionMechanism = "Nucleophilic attack of amine on carbonyl, release of CO2 and t-butanol",
            compatibleTargetGroups = listOf("Primary Amines", "Secondary Amines"),
            unreactiveGroups = listOf("Alcohols (without strong base/catalyst)"),
            recommendedSolvents = listOf("DCM", "THF", "Water/Dioxane (Schotten-Baumann)"),
            keyAdvantages = "Produces Boc-protected amines (carbamates) stable to bases and nucleophiles, easily removed by strong acid (TFA, HCl).",
            safetyHazards = listOf("Flammable", "Toxic if inhaled"),
            category = ReagentCategory.Protection
        ),
        ChemicalReagent(
            id = "ac2o",
            name = "Acetic Anhydride",
            formula = "Ac2O",
            commonName = "(CH3CO)2O",
            activeSpecies = "Acyl Cation / Electrophilic Acetyl Group (CH3CO⁺)",
            primaryFunction = "Acylation and alcohol/amine protection",
            reactionMechanism = "Nucleophilic acyl substitution by alcohol, amine, or arene with acetate as leaving group",
            compatibleTargetGroups = listOf("Primary Alcohols", "Secondary Alcohols", "Phenols", "Primary/Secondary Amines", "Electron-rich Arenes"),
            unreactiveGroups = listOf("Tertiary Alcohols (without DMAP)", "Deactivated Arenes"),
            recommendedSolvents = listOf("DCM", "Pyridine", "DCE", "THF", "Neat"),
            keyAdvantages = "Milder and easier to handle than acetyl chloride; provides clean mono-acylation and reliable protection.",
            safetyHazards = listOf(
                "Strong lachrymator — causes intense eye tearing and respiratory irritation",
                "Corrosive to skin, eyes, and mucous membranes",
                "Moisture sensitive (hydrolyzes exothermically to acetic acid)",
                "Combustible liquid (flash point ~49 °C)"
            ),
            category = ReagentCategory.Acylation,
            typicalReactions = listOf(
                "Acetylation of alcohols/amines.",
                "Friedel-Crafts acylation (requires Lewis acid like AlCl3, BF3, or FeCl3)."
            ),
            labConditions = listOf(
                "Alcohol & Amine Acetylation: Conduct in dry DCM or neat at 0 °C to room temperature using a mild base such as Pyridine or Triethylamine (TEA, 1.2–2.0 eq). Add catalytic DMAP (5–10 mol%) to accelerate acetylation of sterically hindered secondary or tertiary alcohols.",
                "Friedel-Crafts Acylation: Requires stoichiometric Lewis acid (e.g., anhydrous AlCl3, BF3·OEt2, or FeCl3, typically 1.1–2.2 eq). Dissolve the aromatic substrate in anhydrous DCM or 1,2-dichloroethane, cool to 0 °C in an ice bath, and add Ac2O dropwise to control the exothermic reaction.",
                "Moisture Sensitivity & Inert Atmosphere: Ac2O is moisture-sensitive and rapidly hydrolyzes to acetic acid (AcOH) in ambient humidity. Carry out reactions under dry inert gas (N2 or Ar) using oven- or flame-dried glassware.",
                "Safety & Handling (Lachrymator): Strong lachrymator and corrosive vesicant with a sharp, vinegar-like vapor. Dispense exclusively inside an operational fume hood while wearing chemical-resistant nitrile gloves and eye protection."
            )
        ),
        ChemicalReagent(
            id = "agno3",
            name = "Silver Nitrate",
            formula = "AgNO3",
            commonName = "Lunar Caustic",
            activeSpecies = "Electrophilic / Halophilic Ag⁺",
            primaryFunction = "Halide abstraction (SN1) and Tollens oxidation",
            reactionMechanism = "Coordination of Ag⁺ to halide generates an insoluble silver halide precipitate (AgX), driving carbocation formation (SN1). In Tollens reagent ([Ag(NH3)2]⁺), Ag(I) oxidizes aldehydes to carboxylates while reducing to elemental silver mirror (Ag⁰).",
            compatibleTargetGroups = listOf("Alkyl Halides (especially tertiary, secondary, allylic, and benzylic)", "Aldehydes"),
            unreactiveGroups = listOf("Ketones", "Aryl/Vinyl Halides (inert to carbocation formation)"),
            recommendedSolvents = listOf("Water", "Methanol", "Ethanol", "Acetonitrile"),
            keyAdvantages = "Halide precipitation thermodynamically drives otherwise unfavorable substitution reactions. Classic, reliable qualitative and synthetic test for aldehydes.",
            safetyHazards = listOf(
                "Strong oxidizer and corrosive to skin/eyes",
                "Causes dark brown/black silver stains on skin upon photolytic reduction",
                "Toxic to aquatic life"
            ),
            category = ReagentCategory.Substitution,
            typicalReactions = listOf(
                "Substitution (SN1) of alkyl halides to alcohols (using H2O).",
                "Substitution (SN1) of alkyl halides to ethers (using MeOH).",
                "Tollens oxidation of aldehydes to carboxylic acids (using NH3, H2O)."
            ),
            labConditions = listOf(
                "Light Sensitivity & Storage: Highly photosensitive; store solid and stock solutions in amber glass bottles away from direct sunlight. Freshly prepared solutions ensure optimal reactivity and prevent premature photolytic reduction to Ag(0).",
                "Halide Precipitation (Driving Force): The rapid precipitation of insoluble silver halides (AgCl white, AgBr pale yellow, AgI yellow; Ksp ~ 10⁻¹⁰ to 10⁻¹⁶) irreversibly drives carbocation generation and SN1 substitution forward.",
                "Tollens Test Precautions: Prepare the diamminesilver(I) complex [Ag(NH3)2]⁺ freshly in situ by adding dilute NH4OH dropwise to aqueous AgNO3 until the brown Ag2O precipitate just redissolves. Do not store prepared Tollens reagent; dispose of immediately with dilute acid after use to prevent the formation of highly explosive silver nitride/fulminate.",
                "Handling & Skin Staining: Wear clean nitrile gloves and lab coat. Direct contact causes reduction to colloidal silver particles, causing dark black stains on skin that persist for days until epidermal exfoliation."
            )
        ),
        ChemicalReagent(
            id = "ag2o",
            name = "Silver Oxide",
            formula = "Ag2O",
            commonName = "Argentous Oxide",
            activeSpecies = "Mild oxidant Ag(I) / Insoluble mild base",
            primaryFunction = "Tollens oxidation and basic reagent for Hofmann elimination",
            reactionMechanism = "Mild single-electron transfer oxidation of aldehydes to carboxylates via silver mirror formation; in Hofmann elimination, converts quaternary ammonium halides to hydroxides in aqueous suspension.",
            compatibleTargetGroups = listOf("Aldehydes", "Quaternary Ammonium Halide Salts", "Alkyl Halides (for Williamson ether synthesis)"),
            unreactiveGroups = listOf("Ketones", "Alcohols", "Isolated Alkenes"),
            recommendedSolvents = listOf("Water (suspension)", "THF", "Methanol", "Ether"),
            keyAdvantages = "Mild, selective oxidation that tolerates acid/base-sensitive functional groups. Insoluble solid base that leaves minimal soluble ionic byproducts.",
            safetyHazards = listOf(
                "Oxidizing solid",
                "May form explosive silver compounds (silver fulminate) when mixed with ammonia upon prolonged standing",
                "Skin and eye irritant"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Tollens oxidation of aldehydes to carboxylic acids (using NH3, H2O).",
                "Acts as a base in Hoffman elimination."
            ),
            labConditions = listOf(
                "Mild Oxidizing Agent & Fresh Preparation: Acts as an exceptionally mild oxidant for aldehydes. For optimal purity and activity, prepare freshly by reacting aqueous silver nitrate (AgNO3) with sodium hydroxide (NaOH), followed by filtering, washing thoroughly with deionized water, and using as a moist paste or suspension.",
                "Hofmann Elimination Protocol: Shake or stir an aqueous suspension of Ag2O with a quaternary ammonium iodide/bromide salt to precipitate insoluble AgX, generating quaternary ammonium hydroxide in solution; subsequent gentle pyrolysis yields the least substituted (Hofmann) alkene.",
                "Explosion Hazard Prevention: Any mixture containing silver(I) and ammonia/amines (including Tollens residues) must be acidified (e.g., with dilute HNO3 or HCl) and disposed of promptly. Never let ammoniacal silver solutions evaporate to dryness or stand in unvented containers, as dangerously explosive silver fulminate (AgCNO) and silver nitride (Ag3N) can form.",
                "Reaction Suspension & Filtration: Insoluble in most organic solvents; typically employed as a heterogeneous slurry or suspension. Filter through Celite to cleanly remove spent silver/silver halide solids upon reaction completion."
            )
        ),
        ChemicalReagent(
            id = "aibn",
            name = "AIBN [2,2'-Azobis(2-methylpropionitrile)]",
            formula = "C8H12N4 (or AIBN)",
            commonName = "Azobisisobutyronitrile",
            activeSpecies = "2-Cyanoprop-2-yl Radical (·C(CH3)2CN) + N2",
            primaryFunction = "Free radical initiator for reductions, halogenations, and polymerizations",
            reactionMechanism = "Thermal or photochemical homolysis of the azo (–N=N–) bonds generates dinitrogen gas and two resonance-stabilized tertiary cyanoisopropyl free radicals to initiate chain reactions.",
            compatibleTargetGroups = listOf(
                "Alkenes (Anti-Markovnikov addition & Polymerization)",
                "Alkyl / Aryl Halides (Radical dehalogenation with Bu3SnH or (TMS)3SiH)",
                "Thiols and Silanes (Radical addition to olefins)"
            ),
            unreactiveGroups = listOf("Heterolytic polar additions in absence of radical chain carriers"),
            recommendedSolvents = listOf("Toluene", "Benzene", "Chlorobenzene", "THF", "Acetonitrile"),
            keyAdvantages = "Reliable first-order thermal decomposition kinetics; does not suffer from induced peroxide decomposition or explosive shock-sensitivity common in benzoyl peroxide.",
            safetyHazards = listOf(
                "Exothermic decomposition releases stoichiometric N2 gas (pressurization risk)",
                "Forms neurotoxic tetramethylsuccinonitrile (TMSN) upon radical recombination",
                "Thermally sensitive — store cold (< 10 °C) away from light and sparks",
                "Toxic if swallowed or inhaled"
            ),
            category = ReagentCategory.Radical_Initiator,
            typicalReactions = listOf(
                "Free-radical halogenation of alkenes (e.g., anti-Markovnikov addition of HBr).",
                "Free-radical polymerizations.",
                "Radical reductions and dehalogenations (e.g., used alongside Tributyltin hydride)."
            ),
            labConditions = listOf(
                "Thermal Activation & Temperature Window: Requires gentle heating (typically 65–85 °C, t₁/₂ ≈ 1 h at 82 °C) or UV light (λ ≈ 350 nm) to initiate homolytic cleavage of the azo linkage and liberate active cyanoisopropyl radicals.",
                "Off-Gassing & Pressure Safety: Thermolysis quantitatively liberates nitrogen gas (N2); reactions must be properly vented with a condenser or mineral oil bubbler and NEVER heated in a completely sealed, closed system without pressure relief.",
                "Cold Storage & Handling: Must be stored in a refrigerator (below 10 °C, ideally 2–4 °C) in an amber bottle away from light and heat to prevent slow, spontaneous decomposition and buildup of hazardous volatiles.",
                "Toxicity & TMSN Byproduct: Toxic solid; handle with care in a fume hood wearing nitrile gloves. Recombination of initiator radicals produces tetramethylsuccinonitrile (TMSN), a toxic byproduct requiring dedicated hazardous chemical waste handling."
            )
        ),
        ChemicalReagent(
            id = "albr3",
            name = "Aluminum Bromide",
            formula = "AlBr3",
            commonName = "Aluminum Tribromide",
            activeSpecies = "Strong Lewis Acid / Bromonium Electrophile Activator",
            primaryFunction = "Lewis acid catalyst for electrophilic aromatic substitution and Friedel-Crafts reactions",
            reactionMechanism = "Polarizes Br-Br or acyl/alkyl carbon-halogen bonds by coordinating to halogen, generating highly electrophilic halonium or carbocation/acylium intermediates.",
            compatibleTargetGroups = listOf("Arenes (Aromatic bromination)", "Acyl Halides (Friedel-Crafts acylation)", "Alkyl Halides (Friedel-Crafts alkylation)"),
            unreactiveGroups = listOf("Strongly Deactivated Arenes (e.g., Nitrobenzene)", "Basic Amines (form non-productive Lewis adducts)"),
            recommendedSolvents = listOf("DCM", "Carbon Disulfide (CS2)", "1,2-Dichloroethane", "Nitrobenzene"),
            keyAdvantages = "Exceptionally strong Lewis acid (more soluble in organic solvents and often more reactive than AlCl3); superb for brominating moderately deactivated aromatic rings.",
            safetyHazards = listOf(
                "Reacts violently and exothermically with water and moisture, generating toxic, corrosive HBr fumes",
                "Causes severe skin and eye burns (corrosive)",
                "Store under dry inert gas (N2 or Ar)"
            ),
            category = ReagentCategory.Lewis_Acid,
            typicalReactions = listOf(
                "Electrophilic bromination of arenes to aryl halides (using Br2).",
                "Friedel-Crafts acylation of arenes to aryl ketones.",
                "Friedel-Crafts alkylation of arenes to alkyl arenes."
            ),
            labConditions = listOf(
                "Moisture Reactivity & Quenching Hazard: Extremely hygroscopic and reacts violently/exothermically with water and atmospheric moisture to liberate corrosive and toxic hydrogen bromide (HBr) gas. Never expose open reagent containers to ambient air.",
                "Inert Atmosphere & Handling: Weigh and transfer under a strictly dry, inert atmosphere (Nitrogen or Argon) inside a glovebox or via rapid Schlenk techniques. Use oven- or flame-dried glassware with dry, degassed solvents (e.g., anhydrous CS2, DCM, or nitrobenzene).",
                "Catalyst Loading & Temperature Control: Typically employed in substoichiometric to catalytic amounts (5–20 mol%) for electrophilic halogenation and Friedel-Crafts alkylations, but requires > 1.0 eq for Friedel-Crafts acylations due to irreversible complexation with carbonyl oxygen. Cool reaction mixtures to 0 °C in an ice bath prior to addition to moderate exotherms.",
                "Safety & Protective Equipment: Severely corrosive to skin, eyes, and respiratory tract; causes severe chemical burns. Handle exclusively within a certified fume hood wearing heavy nitrile/neoprene gloves and safety splash goggles."
            )
        ),
        ChemicalReagent(
            id = "alcl3",
            name = "Aluminum Chloride",
            formula = "AlCl3",
            commonName = "Aluminum Trichloride",
            activeSpecies = "Strong Lewis Acid (Al³⁺ center) / Acylium/Carbocation generator",
            primaryFunction = "Archetypal Lewis acid catalyst for Friedel-Crafts reactions, EAS chlorination, and MPV reduction",
            reactionMechanism = "Coordinates to lone pairs of halogens or carbonyl oxygens, polarizing bonds to generate reactive acylium ions, carbocations, or chloronium species. In MPV, coordinates to aluminum alkoxide transition state.",
            compatibleTargetGroups = listOf("Arenes", "Acyl Chlorides / Anhydrides", "Alkyl Chlorides", "Aldehydes & Ketones (MPV reduction)"),
            unreactiveGroups = listOf("Nitrobenzenes, Benzonitriles (severely deactivated rings)", "Anilines / Pyridines (poison Lewis acid)"),
            recommendedSolvents = listOf("DCM", "1,2-Dichloroethane", "Nitrobenzene", "Isopropanol / Ethanol (for MPV reduction)"),
            keyAdvantages = "Inexpensive, robust, universal standard for electrophilic aromatic functionalization and Friedel-Crafts synthesis.",
            safetyHazards = listOf(
                "Fumes vigorously in moist air, hydrolyzing violently to release toxic HCl gas",
                "Causes severe skin burns and eye damage",
                "Exothermic hydration hazard during aqueous workup"
            ),
            category = ReagentCategory.Lewis_Acid,
            typicalReactions = listOf(
                "Electrophilic chlorination of arenes to aryl halides (using Cl2).",
                "Friedel-Crafts acylation and alkylation of arenes.",
                "Meerwein-Ponndorf-Verley reduction (reduction of ketones/alcohols to aldehydes, typically run in alcohol solvents like ethanol or isopropanol)."
            ),
            labConditions = listOf(
                "Moisture Sensitivity & Fuming Hazard: Anhydrous AlCl3 fumes heavily in moist ambient air and hydrolyzes vigorously with water to release dense, pungent hydrogen chloride (HCl) gas. Store in a tightly sealed desiccator or under an inert atmosphere.",
                "Friedel-Crafts Acylation Stoichiometry: In Friedel-Crafts acylations, AlCl3 forms a robust 1:1 coordination adduct with the acylating agent and product ketone. Consequently, use > 1.1–1.2 molar equivalents (stoichiometric excess), rather than catalytic quantities.",
                "Aqueous Acidic Workup: Product recovery from acylation requires a carefully controlled, chilled quench: slowly pour the reaction slurry into vigorously stirred ice/water containing concentrated hydrochloric acid (e.g., 10% HCl) to break the AlCl3-ketone complex and dissolve basic aluminum hydroxide salts.",
                "Solvent Selection & Catalyst Quality: Commonly dissolved or suspended in dry DCM, 1,2-dichloroethane, or nitrobenzene (an electron-poor coordinating solvent). Use pristine, pale-yellow to off-white crystalline/powdered anhydrous AlCl3; gray or clumping material indicates extensive hydrolysis to inactive hydroxyaluminum species."
            )
        ),
        ChemicalReagent(
            id = "bf3",
            name = "Boron Trifluoride",
            formula = "BF3",
            commonName = "Boron Trifluoride Etherate (BF3·OEt2)",
            activeSpecies = "Trigonal Planar Lewis Acid (B³⁺ center with vacant 2p orbital)",
            primaryFunction = "Strong Lewis acid catalyst for thioacetal/acetal formation, Friedel-Crafts, and epoxide opening",
            reactionMechanism = "Coordinates strongly to electron lone pairs of carbonyl oxygens or epoxides, enhancing electrophilicity toward attack by weak nucleophiles like thiols.",
            compatibleTargetGroups = listOf("Aldehydes & Ketones (Thioacetalization)", "Epoxides (Ring opening)", "Carboxylic Acids (Esterification)"),
            unreactiveGroups = listOf("Basic amines (coordinate irreversibly)"),
            recommendedSolvents = listOf("DCM", "Diethyl Ether", "Toluene", "Chloroform"),
            keyAdvantages = "Convenient liquid reagent as BF3·OEt2; exceptional promoter for thioacetalization and mild transesterification.",
            safetyHazards = listOf(
                "Pure BF3 is a highly toxic, corrosive gas",
                "BF3·OEt2 fumes in moist air and hydrolyzes to release toxic, corrosive HF and fluoroboric acid",
                "Causes severe burns and etches ground glass surfaces"
            ),
            category = ReagentCategory.Lewis_Acid,
            typicalReactions = listOf(
                "Conversion of ketones/aldehydes to thioacetals (activates the carbonyl oxygen towards sulfur attack)."
            ),
            labConditions = listOf(
                "Liquid Complex Formulation (BF3·OEt2): Pure gaseous BF3 is highly toxic and difficult to handle on the bench; it is almost universally dispensed as the commercially available liquid Boron Trifluoride Diethyl Etherate complex (BF3·OEt2, ~46–48% BF3 w/w).",
                "Moisture Reactivity & Fuming: Readily fuming liquid that reacts exothermically with atmospheric moisture and violently with water to form fluoroboric acid, boric acid, and corrosive HF vapors. Always uncap and measure inside a certified chemical fume hood.",
                "Inert Atmosphere & Syringe Dispensing: Transfer under dry Nitrogen or Argon using anhydrous syringe or cannula techniques. Ensure all reaction glassware is oven-dried and purged prior to adding dry solvents (e.g., anhydrous DCM, ether, or toluene).",
                "Corrosivity & Quench Protocol: Strongly corrosive to skin, eyes, and mucous membranes, and etches standard ground glass joints over time. Quench reactions cautiously by slow addition of saturated aqueous NaHCO3 at 0 °C to neutralize acidic boron fluoride species."
            )
        ),
        ChemicalReagent(
            id = "bh3",
            name = "Borane",
            formula = "BH3",
            commonName = "Borane-THF / Borane-DMS",
            activeSpecies = "Monomeric Borane (BH3) / Hydride Donor",
            primaryFunction = "Anti-Markovnikov hydroboration of alkenes/alkynes and chemoselective reduction of carboxylic acids",
            reactionMechanism = "Concerted 4-membered transition state across C=C double bond adding boron to the less substituted carbon (anti-Markovnikov syn-addition), followed by alkaline peroxide oxidation.",
            compatibleTargetGroups = listOf("Alkenes (to Anti-Markovnikov Alcohols)", "Terminal Alkynes (to Aldehydes)", "Internal Alkynes (to Ketones)", "Carboxylic Acids (reduced to Primary Alcohols)"),
            unreactiveGroups = listOf("Esters (slow compared to acids)", "Amides (slower than acids)"),
            recommendedSolvents = listOf("THF", "Diethyl Ether", "Dichloromethane"),
            keyAdvantages = "Complete regiochemical inversion compared to acid-catalyzed hydration (anti-Markovnikov); high stereospecificity (syn addition); uniquely reduces carboxylic acids in the presence of esters.",
            safetyHazards = listOf(
                "Pure diborane (B2H6) is a toxic, pyrophoric gas",
                "BH3 solutions react vigorously with water/air, releasing flammable H2 gas",
                "BH3·SMe2 has a persistent, nauseating sulfide odor",
                "Alkaline peroxide oxidation workup is strongly exothermic"
            ),
            category = ReagentCategory.Hydroboration,
            typicalReactions = listOf(
                "Hydroboration-oxidation of alkenes to anti-Markovnikov alcohols (requires NaOH, H2O2 for the oxidation step).",
                "Hydroboration-oxidation of terminal alkynes to aldehydes (via unstable enol intermediate tautomerization)."
            ),
            labConditions = listOf(
                "Reagent Solutions & Stability: Pure borane exists as diborane (B2H6), an extremely toxic, pyrophoric gas. In the laboratory, it is handled exclusively as stabilized liquid adduct solutions, primarily Borane–Tetrahydrofuran (BH3·THF, typically 1.0 M) or Borane–Dimethyl Sulfide (BH3·SMe2 / BMS, ~10 M; note: BMS has an extremely noxious, penetrating thiol stench).",
                "Strictly Anhydrous & Inert Atmosphere: Highly sensitive to moisture and protic solvents; hydrolyzes rapidly to liberate flammable hydrogen gas (H2). Conduct reactions under an active Argon or Nitrogen atmosphere using oven-dried glassware and dry septum techniques.",
                "Exothermic Oxidation Stage: The second step (hydroboration-oxidation) involves alkaline peroxide (aqueous 3 M NaOH followed by 30% H2O2). This oxidation of the trialkylborane intermediate is fiercely exothermic: cool the reaction mixture to 0 °C in an ice bath and add H2O2 dropwise with efficient stirring.",
                "Storage & Shelf-Life: Store BH3·THF refrigerated (2–8 °C) under inert gas; over time it can slowly cleave THF to form tributyl borate and lose hydride titer. BH3·SMe2 is more thermally stable at room temperature but must be handled strictly inside a fume hood due to lingering DMS odor."
            )
        ),
        ChemicalReagent(
            id = "br2",
            name = "Bromine",
            formula = "Br2",
            commonName = "Molecular Bromine",
            activeSpecies = "Electrophilic Bromonium Ion (Br⁺) / Bromine Free Radical (Br· under light)",
            primaryFunction = "Electrophilic halogenation, bromination of alkenes/arenes, and Hoffmann rearrangement",
            reactionMechanism = "Forms a cyclic bromonium ion intermediate with alkenes (leading to stereospecific anti-addition of bromide), electrophilic aromatic substitution in presence of Lewis acid, or alpha-enol bromination.",
            compatibleTargetGroups = listOf("Alkenes (to Vicinal Dibromides)", "Alkynes (to Polyhaloalkanes)", "Arenes (with Lewis acid)", "Ketones/Enols (Alpha-bromination)", "Primary Amides (Hoffmann rearrangement)"),
            unreactiveGroups = listOf("Severely deactivated arenes without catalyst", "Alkanes in dark"),
            recommendedSolvents = listOf("DCM", "Chloroform", "Glacial Acetic Acid", "Water (bromine water)", "Carbon Tetrachloride"),
            keyAdvantages = "High atom economy for electrophilic addition; distinctive color discharge from deep red/orange to colorless provides instantaneous visual confirmation of reaction completion.",
            safetyHazards = listOf(
                "Dense, volatile red liquid emitting suffocating, corrosive toxic vapor",
                "Causes severe, deep skin and eye burns (vesicant)",
                "Penetrates standard thin nitrile gloves rapidly; requires specialized PPE"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Electrophilic addition to alkenes/alkynes forming vicinal dibromides (or halohydrins in H2O).",
                "Electrophilic aromatic substitution (requires Lewis acid like FeBr3).",
                "Hoffmann rearrangement of amides to amines.",
                "Alpha-bromination of ketones and enolates.",
                "Radical halogenation of alkanes (initiated by light/hv)."
            ),
            labConditions = listOf(
                "High Volatility & Vapor Inhalation Hazard: Dense, dark red-brown liquid (density ~3.1 g/mL) with an exceptionally high vapor pressure that emits suffocating, corrosive reddish fumes at room temperature. Always handle exclusively within a certified high-velocity chemical fume hood.",
                "Protective Equipment & Material Compatibility: Severe vesicant that causes immediate, painful chemical burns on skin and tissue. Standard thin disposable nitrile gloves offer only momentary breakthrough protection (< 5 min); wear heavy SilverShield/4H gloves, neoprene, or double nitrile gloves, along with safety splash goggles and a face shield.",
                "Dispensing & Dilution Technique: Avoid dispensing pure Br2 with plastic pipettes or syringes (bromine dissolves or attacks most polymers). Use clean glass Pasteur pipettes with rubber bulbs or glass Hamilton syringes. Reactions are commonly conducted using pre-measured dilute solutions in dry DCM, chloroform, glacial acetic acid, or saturated bromine water.",
                "Quenching & Spill Mitigation: Always keep a freshly prepared 10% aqueous sodium thiosulfate (Na2S2O3) or sodium bisulfite (NaHSO3) solution ready at the bench to rapidly decolorize and reduce excess bromine spills and reaction residues to benign bromide ions."
            )
        ),
        ChemicalReagent(
            id = "bscl",
            name = "p-Bromobenzenesulfonyl chloride",
            formula = "BsCl (C6H4BrClO2S)",
            commonName = "Brosyl Chloride",
            activeSpecies = "Electrophilic Sulfonyl Sulfur / Brosylate Leaving Group Precursor",
            primaryFunction = "Activation of alcohols into excellent sulfonate ester leaving groups (alkyl brosylates)",
            reactionMechanism = "Nucleophilic attack of alcohol oxygen on the electrophilic sulfonyl chloride, releasing chloride, followed by proton abstraction by base.",
            compatibleTargetGroups = listOf("Primary Alcohols", "Secondary Alcohols", "Phenols"),
            unreactiveGroups = listOf("Tertiary Alcohols (elimination prone)", "Carboxylic Acids"),
            recommendedSolvents = listOf("DCM", "Pyridine", "Chloroform", "THF"),
            keyAdvantages = "Brosylate is an outstanding leaving group (more reactive than tosylate due to electron-withdrawing bromine); heavy bromine atom facilitates crystalline derivative formation and X-ray crystallography.",
            safetyHazards = listOf(
                "Moisture-sensitive; hydrolyzes to corrosive HCl and sulfonic acid",
                "Corrosive to skin, eyes, and respiratory tract",
                "Store desiccated in an airtight container"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Conversion of alcohols into alkyl brosylates (requires a weak base to mop up HCl)."
            ),
            labConditions = listOf(
                "Solid Reagent & Moisture Sensitivity: Crystalline solid with high stability, but moisture-sensitive; exposure to ambient humidity slowly hydrolyzes it into p-bromobenzenesulfonic acid and corrosive HCl gas. Store in a tightly capped container placed inside a desiccator.",
                "Solvent & Base Stoichiometry: Typically dissolved in anhydrous DCM, chloroform, or neat anhydrous pyridine. Employ stoichiometric to slight excess (1.2–2.0 eq) of an organic amine base such as dry pyridine, Triethylamine (TEA), or Diisopropylethylamine (DIPEA) to neutralize the stoichiometric HCl byproduct as an insoluble pyridinium or ammonium chloride salt.",
                "Catalytic Acceleration (DMAP): Add catalytic 4-(dimethylamino)pyridine (DMAP, 5–10 mol%) to facilitate rapid activation of sterically hindered secondary or primary alcohols at 0 °C to room temperature.",
                "Aqueous Acidic Workup: Upon reaction completion, quench and wash the organic layer sequentially with cold dilute mineral acid (e.g., 1 M HCl or 10% aqueous citric acid) to extract residual amine bases and pyridinium salts, followed by saturated aqueous NaHCO3 and brine to yield pristine alkyl brosylate."
            )
        ),
        ChemicalReagent(
            id = "dcc",
            name = "DCC (N,N'-dicyclohexylcarbodiimide)",
            formula = "C13H22N2",
            commonName = "Dicyclohexylcarbodiimide",
            activeSpecies = "Electrophilic Diimide Carbon / O-Acylisourea Intermediate",
            primaryFunction = "Coupling reagent and dehydration agent for amide and ester synthesis",
            reactionMechanism = "Carboxylic acid adds across carbodiimide to form reactive O-acylisourea, followed by nucleophilic attack of amine or alcohol to produce amide/ester and insoluble DCU byproduct.",
            compatibleTargetGroups = listOf("Carboxylic Acids + Amines (to Amides)", "Carboxylic Acids + Alcohols (Steglich Esterification)", "Secondary Amines"),
            unreactiveGroups = listOf("Tertiary Amines", "Simple Alkanes"),
            recommendedSolvents = listOf("DCM", "DMF", "Acetonitrile", "Ethyl Acetate"),
            keyAdvantages = "High coupling efficiency at room temperature; driving force of forming extraordinarily stable dicyclohexylurea (DCU).",
            safetyHazards = listOf(
                "Potent skin sensitizer and allergen",
                "Causes severe eye irritation and dermatitis",
                "Wear protective gloves and handle strictly in fume hood"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Formation of amides from carboxylic acids and amines.",
                "Steglich esterification (with catalytic DMAP)."
            ),
            labConditions = listOf(
                "Allergenic Sensitizer: Potent skin sensitizer and allergen. Avoid direct contact or inhalation; handle exclusively wearing nitrile gloves, lab coat, and eye protection inside a fume hood.",
                "Byproduct Removal: The reaction generates dicyclohexylurea (DCU) as a stoichiometric byproduct, which is sparingly soluble in organic solvents (like cold DCM, ethyl acetate, or acetonitrile) and is typically filtered off.",
                "Catalytic Additives: In peptide and ester couplings, include DMAP (for Steglich esterification) or HOBt/HOAt to suppress N-acylurea rearrangement and prevent racemization.",
                "Solvent Selection: Commonly run in anhydrous DCM, DMF, or acetonitrile at 0 °C to room temperature."
            )
        ),
        ChemicalReagent(
            id = "dms",
            name = "Dimethyl Sulfide",
            formula = "C2H6S (or Me2S)",
            commonName = "DMS / Methyl Sulfide",
            activeSpecies = "Nucleophilic Sulfur Atom (Lone Pair Reductant)",
            primaryFunction = "Mild reducing agent for ozonide cleavage to aldehydes/ketones and borane complexation",
            reactionMechanism = "Sulfur lone pair attacks peroxide oxygen of secondary ozonide, cleaving O-O bond to generate two carbonyl compounds and dimethyl sulfoxide (DMSO).",
            compatibleTargetGroups = listOf("Secondary Ozonides (from Alkene Ozonolysis)", "Halogens", "Borane Complexation (BH3·SMe2)"),
            unreactiveGroups = listOf("Esters", "Amides", "Carboxylic Acids"),
            recommendedSolvents = listOf("DCM", "Methanol", "Diethyl Ether"),
            keyAdvantages = "Mild reduction that preserves aldehydes without over-reducing to alcohols (unlike NaBH4) or oxidizing to carboxylic acids (unlike H2O2).",
            safetyHazards = listOf(
                "Extremely foul, persistent odor with low threshold",
                "Highly volatile and flammable liquid (b.p. 37 °C)",
                "Irritating to eyes and respiratory system"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Reductive workup for ozonolysis of alkenes."
            ),
            labConditions = listOf(
                "Odor & Ventilation: Extremely pungent, persistent sulfide odor with very low odor threshold. Always dispense and handle in a high-efficiency fume hood.",
                "Flammability: Highly volatile and flammable liquid (boiling point ~37 °C, flash point -49 °C). Keep away from open flames, heat, and ignition sources.",
                "Quenching & Deodorization: Wash glassware and quench residues with dilute household bleach (aqueous sodium hypochlorite) or hydrogen peroxide to oxidize trace sulfide to odorless DMSO or sulfone.",
                "Reaction Workup: Following ozonolysis at -78 °C, add excess DMS (2–5 eq) and allow mixture to warm gradually to room temperature over several hours."
            )
        ),
        ChemicalReagent(
            id = "ch2n2",
            name = "Diazomethane",
            formula = "CH2N2",
            commonName = "Diazomethane",
            activeSpecies = "Resonance-Stabilized Carbanion / Diazonium Leaving Group (N2)",
            primaryFunction = "Clean methylation of carboxylic acids and carbene precursor for cyclopropanation",
            reactionMechanism = "Proton transfer from carboxylic acid protonates CH2N2 to form methyldiazonium ion (CH3-N2+); carboxylate oxygen attacks methyl group with rapid loss of dinitrogen gas.",
            compatibleTargetGroups = listOf("Carboxylic Acids (to Methyl Esters)", "Alkenes (Cyclopropanation with catalyst)", "Acid Chlorides (Wolff Rearrangement / Arndt-Eistert)"),
            unreactiveGroups = listOf("Aliphatic Alcohols (unless catalyzed by Lewis acids)", "Alkanes"),
            recommendedSolvents = listOf("Diethyl Ether", "DCM", "THF"),
            keyAdvantages = "Quantitative methylation under neutral conditions with only innocuous N2 gas as the stoichiometric byproduct; avoids heating or acid catalysts.",
            safetyHazards = listOf(
                "Highly toxic, volatile yellow gas",
                "Detonation hazard when exposed to ground-glass joints, rough surfaces, or strong light",
                "Potent carcinogen and allergen"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Conversion of carboxylic acids to methyl esters (produces N2 gas).",
                "Cyclopropanation of alkenes.",
                "Wolff Rearrangement (homologation of carboxylic acids)."
            ),
            labConditions = listOf(
                "Glassware Safety: Highly sensitive and volatile yellow compound. Never use ground-glass joints, rough stir bars, or etched glass, which can induce catalytic decomposition; use specialized clear-seal glassware.",
                "In Situ Preparation: Prepared immediately prior to use as a cold, dilute ethereal solution (e.g., from Diazald or MNNG with aqueous base) behind a blast shield in a fume hood.",
                "Temperature & Light Control: Keep ethereal solutions chilled (0 °C to -20 °C) and protected from direct sunlight or intense heat.",
                "Quenching: Quench unreacted diazomethane by slowly adding dilute acetic acid dropwise until the yellow solution turns completely colorless and nitrogen gas evolution ceases."
            )
        ),
        ChemicalReagent(
            id = "deuterium",
            name = "Deuterium (Heavy Hydrogen Reagents)",
            formula = "D (e.g., D2O, NaBD4, BD3)",
            commonName = "Heavy Water / Deuterated Hydrides",
            activeSpecies = "Deuteron (D+) / Deuteride Anion (D-)",
            primaryFunction = "Isotopic labeling for NMR, mass spectrometry, and mechanistic elucidation",
            reactionMechanism = "Chemically identical to protium but with primary kinetic isotope effect (KIE); replaces H with D to trace hydrogen transfers and determine rate-determining steps.",
            compatibleTargetGroups = listOf("Organometallics (Grignards, Organolithiums)", "Enolates", "Carbonyls (with NaBD4 / LiAlD4)", "Alkenes (with BD3)"),
            unreactiveGroups = listOf("Inert C-H bonds without activation"),
            recommendedSolvents = listOf("Anhydrous THF", "Diethyl Ether", "D2O", "DMSO-d6"),
            keyAdvantages = "Provides distinct NMR spectroscopic signatures and mass shift (+1 Da per D atom) without perturbing chemical reactivity.",
            safetyHazards = listOf(
                "Hygroscopic; rapidly exchanges with ambient humidity",
                "Standard handling precautions matching corresponding protio reagents"
            ),
            category = ReagentCategory.Miscellaneous,
            typicalReactions = listOf(
                "Quenching organometallic reagents (Grignards, enolates, alkynyl anions) with D2O.",
                "Deuteroboration of alkenes using BD3.",
                "Reduction of ketones/aldehydes using NaBD4 or LiAlD4."
            ),
            labConditions = listOf(
                "Hygroscopic Nature: Deuterated solvents and reagents (such as D2O, CD3OD) rapidly exchange isotopic deuterium with atmospheric moisture (H2O), degrading isotopic purity.",
                "Storage & Dispensing: Store bottles tightly sealed inside desiccators or under an inert atmosphere (dry argon/nitrogen). Dispense using oven-dried or flame-dried syringes and needles.",
                "Reaction Glassware: Thoroughly dry all glassware (oven-dried at >120 °C) and assemble under inert gas flow before adding deuterium reagents.",
                "Handling Precautions: Handle deuterated reducing agents (NaBD4, LiAlD4) under identical precautions as their protio analogues, avoiding moisture contact to prevent deuterated gas evolution."
            )
        ),
        ChemicalReagent(
            id = "dibal",
            name = "DIBAL-H (Di-isobutyl aluminum hydride)",
            formula = "[(CH3)2CHCH2]2AlH (or i-Bu2AlH)",
            commonName = "Diisobutylaluminum Hydride",
            activeSpecies = "Bulky Monomeric Aluminum Hydride [i-Bu2AlH]",
            primaryFunction = "Sterically hindered reducing agent for partial reduction of esters/nitriles to aldehydes and general carbonyl reductions",
            reactionMechanism = "Electrophilic coordination of Al to carbonyl oxygen, followed by intramolecular hydride transfer. At -78 °C, the bulky tetrahedral intermediate is stable and does not collapse until aqueous workup, preventing over-reduction to alcohol.",
            compatibleTargetGroups = listOf("Esters (to Aldehydes at -78 °C)", "Nitriles (to Aldehydes at -78 °C)", "Ketones / Aldehydes (to Alcohols)", "Lactones (to Lactols)"),
            unreactiveGroups = listOf("Alkanes", "Isolated Alkenes"),
            recommendedSolvents = listOf("Toluene", "DCM", "Hexanes", "Diethyl Ether"),
            keyAdvantages = "Exceptional chemoselectivity to yield aldehydes directly from esters or nitriles in a single pot without intermediate alcohol/acid isolation.",
            safetyHazards = listOf(
                "Pyrophoric in pure liquid form; air- and moisture-reactive",
                "Reacts violently with water generating flammable isobutane gas",
                "Causes severe chemical burns; handle under dry N2 or argon"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Selective reduction of esters to aldehydes (at -70 °C).",
                "Reduction of nitriles to aldehydes (via imine hydrolysis).",
                "Reduction of ketones/aldehydes to alcohols."
            ),
            labConditions = listOf(
                "Pyrophoric & Air Sensitivity: Pyrophoric liquid in concentrated form; commercially supplied as 1.0 M solutions in toluene, hexanes, or DCM. Always handle under strictly dry inert gas (Argon/N2) using anhydrous syringe or cannula transfer techniques.",
                "Cryogenic Temperature Control: The selective partial reduction of esters or nitriles to aldehydes requires maintaining temperatures strictly at -78 °C (dry ice/acetone bath) to stabilize the tetrahedral hemiacetal or imine intermediate and prevent over-reduction to alcohols.",
                "Quenching & Emulsion Prevention: Quench extremely cautiously at -78 °C by slow addition of methanol or ethyl acetate. To prevent intractable gelatinous aluminum hydroxide emulsions, add saturated aqueous Rochelle's salt (potassium sodium tartrate) and stir vigorously until two clear, easily separated phases form.",
                "Solvent Selection: Typically run in anhydrous toluene, DCM, or diethyl ether."
            )
        ),
        ChemicalReagent(
            id = "dmp",
            name = "Dess-Martin Periodinane (DMP)",
            formula = "C11H13IO8",
            commonName = "Dess-Martin Periodinane / DMP",
            activeSpecies = "Hypervalent Iodine(V) Electrophilic Center",
            primaryFunction = "Mild, neutral oxidation of primary alcohols to aldehydes and secondary alcohols to ketones",
            reactionMechanism = "Rapid ligand exchange displacing an acetate ligand on iodine by the alcohol substrate, followed by intramolecular or base-assisted deprotonation accompanied by two-electron reductive collapse to iodinane byproduct and carbonyl.",
            compatibleTargetGroups = listOf("Primary Alcohols (to Aldehydes without over-oxidation)", "Secondary Alcohols (to Ketones)", "Allylic / Benzylic Alcohols"),
            unreactiveGroups = listOf("Tertiary Alcohols", "Alkenes", "Esters", "Acid-labile Protecting Groups (TBS, Trityl, Acetals)"),
            recommendedSolvents = listOf("DCM", "Chloroform", "Acetonitrile"),
            keyAdvantages = "Operates under neutral, ambient conditions; does not over-oxidize aldehydes to carboxylic acids; avoids toxic heavy-metal chromium waste.",
            safetyHazards = listOf(
                "Thermal and shock sensitivity; potential explosive hazard if heated >130 °C or subjected to heavy impact",
                "Moisture-sensitive crystalline solid",
                "Use non-metallic (plastic/Teflon) spatulas; store refrigerated desiccated"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Selective oxidation of primary alcohols to aldehydes.",
                "Oxidation of secondary alcohols to ketones."
            ),
            labConditions = listOf(
                "Thermal and Mechanical Sensitivity: Hypervalent iodine compound that is shock-sensitive and can detonate if subjected to heavy impact, friction, or temperatures exceeding 130 °C. Use plastic or Teflon-coated spatulas rather than metal spatulas, and store in a desiccator at 0–4 °C protected from light.",
                "Moisture & Rate Acceleration: Moisture-sensitive reagent. Adding a stoichiometric trace of water (1.0 eq) accelerates the oxidation rate by facilitating ligand exchange on iodine, but excessive moisture hydrolyzes DMP to insoluble periodinane oligomers.",
                "Solvent & Temperature: Typically performed in wet or dry anhydrous DCM at room temperature (15–25 °C), offering neutral, non-acidic conditions that tolerate acid-sensitive protecting groups (e.g., TBS, acetals).",
                "Workup & Byproduct Removal: Quench with aqueous sodium thiosulfate (Na2S2O3) and saturated aqueous NaHCO3, extracting into ether or DCM; the reduced iodinane byproduct precipitates or washes out cleanly, or can be removed by filtering through a short silica/Celite pad."
            )
        ),
        ChemicalReagent(
            id = "fe",
            name = "Iron",
            formula = "Fe",
            commonName = "Iron Powder / Iron Filings",
            activeSpecies = "Elemental Iron / Single Electron Reductant [Fe(0)]",
            primaryFunction = "Selective reduction of nitroarenes to primary aromatic amines (Béchamp reduction)",
            reactionMechanism = "Heterogeneous single electron transfer from metallic iron surface to the nitro group in acidic aqueous medium, passing through nitroso and hydroxylamine intermediates to yield primary aniline and iron(II/III) oxides.",
            compatibleTargetGroups = listOf("Aromatic Nitro Groups (to Anilines)", "Aliphatic Nitro Groups (requires elevated temperatures)"),
            unreactiveGroups = listOf("Esters", "Amides", "Carboxylic Acids", "Aromatic Rings", "Aliphatic Halides"),
            recommendedSolvents = listOf("Ethanol / Water + HCl", "Acetic Acid / Water", "Isopropanol"),
            keyAdvantages = "Chemoselective for nitro groups over reducible functional groups like carbonyls, esters, or halogenated aromatics; avoids high-pressure H2 gas and precious metal catalysts.",
            safetyHazards = listOf(
                "Evolves flammable hydrogen gas (H2) during acidic dissolution",
                "Fine iron powder may be pyrophoric if dust is suspended",
                "Forms thick, insoluble iron oxide/hydroxide sludge requiring Celite filtration"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Reduction of nitroarenes to anilines (e.g., nitrobenzene to aniline)."
            ),
            labConditions = listOf(
                "Powder Surface Area: Typically used as iron powder or iron filings to maximize the surface area and heterogeneous reaction rate.",
                "Hydrogen Gas Venting: The reaction with HCl generates hydrogen gas (H2); ensure the reaction is properly vented in a certified fume hood with no open flames or ignition sources.",
                "Sludge Mitigation & Celite Filtration: The post-reaction workup can be notorious for forming thick, difficult-to-filter \"iron sludge\" (iron oxides/hydroxides); filtration through a pad of Celite is highly recommended.",
                "Basification: Basify the filtrate with aqueous NaOH or NaHCO3 prior to organic extraction to liberate the free neutral aniline from its ammonium salt."
            )
        ),
        ChemicalReagent(
            id = "febr3",
            name = "Iron(III) Bromide",
            formula = "FeBr3",
            commonName = "Ferric Bromide",
            activeSpecies = "Lewis Acidic Iron(III) Center / Polarized Bromine Complex [Br-Br···FeBr3]",
            primaryFunction = "Lewis acid catalyst for electrophilic aromatic bromination and Friedel-Crafts reactions",
            reactionMechanism = "Coordinates to bromine molecule (Br2) to form an activated electrophilic complex [Br-Br-FeBr3], generating an incipient bromonium ion (Br+) capable of attacking unactivated or deactivated benzene rings to form an arenium ion (sigma complex).",
            compatibleTargetGroups = listOf("Aromatic Rings (Benzene, Toluene, Haloarenes)", "Polycyclic Aromatics"),
            unreactiveGroups = listOf("Alkanes", "Severely electron-deficient poly-nitro arenes"),
            recommendedSolvents = listOf("Neat Br2", "DCM", "Carbon Tetrachloride / Chloroform"),
            keyAdvantages = "Strong Lewis acid specifically matched for bromination to prevent halide scrambling (which occurs if AlCl3 or FeCl3 is paired with Br2).",
            safetyHazards = listOf(
                "Extremely hygroscopic and moisture-sensitive",
                "Corrosive solid; hydrolyzes with ambient moisture releasing HBr fumes",
                "Generates corrosive HBr gas byproduct during EAS"
            ),
            category = ReagentCategory.Lewis_Acid,
            typicalReactions = listOf(
                "Electrophilic bromination of arenes to aryl bromides.",
                "Friedel-Crafts acylation and alkylation."
            ),
            labConditions = listOf(
                "In Situ Generation: Highly moisture-sensitive and hygroscopic. Because pure anhydrous FeBr3 is difficult to store, it is very frequently generated \"in situ\" in the reaction flask by adding a catalytic amount of iron powder (filings/wire) to liquid bromine.",
                "Anhydrous Conditions: Must be handled under anhydrous conditions; water poisons the catalyst by preferentially coordinating to the Fe(III) center.",
                "Acid Scrubber: The electrophilic aromatic substitution releases stoichiometric corrosive HBr gas; connect a gas trap (aqueous NaOH scrubber) to the condenser.",
                "Quenching: Quench residual Br2/FeBr3 with aqueous sodium bisulfite or thiosulfate until the brown/red color completely discharges."
            )
        ),
        ChemicalReagent(
            id = "fecl3",
            name = "Iron(III) Chloride",
            formula = "FeCl3",
            commonName = "Ferric Chloride / Anhydrous Iron Trichloride",
            activeSpecies = "Lewis Acidic Iron(III) Center / Polarized Chlorine Complex [Cl-Cl···FeCl3]",
            primaryFunction = "Lewis acid catalyst for electrophilic aromatic chlorination and Friedel-Crafts acylation/alkylation",
            reactionMechanism = "FeCl3 abstracts chloride or coordinates to Cl2/acyl chloride, generating highly electrophilic chloronium or acylium ions that attack aromatic rings.",
            compatibleTargetGroups = listOf("Arenes (Benzene, Alkylbenzenes)", "Acyl Chlorides (Friedel-Crafts)", "Alkyl Chlorides"),
            unreactiveGroups = listOf("Severely deactivated arenes (e.g., nitrobenzene)", "Tertiary Amines (form non-reactive complexes)"),
            recommendedSolvents = listOf("DCM", "1,2-Dichloroethane", "Carbon Disulfide", "Nitrobenzene"),
            keyAdvantages = "Milder Lewis acid than AlCl3, resulting in fewer side reactions, polyalkylations, or rearrangements in Friedel-Crafts chemistry; ideal pairing with chlorine to prevent halide scrambling.",
            safetyHazards = listOf(
                "Extremely hygroscopic; rapidly absorbs moisture turning into inactive hexahydrate",
                "Corrosive solid and strong irritant; stains skin and laboratory surfaces",
                "Releases corrosive HCl gas upon moisture contact"
            ),
            category = ReagentCategory.Lewis_Acid,
            typicalReactions = listOf(
                "Electrophilic chlorination of arenes to aryl chlorides.",
                "Friedel-Crafts acylation and alkylation."
            ),
            labConditions = listOf(
                "Hygroscopic Inactivation: Extremely hygroscopic. If left in open air, it will rapidly absorb moisture to form a yellow-brown hexahydrate (FeCl3·6H2O), which is completely inactive as a Lewis acid catalyst for Friedel-Crafts reactions.",
                "Storage & Handling: The anhydrous form (usually a dark, iridescent black/green crystalline powder) must be stored in a desiccator and handled quickly or under inert gas.",
                "Off-Gas Scrubber: Connect an aqueous base trap to scrub the corrosive HCl gas evolved during EAS or Friedel-Crafts reactions.",
                "Aqueous Corrosiveness: Aqueous solutions are highly acidic and corrosive; handle with chemical-resistant gloves and dispose of as heavy-metal chemical waste."
            )
        ),
        ChemicalReagent(
            id = "grignard",
            name = "Grignard Reagents (Organomagnesiums)",
            formula = "R-Mg-X (X = Cl, Br, I)",
            commonName = "Organomagnesium Halide",
            activeSpecies = "Polarized Carbanion Nucleophile [Rδ⁻···Mgδ⁺X] (Schlenk Equilibrium)",
            primaryFunction = "Powerful carbon nucleophile and strong base for constructing C-C bonds across carbonyls, epoxides, and CO2",
            reactionMechanism = "Nucleophilic addition of strongly polarized carbanionic carbon to electrophilic carbonyl or epoxide carbon, forming a magnesium alkoxide complex that yields alcohol upon acidic aqueous quench.",
            compatibleTargetGroups = listOf("Aldehydes (to Secondary Alcohols)", "Ketones (to Tertiary Alcohols)", "Esters / Acyl Halides (Double Addition to Tertiary Alcohols)", "Epoxides (Ring Opening)", "Carbon Dioxide (to Carboxylic Acids)"),
            unreactiveGroups = listOf("Ethers", "Tertiary Amines", "Alkanes"),
            recommendedSolvents = listOf("Anhydrous Diethyl Ether", "Anhydrous THF"),
            keyAdvantages = "Universal foundational tool in organic synthesis for forming carbon-carbon bonds and assembling complex carbon skeletons with high reliability.",
            safetyHazards = listOf(
                "Pyrophoric and air/moisture-reactive solutions",
                "Reacts violently with water, alcohols, or acids producing flammable alkanes and extreme heat",
                "Peroxide-forming ethereal solvents required"
            ),
            category = ReagentCategory.CC_Coupling,
            typicalReactions = listOf(
                "Addition to aldehydes/ketones to yield 2°/3° alcohols (requires acidic workup).",
                "Double addition to esters and acyl halides yielding 3° alcohols.",
                "Regioselective ring-opening of epoxides at the less substituted carbon.",
                "Carboxylation with solid CO2 (dry ice) to form carboxylic acids."
            ),
            labConditions = listOf(
                "Inert & Anhydrous Protocol: MUST be prepared and handled under strictly anhydrous and inert conditions (N2/Argon) using flame-dried glassware. Even trace amounts of water or acidic protons will violently quench the reagent.",
                "Solvent Coordination: Typically prepared in dry ethereal solvents (Diethyl ether or THF), which coordinate to and stabilize the magnesium atom.",
                "Surface Activation: Initiation of the Mg turnings can be sluggish and may require a crystal of iodine, a few drops of 1,2-dibromoethane, or sonication to remove the unreactive oxide layer.",
                "Careful Quenching: Quench slowly with cold saturated aqueous NH4Cl (ammonium chloride) or dilute mineral acid to neutralize magnesium alkoxides without precipitating insoluble Mg(OH)2 gels."
            )
        ),
        ChemicalReagent(
            id = "h2",
            name = "Hydrogen",
            formula = "H2",
            commonName = "Hydrogen Gas / Catalytic Hydrogenation",
            activeSpecies = "Surface-Bound Atomic Hydrogen [H· on Metal Surface]",
            primaryFunction = "Catalytic hydrogenation of multiple bonds (alkenes, alkynes, aromatics) and reducible functional groups",
            reactionMechanism = "Adsorption of H2 and unsaturated substrate onto transition metal surface (Pd, Pt, Rh, Ni); stepwise syn-addition of two hydrogen atoms across the pi-bond delivers saturated or partially reduced products.",
            compatibleTargetGroups = listOf("Alkenes (to Alkanes)", "Alkynes (to Alkanes or cis-Alkenes with Lindlar)", "Nitro Groups (to Primary Amines)", "Nitriles (to Primary Amines)", "Imines / Carbonyls"),
            unreactiveGroups = listOf("Carboxylic Acids", "Simple Esters (under standard atmospheric conditions)"),
            recommendedSolvents = listOf("Methanol", "Ethanol", "Ethyl Acetate", "DCM", "THF"),
            keyAdvantages = "Atom-economical, clean reduction with high turnover numbers and zero stoichiometric chemical waste products.",
            safetyHazards = listOf(
                "Extremely flammable and explosive gas (4–75% in air)",
                "Heterogeneous catalysts (Pd/C, Raney Ni) are pyrophoric when dry",
                "Strict exclusion of oxygen, flames, and sparks required"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Hydrogenation of alkenes and alkynes to alkanes.",
                "Lindlar reduction of alkynes to cis-alkenes.",
                "Reduction of nitro groups and nitriles to primary amines."
            ),
            labConditions = listOf(
                "Flammability: EXTREMELY FLAMMABLE GAS. Typically delivered from a high-pressure gas cylinder or used via a hydrogen balloon for small-scale benchtop reactions.",
                "Pyrophoric Catalysts: Requires a heterogeneous metal catalyst (e.g., Pd/C), which can be highly pyrophoric (catches fire in air), especially when dry or during the filtration of the reaction mixture.",
                "Oxygen Exclusion: Strict exclusion of oxygen and sparks is mandatory; purge the reaction vessel with nitrogen or argon before admitting H2.",
                "Filtration Safety: Never allow the catalyst cake to suck completely dry on Celite/filter paper; keep wet with solvent or wash immediately into water."
            )
        ),
        ChemicalReagent(
            id = "anhydrous_acid",
            name = "Anhydrous Acid (Proton Source)",
            formula = "H+ (e.g., TsOH, H2SO4)",
            commonName = "Dry Acid Catalyst / Non-Aqueous Proton Donor",
            activeSpecies = "Solvated Proton / Hydronium Surrogate [H+]",
            primaryFunction = "Activation of carbonyl electrophilicity, alcohol dehydration, and non-aqueous protonation",
            reactionMechanism = "Protonates weak basic sites (carbonyl oxygens, hydroxyl groups) to lower the LUMO or convert poor leaving groups (-OH) into excellent leaving groups (-OH2+).",
            compatibleTargetGroups = listOf("Alcohols (Dehydration to Alkenes)", "Carbonyls (Activation for Acetal/Imine Formation)", "Carboxylic Acids (Fischer Esterification)"),
            unreactiveGroups = listOf("Aromatic Rings without activators", "Aliphatic Alkanes"),
            recommendedSolvents = listOf("Anhydrous DCM", "Toluene", "Benzene", "Diethyl Ether"),
            keyAdvantages = "Drives equilibria like acetal formation, Fischer esterification, and dehydration under Dean-Stark water-removal conditions without competing hydrolysis.",
            safetyHazards = listOf(
                "Severe chemical burn hazard; highly corrosive",
                "Strongly exothermic reaction with ambient moisture",
                "Wear heavy chemical-resistant PPE and safety splash shield"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Acid-catalyzed dehydration of alcohols.",
                "Activation of carbonyls for nucleophilic attack.",
                "Non-aqueous acidic workup."
            ),
            labConditions = listOf(
                "Moisture Sensitivity: Solid acids like p-Toluenesulfonic acid (TsOH) are hygroscopic and must be stored dry in a desiccator.",
                "Corrosive Hazards: Concentrated liquid acids (like pure H2SO4) are extremely corrosive, react exothermically with ambient moisture, and cause severe chemical burns.",
                "Protective Gear: Handle with appropriate PPE (heavy nitrile/neoprene gloves, goggles, face shield) inside a certified fume hood.",
                "Water Removal: Often combined with a Dean-Stark trap or molecular sieves to continuously drive condensation reactions forward."
            )
        ),
        ChemicalReagent(
            id = "aqueous_acid",
            name = "Aqueous Acid (Hydronium Ion)",
            formula = "H3O+",
            commonName = "Hydronium / Dilute Mineral Acid",
            activeSpecies = "Aqueous Hydronium Ion [H3O+ / H5O2+]",
            primaryFunction = "General acidic quench, alkene hydration, and hydrolysis of esters, amides, acetals, and nitriles",
            reactionMechanism = "Proton transfer in aqueous media followed by water nucleophilic addition; cleaves protecting groups (acetals, silyl ethers) and hydrolyzes functional groups.",
            compatibleTargetGroups = listOf("Acetals / Ketals (Deprotection)", "Esters / Amides (Hydrolysis to Carboxylic Acids)", "Alkoxides (Acidic Quench)", "Epoxides (Ring Opening to trans-Diols)", "Alkenes (Markovnikov Hydration)"),
            unreactiveGroups = listOf("Ethers (except epoxides)", "Alkanes"),
            recommendedSolvents = listOf("Water", "Water / THF mixtures", "Water / Dioxane mixtures", "Water / Acetone"),
            keyAdvantages = "Universal, inexpensive standard aqueous reagent for liberating neutral organic products from organometallic and hydride reaction mixtures.",
            safetyHazards = listOf(
                "Corrosive to tissue and metal surfaces",
                "Thermal runaway and violent splashing if water is added to concentrated acid",
                "Always add acid to water ('AAA rule')"
            ),
            category = ReagentCategory.Substitution,
            typicalReactions = listOf(
                "Acidic workup to yield neutral compounds from anions.",
                "Hydration of alkenes to yield alcohols.",
                "Hydrolysis of esters, amides, nitriles, and acetals.",
                "Acid-catalyzed opening of epoxides to trans-diols."
            ),
            labConditions = listOf(
                "Dilution Rule: ALWAYS add acid to water slowly, never water to acid, to prevent rapid boiling and highly dangerous splashing.",
                "Acidic Quench: During acidic workup of organometallics or hydrides, cool in an ice bath to moderate gas evolution and heat.",
                "PPE: Corrosive; standard PPE (gloves, eye protection, lab coat) is required.",
                "Disposal: Acidic waste must be properly neutralized with basic solutions (e.g., aqueous NaHCO3) before drain disposal."
            )
        ),
        ChemicalReagent(
            id = "hbr",
            name = "Hydrobromic Acid",
            formula = "HBr",
            commonName = "Hydrogen Bromide / Aqueous Hydrobromic Acid",
            activeSpecies = "Proton + Bromide Anion [H+ / Br-] (or Bromine Radical Br· with peroxides)",
            primaryFunction = "Hydrobromination of alkenes/alkynes and conversion of alcohols to alkyl bromides",
            reactionMechanism = "Electrophilic addition yielding Markovnikov carbocation followed by bromide attack; or in the presence of peroxides, radical addition of bromine atom to least substituted carbon yielding anti-Markovnikov alkyl bromide.",
            compatibleTargetGroups = listOf("Alkenes (Markovnikov or Anti-Markovnikov with peroxides)", "Alkynes", "Primary, Secondary, Tertiary Alcohols (to Alkyl Bromides)", "Ethers (Cleavage)"),
            unreactiveGroups = listOf("Alkanes", "Aromatic Rings (without Lewis acid)"),
            recommendedSolvents = listOf("Water (48% aq)", "Glacial Acetic Acid (33% HBr)", "DCM", "Chloroform"),
            keyAdvantages = "Unique among hydrogen halides in exhibiting clean peroxide-promoted anti-Markovnikov regiochemistry; efficiently cleaves ethers and converts alcohols to bromides.",
            safetyHazards = listOf(
                "Fumes profusely in moist air releasing toxic, corrosive HBr vapors",
                "Causes severe skin burns and serious eye damage",
                "Wear heavy chemical gloves and dispense strictly in a fume hood"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Markovnikov hydrohalogenation of alkenes and alkynes.",
                "Anti-Markovnikov hydrohalogenation of alkenes (requires peroxides/light).",
                "Conversion of 1°, 2°, and 3° alcohols to alkyl bromides."
            ),
            labConditions = listOf(
                "Corrosive & Fuming Hazard: Corrosive and highly toxic. Commonly used as a concentrated aqueous solution (48% w/w) or as a solution in glacial acetic acid (33% w/w) for organic synthesis. Fumes profusely in moist air.",
                "Handling & PPE: Must be handled in a well-ventilated fume hood with thick nitrile or neoprene gloves, lab coat, and safety goggles.",
                "Regiochemical Control: Exclude light/air to ensure pure Markovnikov addition; deliberately add organic peroxides (e.g., benzoyl peroxide) or initiate with light to achieve anti-Markovnikov hydrobromination.",
                "Spill Neutralization: Neutralize spills and residues carefully with saturated sodium bicarbonate (NaHCO3) before disposal."
            )
        ),
        ChemicalReagent(
            id = "hcl",
            name = "Hydrochloric Acid",
            formula = "HCl",
            commonName = "Muriatic Acid / Hydrogen Chloride",
            activeSpecies = "Proton + Chloride Anion [H+ / Cl-] / Lucas Reagent [H+ / ZnCl3-]",
            primaryFunction = "Hydrochlorination of alkenes/alkynes, alcohol chlorination, and general acid catalysis",
            reactionMechanism = "Electrophilic protonation of alkene forming more stable carbocation followed by chloride trapping; for tertiary alcohols, rapid SN1 displacement; for primary alcohols, ZnCl2-catalyzed SN2 displacement.",
            compatibleTargetGroups = listOf("Alkenes / Alkynes (Markovnikov Hydrochlorination)", "Tertiary Alcohols (Instantaneous SN1)", "Secondary/Primary Alcohols (with ZnCl2 / Lucas reagent)", "Amines (Ammonium salt formation)"),
            unreactiveGroups = listOf("Alkanes", "Non-activated Arenes"),
            recommendedSolvents = listOf("Water (37% aq fuming)", "1,4-Dioxane (4 M)", "Diethyl Ether (2 M)", "Methanol"),
            keyAdvantages = "Inexpensive, classical strong acid with non-oxidizing chloride counterion; available in convenient anhydrous organic solvent solutions.",
            safetyHazards = listOf(
                "Concentrated 37% solution fumes choking, corrosive HCl gas",
                "Causes severe respiratory tract irritation and tissue burns",
                "Corrosive to laboratory metals and stainless steel"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Markovnikov hydrohalogenation of alkenes and alkynes.",
                "Conversion of alcohols to alkyl chlorides (often requires ZnCl2 as a catalyst for 1° and 2° alcohols, known as Lucas reagent).",
                "General strong acid catalysis and acidic workups."
            ),
            labConditions = listOf(
                "Fuming Acid: Extremely corrosive and pungent. Often utilized as a concentrated aqueous solution (37% w/w, fuming HCl).",
                "Anhydrous Requirements: For anhydrous reactions, HCl gas dissolved in organic solvents (like HCl in dioxane, diethyl ether, or methanol) is preferred.",
                "Inhalation Hazard: Inhalation of vapors causes severe respiratory tract irritation. Always work in a fume hood and wear safety goggles.",
                "Lucas Reagent Preparation: Dissolving anhydrous ZnCl2 into concentrated HCl generates significant heat; prepare in an ice-water bath."
            )
        ),
        ChemicalReagent(
            id = "h2cro4",
            name = "Chromic Acid",
            formula = "H2CrO4",
            commonName = "Jones Reagent / Chromium(VI) Oxide in Sulfuric Acid",
            activeSpecies = "Chromate Ester Intermediate / Hexavalent Chromium [HCrO4- / CrO3]",
            primaryFunction = "Vigorous oxidation of secondary alcohols to ketones and primary alcohols all the way to carboxylic acids",
            reactionMechanism = "Alcohol attacks electrophilic chromium(VI) center forming a chromate ester; rate-determining base-assisted alpha-elimination generates the carbonyl and reduces chromium to Cr(IV). Primary aldehydes hydrate in water and undergo second oxidation to carboxylic acids.",
            compatibleTargetGroups = listOf("Secondary Alcohols (to Ketones)", "Primary Alcohols (to Carboxylic Acids)", "Aldehydes (to Carboxylic Acids)", "Benzylic Alcohols"),
            unreactiveGroups = listOf("Tertiary Alcohols", "Ketones", "Esters", "Carboxylic Acids"),
            recommendedSolvents = listOf("Acetone (Jones reagent)", "Aqueous Sulfuric Acid", "Acetic Acid"),
            keyAdvantages = "Rapid, irreversible, and exhaustive oxidation; visible color change from red-orange (Cr(VI)) to green-blue (Cr(III)) indicates oxidation completion.",
            safetyHazards = listOf(
                "Contains hexavalent chromium (Cr(VI)), a known human carcinogen",
                "Extremely corrosive and strong oxidant",
                "Severe environmental pollutant; strict heavy-metal waste disposal required"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Oxidation of secondary alcohols to ketones.",
                "Oxidation of primary alcohols to carboxylic acids."
            ),
            labConditions = listOf(
                "Carcinogen Warning: WARNING: Contains Hexavalent Chromium (Cr(VI)), which is a known severe human carcinogen and highly toxic. Handle only in a fume hood with proper PPE.",
                "Acidic Conditions: Reactions run in strongly acidic aqueous conditions (e.g., Jones reagent in acetone with sulfuric acid).",
                "Color Diagnostic: A dramatic color change from orange to green confirms reaction progress.",
                "Waste Segregation: All chromium waste must be strictly segregated, often reduced to less toxic Cr(III) with sodium bisulfite or isopropanol before final hazardous waste disposal."
            )
        ),
        ChemicalReagent(
            id = "hg_oac2",
            name = "Mercuric Acetate",
            formula = "Hg(OAc)2",
            commonName = "Mercury(II) Acetate",
            activeSpecies = "Electrophilic Mercury Cation [+Hg-OAc] (Mercurinium Ion)",
            primaryFunction = "Markovnikov electrophilic oxymercuration of alkenes without carbocation rearrangements",
            reactionMechanism = "Electrophilic addition of Hg(OAc)+ across an alkene forms a bridged, three-membered cyclic mercurinium ion, followed by anti-attack of water or alcohol nucleophile at the more substituted carbon. Demercuration with alkaline NaBH4 replaces C-Hg with C-H.",
            compatibleTargetGroups = listOf("Alkenes (Oxymercuration to Markovnikov Alcohols)", "Alkenes + Alcohols (Alkoxymercuration to Ethers)", "Alkynes (to Ketones)"),
            unreactiveGroups = listOf("Alkanes", "Aromatic Rings (under non-forcing conditions)"),
            recommendedSolvents = listOf("THF / Water (1:1)", "Methanol (for ether synthesis)", "Aqueous Acetone"),
            keyAdvantages = "Strictly avoids carbocation intermediate, completely preventing hydride or alkyl shifts and skeletal rearrangements.",
            safetyHazards = listOf(
                "Extremely toxic through skin absorption, ingestion, and inhalation; potent neurotoxin",
                "Demercuration with NaBH4 generates elemental mercury droplets (Hg(0))",
                "Must be handled with double gloves in a certified fume hood"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Oxymercuration-demercuration of alkenes to Markovnikov alcohols (with H2O then NaBH4).",
                "Conversion of alkenes to ethers (using an alcohol solvent then NaBH4).",
                "Conversion of alkynes to ketones."
            ),
            labConditions = listOf(
                "Extreme Toxicity: HIGHLY TOXIC. Mercury compounds can be absorbed through the skin and are severe neurotoxins. Must be handled with double gloves in a fume hood.",
                "Demercuration Precautions: The demercuration step with NaBH4 generates elemental mercury (Hg(0)) as a dense, toxic liquid metal precipitate.",
                "Mercury Containment: Requires highly specialized hazardous waste containment; use amalgam sponges or vacuum traps for mercury droplets.",
                "Waste Protocol: Collect all mercury washings and contaminated solids in designated heavy-metal waste containers."
            )
        ),
        ChemicalReagent(
            id = "hgso4",
            name = "Mercuric Sulfate",
            formula = "HgSO4",
            commonName = "Mercury(II) Sulfate",
            activeSpecies = "Lewis Acidic Mercury(II) Center [Hg2+]",
            primaryFunction = "Lewis acid catalyst for the Markovnikov hydration of alkynes into methyl ketones or internal ketones",
            reactionMechanism = "Coordinates to alkyne pi bond activating it toward nucleophilic attack by water, forming an alpha-mercuric enol intermediate that undergoes protodemercuration and tautomerizes quantitatively to the ketone.",
            compatibleTargetGroups = listOf("Terminal Alkynes (Hydration to Methyl Ketones)", "Internal Alkynes (Hydration to Ketones)"),
            unreactiveGroups = listOf("Alkanes", "Isolated Alkenes (under acidic alkyne conditions)"),
            recommendedSolvents = listOf("Aqueous Sulfuric Acid (H2O / H2SO4)", "Aqueous Methanol / Acetone"),
            keyAdvantages = "Catalytic mercury loading (5–10 mol%) enables rapid hydration of unactivated alkynes under mild temperatures without demanding stoichiometric reagents.",
            safetyHazards = listOf(
                "Highly toxic mercury salt; causes severe heavy-metal poisoning and kidney/neurological damage",
                "Used alongside corrosive, hot sulfuric acid solutions",
                "Never discharge into wastewater; dedicated toxic waste collection mandatory"
            ),
            category = ReagentCategory.Lewis_Acid,
            typicalReactions = listOf(
                "Hydration of alkynes to form ketones (Markovnikov addition)."
            ),
            labConditions = listOf(
                "Toxicity & Corrosiveness: HIGHLY TOXIC mercury salt. Often used in conjunction with strong, corrosive acids (like sulfuric acid). Causes severe irritation or burns on contact.",
                "Acidic Slurry: Operates as a catalyst in aqueous sulfuric acid (10–25% H2SO4) at 50–70 °C.",
                "Tautomerization: Directly affords the stable ketone product via spontaneous enol-keto tautomerism.",
                "Disposal Rules: Mercury waste must never be poured down the drain; it requires strict heavy-metal waste segregation and disposal."
            )
        ),
        ChemicalReagent(
            id = "hi",
            name = "Hydroiodic Acid",
            formula = "HI",
            commonName = "Hydrogen Iodide",
            activeSpecies = "Proton + Iodide Anion [H+ / I-]",
            primaryFunction = "Hydrohalogenation, alcohol iodination, and vigorous cleavage of ethers",
            reactionMechanism = "Strongest common mineral acid; protonates ethers/alcohols followed by powerful nucleophilic SN2/SN1 displacement by soft, highly polarizable iodide anion.",
            compatibleTargetGroups = listOf("Ethers (Cleavage to Alkyl Iodides)", "Alkenes / Alkynes (Markovnikov Addition)", "Alcohols (to Alkyl Iodides)"),
            unreactiveGroups = listOf("Alkanes", "Aromatic Rings without activation"),
            recommendedSolvents = listOf("Water (57% aq)", "Glacial Acetic Acid", "DCM"),
            keyAdvantages = "Exceptional nucleophilicity of iodide and extreme acidity enables clean ether cleavage and iodination under conditions where HCl or HBr are too sluggish.",
            safetyHazards = listOf(
                "Extremely corrosive and toxic fuming acid",
                "Photolytically oxidizes to dark brown, corrosive elemental iodine (I2)",
                "Causes severe skin burns and eye damage"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Markovnikov hydrohalogenation of alkenes and alkynes.",
                "Conversion of alcohols to alkyl iodides.",
                "Cleavage of ethers into alcohols and alkyl iodides (excess HI yields two equivalents of alkyl iodide)."
            ),
            labConditions = listOf(
                "Corrosive & Toxic: Extremely corrosive and toxic. Usually supplied as a concentrated aqueous solution (57% w/w).",
                "Light Oxidation: Fresh HI is colorless but rapidly turns deep brown/dark red upon exposure to light and air due to oxidation to Iodine (I2).",
                "Stabilizer: Can be stabilized with hypophosphorous acid (H3PO2).",
                "PPE: Always handle in a fume hood wearing thick gloves."
            )
        ),
        ChemicalReagent(
            id = "hio4",
            name = "Periodic Acid",
            formula = "HIO4 (often exists as orthoperiodic acid, H5IO6)",
            commonName = "Orthoperiodic Acid",
            activeSpecies = "Periodate C-C Cleaving Complex / Cyclic Periodate Diester",
            primaryFunction = "Selective oxidative cleavage of 1,2-diols (vicinal diols) into aldehydes or ketones",
            reactionMechanism = "Forms a cyclic periodate ester with vicinal diols, followed by concerted pericyclic two-electron collapse cleaving the carbon-carbon sigma bond to yield two carbonyl fragments and iodate (IO3-).",
            compatibleTargetGroups = listOf("1,2-Diols (Vicinal Diols)", "Alpha-Hydroxy Carbonyls", "1,2-Diketones"),
            unreactiveGroups = listOf("Monohydric Alcohols", "Isolated Alkenes", "Esters"),
            recommendedSolvents = listOf("Water / THF (1:1)", "Water / 1,4-Dioxane", "Aqueous Acetic Acid"),
            keyAdvantages = "High chemoselectivity for vicinal diols leaving isolated alcohols and other sensitive functional groups intact.",
            safetyHazards = listOf(
                "Strong oxidizer; may cause fire in contact with combustible matter",
                "Corrosive solid causing severe skin burns",
                "Avoid mixing with high concentrations of oxidizable organic solvents"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Oxidative cleavage of 1,2-diols (vicinal diols) to aldehydes/ketones."
            ),
            labConditions = listOf(
                "Strong Oxidizer: Strong oxidizer. Often used as a white crystalline solid (H5IO6) or an aqueous solution.",
                "Solvent Mixtures: Reactions are typically run in aqueous mixtures (like THF/water).",
                "Combustibility Warning: Care must be taken not to mix with easily oxidizable organic materials (like alcohols other than the intended substrate) in high concentrations to avoid vigorous exothermic reactions.",
                "Storage: Store cool, dry, and protected from light in tightly capped glass bottles."
            )
        ),
        ChemicalReagent(
            id = "hono",
            name = "Nitrous Acid",
            formula = "HONO (or HNO2)",
            commonName = "Nitrous Acid (In Situ)",
            activeSpecies = "Nitrosonium Ion [NO+]",
            primaryFunction = "Diazotization of primary aromatic amines to form aryl diazonium salts",
            reactionMechanism = "In situ generation of nitrosonium electrophile (NO+) from NaNO2 and acid, followed by nucleophilic attack of primary aromatic amine, proton transfers, and dehydration to form stable diazonium ion (Ar-N2+).",
            compatibleTargetGroups = listOf("Primary Aromatic Amines (Anilines to Diazonium Salts)", "Aliphatic Primary Amines (deamination)"),
            unreactiveGroups = listOf("Tertiary Amines (form nitrosamines)", "Alkanes"),
            recommendedSolvents = listOf("Cold Aqueous HCl (0–5 °C)", "Cold Aqueous H2SO4"),
            keyAdvantages = "Gateway to Sandmeyer chemistry (Ar-Cl, Ar-Br, Ar-CN), Schiemann fluorination, azo coupling dyes, and phenol synthesis.",
            safetyHazards = listOf(
                "Unstable; decomposes at temperatures >5 °C releasing toxic brown nitrogen oxide fumes (NOx)",
                "Aryl diazonium salts are thermally unstable and shock-sensitive explosive solids if allowed to dry",
                "Keep cold in ice-bath (0–5 °C) and use immediately in solution"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Conversion of aromatic amines to diazonium salts."
            ),
            labConditions = listOf(
                "In Situ Preparation: Nitrous acid is unstable and cannot be stored. It MUST be prepared freshly in situ, typically by slowly adding a cold aqueous solution of Sodium Nitrite (NaNO2) to an amine dissolved in strong aqueous acid (like HCl or H2SO4).",
                "Strict Temperature Control: The reaction must be kept strictly cold (usually 0-5 °C in an ice bath) because diazonium salts can explosively decompose and release N2 gas at higher temperatures.",
                "Use Immediately: Keep diazonium salts in cold solution; never attempt to isolate dry solid diazonium salts.",
                "Gas Evolution: Fume hood required due to potential toxic nitrous gas (NOx) liberation."
            )
        ),
        ChemicalReagent(
            id = "hno3",
            name = "Nitric Acid",
            formula = "HNO3",
            commonName = "Concentrated Nitric Acid / Aqua Fortis",
            activeSpecies = "Nitronium Ion [NO2+] (when mixed with H2SO4)",
            primaryFunction = "Electrophilic aromatic nitration and strong oxidative cleavage/conversion of primary alcohols/aldehydes",
            reactionMechanism = "Sulfuric acid protonates HNO3 to eliminate water, generating linear nitronium ion (NO2+) that attacks aromatic rings via electrophilic aromatic substitution to form nitroarenes.",
            compatibleTargetGroups = listOf("Aromatic Rings (Benzene, Toluene, Halobenzenes)", "Aldehydes / Primary Alcohols (Oxidation to Dicarboxylic Acids)"),
            unreactiveGroups = listOf("Per-deactivated Nitroarenes (without forcing conditions)"),
            recommendedSolvents = listOf("Concentrated Sulfuric Acid (Nitrating Mixture)", "DCM", "Neat Acid"),
            keyAdvantages = "Direct, indispensable method for installing the nitro group (-NO2) onto aromatic cores for downstream aniline synthesis.",
            safetyHazards = listOf(
                "Extremely corrosive and powerful oxidizer; causes severe yellow skin staining (xanthoproteic reaction)",
                "Violently reacts and may explode upon contact with organic solvents (ethanol, acetone)",
                "Fumes toxic, choking reddish-brown nitrogen dioxide (NO2) gas"
            ),
            category = ReagentCategory.Substitution,
            typicalReactions = listOf(
                "Electrophilic aromatic substitution (Nitration) of arenes to nitroarenes.",
                "Oxidation of aldehydes and primary alcohols to carboxylic acids (often used in carbohydrate chemistry)."
            ),
            labConditions = listOf(
                "Extreme Corrosiveness: Extremely corrosive and a very strong oxidizer. Commonly used as 'concentrated' (68-70%) or 'fuming' (>90%) nitric acid.",
                "Explosion Risk with Solvents: Reacts violently with many organic solvents (NEVER mix concentrated nitric acid with ethanol or acetone as it can explode).",
                "Nitrating Mixture Exotherm: Mixing with concentrated sulfuric acid creates 'nitrating mixture', which is extremely dangerous and generates significant heat; cool in an ice bath while mixing.",
                "Safety Gear: Handle only in a fume hood with thick gloves and a face shield."
            )
        ),
        ChemicalReagent(
            id = "h2o2",
            name = "Hydrogen Peroxide",
            formula = "H2O2",
            commonName = "Hydrogen Peroxide (30% aq)",
            activeSpecies = "Hydroperoxide Anion [HOO-] (in alkaline solution)",
            primaryFunction = "Oxidation of organoboranes to alcohols (hydroboration-oxidation) and oxidative workup of ozonolysis",
            reactionMechanism = "Deprotonation by base yields nucleophilic hydroperoxide anion, which coordinates to electron-deficient boron atom. Intramolecular 1,2-migration of alkyl group with simultaneous hydroxide displacement produces borate ester, which hydrolyzes to alcohol.",
            compatibleTargetGroups = listOf("Alkylboranes (from Hydroboration)", "Secondary Ozonides (to Carboxylic Acids)", "Sulfides (to Sulfoxides / Sulfones)"),
            unreactiveGroups = listOf("Simple Alkanes", "Saturated Halides"),
            recommendedSolvents = listOf("Aqueous THF / NaOH", "Water", "DCM (for ozonolysis workup)"),
            keyAdvantages = "Stereospecific retention of configuration at migrating carbon in hydroboration; environmentally benign byproduct (H2O).",
            safetyHazards = listOf(
                "Concentrated 30% H2O2 causes immediate skin blanching and chemical burns",
                "Violent exotherm and foaming when added to organoboranes",
                "Catalytic decomposition into O2 gas and heat upon contact with transition metals or dust"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Oxidation step in hydroboration-oxidation (requires NaOH base).",
                "Oxidative workup in ozonolysis (yields carboxylic acids)."
            ),
            labConditions = listOf(
                "Concentration & Storage: Typically used as a 30% aqueous solution in organic synthesis. It is a strong oxidizer and can degrade slowly, releasing oxygen gas (store in vented caps in a fridge).",
                "Organoborane Exotherm: The reaction of H2O2 with organoboranes is highly exothermic; the peroxide must be added dropwise with careful cooling (ice bath) to prevent the reaction from boiling over.",
                "Metal Decomposition: Avoid contact with transition metals, which catalytically decompose it into oxygen and water, sometimes explosively.",
                "Protective Equipment: Wear chemical-resistant gloves, lab coat, and eye protection."
            )
        ),
        ChemicalReagent(
            id = "h3po4",
            name = "Phosphoric Acid",
            formula = "H3PO4",
            commonName = "Orthophosphoric Acid",
            activeSpecies = "Solvated Hydronium / Non-Nucleophilic Phosphate Anion [H+ / H2PO4-]",
            primaryFunction = "Acid-catalyzed dehydration of alcohols to alkenes without competing substitution",
            reactionMechanism = "Protonates hydroxyl group converting it to good leaving group (-OH2+); subsequent loss of water and E1/E2 elimination by non-nucleophilic dihydrogen phosphate delivers alkene.",
            compatibleTargetGroups = listOf("Secondary and Tertiary Alcohols (Dehydration to Alkenes)", "Acid-catalyzed Hydrations"),
            unreactiveGroups = listOf("Aromatic Rings (does not act as EAS electrophile)"),
            recommendedSolvents = listOf("Neat 85% aqueous syrup", "Water"),
            keyAdvantages = "Milder and much less oxidizing than concentrated sulfuric acid; eliminates alcohol without charring or sulfonation side-reactions.",
            safetyHazards = listOf(
                "Corrosive viscous syrup; causes burns on prolonged contact",
                "Requires elevated temperatures (150–200 °C) for dehydration distillation"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Acid-catalyzed dehydration of alcohols to alkenes (with heat)."
            ),
            labConditions = listOf(
                "Form: Typically supplied as a thick, viscous 85% aqueous syrup.",
                "Non-Oxidizing Advantage: While corrosive, it is generally safer, less oxidizing, and less prone to causing severe charring compared to concentrated sulfuric acid.",
                "Distillation Setup: Commonly paired with fractional distillation to continuously distill off the volatile alkene product as it forms.",
                "PPE: Still requires standard PPE and careful handling."
            )
        ),
        ChemicalReagent(
            id = "h2so4",
            name = "Sulfuric Acid",
            formula = "H2SO4",
            commonName = "Oil of Vitriol / Concentrated Sulfuric Acid",
            activeSpecies = "Proton Donor / Dehydrating Agent / Sulfonating Intermediate [H3SO4+ / SO3]",
            primaryFunction = "Universal strong dehydrating agent, acid catalyst for esterification, and co-reagent for nitration",
            reactionMechanism = "Exceptionally strong diprotic acid; protonates alcohols for E1 dehydration and activates carboxylic acids for Fischer esterification; dehydrates HNO3 to form NO2+.",
            compatibleTargetGroups = listOf("Alcohols (Dehydration)", "Carboxylic Acids + Alcohols (Fischer Esterification)", "Aromatic Rings (Nitration / Sulfonation)"),
            unreactiveGroups = listOf("Alkanes"),
            recommendedSolvents = listOf("Concentrated liquid (96–98%)", "Water", "Ethanol / Methanol (as catalyst)"),
            keyAdvantages = "Tremendous thermodynamic affinity for water shifts reversible condensation equilibria to completion.",
            safetyHazards = listOf(
                "EXTREMELY CORROSIVE dense, oily liquid; instantly chars skin and cellulose",
                "Violently exothermic hydration with water; always add acid to water ('AAA')",
                "Risk of explosive steam generation if water is poured into acid"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Acid-catalyzed dehydration of alcohols to alkenes (with heat).",
                "Fischer esterification catalyst.",
                "Nitration of aromatics (when mixed with HNO3)."
            ),
            labConditions = listOf(
                "Extreme Corrosiveness: EXTREMELY CORROSIVE dense, oily liquid. A powerful dehydrating agent that will instantly char organic matter (including skin) upon contact.",
                "Dilution Safety Rule: CRITICAL SAFETY RULE: ALWAYS add acid slowly to water with stirring; NEVER add water to concentrated acid to prevent explosive boiling.",
                "Exotherm Control: Dissolving concentrated H2SO4 in water is violently exothermic; use an ice bath.",
                "PPE: Heavy chemical gloves, face shield, and chemical apron recommended for bulk handling."
            )
        ),
        ChemicalReagent(
            id = "i2",
            name = "Iodine",
            formula = "I2",
            commonName = "Elemental Iodine / Iodine Crystals",
            activeSpecies = "Electrophilic Molecular Iodine [I-I] / Iodonium Ion / Hypoiodite [IO-]",
            primaryFunction = "Electrophilic addition across alkenes, alpha-iodination of ketones, and the haloform (iodoform) reaction",
            reactionMechanism = "Weaker I-I bond allows reversible addition across alkenes; in presence of base, exhaustively iodinates methyl ketones to form CI3- carbonyl which is attacked by hydroxide to cleave triiodomethane (CHI3) yellow precipitate.",
            compatibleTargetGroups = listOf("Methyl Ketones (Iodoform Reaction)", "Alkenes / Alkynes", "Enolates / Enols (Alpha-Iodination)", "Grignard Initiation (Additive)"),
            unreactiveGroups = listOf("Alkanes", "Isolated Carboxylic Acids"),
            recommendedSolvents = listOf("DCM", "Chloroform", "Aqueous KI / NaOH (for iodoform)", "Ethanol"),
            keyAdvantages = "Forms characteristic bright yellow crystalline iodoform (CHI3) with distinctive medicinal odor, serving as a classical diagnostic qualitative test for methyl ketones and methyl carbinols.",
            safetyHazards = listOf(
                "Sublimates at room temperature producing irritating, toxic violet vapors",
                "Aggressively stains skin, clothing, and bench surfaces deep brown",
                "Corrosive to metal spatulas and laboratory fixtures"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Electrophilic addition to alkenes to form vicinal diiodides or iodohydrins.",
                "Alpha-iodination of ketones.",
                "Iodoform reaction (methyl ketones to carboxylic acids yielding solid CHI3)."
            ),
            labConditions = listOf(
                "Sublimation & Vapors: Dark purple/black crystalline solid that readily sublimates into a toxic, irritating purple vapor. Must be handled in a fume hood.",
                "Stain Management: It aggressively stains skin, clothing, and glassware a dark brown color (stains can be neutralized/washed with sodium thiosulfate solution).",
                "Spatula Selection: Corrosive to metals; handle with plastic, glass, or Teflon spatulas.",
                "Iodoform Diagnostic: Formation of bright yellow precipitate (CHI3, m.p. 119 °C) confirms presence of methyl carbonyl or methyl carbinol group."
            )
        ),
        ChemicalReagent(
            id = "kmno4",
            name = "Potassium Permanganate",
            formula = "KMnO4",
            commonName = "Permanganate / Chameleon Mineral",
            activeSpecies = "Permanganate Oxyanion [MnO4- / Mn(VII)]",
            primaryFunction = "Versatile high-valent oxidant: syn-dihydroxylation, oxidative alkene cleavage, alcohol oxidation, and benzylic oxidation",
            reactionMechanism = "Cyclic [3+2] manganate ester formation across double bonds (cold, dilute, basic delivers syn-diols; heat/acid cleaves to carboxylic acids); rapid hydride abstraction from benzylic C-H centers to form benzoic acids.",
            compatibleTargetGroups = listOf("Alkenes (syn-Diols or Cleavage)", "Alkylbenzenes with benzylic C-H (to Benzoic Acids)", "Primary/Secondary Alcohols", "Aldehydes"),
            unreactiveGroups = listOf("Tertiary Alkylbenzenes (e.g., t-butylbenzene)", "Ketones", "Aliphatic Alkanes"),
            recommendedSolvents = listOf("Water", "Water / Acetone", "Water / t-BuOH", "Aqueous Basic (NaOH)"),
            keyAdvantages = "Broad oxidative scope and intense purple color serving as its own visual self-indicator; inexpensive and scalable.",
            safetyHazards = listOf(
                "Strong oxidizer; forms insoluble brown MnO2 sludge requiring Celite filtration",
                "DANGER: NEVER mix solid KMnO4 with concentrated sulfuric acid (forms explosive Mn2O7)",
                "Permanently stains skin and clothing deep brown (remove with bisulfite wash)"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Syn-dihydroxylation of alkenes to vicinal diols (requires cold, dilute, basic conditions).",
                "Oxidative cleavage of alkenes to ketones/carboxylic acids (requires heat/acid).",
                "Oxidation of primary alcohols to carboxylic acids, and secondary alcohols to ketones.",
                "Oxidation of alkylaromatics to benzoic acids (requires at least one benzylic C-H bond)."
            ),
            labConditions = listOf(
                "MnO2 Sludge & Celite: Deep purple crystalline solid. The reaction byproduct is Manganese Dioxide (MnO2), a notorious, insoluble brown sludge that clogs filter paper; filtration through a pad of Celite is highly recommended.",
                "Stain Neutralization: It aggressively stains glassware and skin a muddy brown color (stains can be easily removed with a sodium bisulfite or ascorbic acid wash).",
                "Explosion Hazard: DANGER: NEVER mix solid KMnO4 with concentrated sulfuric acid, as it generates Manganese Heptoxide (Mn2O7), a highly unstable and detonable green oil.",
                "Regiochemical Control: Keep ice-cold and slightly basic for syn-glycol synthesis; heat with aqueous acid for complete cleavage or benzylic oxidation."
            )
        ),
        ChemicalReagent(
            id = "kotbu",
            name = "Potassium t-butoxide",
            formula = "KOt-Bu (or KOC(CH3)3)",
            commonName = "Potassium tert-Butoxide",
            activeSpecies = "Sterically Hindered Bulky Alkoxide Base [t-BuO- / K+]",
            primaryFunction = "Strong, sterically hindered non-nucleophilic base for regioselective E2 elimination to less substituted (Hofmann) alkenes",
            reactionMechanism = "Steric bulk of the three methyl groups prevents nucleophilic substitution (SN2) and forces abstraction of the most sterically accessible, least hindered beta-proton, yielding the less substituted alkene.",
            compatibleTargetGroups = listOf("Alkyl Halides / Sulfonates (E2 Elimination)", "Enolizable Carbonyls (Steric Deprotonation)"),
            unreactiveGroups = listOf("Simple Ethers", "Alkanes"),
            recommendedSolvents = listOf("t-Butanol (t-BuOH)", "Anhydrous THF", "DMSO"),
            keyAdvantages = "Classic textbook 'bulky base' for overturning Zaitsev selectivity and accessing pure terminal or Hofmann alkenes without SN2 competition.",
            safetyHazards = listOf(
                "Corrosive, flammable, and moisture-sensitive white powder or pellets",
                "Reacts exothermically with ambient humidity releasing flammable t-butanol and caustic KOH",
                "Store under inert atmosphere and handle in a dry environment"
            ),
            category = ReagentCategory.Base,
            typicalReactions = listOf(
                "Elimination (E2) of alkyl halides to form Hofmann alkenes."
            ),
            labConditions = listOf(
                "Moisture Sensitivity: Highly moisture-sensitive solid. Reacts exothermically with ambient humidity to form t-butanol and KOH, rapidly losing its effectiveness as a bulky base.",
                "Storage & Inert Gas: Must be stored tightly sealed under inert gas (N2 or Argon).",
                "Commercial Solutions: Often purchased and used as a convenient solution in THF (1.0 M) or t-butanol for easy syringe dispensing.",
                "Exotherm Control: Exothermic upon addition; add portionwise or dropwise to cold substrate solutions."
            )
        ),
        ChemicalReagent(
            id = "k_phthalimide",
            name = "Potassium Phthalimide",
            formula = "C8H4KNO2 (or KPhth)",
            commonName = "Potassium Phthalimide / Gabriel Reagent",
            activeSpecies = "Resonance-Stabilized Phthalimide Anion Nucleophile [PhthN-]",
            primaryFunction = "Gabriel synthesis of pure primary aliphatic amines without polyalkylation",
            reactionMechanism = "Phthalimide anion undergoes clean SN2 displacement on primary alkyl halides; the resulting N-alkylphthalimide is cleaved via hydrazinolysis (Ing-Manske procedure) to yield the pure primary amine and insoluble phthalhydrazide.",
            compatibleTargetGroups = listOf("Primary Alkyl Halides / Tosylates (SN2 Substitution)", "Benzylic and Allylic Halides"),
            unreactiveGroups = listOf("Tertiary Alkyl Halides (undergoes E2 instead)", "Aromatic Halides"),
            recommendedSolvents = listOf("DMF", "DMSO", "Ethanol / Water (for cleavage)"),
            keyAdvantages = "Guarantees mono-alkylation; completely prevents secondary and tertiary amine over-alkylation common to direct ammonolysis.",
            safetyHazards = listOf(
                "Reagent powder is mild, but cleavage step uses toxic hydrazine (NH2NH2)",
                "Hydrazine is a known carcinogen, volatile toxin, and explosive danger",
                "Conduct hydrazine cleavage strictly in a fume hood with double gloves"
            ),
            category = ReagentCategory.Substitution,
            typicalReactions = listOf(
                "SN2 substitution with 1° alkyl halides to form alkyl phthalimides.",
                "Cleavage (usually with hydrazine) to yield primary amines."
            ),
            labConditions = listOf(
                "Reagent Stability: The reagent itself is a relatively stable, fluffy pale-yellow/white powder.",
                "Hydrazine Hazard: CRITICAL SAFETY NOTE: The cleavage step conventionally uses Hydrazine (NH2NH2), which is highly toxic, carcinogenic, and potentially explosive.",
                "Ventilation & PPE: Handle hydrazine in a strictly ventilated fume hood with extreme care and dedicated chemical PPE.",
                "Byproduct Precipitation: Phthalhydrazide byproduct precipitates as a dense white solid upon acidification/workup; filter cleanly through Celite."
            )
        ),
        ChemicalReagent(
            id = "lda",
            name = "Lithium diisopropylamide",
            formula = "LiN(CH(CH3)2)2 (or LDA)",
            commonName = "LDA",
            activeSpecies = "Strong, Sterically Hindered Diisopropylamide Base [i-Pr2N- / Li+]",
            primaryFunction = "Selective quantitative deprotonation of carbonyls to form kinetic enolates at -78 °C",
            reactionMechanism = "High pKa (~36) and extreme steric hindrance ensure instantaneous deprotonation of the least hindered alpha-proton without competitive nucleophilic addition to the carbonyl carbon.",
            compatibleTargetGroups = listOf("Asymmetric Ketones (Kinetic Enolates)", "Esters (Ester Enolates)", "Alkyl Halides (Hofmann Elimination)"),
            unreactiveGroups = listOf("Aliphatic Ethers", "Alkanes"),
            recommendedSolvents = listOf("Anhydrous THF", "THF / Heptane / Ethylbenzene mixtures"),
            keyAdvantages = "Complete kinetic control over enolization; irreversible and instantaneous at -78 °C without self-condensation or aldolization.",
            safetyHazards = listOf(
                "Extremely air- and moisture-sensitive pyrophoric organolithium solution",
                "Violently reacts with water releasing diisopropylamine and flammable vapors",
                "Requires dry cryogenic cooling (-78 °C) and inert Argon/N2 atmosphere"
            ),
            category = ReagentCategory.Base,
            typicalReactions = listOf(
                "Formation of kinetic enolates from asymmetric ketones.",
                "Elimination of alkyl halides to Hofmann alkenes."
            ),
            labConditions = listOf(
                "Air/Moisture Sensitivity: Extremely sensitive to moisture and air. Usually prepared fresh in situ by reacting diisopropylamine with n-Butyllithium at low temperatures, though also available as a commercial solution in THF/heptane.",
                "Cryogenic Protocol: Reactions are classically run at -78 °C (dry ice/acetone bath) under strict Argon or N2 atmosphere to maximize kinetic selectivity and prevent decomposition.",
                "Syringe Technique: Transfer strictly via flame-dried, nitrogen-purged syringes or cannula transfer techniques.",
                "Kinetic Quench: Trap the kinetic enolate with an electrophile (e.g., TMSCl or alkyl halide) at -78 °C prior to warming."
            )
        ),
        ChemicalReagent(
            id = "li_metal",
            name = "Lithium (Metal)",
            formula = "Li",
            commonName = "Lithium Ribbon / Lithium Wire / Granules",
            activeSpecies = "Single Electron Donor [Li(0) -> Li+ + e-]",
            primaryFunction = "Birch reduction of aromatic rings to 1,4-cyclohexadienes and preparation of alkyllithiums",
            reactionMechanism = "Dissolves in liquid ammonia to form solvated electrons (deep blue solution); single electron transfer to aromatic ring generates radical anion, which is protonated by alcohol and reduced again to non-conjugated diene.",
            compatibleTargetGroups = listOf("Arenes (Benzene, Alkylbenzenes, Anisole)", "Alkyl/Aryl Halides (to Organolithiums)", "Alkynes (to trans-Alkenes)"),
            unreactiveGroups = listOf("Alkanes", "Saturated Ethers"),
            recommendedSolvents = listOf("Liquid Ammonia / THF / t-BuOH (-33 to -78 °C)", "Anhydrous Diethyl Ether", "Hexane"),
            keyAdvantages = "Highest oxidation potential among alkali metals with low density and less violent water reactivity than Na or K; delivers non-conjugated 1,4-dienes uniquely.",
            safetyHazards = listOf(
                "Water-reactive and flammable solid metal",
                "Reacts with moisture evolving flammable hydrogen gas and caustic LiOH",
                "Requires condensing toxic, pungent ammonia gas at -33 °C"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Birch reduction of arenes to dienes (using liquid NH3 and an alcohol like t-BuOH).",
                "Conversion of alkyl/aryl halides to alkyllithium reagents."
            ),
            labConditions = listOf(
                "Metal Preparation: Highly reactive and flammable metal. Usually stored under mineral oil or in an argon-filled glovebox. Before use, the oxidized outer layer must be cut away, and the metal washed with anhydrous hexanes.",
                "Liquid Ammonia Condensation: Birch reductions require condensing toxic ammonia gas into a liquid at -33 °C using a dry ice/acetone cold-finger condenser.",
                "Flammable Hydrogen: Reacts exothermically with water to produce flammable hydrogen gas; maintain dry inert atmosphere.",
                "Safe Quench: Quench Birch reductions carefully with solid ammonium chloride (NH4Cl) before allowing ammonia to evaporate in a fume hood."
            )
        ),
        ChemicalReagent(
            id = "lindlar",
            name = "Lindlar's Catalyst",
            formula = "Pd/CaCO3/PbO2 (Poisoned Palladium)",
            commonName = "Poisoned Palladium on Calcium Carbonate",
            activeSpecies = "Deactivated Palladium Surface [Pd(0) moderated by Pb / Quinoline]",
            primaryFunction = "Chemoselective partial hydrogenation of alkynes to cis (Z) alkenes without over-reduction",
            reactionMechanism = "Alkynes adsorb more strongly to the poisoned palladium surface than alkenes; lead(II) and quinoline poison active sites that would otherwise catalyze alkene hydrogenation, stopping reaction cleanly at the syn-addition cis-alkene stage.",
            compatibleTargetGroups = listOf("Alkynes (Terminal or Internal to cis-Alkenes)"),
            unreactiveGroups = listOf("Alkenes (under controlled atmospheric conditions)", "Esters", "Aromatic Rings"),
            recommendedSolvents = listOf("Methanol", "Ethanol", "Hexane / Quinoline", "Ethyl Acetate"),
            keyAdvantages = "Virtually quantitative selectivity for the (Z) stereoisomer; prevents over-reduction to the saturated alkane.",
            safetyHazards = listOf(
                "Contains lead (Pb) salts; toxic heavy-metal handling required",
                "Flammable hydrogen gas used; explosive in presence of sparks or air",
                "Never allow filter cake to dry in air during Celite separation"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Partial hydrogenation of alkynes to exclusively form cis-alkenes."
            ),
            labConditions = listOf(
                "Heavy Metal Safety: Solid heterogeneous catalyst. Contains lead (Pb), which is toxic; handle with appropriate gloves and dispose of as heavy metal hazardous waste.",
                "Hydrogen Gas Protocol: Must be used in conjunction with Hydrogen (H2) gas. The reaction vessel must be strictly purged with inert gas (N2 or Argon) before introducing H2 to prevent explosive mixtures with air.",
                "Quinoline Additive: Adding a trace amount of quinoline (catalyst poison) suppresses alkene over-reduction and maximizes cis/trans selectivity.",
                "Filtration: Filter through a Celite pad; keep catalyst cake wet with solvent to prevent spontaneous ignition."
            )
        ),
        ChemicalReagent(
            id = "lialh_otbu3",
            name = "Lithium tri-tert-butoxyaluminum hydride",
            formula = "LiAlH(Ot-Bu)3",
            commonName = "LTBA / Lithium Tri-tert-butoxyaluminohydride",
            activeSpecies = "Sterically Attenuated Hydride Donor [HAl(Ot-Bu)3- / Li+]",
            primaryFunction = "Selective, controlled reduction of acyl halides to aldehydes without over-reduction to alcohols",
            reactionMechanism = "Three bulky, electron-donating tert-butoxy groups drastically moderate the hydride transfer rate; delivers exactly one hydride to acyl halides at -78 °C, while the resulting aldehyde tetrahedral intermediate remains stable until aqueous quench.",
            compatibleTargetGroups = listOf("Acyl Halides (Acid Chlorides/Bromides to Aldehydes)"),
            unreactiveGroups = listOf("Esters", "Carboxylic Acids", "Isolated Alkenes", "Amides (under mild conditions)"),
            recommendedSolvents = listOf("Anhydrous Diglyme", "Anhydrous THF", "Diethyl Ether"),
            keyAdvantages = "Chemoselectively halts at the aldehyde oxidation state without over-reduction to the primary alcohol.",
            safetyHazards = listOf(
                "Moisture and air-sensitive white powder or solution",
                "Releases hydrogen gas upon moisture exposure (though much milder than LAH)",
                "Store under dry inert Argon or Nitrogen atmosphere"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Selective reduction of acyl chlorides/bromides to aldehydes."
            ),
            labConditions = listOf(
                "Moisture & Inert Atmosphere: Moisture and air-sensitive, though remarkably less violently reactive than LAH. Must still be handled under an inert atmosphere (Argon/N2).",
                "Low-Temperature Protocol: Reactions are typically run at low temperatures (e.g., -78 °C in a dry ice/acetone bath) to maximize selectivity and prevent any further reduction of the generated aldehyde.",
                "Storage: Keep tightly sealed under inert gas in a desiccator.",
                "Solvent Choice: Anhydrous diglyme or dry THF are preferred to maintain solubility at -78 °C."
            )
        ),
        ChemicalReagent(
            id = "mcpba",
            name = "m-CPBA (m-chloroperoxybenzoic acid)",
            formula = "C7H5ClO3",
            commonName = "m-CPBA / meta-Chloroperbenzoic Acid",
            activeSpecies = "Electrophilic Peroxy Oxygen [Ar-COO-OH]",
            primaryFunction = "Stereospecific epoxidation of alkenes and Baeyer-Villiger oxidation of ketones to esters",
            reactionMechanism = "Butterfly transition state: concerted electrophilic transfer of the sp3 peroxy oxygen across alkene pi bond with retention of stereochemistry; in Baeyer-Villiger, peroxyacid attacks carbonyl followed by alkyl migration to electron-deficient peroxy oxygen.",
            compatibleTargetGroups = listOf("Alkenes (Epoxidation with retention)", "Ketones (Baeyer-Villiger to Esters / Lactones)", "Sulfides (to Sulfoxides / Sulfones)"),
            unreactiveGroups = listOf("Carboxylic Acids", "Aromatic Rings", "Alkanes"),
            recommendedSolvents = listOf("DCM", "Chloroform", "1,2-Dichloroethane"),
            keyAdvantages = "Bench-stable solid peroxyacid delivering clean, stereospecific syn-epoxidation under neutral, ambient conditions.",
            safetyHazards = listOf(
                "Pure peroxyacid is potentially shock-sensitive and explosive; sold commercially as 70–77% mixture with water and m-chlorobenzoic acid",
                "Strong oxidant and thermal hazard; avoid heating above 60 °C",
                "Byproduct m-chlorobenzoic acid precipitates in cold DCM"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Stereospecific epoxidation of alkenes.",
                "Baeyer-Villiger oxidation of ketones to esters."
            ),
            labConditions = listOf(
                "Commercial Grade & Safety: Pure m-CPBA is potentially shock-sensitive and explosive. For safety, it is commercially sold as a 70-77% mixture with water and m-chlorobenzoic acid.",
                "Solubility & Byproduct Precipitation: It is highly soluble in DCM. The byproduct, m-chlorobenzoic acid, is mostly insoluble in cold DCM and can be filtered off.",
                "Basic Wash: Wash the filtrate using a mildly basic aqueous solution like saturated NaHCO3 or Na2SO3 (to reduce excess peracid) to eliminate residual acid.",
                "Storage: Store refrigerated (2–8 °C) in plastic or passivated containers."
            )
        ),
        ChemicalReagent(
            id = "mg_metal",
            name = "Magnesium (Metal)",
            formula = "Mg",
            commonName = "Magnesium Turnings / Ribbon",
            activeSpecies = "Zero-Valent Reductive Metal Surface [Mg(0) -> Mg(2+) + 2e-]",
            primaryFunction = "Preparation of Grignard reagents (organomagnesium halides) from organic halides",
            reactionMechanism = "Heterogeneous single-electron transfer at the magnesium metal surface inserts zero-valent magnesium into the carbon-halogen sigma bond (R-X + Mg -> R-Mg-X) via radical pair intermediates.",
            compatibleTargetGroups = listOf("Alkyl Halides (Cl, Br, I)", "Aryl Halides (Bromobenzene, Iodobenzene)", "Alkenyl / Vinyl Halides"),
            unreactiveGroups = listOf("Alkyl Fluorides (unreactive)", "Ethers", "Tertiary Amines"),
            recommendedSolvents = listOf("Anhydrous Diethyl Ether", "Anhydrous THF"),
            keyAdvantages = "Direct route from easily accessible halides to versatile carbon nucleophiles; high efficiency when surface oxide layer is removed.",
            safetyHazards = listOf(
                "Highly flammable solid metal; burns with intensely bright white flame",
                "Water contact with activated metal or Grignard solutions causes violent boiling and fire",
                "Exothermic reaction initiation can run away if halide is added too rapidly"
            ),
            category = ReagentCategory.CC_Coupling,
            typicalReactions = listOf(
                "Formation of Grignard reagents from halides."
            ),
            labConditions = listOf(
                "Metal Surface Activation: Typically supplied as magnesium turnings, ribbon, or powder. The metal surface is naturally coated with a passivating magnesium oxide layer that must be breached to initiate the reaction.",
                "Initiation Techniques: Initiation techniques include physical crushing, sonication, or the addition of a small crystal of Iodine (I2) or a few drops of 1,2-dibromoethane.",
                "Anhydrous Solvents: Reactions must be strictly anhydrous and run in coordinating ethereal solvents (THF or Et2O).",
                "Exotherm Control: Once boiling/initiation starts, add the alkyl halide solution slowly dropwise at a rate that maintains gentle reflux."
            )
        ),
        ChemicalReagent(
            id = "mscl",
            name = "Methanesulfonyl chloride (Mesyl Chloride)",
            formula = "MsCl (CH3SO2Cl)",
            commonName = "Mesyl Chloride / MsCl",
            activeSpecies = "Electrophilic Methanesulfonyl Center [CH3SO2+]",
            primaryFunction = "Activation of alcohol hydroxyl groups into excellent methanesulfonate (mesylate, -OMs) leaving groups",
            reactionMechanism = "Nucleophilic attack of alcohol hydroxyl oxygen on the electrophilic sulfur center of MsCl, followed by chloride expulsion; weak amine base absorbs HCl byproduct, forming alkyl mesylate with complete retention of configuration at carbon.",
            compatibleTargetGroups = listOf("Primary Alcohols (Rapid Mesylation)", "Secondary Alcohols", "Tertiary Alcohols (with caution)"),
            unreactiveGroups = listOf("Ethers", "Alkanes", "Halides"),
            recommendedSolvents = listOf("Anhydrous DCM", "Chloroform", "Pyridine"),
            keyAdvantages = "Milder and less sterically bulky than tosyl chloride (TsCl); fast reaction at 0 °C with complete preservation of stereocenter stereochemistry.",
            safetyHazards = listOf(
                "Highly toxic, corrosive liquid and powerful lachrymator (severe tearing)",
                "Reacts with moisture releasing toxic, corrosive HCl gas and methanesulfonic acid",
                "Dispense strictly inside a fume hood wearing safety goggles and chemical gloves"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Conversion of alcohols into alkyl mesylates."
            ),
            labConditions = listOf(
                "Lachrymator Warning: Highly toxic, corrosive, and a potent lachrymator (causes severe eye irritation and tearing). Must be handled strictly inside a well-ventilated fume hood.",
                "Moisture Sensitivity: Moisture sensitive; keep bottles sealed with Parafilm and use dry syringes.",
                "Reaction Temperature & Base: Reactions are typically run at 0 °C in anhydrous DCM using a slight stoichiometric excess of a weak amine base (like pyridine or triethylamine) to neutralize the HCl gas generated during the reaction.",
                "Workup: Wash organic layer with dilute cold HCl to remove amine salts, followed by aqueous NaHCO3."
            )
        ),
        ChemicalReagent(
            id = "nan3",
            name = "Sodium Azide",
            formula = "NaN3",
            commonName = "Sodium Azide",
            activeSpecies = "Linear Azide Anion Nucleophile [N=N+=N-]",
            primaryFunction = "Powerful nucleophile for SN2 synthesis of alkyl azides and Curtius rearrangement to amines",
            reactionMechanism = "High nucleophilicity with low basicity facilitates clean SN2 displacement on unhindered alkyl halides without competing E2 elimination. Acyl azides undergo thermal Curtius rearrangement with N2 expulsion to generate isocyanates, hydrolyzing to primary amines.",
            compatibleTargetGroups = listOf("Primary and Secondary Alkyl Halides / Mesylates (SN2)", "Acyl Chlorides (Curtius Rearrangement)", "Epoxides (Ring Opening)"),
            unreactiveGroups = listOf("Tertiary Alkyl Halides", "Alkanes"),
            recommendedSolvents = listOf("DMF", "DMSO", "Acetone / Water mixtures", "Ethanol / Water"),
            keyAdvantages = "Excellent nucleophile that prevents elimination side-reactions; reduces easily to pure primary amines via catalytic hydrogenation or Staudinger reaction.",
            safetyHazards = listOf(
                "EXTREMELY TOXIC; inhibits cytochrome oxidase similarly to cyanide",
                "DANGER: Reacts with acids to release hydrazoic acid (HN3), a volatile, toxic, and explosive gas",
                "NEVER pour down metal plumbing (forms detonable lead/copper azides); keep alkaline"
            ),
            category = ReagentCategory.Substitution,
            typicalReactions = listOf(
                "SN2 substitution of alkyl halides to alkyl azides.",
                "Curtius rearrangement of acyl halides to primary amines."
            ),
            labConditions = listOf(
                "Toxicity Warning: EXTREMELY TOXIC and potentially explosive. It behaves similarly to cyanide in the body.",
                "Hydrazoic Acid Explosion Danger: DANGER: Reacts with acids to form Hydrazoic Acid (HN3), a highly toxic and explosive gas. Keep all azide solutions basic (pH > 9).",
                "Plumbing Warning: NEVER pour azide solutions down the drain; it reacts with copper and lead plumbing to form shock-sensitive, highly explosive heavy metal azides.",
                "Disposal Protocol: Destroy excess azide by treating with nitrous acid (NaNO2 + dilute H2SO4) in a fume hood or bleach under controlled basic conditions."
            )
        ),
        ChemicalReagent(
            id = "na_metal",
            name = "Sodium (Metal)",
            formula = "Na",
            commonName = "Sodium Metal / Sodium Ingot",
            activeSpecies = "Single Electron Reductant [Na(0) -> Na+ + e-]",
            primaryFunction = "Dissolving-metal trans-reduction of alkynes, Birch reduction of arenes, and generation of alkoxide bases",
            reactionMechanism = "Dissolves in liquid ammonia yielding deep blue solvated electrons; anti-addition of two electrons and two protons to an alkyne proceeds through the more stable trans-radical anion, exclusively producing trans (E) alkenes.",
            compatibleTargetGroups = listOf("Internal Alkynes (Stereospecific Reduction to trans-Alkenes)", "Aromatic Rings (Birch Reduction to 1,4-Dienes)", "Alcohols (Deprotonation to Alkoxides)"),
            unreactiveGroups = listOf("Alkanes", "Saturated Ethers"),
            recommendedSolvents = listOf("Liquid Ammonia (-33 °C)", "Anhydrous THF", "Anhydrous Diethyl Ether"),
            keyAdvantages = "Complementary stereochemical counterpart to Lindlar hydrogenation; uniquely delivers the trans (E) alkene with near 100% stereospecificity.",
            safetyHazards = listOf(
                "Highly reactive and flammable metal; reacts violently with water evolving H2 gas and heat",
                "Can ignite spontaneously upon water or air moisture contact",
                "Must be stored immersed under dry mineral oil or kerosene"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Dissolving metal reduction of alkynes to trans-alkenes (in liquid NH3).",
                "Birch reduction of arenes to dienes (in liquid NH3 with an alcohol).",
                "Formation of sodium alkoxides from alcohols (releases H2 gas)."
            ),
            labConditions = listOf(
                "Storage & Handling: Highly reactive and flammable metal. Reacts violently and exothermically with water to produce flammable hydrogen gas, which frequently ignites. Must be stored under mineral oil.",
                "Liquid Ammonia Setup: For Birch/alkyne reductions, sodium metal is dissolved in liquid ammonia at -33 °C, generating a characteristic deep blue solution of solvated electrons.",
                "Dry Inert Technique: Use dry, inert conditions (N2 or Argon) and handle metal pieces with clean stainless steel tweezers.",
                "Disposal of Metal Scraps: Quench small sodium scraps by dissolving in isopropanol; NEVER quench directly with water."
            )
        ),
        ChemicalReagent(
            id = "nabh_oac3",
            name = "Sodium Triacetoxyborohydride",
            formula = "NaBH(OAc)3",
            commonName = "STAB / Sodium Triacetoxyborohydride",
            activeSpecies = "Sterically Attenuated Hydride Donor [HB(OAc)3- / Na+]",
            primaryFunction = "Mild, selective reducing agent for reductive amination of aldehydes and ketones",
            reactionMechanism = "Electron-withdrawing acetoxy groups drastically attenuate hydridic character; selectively transfers hydride to protonated iminium ions without reducing unreacted aldehydes or ketones.",
            compatibleTargetGroups = listOf("Aldehydes + Amines (Reductive Amination)", "Ketones + Amines (Reductive Amination)"),
            unreactiveGroups = listOf("Esters", "Amides", "Carboxylic Acids", "Isolated Carbonyls (in absence of amine)"),
            recommendedSolvents = listOf("1,2-Dichloroethane (DCE)", "Anhydrous THF", "DCM"),
            keyAdvantages = "Non-toxic alternative to NaCNBH3 producing zero cyanide waste; enables one-pot reductive amination without pre-forming the imine.",
            safetyHazards = listOf(
                "Moisture-sensitive white powder",
                "Releases flammable hydrogen gas slowly upon contact with water",
                "Keep container tightly closed under inert atmosphere"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Reductive amination of aldehydes and ketones to yield amines."
            ),
            labConditions = listOf(
                "Moisture Sensitivity: Moisture-sensitive white powder. Safer and less toxic alternative to NaCNBH3 (no cyanide byproducts).",
                "Reaction Media: Typically run in weakly acidic conditions (using acetic acid, 1.0 eq) in solvents like DCE or THF.",
                "Gas Evolution: Generates hydrogen gas slowly upon contact with moisture.",
                "Workup: Quench with aqueous sodium bicarbonate and extract into organic solvent."
            )
        ),
        ChemicalReagent(
            id = "nacnbh3",
            name = "Sodium Cyanoborohydride",
            formula = "NaCNBH3",
            commonName = "Sodium Cyanoborohydride",
            activeSpecies = "Acid-Stable Hydride Donor [H3B-CN- / Na+]",
            primaryFunction = "Chemoselective reductive amination in acidic media (pH 4–5)",
            reactionMechanism = "The electron-withdrawing cyano group stabilizes the borohydride anion in mildly acidic aqueous or alcoholic solutions; protonated iminium ions (pKa ~10) are selectively reduced much faster than neutral carbonyls.",
            compatibleTargetGroups = listOf("Aldehydes / Ketones + Amines (pH 4–5)", "Oximes / Hydrazones"),
            unreactiveGroups = listOf("Neutral Carbonyls (at pH > 4)", "Esters", "Amides"),
            recommendedSolvents = listOf("Methanol", "Acetonitrile", "Water / THF mixtures"),
            keyAdvantages = "Uniquely stable down to pH 3; tolerates protic and aqueous reaction media.",
            safetyHazards = listOf(
                "HIGHLY TOXIC; contains cyanide and releases lethal hydrogen cyanide (HCN) gas if exposed to strong acid",
                "Must be handled exclusively in an active fume hood",
                "Cyanide waste requires specialized chemical destruction (bleach treatment)"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Reductive amination of aldehydes and ketones (at pH ~4.5)."
            ),
            labConditions = listOf(
                "Extreme Toxicity: HIGHLY TOXIC. Contains cyanide and can release lethal Hydrogen Cyanide (HCN) gas if exposed to strong acids.",
                "Fume Hood Requirement: Must be handled in a strictly ventilated fume hood with proper PPE.",
                "Cyanide Waste: Waste must be disposed of carefully according to heavy metal/cyanide protocols.",
                "Modern Replacement: Often replaced by NaBH(OAc)3 in modern labs due to toxicity concerns."
            )
        ),
        ChemicalReagent(
            id = "nah",
            name = "Sodium Hydride",
            formula = "NaH",
            commonName = "Sodium Hydride (60% dispersion)",
            activeSpecies = "Strong Non-Nucleophilic Base [H- / Na+]",
            primaryFunction = "Quantitative, irreversible deprotonation of alcohols, alkynes, and acidic C-H bonds",
            reactionMechanism = "The small hydride ion acts exclusively as a strong base (pKa of conjugate H2 ~35); deprotonates substrate irreversibly with thermodynamic liberation of hydrogen gas (H2).",
            compatibleTargetGroups = listOf("Alcohols (to Alkoxides)", "Terminal Alkynes (to Acetylides)", "Phosphonium Salts (Wittig Ylide Generation)", "Beta-Dicarbonyls"),
            unreactiveGroups = listOf("Aliphatic Ethers", "Alkanes"),
            recommendedSolvents = listOf("Anhydrous DMF", "Anhydrous THF", "DMSO"),
            keyAdvantages = "Hydrogen gas bubbles off, driving acid-base equilibria to 100% completion with zero soluble byproducts.",
            safetyHazards = listOf(
                "DANGEROUSLY REACTIVE; reacts violently with water releasing flammable hydrogen gas",
                "Can spontaneously ignite upon contact with moisture",
                "Sold as 60% dispersion in mineral oil; wash with anhydrous hexane under inert gas"
            ),
            category = ReagentCategory.Base,
            typicalReactions = listOf(
                "Deprotonation of alcohols to form alkoxides.",
                "Deprotonation of terminal alkynes to acetylides.",
                "Formation of phosphonium ylides for Wittig reactions."
            ),
            labConditions = listOf(
                "Dangerous Reactivity: DANGEROUSLY REACTIVE. Reacts violently with water/moisture to release highly flammable hydrogen gas.",
                "Mineral Oil Dispersion: Commercially sold as a 60% dispersion in mineral oil for safety.",
                "Hexane Washing: Before use, the mineral oil is often washed away using anhydrous hexane under an inert atmosphere (Nitrogen/Argon).",
                "Moisture Exclusion: Use extreme caution and keep away from all moisture."
            )
        ),
        ChemicalReagent(
            id = "naio4",
            name = "Sodium Periodate",
            formula = "NaIO4",
            commonName = "Sodium Metaperiodate",
            activeSpecies = "Periodate Oxyanion [IO4- / I(VII)]",
            primaryFunction = "Selective oxidative cleavage of 1,2-diols to aldehydes and ketones",
            reactionMechanism = "Coordinates to vicinal hydroxyls forming a cyclic periodate ester, followed by concerted pericyclic two-electron collapse cleaving the central C-C sigma bond into two carbonyls and insoluble iodate (IO3-).",
            compatibleTargetGroups = listOf("1,2-Diols (Vicinal Diols)", "Alpha-Hydroxy Ketones", "Enones (in Lemieux-Johnson oxidation with OsO4)"),
            unreactiveGroups = listOf("Isolated Alcohols", "Alkanes", "Carboxylic Acids"),
            recommendedSolvents = listOf("Water", "Water / THF mixtures", "Water / 1,4-Dioxane"),
            keyAdvantages = "Stable, water-soluble solid crystalline oxidant; safe, non-toxic alternative to lead(IV) acetate.",
            safetyHazards = listOf(
                "Strong oxidizer; keep away from combustible organic materials",
                "Irritating solid causing eye and skin irritation",
                "Store cool and dry in tightly capped bottles"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Oxidative cleavage of vicinal diols to aldehydes or ketones."
            ),
            labConditions = listOf(
                "Form: A stable, white crystalline solid. Soluble in water.",
                "Safety & Non-Toxic: Often used as a milder, easier-to-handle alternative to lead(IV) acetate for diol cleavage.",
                "Combustibility Warning: While generally stable, it is a strong oxidizer and should be kept away from finely divided combustible organic materials to prevent fire hazards.",
                "Biphasic Protocol: Commonly run in water/organic biphasic mixtures to dissolve both reagent and hydrophobic diols."
            )
        ),
        ChemicalReagent(
            id = "nanh2",
            name = "Sodium Amide",
            formula = "NaNH2",
            commonName = "Sodamide",
            activeSpecies = "Extremely Strong Amide Base [NH2- / Na+]",
            primaryFunction = "Deprotonation of terminal alkynes, double E2 dehydrohalogenation to alkynes, and benzyne generation",
            reactionMechanism = "Extremely basic amide ion (pKa of NH3 ~38) easily abstracts weakly acidic terminal alkyne protons (pKa ~25) and drives consecutive anti-periplanar E2 eliminations across vicinal or geminal dihalides.",
            compatibleTargetGroups = listOf("Terminal Alkynes (to Acetylides)", "Vicinal / Geminal Dihalides (to Alkynes)", "Aryl Halides (Benzyne Generation)"),
            unreactiveGroups = listOf("Aliphatic Ethers", "Alkanes"),
            recommendedSolvents = listOf("Liquid Ammonia (-33 °C)", "Anhydrous THF", "Toluene"),
            keyAdvantages = "Unrivaled base strength for cleanly accessing alkynes from abundant dihaloalkanes.",
            safetyHazards = listOf(
                "EXTREMELY WATER-SENSITIVE; reacts violently forming toxic ammonia gas and caustic NaOH",
                "Degrades on exposure to air into yellow/brown peroxide complexes that are highly shock-sensitive explosives",
                "Never touch or handle discolored material; quench under inert conditions"
            ),
            category = ReagentCategory.Base,
            typicalReactions = listOf(
                "Deprotonation of terminal alkynes to acetylides.",
                "Double E2 elimination of vicinal or geminal dihalides to form alkynes.",
                "Formation of aryne intermediates from aryl halides."
            ),
            labConditions = listOf(
                "Water Sensitivity: EXTREMELY WATER-SENSITIVE and strongly corrosive. Reacts violently with water to form toxic ammonia gas and sodium hydroxide.",
                "Explosive Degradation Warning: Commercial NaNH2 can degrade over time; if the powder looks yellow or brown (instead of grey/white), it may contain highly explosive oxidation products and must be quenched safely.",
                "Inert Atmosphere: Always handle under an inert atmosphere (Nitrogen/Argon).",
                "Liquid Ammonia: Typically prepared or used in anhydrous liquid ammonia at -33 °C."
            )
        ),
        ChemicalReagent(
            id = "naoh",
            name = "Sodium Hydroxide",
            formula = "NaOH",
            commonName = "Caustic Soda / Lye",
            activeSpecies = "Hydroxide Ion [OH- / Na+]",
            primaryFunction = "Ubiquitous strong base and nucleophile for ester saponification, enolate generation, and SN2 substitution",
            reactionMechanism = "Attacks electrophilic acyl carbon (tetrahedral intermediate collapses to carboxylate) or abstracts acidic alpha-protons (pKa ~16–20) to generate nucleophilic enolates.",
            compatibleTargetGroups = listOf("Esters (Saponification)", "Alkyl Halides (SN2 to Alcohols or E2 Elimination)", "Carbonyls (Aldol Condensations)", "Carboxylic Acids (Neutralization)"),
            unreactiveGroups = listOf("Alkanes", "Ethers"),
            recommendedSolvents = listOf("Water", "Water / Ethanol mixtures", "Methanol"),
            keyAdvantages = "Inexpensive, water-soluble, non-volatile base with immense versatility across organic chemistry.",
            safetyHazards = listOf(
                "Highly corrosive and violently exothermic upon dissolving in water",
                "Causes severe chemical burns and irreversible corneal blindness",
                "Extremely hygroscopic pellets deliquesce in ambient air"
            ),
            category = ReagentCategory.Base,
            typicalReactions = listOf(
                "Saponification of esters and hydrolysis of amides/acid halides.",
                "Deprotonation of moderately acidic protons (e.g., forming enolates or alkoxides).",
                "SN2 substitutions on alkyl halides to form alcohols."
            ),
            labConditions = listOf(
                "Hygroscopic Pellets: Highly corrosive and extremely hygroscopic (absorbs moisture from the air until it dissolves into a puddle).",
                "Exotherm Control: Dissolving solid NaOH pellets in water is a violently exothermic process that can cause the water to boil if not properly cooled; add portionwise with ice-bath cooling.",
                "PPE: Causes severe chemical burns and permanent eye damage upon contact; handle with standard PPE.",
                "Plastic Bottles: Store aqueous solutions in high-density polyethylene (HDPE) containers, as NaOH etches ground-glass joints."
            )
        ),
        ChemicalReagent(
            id = "naoet",
            name = "Sodium Ethoxide",
            formula = "NaOEt (or NaOCH2CH3)",
            commonName = "Sodium Ethoxide",
            activeSpecies = "Ethoxide Anion Base / Nucleophile [EtO- / Na+]",
            primaryFunction = "Standard alkoxide base for Zaitsev E2 elimination, Williamson ether synthesis, and Claisen condensation",
            reactionMechanism = "Strong base (pKa of EtOH ~16) with moderate steric demand; abstracts beta-hydrogen in anti-periplanar geometry favoring more substituted Zaitsev alkene; acts as nucleophile in SN2 displacements on primary halides.",
            compatibleTargetGroups = listOf("Alkyl Halides (E2 to Alkenes or SN2 to Ethyl Ethers)", "Esters (Claisen Condensation with ethyl esters)"),
            unreactiveGroups = listOf("Alkanes", "Saturated Ethers"),
            recommendedSolvents = listOf("Anhydrous Ethanol (EtOH)", "THF"),
            keyAdvantages = "Prototypical alkoxide base; matching ester alkyl group to ethyl ester avoids transesterification scrambling.",
            safetyHazards = listOf(
                "Moisture-sensitive, flammable, and strongly caustic white-yellow powder",
                "Ethanolic solutions are highly flammable and corrosive",
                "Rapidly hydrolyzes to NaOH and ethanol upon humid air contact"
            ),
            category = ReagentCategory.Base,
            typicalReactions = listOf(
                "E2 elimination of alkyl halides to form alkenes.",
                "SN2 substitution on alkyl halides to form ethyl ethers (Williamson ether synthesis).",
                "Nucleophilic acyl substitution to form ethyl esters."
            ),
            labConditions = listOf(
                "Moisture Sensitivity: Moisture sensitive. While commercially available as a solid powder, it rapidly degrades upon exposure to ambient humidity (forming NaOH and ethanol).",
                "Fresh Preparation: For optimal results in sensitive reactions, it is almost always prepared fresh in the lab by adding clean pieces of Sodium metal to anhydrous Ethanol under an inert atmosphere.",
                "Flammability: Ethanolic solutions are highly flammable.",
                "Transesterification Caution: Ideal for use with ethyl esters to prevent transesterification side-products."
            )
        ),
        ChemicalReagent(
            id = "nbs",
            name = "N-Bromosuccinimide (NBS)",
            formula = "C4H4BrNO2",
            commonName = "NBS",
            activeSpecies = "Low-Concentration Electrophilic Bromine / Bromine Radical [Br· / Br+]",
            primaryFunction = "Allylic and benzylic radical bromination and halohydrin synthesis from alkenes",
            reactionMechanism = "Under radical initiation (light/peroxides), maintains steady, low Br2 concentration via ionic reaction with trace HBr, preventing alkene addition while facilitating allylic/benzylic hydrogen abstraction and radical chain propagation.",
            compatibleTargetGroups = listOf("Allylic C-H bonds", "Benzylic C-H bonds", "Alkenes (with H2O to Bromohydrins)"),
            unreactiveGroups = listOf("Saturated unactivated alkanes", "Aromatic rings (without catalyst)"),
            recommendedSolvents = listOf("CCl4", "DCM", "DMSO / H2O (for halohydrins)"),
            keyAdvantages = "Solid, easily measured source of bromine that avoids competing electrophilic addition across double bonds by keeping [Br2] low.",
            safetyHazards = listOf(
                "Skin and eye irritant",
                "Degrades over time releasing toxic bromine vapors (turns yellow/brown)",
                "Light and moisture sensitive"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Allylic and benzylic bromination (requires light/hv or a radical initiator like AIBN).",
                "Formation of trans-bromohydrins from alkenes in the presence of water."
            ),
            labConditions = listOf(
                "Form & Handling: White to slightly yellow crystalline solid. Much easier and safer to handle than liquid bromine.",
                "Degradation & Purification: Over time, it degrades and releases Br2, turning yellow/brown; it can be purified by recrystallization from boiling water.",
                "Visual Completion Indicator: In classic allylic brominations using CCl4 as a solvent, the NBS rests at the bottom, while the byproduct succinimide floats to the top, acting as a visual indicator of reaction completion."
            )
        ),
        ChemicalReagent(
            id = "ncs",
            name = "N-Chlorosuccinimide (NCS)",
            formula = "C4H4ClNO2",
            commonName = "NCS",
            activeSpecies = "Electrophilic Chlorine [Cl+]",
            primaryFunction = "Solid source of electrophilic chlorine for chlorohydrin synthesis and alpha-chlorinations",
            reactionMechanism = "Delivers electrophilic chlorine to alkene pi-systems to generate a cyclic chloronium ion intermediate, followed by anti-attack of water to form trans-chlorohydrins.",
            compatibleTargetGroups = listOf("Alkenes (with H2O to Chlorohydrins)", "Carbonyls (Alpha-Chlorination)", "Activated Aromatic Rings"),
            unreactiveGroups = listOf("Alkanes", "Unactivated Ethers"),
            recommendedSolvents = listOf("Acetone / Water mixtures", "Acetonitrile", "DCM"),
            keyAdvantages = "Bench-stable solid alternative to hazardous, toxic chlorine gas (Cl2).",
            safetyHazards = listOf(
                "Corrosive powder causing respiratory and skin irritation",
                "Moisture sensitive; releases pungent chlorine-like odor",
                "Handle in a well-ventilated fume hood"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Formation of trans-chlorohydrins from alkenes in the presence of water.",
                "Alpha-chlorination of carbonyls and electrophilic aromatic chlorination (under specific conditions)."
            ),
            labConditions = listOf(
                "Form & Odor: White crystalline powder with a faint odor of chlorine.",
                "Moisture Sensitivity & Storage: Moisture-sensitive and should be stored tightly sealed in a cool, dry place.",
                "Toxicity & PPE: While safer than Cl2 gas, it is still corrosive and causes irritation to the respiratory tract and skin. Handle in a well-ventilated fume hood."
            )
        ),
        ChemicalReagent(
            id = "nis",
            name = "N-Iodosuccinimide (NIS)",
            formula = "C4H4INO2",
            commonName = "NIS",
            activeSpecies = "Electrophilic Iodine [I+]",
            primaryFunction = "Electrophilic iodination of alkenes to iodohydrins and iodoethers",
            reactionMechanism = "Generates a cyclic iodonium intermediate across alkene double bonds; nucleophilic ring opening with water or alcohol yields trans-iodohydrins or iodoethers with high anti stereospecificity.",
            compatibleTargetGroups = listOf("Alkenes (with H2O to Iodohydrins)", "Alkenes (with Alcohols to Iodoethers)", "Alkynes (to Iodoalkynes)"),
            unreactiveGroups = listOf("Alkanes", "Saturated Halides"),
            recommendedSolvents = listOf("THF / Water", "Acetonitrile", "DCM", "Methanol"),
            keyAdvantages = "Mild solid iodinating reagent allowing selective halohydrin and ether syntheses without molecular I2 handling challenges.",
            safetyHazards = listOf(
                "Light and moisture sensitive; decomposes into elemental iodine",
                "Irritating to eyes, skin, and mucous membranes",
                "Store cold in the dark"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Formation of trans-iodohydrins from alkenes (in H2O).",
                "Iodoetherification of alkenes (in alcoholic solvents)."
            ),
            labConditions = listOf(
                "Purity & Light Sensitivity: White solid when pure, but highly light and moisture sensitive.",
                "Decomposition: It rapidly decomposes upon exposure to light and ambient humidity to release molecular iodine (I2), causing the crystals to turn a dark brown or purple color.",
                "Storage: Must be stored in a dark, tightly sealed bottle in a refrigerator or freezer.",
                "Handling: Handle away from strong direct light."
            )
        ),
        ChemicalReagent(
            id = "hydroxylamine",
            name = "Hydroxylamine",
            formula = "NH2OH",
            commonName = "Hydroxylamine Hydrochloride (NH2OH·HCl)",
            activeSpecies = "Alpha-Effect Nitrogen Nucleophile [NH2OH]",
            primaryFunction = "Condensation with carbonyls to form oximes (precursors for Beckmann rearrangement)",
            reactionMechanism = "Enhanced nucleophilicity via the adjacent oxygen lone pair (alpha-effect); attacks aldehydes and ketones to form a carbinolamine intermediate, followed by acid-catalyzed dehydration to give the oxime.",
            compatibleTargetGroups = listOf("Aldehydes (to Aldoximes)", "Ketones (to Ketoximes)"),
            unreactiveGroups = listOf("Esters (slow)", "Alkanes"),
            recommendedSolvents = listOf("Ethanol / Water", "Methanol", "Pyridine"),
            keyAdvantages = "High chemoselectivity for carbonyl addition; creates oximes that easily rearrange into amides or lactams via Beckmann rearrangement.",
            safetyHazards = listOf(
                "Free base is unstable, shock-sensitive, and explosive",
                "Corrosive, toxic, and potential skin sensitizer",
                "Stored as stable hydrochloride salt and released in situ with weak base"
            ),
            category = ReagentCategory.Substitution,
            typicalReactions = listOf(
                "Condensation with ketones/aldehydes to form oximes.",
                "Precursor for the Beckmann rearrangement."
            ),
            labConditions = listOf(
                "Instability & Explosiveness: Free hydroxylamine is unstable and explosive.",
                "Hydrochloride Salt Form: In the lab, it is almost exclusively handled and stored as its stable hydrochloride salt (NH2OH·HCl).",
                "In Situ Liberation: To use it in a reaction, a weak base (such as sodium acetate, pyridine, or triethylamine) must be added to the reaction mixture to deprotonate the salt and liberate the reactive free hydroxylamine in situ."
            )
        ),
        ChemicalReagent(
            id = "nh3",
            name = "Ammonia",
            formula = "NH3",
            commonName = "Ammonia Gas / Ammonium Hydroxide / Liquid NH3",
            activeSpecies = "Neutral Nitrogen Nucleophile / Lewis Base [:NH3]",
            primaryFunction = "Amidation of acyl chlorides, solvent for Birch reductions and sodamide alkyne deprotonations",
            reactionMechanism = "Nucleophilic acyl substitution on acyl halides or anhydrides to yield primary amides; in liquid state, dissolves alkali metals to generate solvated electrons for anti-hydrogenation and Birch arene reductions.",
            compatibleTargetGroups = listOf("Acyl Chlorides (to Primary Amides)", "Anhydrides (to Amides)", "Alkyl Halides (SN2)", "Liquid Solvent for Birch/Na/Li"),
            unreactiveGroups = listOf("Alkanes", "Saturated Ethers"),
            recommendedSolvents = listOf("Liquid Ammonia (-33 °C)", "Aqueous (Ammonium Hydroxide)", "THF", "DCM"),
            keyAdvantages = "Simple, abundant nitrogen source for primary amides and unparalleled low-temperature dissolving-metal reaction medium.",
            safetyHazards = listOf(
                "Toxic, corrosive, pungent gas causing severe respiratory burns and eye damage",
                "Boiling point is -33 °C; requires cold finger condenser for liquid use",
                "Always handle inside a certified fume hood"
            ),
            category = ReagentCategory.Base,
            typicalReactions = listOf(
                "Nucleophilic acyl substitution to form primary amides.",
                "Solvent for Birch reductions and alkyne deprotonations."
            ),
            labConditions = listOf(
                "Physical State: Toxic, corrosive, and pungent gas at room temperature.",
                "Solvent Condensation: For use as a solvent, gaseous anhydrous ammonia must be condensed into a liquid using a dry ice/acetone cold finger condenser (boiling point is -33 °C).",
                "Aqueous Solution Format: Alternatively, for basic nucleophilic attacks, it is often used as a concentrated aqueous solution (Ammonium Hydroxide, ~28-30% NH3 in water).",
                "Ventilation: Always handle in a fume hood."
            )
        ),
        ChemicalReagent(
            id = "hydrazine",
            name = "Hydrazine",
            formula = "NH2NH2",
            commonName = "Hydrazine Hydrate (N2H4·H2O)",
            activeSpecies = "Bidentate Nitrogen Nucleophile / Reductant [H2N-NH2]",
            primaryFunction = "Wolff-Kishner complete reduction of carbonyls to alkanes, and Gabriel synthesis deprotection",
            reactionMechanism = "Condenses with carbonyls to form hydrazones; subsequent base-catalyzed (KOH) loss of molecular nitrogen gas (N2) drives the irreversible deoxygenation to alkanes. Also cleaves phthalimides via intramolecular bis-nucleophilic cyclization.",
            compatibleTargetGroups = listOf("Ketones / Aldehydes (Wolff-Kishner to Alkanes)", "Alkyl Phthalimides (Gabriel Synthesis to Primary Amines)"),
            unreactiveGroups = listOf("Alkanes", "Isolated Halides (without heat)"),
            recommendedSolvents = listOf("Ethylene Glycol", "Diethylene Glycol", "Ethanol"),
            keyAdvantages = "Direct reduction of ketones/aldehydes to methylene groups under strongly basic conditions, complementary to acidic Clemmensen reduction.",
            safetyHazards = listOf(
                "EXTREMELY HAZARDOUS; pure anhydrous hydrazine is explosive and a potent human carcinogen",
                "Toxic by inhalation, skin contact, and ingestion",
                "Handled safely as aqueous Hydrazine Hydrate in a fume hood"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Wolff-Kishner reduction of ketones/aldehydes to alkanes.",
                "Cleavage of alkyl phthalimides to primary amines (Gabriel synthesis)."
            ),
            labConditions = listOf(
                "Extreme Hazards: EXTREMELY HAZARDOUS. Pure anhydrous hydrazine is highly toxic, a known human carcinogen, and dangerously explosive.",
                "Hydrate Formulation: To mitigate explosion risks, it is typically sold and handled as Hydrazine Hydrate (NH2NH2·H2O), which is slightly safer but still highly toxic.",
                "Wolff-Kishner Protocol: Wolff-Kishner reductions require high-boiling solvents (like ethylene glycol at ~200 °C) and vigorous reflux.",
                "PPE & Containment: Handle with strict PPE and fume hood containment."
            )
        ),
        ChemicalReagent(
            id = "ni2b",
            name = "Nickel boride",
            formula = "Ni2B",
            commonName = "P-2 Nickel Catalyst",
            activeSpecies = "Colloidal Nickel-Boron Surface Catalyst [Ni2B / H2]",
            primaryFunction = "Partial catalytic hydrogenation of alkynes stereoselectively to cis-alkenes",
            reactionMechanism = "Syn-addition of H2 adsorbed onto colloidal nickel boride surface across alkyne pi-bonds; modified active sites prevent subsequent hydrogenation of alkenes to alkanes.",
            compatibleTargetGroups = listOf("Internal Alkynes (to cis-Alkenes)", "Terminal Alkynes (to 1-Alkenes)"),
            unreactiveGroups = listOf("Isolated Alkenes", "Carbonyls", "Carboxylic Acids"),
            recommendedSolvents = listOf("Ethanol", "Methanol", "Water / EtOH"),
            keyAdvantages = "Easily prepared in situ alternative to Lindlar's catalyst; delivers cis-alkenes cleanly without toxic lead poisons.",
            safetyHazards = listOf(
                "Fine black catalyst may be pyrophoric when dry",
                "Nickel salts are toxic and known carcinogens",
                "Requires heavy metal waste disposal"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Partial reduction of alkynes to cis-alkenes."
            ),
            labConditions = listOf(
                "In Situ Preparation: A black solid catalyst typically generated in situ by adding Sodium Borohydride (NaBH4) to Nickel(II) salts like NiCl2 in an alcoholic solvent.",
                "Toxicity & Carcinogenicity: Nickel salts are toxic and known carcinogens; waste must be disposed of as heavy metal hazardous waste.",
                "Atmosphere: The reaction is run under a Hydrogen (H2) atmosphere."
            )
        ),
        ChemicalReagent(
            id = "o3",
            name = "Ozone",
            formula = "O3",
            commonName = "Ozone Gas",
            activeSpecies = "1,3-Dipolar Ozone [O=O+-O-]",
            primaryFunction = "Oxidative cleavage of carbon-carbon double and triple bonds to carbonyls or carboxylic acids",
            reactionMechanism = "1,3-Dipolar cycloaddition across pi-bond gives primary molozonide; spontaneous rearrangement forms cyclic 1,2,4-trioxolane (secondary ozonide); reductive quench (Zn/AcOH or DMS) yields aldehydes/ketones while oxidative quench (H2O2) yields carboxylic acids.",
            compatibleTargetGroups = listOf("Alkenes (to Aldehydes/Ketones/Carboxylic Acids)", "Alkynes (to Carboxylic Acids)"),
            unreactiveGroups = listOf("Alkanes", "Saturated Ethers", "Unactivated Halides"),
            recommendedSolvents = listOf("DCM", "Methanol", "Ethyl Acetate (at -78 °C)"),
            keyAdvantages = "Cleaves any alkene completely, converting double bonds into carbonyls; choice of workup dictates oxidation state (aldehyde vs carboxylic acid).",
            safetyHazards = listOf(
                "Toxic, unstable, pungent gas requiring on-site generation and low temperature (-78 °C)",
                "Secondary ozonides are shock-sensitive explosives; do not warm before quenching",
                "Must be quenched cold with DMS, Zn, or H2O2"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Oxidative cleavage of alkenes to aldehydes/ketones (reductive workup).",
                "Oxidative cleavage of alkenes to carboxylic acids/ketones (oxidative workup).",
                "Oxidative cleavage of alkynes to carboxylic acids."
            ),
            labConditions = listOf(
                "Continuous Generation: Ozone is a toxic, unstable gas. It must be generated continuously during the reaction using an ozone generator and bubbled into the reaction mixture at very low temperatures (typically -78 °C in a dry ice/acetone bath).",
                "Ozonide Explosion Hazard: WARNING: The intermediate ozonides are highly shock-sensitive and explosive.",
                "Low-Temperature Quench: The reaction MUST be completely quenched with the appropriate workup reagent at low temperatures before warming up or evaporating the solvent."
            )
        ),
        ChemicalReagent(
            id = "r2culi",
            name = "Organocuprates (Gilman Reagents)",
            formula = "R2CuLi",
            commonName = "Gilman Reagent",
            activeSpecies = "Soft Nucleophilic Carbanion [R2Cu- / Li+]",
            primaryFunction = "1,4-Conjugate addition to enones, alkyl halide cross-coupling, and acyl chloride to ketone conversion",
            reactionMechanism = "Soft nucleophilic character directs attack exclusively at the soft beta-carbon of alpha,beta-unsaturated enones via single-electron transfer and reductive elimination, avoiding 1,2-carbonyl addition. Also performs SN2 cross-couplings on primary/secondary halides.",
            compatibleTargetGroups = listOf("alpha,beta-Unsaturated Carbonyls (1,4-Conjugate Addition)", "Primary / Secondary Alkyl Halides (Cross-Coupling)", "Acyl Chlorides (to Ketones)", "Epoxides (Ring Opening)"),
            unreactiveGroups = listOf("Isolated Carbonyls (slow 1,2-addition)", "Alkanes"),
            recommendedSolvents = listOf("Anhydrous THF", "Anhydrous Diethyl Ether"),
            keyAdvantages = "Milder than Grignard or organolithiums; cleanly delivers 1,4-conjugate addition products without competing 1,2-attack and transforms acyl chlorides to ketones without tertiary alcohol over-addition.",
            safetyHazards = listOf(
                "Extremely air- and moisture-sensitive",
                "Prepared fresh in situ at low temperature (-78 °C)",
                "Decomposes thermally at room temperature"
            ),
            category = ReagentCategory.CC_Coupling,
            typicalReactions = listOf(
                "Conjugate addition (1,4-addition) to alpha,beta-unsaturated ketones and enones.",
                "Coupling reactions with alkyl, allyl, and benzyl halides (SN2).",
                "Conversion of acyl chlorides to ketones."
            ),
            labConditions = listOf(
                "Air & Moisture Sensitivity: Extremely air- and moisture-sensitive.",
                "In Situ Generation: Typically prepared in situ by adding 2 equivalents of an alkyllithium to copper(I) iodide (CuI) or copper(I) cyanide (CuCN) in dry THF at low temperatures (typically -78 °C).",
                "Inert Atmosphere: Must be handled strictly under an inert atmosphere of nitrogen or argon."
            )
        ),
        ChemicalReagent(
            id = "organolithium",
            name = "Organolithium Reagents",
            formula = "R-Li",
            commonName = "Alkyllithium (n-BuLi, MeLi, PhLi, t-BuLi)",
            activeSpecies = "Extremely Hard, Highly Polarized Carbanion [Rδ- - Liδ+]",
            primaryFunction = "Powerful carbon nucleophile for carbonyl addition and formidable strong base for quantitative deprotonation",
            reactionMechanism = "Direct nucleophilic attack of polarized carbanion into carbonyl, imine, or epoxide electrophilic centers; double addition to esters affords tertiary alcohols; reacts with CO2 to give carboxylates.",
            compatibleTargetGroups = listOf("Aldehydes / Ketones (to 2°/3° Alcohols)", "Esters / Acyl Halides (to 3° Alcohols)", "Epoxides (Ring Opening)", "CO2 (Carboxylation to Acids)", "Weakly Acidic C-H Bonds (Metalation)"),
            unreactiveGroups = listOf("Alkanes", "Tertiary Amines"),
            recommendedSolvents = listOf("Hexanes", "Pentane", "Anhydrous THF (at -78 °C)", "Anhydrous Diethyl Ether"),
            keyAdvantages = "Supreme carbanion reactivity; capable of metalating unreactive hydrocarbons and adding to hindered electrophiles.",
            safetyHazards = listOf(
                "DANGEROUSLY REACTIVE AND PYROPHORIC; solutions (especially t-BuLi) spontaneously ignite upon air contact",
                "Violently exothermically reactive with water or moisture evolving flammable hydrocarbon gas",
                "Must be handled using strict syringe/cannula Schlenk techniques under dry N2 or Argon"
            ),
            category = ReagentCategory.CC_Coupling,
            typicalReactions = listOf(
                "Addition to aldehydes and ketones to yield 2°/3° alcohols.",
                "Double addition to esters and acyl halides to form tertiary alcohols.",
                "Ring-opening of epoxides at the less hindered position.",
                "Carboxylation with CO2 to form carboxylic acids."
            ),
            labConditions = listOf(
                "Pyrophoric Hazard: DANGEROUSLY REACTIVE. Highly pyrophoric (some concentrations spontaneously ignite in air) and violently moisture-sensitive.",
                "Commercial Formats: Commercially available as solutions in hydrocarbon solvents (e.g., n-BuLi in hexanes).",
                "Inert Techniques: Must be handled using strict Schlenk line or glovebox techniques.",
                "Fire Danger: Accidental exposure to water or air can cause immediate fires."
            )
        ),
        ChemicalReagent(
            id = "oso4",
            name = "Osmium tetroxide",
            formula = "OsO4",
            commonName = "Osmium Tetroxide",
            activeSpecies = "High-Valent Electrophilic Osmium(VIII) [OsO4]",
            primaryFunction = "Concerted syn-dihydroxylation of alkenes to vicinal cis-1,2-diols",
            reactionMechanism = "Concerted [3+2] cycloaddition of OsO4 across alkene pi-bond generates a cyclic osmate ester intermediate with complete syn stereospecificity; hydrolysis or reduction by co-oxidant (NMO, Upjohn process) releases the cis-1,2-diol and regenerates Os(VIII).",
            compatibleTargetGroups = listOf("Alkenes (Stereospecific syn-Dihydroxylation)"),
            unreactiveGroups = listOf("Alkanes", "Saturated Alcohols", "Carboxylic Acids"),
            recommendedSolvents = listOf("Acetone / Water", "t-BuOH / Water", "Acetonitrile / Water"),
            keyAdvantages = "Near quantitative stereospecificity for syn-diols without competing over-oxidation or C-C cleavage under Upjohn conditions.",
            safetyHazards = listOf(
                "EXTREMELY TOXIC and volatile solid; vapor reacts with moisture on cornea causing permanent blindness",
                "Severe respiratory poison at tiny concentrations",
                "Handle exclusively in a certified fume hood wearing full PPE; use catalytically with NMO"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Syn-dihydroxylation of alkenes to cis-1,2-diols."
            ),
            labConditions = listOf(
                "Extreme Toxicity: EXTREMELY TOXIC and volatile solid. OsO4 can cause rapid blindness and severe respiratory damage at very low concentrations.",
                "Containment & PPE: Must be handled strictly in a certified fume hood with proper personal protective equipment.",
                "Catalytic Upjohn Protocol: Often used catalytically in conjunction with a co-oxidant like NMO (N-Methylmorpholine N-oxide) to minimize the amount of toxic OsO4 required."
            )
        ),
        ChemicalReagent(
            id = "pb_oac4",
            name = "Lead tetraacetate",
            formula = "Pb(OAc)4",
            commonName = "LTA / Lead(IV) Acetate",
            activeSpecies = "High-Valent Lead(IV) Oxidant [Pb(OAc)4]",
            primaryFunction = "Selective oxidative cleavage of vicinal 1,2-diols to aldehydes and ketones",
            reactionMechanism = "Ligand exchange with vicinal diol forms cyclic lead(IV) glycolate; concerted two-electron reduction to lead(II) diacetate breaks the central C-C sigma bond yielding two carbonyl molecules.",
            compatibleTargetGroups = listOf("1,2-Diols (Vicinal Diols)", "Alpha-Hydroxy Acids", "1,2-Amino Alcohols"),
            unreactiveGroups = listOf("Isolated Alcohols", "Alkanes"),
            recommendedSolvents = listOf("Glacial Acetic Acid", "Benzene", "DCM"),
            keyAdvantages = "High cleavage efficiency for 1,2-diols soluble in organic solvents where sodium periodate exhibits limited solubility.",
            safetyHazards = listOf(
                "Toxic cumulative heavy metal poison (lead-based)",
                "Moisture-sensitive; hydrolyzes to PbO2 and acetic acid",
                "Waste must be segregated for specialized heavy metal disposal"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Oxidative cleavage of vicinal diols to carbonyl compounds."
            ),
            labConditions = listOf(
                "Heavy Metal Toxicity: Toxic heavy metal compound (lead-based).",
                "Moisture Sensitivity: Moisture-sensitive; it is often supplied moistened with acetic acid to prevent decomposition.",
                "Waste Protocol: Must be handled with gloves in a fume hood, and lead-containing waste must be strictly segregated for hazardous heavy metal disposal."
            )
        ),
        ChemicalReagent(
            id = "pbr3",
            name = "Phosphorus tribromide",
            formula = "PBr3",
            commonName = "Phosphorus Tribromide",
            activeSpecies = "Electrophilic Phosphorus / Displaced Bromide [PBr2+ / Br-]",
            primaryFunction = "Conversion of 1° and 2° alcohols to alkyl bromides with inversion of stereochemistry, and carboxylic acids to acyl bromides",
            reactionMechanism = "Alcohol attacks phosphorus displacing bromide to form an excellent dibromophosphite leaving group [-OPBr2]; expelled bromide attacks the carbon in an SN2 step, completely inverting the stereocenter without carbocation rearrangement.",
            compatibleTargetGroups = listOf("Primary Alcohols", "Secondary Alcohols", "Carboxylic Acids (to Acyl Bromides)"),
            unreactiveGroups = listOf("Tertiary Alcohols (forms elimination/byproducts)", "Alkanes", "Ethers"),
            recommendedSolvents = listOf("Anhydrous Diethyl Ether", "DCM", "Neat at 0 °C"),
            keyAdvantages = "Replaces -OH with -Br cleanly via SN2 with stereochemical inversion, avoiding carbocation rearrangements typical of HBr.",
            safetyHazards = listOf(
                "Corrosive, pungent fuming liquid",
                "Reacts violently and exothermically with water releasing dangerous toxic HBr gas",
                "Perform additions slowly at 0 °C in a certified fume hood"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Conversion of 1° and 2° alcohols to alkyl bromides (with inversion).",
                "Conversion of carboxylic acids to acyl bromides."
            ),
            labConditions = listOf(
                "Water Reactivity: Corrosive, pungent, moisture-sensitive liquid. Reacts violently and exothermically with water to release dangerous HBr gas.",
                "Inert Atmosphere: Must be handled under an inert atmosphere in a fume hood with dry glassware.",
                "Exotherm Control: Addition to alcohols is typically performed at 0 °C to control the exotherm."
            )
        ),
        ChemicalReagent(
            id = "pcl3",
            name = "Phosphorus trichloride",
            formula = "PCl3",
            commonName = "Phosphorus Trichloride",
            activeSpecies = "Electrophilic Phosphorus / Displaced Chloride [PCl2+ / Cl-]",
            primaryFunction = "Conversion of alcohols to alkyl chlorides and carboxylic acids to acyl chlorides",
            reactionMechanism = "Nucleophilic attack of alcohol or carboxylic acid oxygen onto phosphorus displaces chloride; subsequent SN2 attack of chloride on carbon displaces dichlorophosphite with complete inversion of stereochemistry.",
            compatibleTargetGroups = listOf("Primary Alcohols", "Secondary Alcohols", "Carboxylic Acids (to Acyl Chlorides)"),
            unreactiveGroups = listOf("Tertiary Alcohols", "Alkanes", "Saturated Halides"),
            recommendedSolvents = listOf("DCM", "Chloroform", "Benzene / Toluene"),
            keyAdvantages = "Direct route to acyl chlorides and alkyl chlorides from readily available hydroxy compounds.",
            safetyHazards = listOf(
                "Corrosive, fuming liquid that reacts violently with water producing HCl gas and phosphorous acid",
                "Severe respiratory and eye hazard",
                "Store under dry inert atmosphere"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Conversion of 1° and 2° alcohols to alkyl chlorides.",
                "Conversion of carboxylic acids to acyl chlorides."
            ),
            labConditions = listOf(
                "Fuming Hazard: Corrosive and moisture-sensitive liquid. Reacts violently with water to produce hydrochloric acid (HCl) fumes and phosphorous acid.",
                "Moisture Reaction: Fumes heavily in moist air.",
                "Handling: Must be handled strictly inside a fume hood with dry equipment."
            )
        ),
        ChemicalReagent(
            id = "pcl5",
            name = "Phosphorus pentachloride",
            formula = "PCl5",
            commonName = "Phosphorus Pentachloride",
            activeSpecies = "Ionic Tetrachlorophosphonium / Hexachlorophosphate [[PCl4]+ [PCl6]- / Cl-]",
            primaryFunction = "Vigorous chlorinating agent for alcohols to alkyl chlorides, carboxylic acids to acyl chlorides, and carbonyls to gem-dichlorides",
            reactionMechanism = "High affinity for oxygen drives rapid displacement of oxygenated functional groups; converts carbonyls to gem-dichlorides and carboxylic acids to acyl chlorides with evolution of POCl3.",
            compatibleTargetGroups = listOf("Alcohols (to Alkyl Chlorides)", "Carboxylic Acids (to Acyl Chlorides)", "Aldehydes / Ketones (to gem-Dichlorides)"),
            unreactiveGroups = listOf("Alkanes", "Unreactive Halocarbons"),
            recommendedSolvents = listOf("Anhydrous DCM", "CCl4", "Phosphorus Oxychloride"),
            keyAdvantages = "More aggressive chlorinating agent than PCl3; capable of transforming stubborn aldehydes and ketones into geminal dichlorides.",
            safetyHazards = listOf(
                "Corrosive moisture-sensitive solid fuming vigorously in humid air",
                "Reacts violently with water releasing toxic HCl gas and phosphoric acid",
                "Causes severe skin, corneal, and respiratory burns"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Conversion of alcohols to alkyl chlorides.",
                "Conversion of carboxylic acids to acyl chlorides."
            ),
            labConditions = listOf(
                "Reactivity & Byproducts: Corrosive, moisture-sensitive crystalline solid. Reacts violently with water to release HCl gas and phosphoric acid.",
                "Chemical Burns: It can cause severe burns to the skin, eyes, and respiratory tract.",
                "Containment: Keep container tightly closed and handle exclusively in a fume hood."
            )
        ),
        ChemicalReagent(
            id = "p2o5",
            name = "Phosphorus pentoxide",
            formula = "P2O5 (P4O10)",
            commonName = "Phosphorus Pentoxide / Phosphoric Anhydride",
            activeSpecies = "Powerful Electrophilic Dehydrating Agent [P4O10]",
            primaryFunction = "Powerful dehydrating agent converting carboxylic acids to anhydrides and primary amides to nitriles",
            reactionMechanism = "Coordination of oxygen lone pairs from acids or amides to electrophilic phosphorus centers, followed by elimination of H2O equivalents to form strong, thermodynamically favored P-O-P phosphate bonds, expelling acid anhydrides or nitriles.",
            compatibleTargetGroups = listOf("Carboxylic Acids (to Acid Anhydrides)", "Primary Amides (to Nitriles)", "Aldoximes (to Nitriles)"),
            unreactiveGroups = listOf("Alkanes", "Aliphatic Ethers"),
            recommendedSolvents = listOf("Dichloromethane", "Chloroform", "Benzene / Toluene"),
            keyAdvantages = "Tremendous thermodynamic affinity for water drives complete dehydration of carboxylic acids and amides without acid-catalyzed rearrangement.",
            safetyHazards = listOf(
                "Extremely hygroscopic white powder",
                "Reacts violently and exothermically with water releasing corrosive phosphoric acids and intense heat",
                "Causes severe skin, corneal, and respiratory burns"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Conversion of carboxylic acids to acid anhydrides.",
                "Dehydration of primary amides to nitriles."
            ),
            labConditions = listOf(
                "Hygroscopicity & Water Exotherm: Extremely hygroscopic white powder. Reacts violently and exothermically with water to form phosphoric acids.",
                "Storage & Handling: Must be stored in a tightly sealed container and handled under dry, inert conditions in a fume hood to avoid severe skin and respiratory irritation.",
                "PPE: Wear heavy chemical-resistant gloves, lab coat, and eye protection; quench residues cautiously."
            )
        ),
        ChemicalReagent(
            id = "pd_c",
            name = "Palladium on carbon",
            formula = "Pd/C",
            commonName = "Palladium on Activated Carbon (5% or 10% Pd/C)",
            activeSpecies = "Zero-Valent Heterogeneous Palladium Surface [Pd(0) / H2]",
            primaryFunction = "Heterogeneous catalytic hydrogenation of alkenes, alkynes, nitro groups, and nitriles via syn-addition",
            reactionMechanism = "Dissociative adsorption of H2 onto metallic palladium crystallites; alkene coordinates to metal surface and undergoes consecutive, stereospecific syn-hydride transfers from the same face of the pi-bond.",
            compatibleTargetGroups = listOf("Alkenes (to Alkanes)", "Alkynes (to Alkanes)", "Nitro Groups (to Primary Amines)", "Nitriles (to Amines)", "Imines", "Benzyl Ethers (Hydrogenolysis)"),
            unreactiveGroups = listOf("Esters (under standard pressure)", "Carboxylic Acids", "Amides"),
            recommendedSolvents = listOf("Methanol", "Ethanol", "Ethyl Acetate", "THF"),
            keyAdvantages = "High activity at room temperature and 1 atm H2; easily removed by simple filtration through Celite during workup.",
            safetyHazards = listOf(
                "Pyrophoric when dry; can spontaneously ignite flammable organic solvent vapors in air",
                "Always handle as a wet paste (Degussa type) or add catalyst under inert N2 atmosphere before adding solvent",
                "Keep spent Celite filter cakes wet during disposal to prevent flash fires"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Hydrogenation of alkenes and alkynes to alkanes.",
                "Reduction of nitro groups and nitriles to primary amines.",
                "Hydrogenation of arenes to cycloalkanes (under high pressure and heat)."
            ),
            labConditions = listOf(
                "Pyrophoric Hazard: Dry Pd/C is pyrophoric and can easily ignite flammable vapors or solvents (like methanol or ethanol) in the presence of air.",
                "Inert Gas Slurry: It should be handled as a wet slurry or added to the reaction vessel under inert gas before introducing hydrogen gas.",
                "Filtration Safety: Filter through Celite carefully during workup to prevent fires; never allow the filter cake to suck completely dry in air."
            )
        ),
        ChemicalReagent(
            id = "pt_metal",
            name = "Platinum",
            formula = "Pt (Platinum catalyst)",
            commonName = "Platinum Black / Adams' Catalyst (PtO2)",
            activeSpecies = "Zero-Valent Platinum Metal Surface [Pt(0) / H2]",
            primaryFunction = "Robust noble metal catalyst for complete catalytic hydrogenation of multiple bonds, carbonyls, and aromatic rings",
            reactionMechanism = "Platinum delivers active surface hydrides across carbon-carbon and carbon-heteroatom multiple bonds via surface-mediated syn addition; under elevated pressure/temperature, hydrogenates even stubborn aromatic rings to cyclohexanes.",
            compatibleTargetGroups = listOf("Alkenes / Alkynes (to Alkanes)", "Aromatic Arenes (to Cyclohexanes)", "Ketones / Aldehydes (to Alcohols)", "Nitro Groups (to Amines)"),
            unreactiveGroups = listOf("Alkanes", "Saturated Ethers"),
            recommendedSolvents = listOf("Glacial Acetic Acid", "Ethanol", "Ethyl Acetate"),
            keyAdvantages = "High catalytic activity; Adams' catalyst (PtO2) reduces in situ to finely divided active platinum black that cleanly hydrogenates difficult substrates.",
            safetyHazards = listOf(
                "Flammable in presence of H2 and air",
                "Purge reaction vessels thoroughly with N2 or Argon before introducing H2 gas",
                "Recover precious metal waste for recycling"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Hydrogenation of alkenes and alkynes to alkanes.",
                "Hydrogenation of aromatic rings to cyclic alkanes (high pressure/heat)."
            ),
            labConditions = listOf(
                "Precious Metal Formats: Precious metal catalyst. Usually supplied as platinum black or platinum oxide (Adams' catalyst).",
                "Atmosphere Safety: Stable in air but must be handled with care under hydrogen atmospheres. Ensure proper inert purging of the reaction system before introducing H2 gas to avoid explosions.",
                "Workup: Filter carefully through Celite and recycle catalyst waste."
            )
        ),
        ChemicalReagent(
            id = "pcc",
            name = "Pyridinium chlorochromate (PCC)",
            formula = "C5H5NH[ClCrO3]",
            commonName = "PCC / Corey-Suggs Reagent",
            activeSpecies = "Electrophilic Chlorochromate Complex [Cr(VI)]",
            primaryFunction = "Chemoselective mild oxidation of primary alcohols to aldehydes (stopping before carboxylic acids) and secondary alcohols to ketones",
            reactionMechanism = "Alcohol reacts with chlorochromate forming a neutral chromate ester; because water is excluded in anhydrous organic solvent (DCM), the aldehyde cannot hydrate to a gem-diol, arresting oxidation cleanly at the aldehyde stage.",
            compatibleTargetGroups = listOf("Primary Alcohols (to Aldehydes)", "Secondary Alcohols (to Ketones)"),
            unreactiveGroups = listOf("Tertiary Alcohols", "Alkanes", "Isolated Alkenes"),
            recommendedSolvents = listOf("Anhydrous DCM", "Chloroform"),
            keyAdvantages = "Selectively arrests oxidation of primary alcohols at the aldehyde stage, unlike aqueous Jones reagent which over-oxidizes to carboxylic acids.",
            safetyHazards = listOf(
                "Contains hexavalent chromium (Cr(VI)), a known human carcinogen and environmental hazard",
                "Forms insoluble, sticky black chromium sludge that complicates purification",
                "Buffer with sodium acetate if acid-sensitive groups (e.g. acetals) are present"
            ),
            category = ReagentCategory.Oxidation,
            typicalReactions = listOf(
                "Oxidation of primary alcohols to aldehydes.",
                "Oxidation of secondary alcohols to ketones."
            ),
            labConditions = listOf(
                "Carcinogen Warning: Orange-yellow crystalline solid containing toxic hexavalent chromium (Cr(VI)).",
                "Anhydrous Solvents: Reactions are typically run in anhydrous dichloromethane (DCM).",
                "Chromium Sludge Filtration: Generates a dark, tarry chromium byproduct that can be filtered through a pad of Florisil, silica gel, or Celite.",
                "Waste Disposal: Handle in a fume hood with proper heavy-metal waste segregation."
            )
        ),
        ChemicalReagent(
            id = "pocl3",
            name = "Phosphorus oxychloride",
            formula = "POCl3",
            commonName = "Phosphorus Oxychloride / Phosphoryl Chloride",
            activeSpecies = "Electrophilic Phosphoryl Center [POCl2+ / Cl-]",
            primaryFunction = "Mild dehydration of secondary and tertiary alcohols to alkenes, and dehydration of amides to nitriles",
            reactionMechanism = "Alcohol hydroxyl displaces chloride on phosphorus forming a dichlorophosphate ester with exceptional leaving group ability; basic pyridine subsequently abstracts the beta-proton in an E2 elimination yielding alkene with Zaitsev selectivity.",
            compatibleTargetGroups = listOf("Secondary / Tertiary Alcohols (to Alkenes)", "Primary Amides (to Nitriles)"),
            unreactiveGroups = listOf("Alkanes", "Saturated Ethers"),
            recommendedSolvents = listOf("Pyridine (reagent and solvent)", "DCM", "Chloroform"),
            keyAdvantages = "Facilitates E2 alcohol elimination at 0 °C to room temperature, bypassing harsh strongly acidic carbocation rearrangements.",
            safetyHazards = listOf(
                "Corrosive, volatile liquid that fumes heavily in moist air",
                "Reacts violently and exothermically with water releasing toxic HCl and phosphoric acids",
                "Handle exclusively in a certified fume hood with dry glassware"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Elimination/dehydration of alcohols to form alkenes.",
                "Dehydration of primary amides to nitriles."
            ),
            labConditions = listOf(
                "Reactivity & Exotherm: Corrosive, volatile, and moisture-sensitive liquid. Reacts violently and exothermically with water to produce phosphoric and hydrochloric acids.",
                "Fuming Hazards: Fumes heavily in moist air. Must be handled strictly inside a certified fume hood with dry glassware.",
                "PPE: Wear full protective clothing and face shield; keep quenching containers on ice."
            )
        ),
        ChemicalReagent(
            id = "pph3",
            name = "Triphenylphosphine",
            formula = "PPh3",
            commonName = "Triphenylphosphine / TPP",
            activeSpecies = "Nucleophilic Phosphorus [:PPh3]",
            primaryFunction = "Preparation of phosphonium ylides for Wittig alkene synthesis, and mild reducing agent for ozonolysis workups",
            reactionMechanism = "Neutral phosphorus lone pair attacks primary/secondary alkyl halides via SN2 to generate phosphonium salts; subsequent deprotonation by strong base yields nucleophilic phosphonium ylides (Wittig reagents) that condense with aldehydes/ketones to stereoselectively deliver alkenes.",
            compatibleTargetGroups = listOf("Primary / Secondary Alkyl Halides (Wittig Precursors)", "Ozonides (Reductive Workup to Carbonyls)", "Azides (Staudinger Reduction)"),
            unreactiveGroups = listOf("Tertiary Halides", "Alkanes"),
            recommendedSolvents = listOf("Toluene", "THF", "DCM", "Acetonitrile"),
            keyAdvantages = "Bench-stable, non-pyrophoric crystalline solid; byproduct triphenylphosphine oxide (Ph3P=O) formation provides immense thermodynamic driving force.",
            safetyHazards = listOf(
                "Combustible crystalline solid with an unpleasant odor",
                "Harmful if swallowed and causes skin sensitization",
                "Ph3P=O byproduct can be challenging to separate; remove by precipitation in cold hexanes/ether"
            ),
            category = ReagentCategory.Substitution,
            typicalReactions = listOf(
                "Wittig reaction (conversion of aldehydes/ketones to alkenes).",
                "Reductive workup in ozonolysis (alternative to dimethyl sulfide)."
            ),
            labConditions = listOf(
                "Physical State & Odor: Stable white crystalline solid at room temperature, but has a strong, unpleasant characteristic odor.",
                "Oxidant Incompatibility: Combustible. Incompatible with strong oxidizing agents. Wash hands thoroughly after handling.",
                "Purification: Precipitation of insoluble Ph3PO byproduct in pentane/ether simplifies product isolation."
            )
        ),
        ChemicalReagent(
            id = "pyridine",
            name = "Pyridine",
            formula = "C5H5N (pyr)",
            commonName = "Pyridine",
            activeSpecies = "Mild Aromatic Amine Base / Nucleophilic Catalyst [:NC5H5]",
            primaryFunction = "Acid scavenger and nucleophilic catalyst for acylations, sulfonations (tosylation/mesylation), and eliminations",
            reactionMechanism = "Aromatic nitrogen acts as a mild base (pKa of pyridinium ~5.25) to neutralize stoichiometric HCl formed during nucleophilic displacements; forms reactive N-acylpyridinium intermediates that accelerate acylation.",
            compatibleTargetGroups = listOf("Sulfonyl Chlorides (TsCl, MsCl)", "Acyl Chlorides / Anhydrides", "Alcohol Eliminations with POCl3"),
            unreactiveGroups = listOf("Alkanes", "Saturated Ethers"),
            recommendedSolvents = listOf("Neat as solvent", "DCM", "THF"),
            keyAdvantages = "Freely miscible with organic solvents; scavenges corrosive mineral acid byproducts as easily filterable pyridinium chloride salts.",
            safetyHazards = listOf(
                "Flammable liquid with a notoriously foul, pungent, fish-like odor",
                "Toxic vapor causing respiratory, ocular, and nervous system irritation",
                "Handle strictly in an active fume hood"
            ),
            category = ReagentCategory.Base,
            typicalReactions = listOf(
                "Acid scavenger in sulfonate ester formation (with TsCl or MsCl).",
                "Solvent and base for various organic transformations."
            ),
            labConditions = listOf(
                "Odor & Flammability: Clear, highly flammable liquid with a notoriously foul, pungent, fish-like odor.",
                "Fume Hood Requirement: Causes severe irritation to the respiratory tract, skin, and eyes. Must always be handled inside a well-ventilated fume hood to avoid lingering unpleasant odors.",
                "Drying: Can be dried over KOH pellets or 4Å molecular sieves."
            )
        ),
        ChemicalReagent(
            id = "raney_ni",
            name = "Raney Nickel",
            formula = "Ra-Ni",
            commonName = "Raney Nickel / Sponge Nickel Catalyst",
            activeSpecies = "High-Surface-Area Spongy Nickel with Adsorbed Hydrogen [Ni(0) / H2(ads)]",
            primaryFunction = "Reductive desulfurization of thioacetals/thiols to alkanes and vigorous catalytic hydrogenation of multiple bonds",
            reactionMechanism = "Extremely high affinity for sulfur cleaves carbon-sulfur bonds homolytically at the metallic surface, replacing sulfur with adsorbed hydrogen atoms (Mozingo reduction); cleanly converts ketones/aldehydes to methylene groups via cyclic dithioacetals.",
            compatibleTargetGroups = listOf("Thioacetals / Thioketals (to Alkanes)", "Thiols and Thioethers (Desulfurization)", "Alkenes / Alkynes / Carbonyls (Hydrogenation)"),
            unreactiveGroups = listOf("Alkanes", "Saturated Aliphatic Ethers"),
            recommendedSolvents = listOf("Ethanol", "Methanol", "Water / EtOH slurries"),
            keyAdvantages = "Uniquely removes sulfur atoms completely under neutral conditions, providing a neutral alternative to Clemmensen or Wolff-Kishner reductions.",
            safetyHazards = listOf(
                "EXTREMELY PYROPHORIC WHEN DRY; catches fire spontaneously upon air contact",
                "Must be stored and measured strictly as a wet slurry under water or alcohol",
                "Never allow used filter cakes to suck dry on vacuum filters"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Reduction of thioacetals/thioketals to alkanes (removing carbonyl oxygen completely).",
                "Hydrogenation of alkenes and multiple bonds."
            ),
            labConditions = listOf(
                "Extreme Pyrophoricity: EXTREMELY PYROPHORIC WHEN DRY. Dry Raney Nickel will instantly catch fire in contact with air.",
                "Slurry Handling: It is exclusively handled, stored, and measured as a wet slurry (typically in water or ethanol).",
                "Safe Disposal: Used catalyst must never be allowed to dry out and requires careful quenching (dilute HCl or acidic bleach) to prevent fires."
            )
        ),
        ChemicalReagent(
            id = "peroxides",
            name = "Peroxides (General)",
            formula = "RO-OR (e.g., Benzoyl peroxide, AIBN)",
            commonName = "Organic Peroxides / Radical Initiators",
            activeSpecies = "Alkoxy / Aroyloxy Free Radicals [RO·]",
            primaryFunction = "Homolytic radical initiation for anti-Markovnikov hydrobromination and radical alkene polymerizations",
            reactionMechanism = "Weak O-O peroxide bond (bond dissociation energy ~150 kJ/mol) cleaves homolytically upon mild heating or UV irradiation to generate alkoxy radicals; abstract hydrogen from HBr generating bromine radical (Br·), which adds to the less hindered carbon of an alkene to yield the more stable radical intermediate.",
            compatibleTargetGroups = listOf("Alkenes + HBr (Anti-Markovnikov Addition)", "Radical Polymerization Monomers", "Allylic / Benzylic Substrates"),
            unreactiveGroups = listOf("Alkanes", "Saturated Ethers"),
            recommendedSolvents = listOf("Benzene", "CCl4", "DCM", "Heptane"),
            keyAdvantages = "Inverts normal regioselectivity of alkene hydrobromination from Markovnikov to anti-Markovnikov.",
            safetyHazards = listOf(
                "Shock-, friction-, and heat-sensitive explosives",
                "Accelerates combustion; violent exotherms upon transition-metal contamination",
                "Store refrigerated in dark spark-proof refrigerators"
            ),
            category = ReagentCategory.Radical_Initiator,
            typicalReactions = listOf(
                "Free-radical addition of HBr to alkenes (anti-Markovnikov product)."
            ),
            labConditions = listOf(
                "Explosion Risk: Potentially explosive and shock-sensitive compounds. Many organic peroxides can decompose exothermically and violently when heated, exposed to friction, or contaminated with transition metals.",
                "Storage & Temperature: Store in a cool, dark place (often refrigerated) and handle with extreme care in small quantities.",
                "Tools: Never use metal spatulas that may catalyze decomposition; use plastic or Teflon."
            )
        ),
        ChemicalReagent(
            id = "so3",
            name = "Sulfur trioxide",
            formula = "SO3",
            commonName = "Sulfur Trioxide / Sulfuric Anhydride (Oleum)",
            activeSpecies = "Extremely Electrophilic Neutral Sulfur [SO3]",
            primaryFunction = "Electrophilic aromatic sulfonation of arenes to aryl sulfonic acids and reversible protecting/blocking group",
            reactionMechanism = "Strongly electrophilic sulfur center attacks aromatic pi-electron cloud forming an arenium (Wheland) intermediate; loss of proton restores aromaticity, yielding aryl sulfonic acid. Reversible by heating with dilute aqueous acid.",
            compatibleTargetGroups = listOf("Aromatic Arenes (Benzene, Toluene, Aniline derivatives)"),
            unreactiveGroups = listOf("Strongly Deactivated Nitroarenes", "Alkanes"),
            recommendedSolvents = listOf("Concentrated H2SO4 (Fuming Oleum)", "Dichloromethane", "Sulfur Dioxide (liquid)"),
            keyAdvantages = "Facile, reversible electrophilic aromatic substitution; the sulfonic acid group acts as a temporary regiochemical directing/blocking group easily removed via desulfonation.",
            safetyHazards = listOf(
                "Extremely corrosive and moisture-sensitive",
                "Reacts explosively with water releasing vast heat and dense acid clouds",
                "Causes devastating thermal and chemical burns"
            ),
            category = ReagentCategory.Substitution,
            typicalReactions = listOf(
                "Sulfonation of arenes to aryl sulfonic acids."
            ),
            labConditions = listOf(
                "Violent Moisture Exotherm: Extremely corrosive and moisture-sensitive. Reacts violently with water to form sulfuric acid with a massive release of heat.",
                "Vapors & Burns: Fumes heavily in moist air and causes severe burns. Must be handled strictly inside a certified fume hood with dry glassware.",
                "PPE: Wear heavy-duty neoprene gloves, face shield, and chemical apron."
            )
        ),
        ChemicalReagent(
            id = "sobr2",
            name = "Thionyl bromide",
            formula = "SOBr2",
            commonName = "Thionyl Bromide",
            activeSpecies = "Electrophilic Thionyl / Displaced Bromide [SOBr+ / Br-]",
            primaryFunction = "Conversion of primary/secondary alcohols to alkyl bromides with inversion, and carboxylic acids to acyl bromides",
            reactionMechanism = "Alcohol reacts with SOBr2 to form an alkyl bromosulfite ester; in presence of base or via backside attack, bromide displaces SO2 and leaves alkyl bromide with inversion of stereochemistry.",
            compatibleTargetGroups = listOf("Primary Alcohols", "Secondary Alcohols", "Carboxylic Acids (to Acyl Bromides)"),
            unreactiveGroups = listOf("Tertiary Alcohols", "Alkanes"),
            recommendedSolvents = listOf("DCM", "Chloroform", "Pyridine"),
            keyAdvantages = "Generates gaseous SO2 byproduct which drives the reaction to completion; avoids carbocation rearrangements.",
            safetyHazards = listOf(
                "Corrosive, moisture-sensitive fuming liquid",
                "Reacts violently with water releasing toxic SO2 and HBr gases",
                "Handle exclusively in a fume hood with dry apparatus"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Conversion of 1° and 2° alcohols to alkyl bromides.",
                "Conversion of carboxylic acids to acyl bromides."
            ),
            labConditions = listOf(
                "Water Reactivity: Corrosive, moisture-sensitive liquid. Reacts violently with water to release sulfur dioxide and hydrogen bromide gases.",
                "Acid Gases: Fumes in air and causes severe chemical burns. Handle exclusively in a fume hood using dry equipment.",
                "Workup: Excess can be cautiously decomposed with ice and sodium bicarbonate."
            )
        ),
        ChemicalReagent(
            id = "socl2",
            name = "Thionyl chloride",
            formula = "SOCl2",
            commonName = "Thionyl Chloride",
            activeSpecies = "Electrophilic Thionyl / Displaced Chloride [SOCl+ / Cl-]",
            primaryFunction = "Premier reagent for converting alcohols to alkyl chlorides (with inversion) and carboxylic acids to acyl chlorides",
            reactionMechanism = "Nucleophilic oxygen attacks sulfur displacing chloride to form an alkyl chlorosulfite; backside SN2 displacement by chloride (with pyridine) inverts configuration, liberating SO2 and HCl gases that drive the reaction to completion.",
            compatibleTargetGroups = listOf("Primary Alcohols", "Secondary Alcohols", "Carboxylic Acids (to Acyl Chlorides)"),
            unreactiveGroups = listOf("Tertiary Alcohols", "Alkanes", "Saturated Ethers"),
            recommendedSolvents = listOf("Neat with cat. DMF", "DCM", "Chloroform", "Toluene"),
            keyAdvantages = "Both byproducts (SO2 and HCl) are volatile gases, making reaction workup and product purification exceptionally simple and high-yielding.",
            safetyHazards = listOf(
                "Corrosive, pungent liquid fuming aggressively in moist air",
                "Reacts violently with water generating toxic HCl and SO2 gas plumes",
                "Always operate inside a well-ventilated fume hood equipped with basic scrubber traps"
            ),
            category = ReagentCategory.Halogenation,
            typicalReactions = listOf(
                "Conversion of 1° and 2° alcohols to alkyl chlorides.",
                "Conversion of carboxylic acids to acyl chlorides (acid chlorides)."
            ),
            labConditions = listOf(
                "Corrosivity & Fumes: Corrosive, pungent liquid that fumes strongly in moist air. Reacts violently with water to generate HCl and SO2 gases.",
                "PPE & Ventilation: Always use in a well-ventilated fume hood with proper PPE.",
                "Removal: Excess SOCl2 can often be conveniently removed by rotary evaporation under vacuum into a basic trap."
            )
        ),
        ChemicalReagent(
            id = "sn_metal",
            name = "Tin",
            formula = "Sn",
            commonName = "Tin Metal / Tin Granules",
            activeSpecies = "Zero-Valent Reductive Metal Surface [Sn(0) -> Sn(2+) / Sn(4+)]",
            primaryFunction = "Reduction of aromatic nitro groups to primary amines in strong acid",
            reactionMechanism = "Single-electron transfers from metallic tin to nitro group in aqueous hydrochloric acid reduce nitroarene to nitroso, hydroxylamine, and ultimately primary anilinium salt.",
            compatibleTargetGroups = listOf("Nitroarenes (to Primary Amines)"),
            unreactiveGroups = listOf("Alkanes", "Aromatic Rings", "Amides"),
            recommendedSolvents = listOf("Concentrated Aqueous HCl", "Ethanol / Aqueous HCl"),
            keyAdvantages = "Classic, robust reducing metal for cleanly preparing Anilines from Nitrobenzenes; tolerates ester and ether functional groups.",
            safetyHazards = listOf(
                "Exothermic reaction evolving flammable hydrogen gas (H2)",
                "Acidic tin salt waste requires neutralization and heavy metal segregation",
                "Handle in a well-ventilated fume hood"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Reduction of nitroarenes to primary amines."
            ),
            labConditions = listOf(
                "Form & Reaction Exotherm: Typically used as tin powder or granular metal. The reduction reaction with strong hydrochloric acid is exothermic and evolves flammable hydrogen gas.",
                "Workup Protocol: Workup often involves neutralization with base (e.g., NaOH) and filtration of gelatinous tin hydroxide salts before organic extraction.",
                "Ventilation: Handle in a well-ventilated fume hood."
            )
        ),
        ChemicalReagent(
            id = "tbaf",
            name = "Tetrabutylammonium fluoride (TBAF)",
            formula = "(C4H9)4NF",
            commonName = "TBAF",
            activeSpecies = "Soluble Fluoride Anion [F- / (n-Bu)4N+]",
            primaryFunction = "Selective, mild cleavage of silyl ether protecting groups (TMS, TBS, TIPS, TBDPS)",
            reactionMechanism = "Immense thermodynamic driving force of forming extraordinarily strong Si-F bonds (~565 kJ/mol) promotes rapid nucleophilic attack of fluoride on silicon, expelling alkoxide which protonates to regenerate alcohol.",
            compatibleTargetGroups = listOf("Silyl Ethers (TMS, TBS, TIPS, TBDPS)", "Silyl Esters", "Silyl Alkynes"),
            unreactiveGroups = listOf("Alkyl Ethers", "Esters", "Alkanes"),
            recommendedSolvents = listOf("THF (1.0 M solution)", "DCM", "Acetonitrile"),
            keyAdvantages = "Neutral, high-yield desilylation conditions compatible with acid-labile and base-labile functional groups.",
            safetyHazards = listOf(
                "Extremely hygroscopic solid/solution; commercial THF solution contains ~5% water",
                "Fluoride can act as a basic catalyst prompting undesired E2 eliminations on base-sensitive substrates",
                "Store sealed under inert atmosphere in dry refrigerator"
            ),
            category = ReagentCategory.Protection,
            typicalReactions = listOf(
                "Deprotection of silyl ethers (e.g., TMS, TBS, TIPS ethers) to regenerate alcohols."
            ),
            labConditions = listOf(
                "Commercial Format & Hydration: Commercially available as a solution in THF (often containing small amounts of water, which actually aids deprotection).",
                "Hygroscopicity: Highly hygroscopic. Store in a cool, dry place under inert atmosphere.",
                "Basicity Caution: The fluoride ion can be basic, so watch for undesired side eliminations in sensitive substrates (buffer with acetic acid if needed)."
            )
        ),
        ChemicalReagent(
            id = "tmscl",
            name = "Trimethylsilyl chloride (TMSCl)",
            formula = "(CH3)3SiCl",
            commonName = "Chlorotrimethylsilane / TMSCl",
            activeSpecies = "Electrophilic Silyl Center [(CH3)3Si+ / Cl-]",
            primaryFunction = "Protection of alcohols as trimethylsilyl (TMS) ethers and activation of carbonyls/enolates",
            reactionMechanism = "Alcohol attacks electrophilic silicon displacing chloride to yield TMS ether; auxiliary base (Et3N or imidazole) absorbs HCl byproduct. TMS group readily cleaved by fluoride (TBAF) or mild dilute acid.",
            compatibleTargetGroups = listOf("Primary / Secondary / Tertiary Alcohols", "Carboxylic Acids", "Enolates (to Silyl Enol Ethers)"),
            unreactiveGroups = listOf("Alkanes", "Ethers", "Halides"),
            recommendedSolvents = listOf("Anhydrous DCM", "Anhydrous THF", "DMF"),
            keyAdvantages = "Fast, high-yielding silylation creating volatile, low-boiling derivatives; ideal for temporary alcohol masking and GC-MS derivatization.",
            safetyHazards = listOf(
                "Highly volatile, flammable, and corrosive liquid",
                "Reacts violently with water releasing choking white clouds of toxic HCl gas",
                "Dispense using dry syringes under N2 or Argon in a fume hood"
            ),
            category = ReagentCategory.Protection,
            typicalReactions = listOf(
                "Protection of alcohols as TMS ethers."
            ),
            labConditions = listOf(
                "Water Reactivity & Fumes: Corrosive, volatile liquid that reacts violently with water, releasing dense white clouds of hydrochloric acid (HCl) fumes.",
                "Inert Atmosphere: Must be handled strictly under dry, inert conditions (N2 or Argon) using dry glassware in a certified fume hood.",
                "Base Scavenger: Typically used with an amine base (Et3N, pyridine, or imidazole) to neutralize HCl."
            )
        ),
        ChemicalReagent(
            id = "tscl",
            name = "p-Toluenesulfonyl chloride (Tosyl chloride)",
            formula = "C7H7ClO2S (TsCl)",
            commonName = "Tosyl Chloride / TsCl",
            activeSpecies = "Electrophilic Tosyl Group [p-CH3-C6H4-SO2+ / Cl-]",
            primaryFunction = "Converts poor hydroxyl leaving groups into exceptional tosylate (OTs) leaving groups with complete retention of carbon configuration",
            reactionMechanism = "Alcohol attacks sulfur displacing chloride; pyridine neutralizes HCl. The C-O bond of the alcohol is never cleaved, preserving stereochemical configuration at carbon.",
            compatibleTargetGroups = listOf("Primary Alcohols", "Secondary Alcohols"),
            unreactiveGroups = listOf("Tertiary Alcohols (slow/steric)", "Alkanes", "Ethers"),
            recommendedSolvents = listOf("Pyridine (reagent and solvent)", "Anhydrous DCM", "Chloroform"),
            keyAdvantages = "Forms stable, crystalline, bench-stable alkyl tosylates that undergo rapid SN2 displacements and E2 eliminations.",
            safetyHazards = listOf(
                "Moisture-sensitive white crystalline solid",
                "Reacts with water to form toxic HCl and p-toluenesulfonic acid",
                "Handle in a fume hood wearing protective gloves"
            ),
            category = ReagentCategory.Activation,
            typicalReactions = listOf(
                "Conversion of alcohols to alkyl tosylates (in the presence of a base like pyridine)."
            ),
            labConditions = listOf(
                "Moisture Sensitivity: Moisture-sensitive white crystalline solid. Reacts with water to form toxic HCl and tosic acid.",
                "Storage & Handling: Must be stored in a cool, dry place and handled in a fume hood.",
                "Base Scavenging: Pyridine or triethylamine is typically added to scavenge the generated HCl."
            )
        ),
        ChemicalReagent(
            id = "tsoh",
            name = "p-Toluenesulfonic acid (Tosic acid)",
            formula = "C7H8O3S (TsOH)",
            commonName = "Tosic Acid / TsOH / PTSA Monohydrate",
            activeSpecies = "Proton Donor / Non-Nucleophilic Sulfonate Counterion [H+ / TsO-]",
            primaryFunction = "Strong organic acid catalyst (pKa ~ -2.8) for Fischer esterifications, acetal protections, and alcohol dehydrations",
            reactionMechanism = "Efficiently protonates carbonyls and alcohols to activate them toward nucleophilic addition or elimination; non-nucleophilic tosylate counterion prevents competing substitution side-reactions.",
            compatibleTargetGroups = listOf("Carbonyls + Alcohols (Acetal Formation)", "Carboxylic Acids + Alcohols (Fischer Esterification)", "Alcohols (Dehydration to Alkenes)"),
            unreactiveGroups = listOf("Alkanes"),
            recommendedSolvents = listOf("Toluene (with Dean-Stark trap)", "Benzene", "DCM", "THF"),
            keyAdvantages = "Solid, easily weighed crystalline strong acid soluble in organic solvents; ideal for driving water-removal equilibria via azeotropic distillation.",
            safetyHazards = listOf(
                "Corrosive crystalline solid causing chemical skin burns and serious eye damage",
                "Slightly hygroscopic monohydrate; dry by toluene azeotrope if strictly anhydrous conditions needed",
                "Wear standard chemical PPE"
            ),
            category = ReagentCategory.Miscellaneous,
            typicalReactions = listOf(
                "Acid-catalyzed dehydration of alcohols to alkenes (with heat).",
                "Acid catalyst for Fischer esterifications and acetal formation."
            ),
            labConditions = listOf(
                "Physical State: White crystalline solid, slightly hygroscopic.",
                "Corrosivity & PPE: Corrosive and causes skin/eye burns; use standard PPE.",
                "Ease of Use: Much easier to weigh and handle than concentrated sulfuric acid, but still requires proper storage in tightly closed containers."
            )
        ),
        ChemicalReagent(
            id = "zn_metal",
            name = "Zinc (Metal)",
            formula = "Zn",
            commonName = "Zinc Dust / Granular Zinc",
            activeSpecies = "Zero-Valent Zinc Reductant [Zn(0) -> Zn(2+) + 2e-]",
            primaryFunction = "Mild reducing agent for reductive workup of ozonides to aldehydes/ketones, and reduction of nitro groups to amines",
            reactionMechanism = "Two-electron transfer reduces secondary ozonides in acetic acid or water to two carbonyl molecules and insoluble zinc oxide/acetate; also reduces nitroarenes in hydrochloric acid to primary anilines.",
            compatibleTargetGroups = listOf("Ozonides (to Aldehydes and Ketones)", "Nitroarenes (to Amines with HCl)", "Alpha-Halo Ketones (Dehalogenation)"),
            unreactiveGroups = listOf("Alkanes", "Ethers"),
            recommendedSolvents = listOf("Glacial Acetic Acid / Water", "Aqueous HCl", "Ethanol"),
            keyAdvantages = "Reduces ozonides cleanly to aldehydes without over-oxidation to carboxylic acids; inexpensive and non-hazardous compared to heavy metals.",
            safetyHazards = listOf(
                "Fine zinc dust is flammable and can form explosive airborne dust clouds",
                "Reacts with acids releasing flammable hydrogen gas",
                "Store in tightly closed container away from ignition sources"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Reductive workup of ozonolysis (converting ozonides to aldehydes/ketones).",
                "Reduction of nitroaromatics to primary amines (with HCl)."
            ),
            labConditions = listOf(
                "Form & Flammability: Typically used as zinc dust, foil, or granules. Zinc dust is flammable and fine powder can form explosive dust clouds in air.",
                "Hydrogen Generation: Reacts with acids to release flammable hydrogen gas.",
                "Handling: Handle with proper ventilation and standard PPE."
            )
        ),
        ChemicalReagent(
            id = "zn_cu",
            name = "Zinc-copper couple",
            formula = "Zn(Cu)",
            commonName = "Simmons-Smith Zinc-Copper Couple",
            activeSpecies = "Iodomethylzinc Iodide Carbenoid [ICH2ZnI]",
            primaryFunction = "Simmons-Smith stereospecific syn-cyclopropanation of alkenes",
            reactionMechanism = "Activated zinc inserts into carbon-iodine bond of diiodomethane forming iodomethylzinc iodide carbenoid (ICH2ZnI); concerted, butterfly-type addition to alkene transfers methylene (:CH2) across the double bond with 100% retention of alkene stereochemistry.",
            compatibleTargetGroups = listOf("Alkenes (Stereospecific Cyclopropanation to Cyclopropanes)", "Allylic Alcohols (Hydroxyl-Directed Cyclopropanation)"),
            unreactiveGroups = listOf("Alkanes", "Aromatic Rings"),
            recommendedSolvents = listOf("Anhydrous Diethyl Ether", "DCM", "THF"),
            keyAdvantages = "Direct route to cyclopropanes; completely stereospecific syn-addition without generating free carbenes, directed by allylic hydroxyl groups.",
            safetyHazards = listOf(
                "Moisture-sensitive activated alloy",
                "Diiodomethane is toxic and light-sensitive",
                "Prepare and handle under dry inert atmosphere"
            ),
            category = ReagentCategory.CC_Coupling,
            typicalReactions = listOf(
                "Simmons-Smith cyclopropanation of alkenes."
            ),
            labConditions = listOf(
                "Preparation & Activation: Prepared fresh or handled as a heterogeneous solid mixture. Often activated using dilute acid or iodine before use.",
                "Solvents & Atmosphere: Moisture-sensitive; reactions are typically run in dry ethereal or chlorinated solvents (like ether or DCM) under inert atmosphere."
            )
        ),
        ChemicalReagent(
            id = "zn_hg",
            name = "Zinc amalgam",
            formula = "Zn(Hg)",
            commonName = "Zinc Amalgam / Clemmensen Reductant",
            activeSpecies = "Mercury-Amalgamated Zinc Surface [Zn(0) in Hg]",
            primaryFunction = "Clemmensen reduction of aldehydes and ketones completely to alkanes under strongly acidic conditions",
            reactionMechanism = "Single-electron transfers from amalgamated zinc surface to protonated carbonyl in concentrated hydrochloric acid form zinc-carbenoid or radical intermediates that undergo consecutive protonations to deoxygenate carbonyl to methylene group (-CH2-).",
            compatibleTargetGroups = listOf("Aryl Ketones / Aldehydes (to Alkanes / Alkylbenzenes)", "Aliphatic Ketones / Aldehydes (to Alkanes)"),
            unreactiveGroups = listOf("Esters", "Carboxylic Acids", "Alkanes"),
            recommendedSolvents = listOf("Concentrated Aqueous HCl / Toluene (biphasic)", "Ethanol / Aqueous HCl"),
            keyAdvantages = "Powerful deoxygenation under strongly acidic conditions; perfectly complementary to base-promoted Wolff-Kishner reduction for base-sensitive substrates.",
            safetyHazards = listOf(
                "HIGHLY TOXIC due to presence of elemental and ionic mercury",
                "Heated concentrated hydrochloric acid releases corrosive HCl fumes",
                "Strict hazardous heavy-metal segregation and disposal required for all mercury residues"
            ),
            category = ReagentCategory.Reduction,
            typicalReactions = listOf(
                "Clemmensen reduction of ketones/aldehydes to alkanes."
            ),
            labConditions = listOf(
                "Mercury Toxicity: HIGHLY TOXIC due to the presence of elemental mercury (Hg) amalgamated with zinc.",
                "Acid & Heat: Clemmensen reductions are performed using concentrated aqueous HCl with heating.",
                "Hazardous Waste Protocol: Mercury-containing waste must be strictly separated and disposed of according to heavy metal protocols. Handle in a fume hood."
            )
        )
    )

    val transformations = listOf(
        SyntheticTransformation(
            id = "t1",
            title = "Ketone to Secondary Alcohol",
            description = "Reduction of a ketone to form a secondary alcohol.",
            sourceFunctionalGroup = "Ketone",
            targetFunctionalGroup = "Secondary Alcohol",
            recommendedReagents = listOf(
                TransformationReagentChoice("nabh4", "MeOH or EtOH, 0 °C to RT", "Chemoselective over esters.", true),
                TransformationReagentChoice("lialh4", "THF or Ether, 0 °C", "Will also reduce esters/amides if present.", false)
            )
        ),
        SyntheticTransformation(
            id = "t2",
            title = "Ester to Aldehyde",
            description = "Partial reduction of an ester to an aldehyde.",
            sourceFunctionalGroup = "Ester",
            targetFunctionalGroup = "Aldehyde",
            recommendedReagents = listOf(
                TransformationReagentChoice("dibal-h", "Toluene or DCM, -78 °C", "Must be kept strictly at low temperatures to avoid over-reduction to primary alcohol.", true)
            )
        ),
        SyntheticTransformation(
            id = "t3",
            title = "Primary Alcohol to Aldehyde",
            description = "Controlled oxidation of a primary alcohol stopping at the aldehyde stage.",
            sourceFunctionalGroup = "Primary Alcohol",
            targetFunctionalGroup = "Aldehyde",
            recommendedReagents = listOf(
                TransformationReagentChoice("dmp", "DCM, RT", "Very mild, neutral conditions, high yield.", true),
                TransformationReagentChoice("swern", "DCM, DMSO, (COCl)2, Et3N, -78 °C", "Scalable, avoid heavy metals. Very reliable.", true),
                TransformationReagentChoice("pcc", "DCM, RT", "Good alternative but contains toxic chromium.", false)
            )
        ),
        SyntheticTransformation(
            id = "t4",
            title = "Primary Alcohol to Carboxylic Acid",
            description = "Complete oxidation of a primary alcohol.",
            sourceFunctionalGroup = "Primary Alcohol",
            targetFunctionalGroup = "Carboxylic Acid",
            recommendedReagents = listOf(
                TransformationReagentChoice("jones", "Acetone, H2CrO4, 0 °C to RT", "Robust and fast, but uses toxic chromium.", true)
            )
        ),
        SyntheticTransformation(
            id = "t5",
            title = "Reductive Amination",
            description = "Conversion of a ketone or aldehyde directly to an amine in the presence of an amine via an imine/iminium intermediate.",
            sourceFunctionalGroup = "Ketone/Aldehyde + Amine",
            targetFunctionalGroup = "Amine",
            recommendedReagents = listOf(
                TransformationReagentChoice("stab", "DCE, RT", "First choice. Reacts selectively with the imine over the ketone/aldehyde.", true),
                TransformationReagentChoice("nabh3cn", "MeOH, mild acid (pH ~5)", "Classic conditions, effective but produces toxic cyanide waste.", false)
            )
        ),
        SyntheticTransformation(
            id = "t6",
            title = "Alkene Epoxidation",
            description = "Conversion of an alkene to an epoxide.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "Epoxide",
            recommendedReagents = listOf(
                TransformationReagentChoice("mcpba", "DCM, 0 °C to RT", "Stereospecific (syn addition).", true)
            )
        ),
        SyntheticTransformation(
            id = "t7",
            title = "Aldehyde to Alkene (Olefin)",
            description = "Coupling to form a C=C double bond.",
            sourceFunctionalGroup = "Aldehyde/Ketone",
            targetFunctionalGroup = "Alkene",
            recommendedReagents = listOf(
                TransformationReagentChoice("wittig", "THF, Base (e.g. n-BuLi or KOtBu)", "Generates phosphine oxide byproduct. Good control of E/Z geometry based on ylide stabilization.", true)
            )
        ),
        SyntheticTransformation(
            id = "t8",
            title = "Alcohol to Acetate Ester (Protection)",
            description = "Acetylation of an alcohol to protect it as an acetate ester.",
            sourceFunctionalGroup = "Alcohol",
            targetFunctionalGroup = "Acetate Ester",
            recommendedReagents = listOf(
                TransformationReagentChoice("ac2o", "DCM, Pyridine or TEA, catalytic DMAP, 0 °C to RT", "Mild, selective, excellent yields for primary and secondary alcohols.", true)
            )
        ),
        SyntheticTransformation(
            id = "t9",
            title = "Arene to Acetophenone (Friedel-Crafts)",
            description = "Electrophilic aromatic acylation to synthesize methyl aryl ketones.",
            sourceFunctionalGroup = "Aromatic Ring",
            targetFunctionalGroup = "Aryl Ketone",
            recommendedReagents = listOf(
                TransformationReagentChoice("ac2o", "DCM, AlCl3 (1.2 eq), 0 °C to RT", "Requires stoichiometric Lewis acid. Avoids over-alkylation.", true)
            )
        ),
        SyntheticTransformation(
            id = "t10",
            title = "Aldehyde to Carboxylic Acid (Tollens Test)",
            description = "Mild, selective oxidation of aldehydes to carboxylic acids forming an elemental silver mirror.",
            sourceFunctionalGroup = "Aldehyde",
            targetFunctionalGroup = "Carboxylic Acid",
            recommendedReagents = listOf(
                TransformationReagentChoice("agno3", "Aqueous NH4OH / NaOH, RT to gentle warming (50–60 °C)", "Selective for aldehydes over ketones and alcohols; provides qualitative mirror diagnostic.", true),
                TransformationReagentChoice("ag2o", "THF/Water or NaOH (aq), RT", "Very mild, neutral-to-basic conditions suitable for base/acid-sensitive aldehydes.", false)
            )
        ),
        SyntheticTransformation(
            id = "t11",
            title = "Alkyl Halide to Alcohol / Ether (SN1)",
            description = "Silver ion-promoted solvolytic nucleophilic substitution of secondary and tertiary alkyl halides.",
            sourceFunctionalGroup = "Alkyl Halide",
            targetFunctionalGroup = "Alcohol or Ether",
            recommendedReagents = listOf(
                TransformationReagentChoice("agno3", "Water (to alcohol) or MeOH (to methyl ether), RT to 50 °C", "AgX precipitation drives SN1 carbocation generation.", true)
            )
        ),
        SyntheticTransformation(
            id = "t12",
            title = "Radical Dehalogenation / Reduction",
            description = "Replacement of an alkyl, vinyl, or aryl halide with hydrogen via a radical chain mechanism.",
            sourceFunctionalGroup = "Alkyl / Aryl Halide",
            targetFunctionalGroup = "Alkane / Arene",
            recommendedReagents = listOf(
                TransformationReagentChoice("aibn", "Toluene, Bu3SnH or (TMS)3SiH, cat. AIBN (5–10 mol%), 80 °C", "Clean radical reduction preserving acid/base-sensitive functional groups.", true)
            )
        ),
        SyntheticTransformation(
            id = "t13",
            title = "Anti-Markovnikov Alkene Hydrobromination",
            description = "Free-radical addition of HBr across an alkene to yield the anti-Markovnikov bromoalkane.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "Alkyl Bromide (Anti-Markovnikov)",
            recommendedReagents = listOf(
                TransformationReagentChoice("aibn", "Hexanes or Benzene, HBr gas/peroxide-free, cat. AIBN, 70–80 °C or UV", "Regioselective radical addition via the more stable carbon radical intermediate.", true)
            )
        ),
        SyntheticTransformation(
            id = "t14",
            title = "Electrophilic Aromatic Bromination",
            description = "Bromination of an aromatic ring using molecular bromine activated by a strong Lewis acid.",
            sourceFunctionalGroup = "Aromatic Ring",
            targetFunctionalGroup = "Aryl Bromide",
            recommendedReagents = listOf(
                TransformationReagentChoice("albr3", "DCM or CS2, Br2 (1.0 eq), cat. AlBr3 (5–10 mol%), 0 °C to RT", "Very strong Lewis acid; rapid bromination even for moderately deactivated arenes.", true)
            )
        ),
        SyntheticTransformation(
            id = "t15",
            title = "Electrophilic Aromatic Chlorination",
            description = "Chlorination of an aromatic ring using chlorine gas or NCS promoted by aluminum chloride.",
            sourceFunctionalGroup = "Aromatic Ring",
            targetFunctionalGroup = "Aryl Chloride",
            recommendedReagents = listOf(
                TransformationReagentChoice("alcl3", "DCM or neat, Cl2 or NCS, cat. AlCl3 (5–10 mol%), RT", "Classic Lewis acid catalyst for clean mono-chlorination.", true)
            )
        ),
        SyntheticTransformation(
            id = "t16",
            title = "Friedel-Crafts Alkylation",
            description = "Alkylation of an aromatic ring with an alkyl halide using an aluminum halide Lewis acid.",
            sourceFunctionalGroup = "Aromatic Ring + Alkyl Halide",
            targetFunctionalGroup = "Alkylarene",
            recommendedReagents = listOf(
                TransformationReagentChoice("alcl3", "DCM, R-Cl, cat. AlCl3 (10–20 mol%), 0 °C to RT", "Generates carbocation electrophile; watch out for carbocation rearrangements and polyalkylation.", true),
                TransformationReagentChoice("albr3", "DCM, R-Br, cat. AlBr3 (5–10 mol%), 0 °C", "Highly reactive catalyst for difficult alkylations.", false)
            )
        ),
        SyntheticTransformation(
            id = "t17",
            title = "Thioacetal Formation (Carbonyl Protection)",
            description = "Condensation of an aldehyde or ketone with dithiols or thiols promoted by BF3·OEt2 to form stable 1,3-dithianes or thioacetals.",
            sourceFunctionalGroup = "Aldehyde / Ketone + Thiol",
            targetFunctionalGroup = "Thioacetal / 1,3-Dithiane",
            recommendedReagents = listOf(
                TransformationReagentChoice("bf3", "DCM or Et2O, 1,2-ethanedithiol or 1,3-propanedithiol, BF3·OEt2 (1.0–1.5 eq), 0 °C to RT", "Selective carbonyl protection resistant to both strong aqueous acids and bases.", true)
            )
        ),
        SyntheticTransformation(
            id = "t18",
            title = "Alkene Hydroboration-Oxidation",
            description = "Anti-Markovnikov hydration of an alkene to a primary or secondary alcohol via syn-addition.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "Anti-Markovnikov Alcohol",
            recommendedReagents = listOf(
                TransformationReagentChoice("bh3", "1. THF, BH3·THF (1.0 eq), 0 °C to RT; 2. 3 M NaOH, 30% H2O2, 0 °C to 50 °C", "Stereospecific syn-addition followed by retentive alkaline oxidation.", true)
            )
        ),
        SyntheticTransformation(
            id = "t19",
            title = "Terminal Alkyne Hydroboration-Oxidation",
            description = "Anti-Markovnikov addition of boron to terminal alkyne followed by oxidation and enol-keto tautomerization to yield an aldehyde.",
            sourceFunctionalGroup = "Terminal Alkyne",
            targetFunctionalGroup = "Aldehyde",
            recommendedReagents = listOf(
                TransformationReagentChoice("bh3", "1. THF, BH3 (or bulky borane like Sia2BH or 9-BBN), 0 °C; 2. NaOH, H2O2", "Bulky dialkylboranes prevent dihydroboration; yields aldehyde via anti-Markovnikov pathway.", true)
            )
        ),
        SyntheticTransformation(
            id = "t20",
            title = "Alkene Vicinal Dibromination",
            description = "Electrophilic addition of molecular bromine across a double bond to form vicinal dibromides via a cyclic bromonium ion intermediate.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "Vicinal Dibromide",
            recommendedReagents = listOf(
                TransformationReagentChoice("br2", "DCM or CCl4, Br2 (1.0 eq), 0 °C to RT", "Stereospecific anti-addition with instantaneous orange color discharge.", true)
            )
        ),
        SyntheticTransformation(
            id = "t21",
            title = "Alcohol Activation to Alkyl Brosylate",
            description = "Derivatization of an alcohol into an alkyl brosylate, providing an outstanding leaving group for nucleophilic substitution or elimination.",
            sourceFunctionalGroup = "Alcohol",
            targetFunctionalGroup = "Alkyl Brosylate (Leaving Group)",
            recommendedReagents = listOf(
                TransformationReagentChoice("bscl", "DCM, Pyridine or TEA (1.5 eq), cat. DMAP (5 mol%), 0 °C to RT", "More reactive leaving group than tosylate; often forms crystalline derivatives.", true)
            )
        ),
        SyntheticTransformation(
            id = "t22",
            title = "Hofmann Rearrangement of Primary Amides",
            description = "Oxidative rearrangement of an unsubstituted primary amide with bromine and aqueous base to yield a primary amine with loss of one carbon atom.",
            sourceFunctionalGroup = "Primary Amide",
            targetFunctionalGroup = "Primary Amine",
            recommendedReagents = listOf(
                TransformationReagentChoice("br2", "Aqueous NaOH (3 M), Br2 (1.0 eq), 0 °C then heat to 70 °C", "Generates N-bromoamide followed by isocyanate intermediate.", true)
            )
        ),
        SyntheticTransformation(
            id = "t23",
            title = "Amide & Ester Synthesis (DCC Coupling)",
            description = "Carbodiimide-mediated dehydration coupling of carboxylic acids with amines (to amides) or alcohols (Steglich esterification).",
            sourceFunctionalGroup = "Carboxylic Acid + Amine / Alcohol",
            targetFunctionalGroup = "Amide or Ester",
            recommendedReagents = listOf(
                TransformationReagentChoice("dcc", "DCM, DCC (1.1 eq), catalytic DMAP (for esters), 0 °C to RT", "Insoluble DCU precipitate drives reaction to completion at room temperature.", true)
            )
        ),
        SyntheticTransformation(
            id = "t24",
            title = "Reductive Ozonolysis to Carbonyls",
            description = "Reductive cleavage of secondary ozonides using dimethyl sulfide to yield aldehydes or ketones cleanly.",
            sourceFunctionalGroup = "Alkene (Ozonide)",
            targetFunctionalGroup = "Aldehydes / Ketones",
            recommendedReagents = listOf(
                TransformationReagentChoice("dms", "DCM, 1. O3 at -78 °C; 2. DMS (2–5 eq), -78 °C to RT", "Mild reduction preserves aldehydes without over-reducing to alcohols.", true)
            )
        ),
        SyntheticTransformation(
            id = "t25",
            title = "Carboxylic Acid Methylation (Diazomethane)",
            description = "Quantitative, neutral conversion of carboxylic acids into methyl esters with dinitrogen gas evolution.",
            sourceFunctionalGroup = "Carboxylic Acid",
            targetFunctionalGroup = "Methyl Ester",
            recommendedReagents = listOf(
                TransformationReagentChoice("ch2n2", "Diethyl ether, CH2N2 (ethereal solution), 0 °C until yellow color persists", "Neutral, quantitative methylation producing only harmless N2 gas as byproduct.", true)
            )
        ),
        SyntheticTransformation(
            id = "t26",
            title = "Deuterium Isotopic Labeling",
            description = "Incorporation of deuterium into carbanionic or carbonyl positions for NMR tracking and mechanistic elucidation.",
            sourceFunctionalGroup = "Organometallic / Carbonyl",
            targetFunctionalGroup = "Deuterated Compound",
            recommendedReagents = listOf(
                TransformationReagentChoice("deuterium", "THF, D2O or NaBD4, 0 °C to RT under inert argon", "High isotopic enrichment (+1 Da) without altering reaction pathways.", true)
            )
        ),
        SyntheticTransformation(
            id = "t27",
            title = "Selective Ester/Nitrile Reduction to Aldehyde",
            description = "Sterically hindered cryogenic reduction of esters or nitriles stopping cleanly at the aldehyde stage.",
            sourceFunctionalGroup = "Ester or Nitrile",
            targetFunctionalGroup = "Aldehyde",
            recommendedReagents = listOf(
                TransformationReagentChoice("dibal", "Toluene or DCM, DIBAL-H (1.0–1.2 eq), -78 °C, then Rochelle salt quench", "Avoids over-reduction to primary alcohol; Rochelle salt breaks up Al emulsion.", true)
            )
        ),
        SyntheticTransformation(
            id = "t28",
            title = "Dess-Martin Alcohol Oxidation",
            description = "Neutral, mild oxidation of primary alcohols to aldehydes and secondary alcohols to ketones.",
            sourceFunctionalGroup = "Primary / Secondary Alcohol",
            targetFunctionalGroup = "Aldehyde / Ketone",
            recommendedReagents = listOf(
                TransformationReagentChoice("dmp", "DCM, DMP (1.1–1.3 eq), RT (15–25 °C)", "Neutral conditions tolerate acid-sensitive protecting groups; does not over-oxidize to carboxylic acid.", true)
            )
        ),
        SyntheticTransformation(
            id = "t29",
            title = "Béchamp Nitroarene Reduction to Aniline",
            description = "Selective, mild reduction of aromatic nitro compounds to primary aromatic amines using iron powder and aqueous acid.",
            sourceFunctionalGroup = "Aromatic Nitro",
            targetFunctionalGroup = "Aniline (Primary Amine)",
            recommendedReagents = listOf(
                TransformationReagentChoice("fe", "EtOH / H2O, Fe powder (3.0 eq), catalytic HCl, 70–80 °C, then Celite filtration", "Chemoselective over reducible halides, esters, and carbonyls; no high-pressure H2 required.", true)
            )
        ),
        SyntheticTransformation(
            id = "t30",
            title = "Electrophilic Aromatic Bromination (FeBr3)",
            description = "Iron(III) bromide-catalyzed bromination of aromatic rings to yield aryl bromides.",
            sourceFunctionalGroup = "Aromatic Ring",
            targetFunctionalGroup = "Aryl Bromide",
            recommendedReagents = listOf(
                TransformationReagentChoice("febr3", "DCM, Br2 (1.0 eq), cat. FeBr3 (or Fe powder in situ), 0 °C to RT", "Specifically matched Lewis acid to prevent halogen scrambling.", true)
            )
        ),
        SyntheticTransformation(
            id = "t31",
            title = "Electrophilic Aromatic Chlorination (FeCl3)",
            description = "Iron(III) chloride-catalyzed chlorination of aromatic compounds to yield aryl chlorides.",
            sourceFunctionalGroup = "Aromatic Ring",
            targetFunctionalGroup = "Aryl Chloride",
            recommendedReagents = listOf(
                TransformationReagentChoice("fecl3", "DCM, Cl2 or sulfuryl chloride, cat. anhydrous FeCl3, 0 °C to RT", "Robust Lewis acid catalyst for clean aryl chloride generation.", true)
            )
        ),
        SyntheticTransformation(
            id = "t32",
            title = "Grignard Carbonyl Addition to Alcohol",
            description = "Nucleophilic addition of organomagnesium halide to aldehydes or ketones to construct 2° or 3° alcohols.",
            sourceFunctionalGroup = "Aldehyde or Ketone",
            targetFunctionalGroup = "Secondary / Tertiary Alcohol",
            recommendedReagents = listOf(
                TransformationReagentChoice("grignard", "Anhydrous Et2O or THF, RMgX (1.05 eq), 0 °C to RT, then sat. aq. NH4Cl quench", "Forms new C-C bond; NH4Cl workup avoids magnesium hydroxide emulsion.", true)
            )
        ),
        SyntheticTransformation(
            id = "t33",
            title = "Grignard Epoxide Ring Opening",
            description = "Regioselective nucleophilic attack of Grignard reagent at the less hindered carbon of an epoxide to yield elongated alcohols.",
            sourceFunctionalGroup = "Epoxide",
            targetFunctionalGroup = "Elongated Alcohol (Two-Carbon Homologation)",
            recommendedReagents = listOf(
                TransformationReagentChoice("grignard", "Anhydrous Et2O or THF, RMgX (1.1 eq), 0 °C to reflux, then acidic quench", "Selective attack at less hindered carbon expands carbon chain by 2+ carbons.", true)
            )
        ),
        SyntheticTransformation(
            id = "t34",
            title = "Catalytic Hydrogenation (Alkene/Alkyne to Alkane)",
            description = "Heterogeneous addition of molecular hydrogen across pi bonds using transition metal catalysts.",
            sourceFunctionalGroup = "Alkene or Alkyne",
            targetFunctionalGroup = "Alkane",
            recommendedReagents = listOf(
                TransformationReagentChoice("h2", "MeOH, EtOH, or EtOAc, 10% Pd/C (5–10 wt%), H2 (1 atm balloon), RT", "Clean, quantitative syn-hydrogenation with zero chemical waste.", true)
            )
        ),
        SyntheticTransformation(
            id = "t35",
            title = "Acid-Catalyzed Alcohol Dehydration to Alkene",
            description = "Protonation of an alcohol followed by elimination of water under dry non-aqueous conditions.",
            sourceFunctionalGroup = "Secondary / Tertiary Alcohol",
            targetFunctionalGroup = "Alkene (Zaitsev product)",
            recommendedReagents = listOf(
                TransformationReagentChoice("anhydrous_acid", "Toluene or neat, cat. TsOH or conc. H2SO4, heat with Dean-Stark trap", "Water removal shifts equilibrium to thermodynamic Zaitsev alkene.", true)
            )
        ),
        SyntheticTransformation(
            id = "t36",
            title = "Acidic Hydrolysis / Quenching",
            description = "Hydronium-mediated cleavage of acetals, esters, or quenching of alkoxide intermediates to neutral products.",
            sourceFunctionalGroup = "Acetal / Ester / Alkoxide",
            targetFunctionalGroup = "Carbonyl / Carboxylic Acid / Alcohol",
            recommendedReagents = listOf(
                TransformationReagentChoice("aqueous_acid", "Aqueous 1 M HCl or 10% H2SO4, 0 °C to RT", "Universal quenching and hydrolysis protocol for organic synthesis.", true)
            )
        ),
        SyntheticTransformation(
            id = "t37",
            title = "Markovnikov Hydrohalogenation (Alkene to Alkyl Halide)",
            description = "Electrophilic addition of HBr or HCl across an alkene double bond yielding the Markovnikov haloalkane.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "Alkyl Halide (Markovnikov)",
            recommendedReagents = listOf(
                TransformationReagentChoice("hbr", "DCM or neat, 48% aq. HBr, 0 °C (dark/degassed to prevent radicals)", "Rapid protonation forms more substituted carbocation.", true),
                TransformationReagentChoice("hcl", "DCM or ether, HCl (g or aq), 0 °C to RT", "Markovnikov addition without radical pathway.", false)
            )
        ),
        SyntheticTransformation(
            id = "t38",
            title = "Anti-Markovnikov Hydrobromination (Peroxide Effect)",
            description = "Free-radical addition of hydrogen bromide to an alkene in the presence of organic peroxides.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "Primary / Less Substituted Alkyl Bromide",
            recommendedReagents = listOf(
                TransformationReagentChoice("hbr", "Benzene or DCM, HBr (gas or aq), cat. benzoyl peroxide, heat or hv", "Bromine radical selectively adds to less substituted carbon to form more stable radical intermediate.", true)
            )
        ),
        SyntheticTransformation(
            id = "t39",
            title = "Lucas Alcohol Chlorination",
            description = "Conversion of alcohols into alkyl chlorides using concentrated HCl and zinc chloride catalyst.",
            sourceFunctionalGroup = "Alcohol",
            targetFunctionalGroup = "Alkyl Chloride",
            recommendedReagents = listOf(
                TransformationReagentChoice("hcl", "Conc. HCl, anhydrous ZnCl2 (Lucas reagent), 0 °C to RT", "Instantaneous cloudiness for 3° alcohols; fast conversion for 2° and 1° alcohols.", true)
            )
        ),
        SyntheticTransformation(
            id = "t40",
            title = "Jones Alcohol Oxidation",
            description = "Exhaustive oxidation of primary alcohols to carboxylic acids and secondary alcohols to ketones using chromic acid.",
            sourceFunctionalGroup = "Primary / Secondary Alcohol",
            targetFunctionalGroup = "Carboxylic Acid or Ketone",
            recommendedReagents = listOf(
                TransformationReagentChoice("h2cro4", "Acetone, CrO3 / H2SO4 (Jones reagent), 0 °C to RT until orange color persists", "Rapid and complete; orange-to-green color shift provides visual completion test.", true)
            )
        ),
        SyntheticTransformation(
            id = "t41",
            title = "Oxymercuration-Demercuration (Markovnikov Hydration)",
            description = "Electrophilic addition of mercuric acetate followed by alkaline borohydride reduction yielding Markovnikov alcohols without carbocation rearrangement.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "Markovnikov Alcohol or Ether",
            recommendedReagents = listOf(
                TransformationReagentChoice("hg_oac2", "1. THF/H2O, Hg(OAc)2 (1.0 eq), RT; 2. NaBH4, aq. NaOH", "Prevents skeletal and hydride shifts; forms cyclic mercurinium ion intermediate.", true)
            )
        ),
        SyntheticTransformation(
            id = "t42",
            title = "Alkyne Hydration to Ketone",
            description = "Mercuric sulfate-catalyzed hydration of terminal or internal alkynes yielding methyl or internal ketones via enol tautomerization.",
            sourceFunctionalGroup = "Alkyne",
            targetFunctionalGroup = "Ketone",
            recommendedReagents = listOf(
                TransformationReagentChoice("hgso4", "Aq. H2SO4 (10–25%), cat. HgSO4 (5 mol%), 60–70 °C", "Catalytic mercury loading; rapid enol-to-keto tautomerism.", true)
            )
        ),
        SyntheticTransformation(
            id = "t43",
            title = "Ether Cleavage with Hydroiodic Acid",
            description = "Nucleophilic cleavage of dialkyl or alkyl-aryl ethers using concentrated hydroiodic acid to form alkyl iodides.",
            sourceFunctionalGroup = "Ether",
            targetFunctionalGroup = "Alkyl Iodide + Alcohol",
            recommendedReagents = listOf(
                TransformationReagentChoice("hi", "57% aq. HI (excess), reflux", "Highly nucleophilic iodide cleaves robust C-O ether bonds cleanly.", true)
            )
        ),
        SyntheticTransformation(
            id = "t44",
            title = "Oxidative Cleavage of Vicinal Diols",
            description = "Selective periodic acid-mediated C-C bond cleavage of 1,2-diols to yield aldehydes or ketones.",
            sourceFunctionalGroup = "1,2-Diol (Vicinal Diol)",
            targetFunctionalGroup = "Aldehydes / Ketones",
            recommendedReagents = listOf(
                TransformationReagentChoice("hio4", "THF / H2O, H5IO6 (1.1 eq), 0 °C to RT", "Selective for vicinal diols via cyclic periodate diester intermediate.", true)
            )
        ),
        SyntheticTransformation(
            id = "t45",
            title = "Aromatic Diazotization",
            description = "Conversion of primary aromatic amines into diazonium salts using in situ nitrous acid.",
            sourceFunctionalGroup = "Primary Aromatic Amine (Aniline)",
            targetFunctionalGroup = "Aryl Diazonium Salt",
            recommendedReagents = listOf(
                TransformationReagentChoice("hono", "Aq. HCl, NaNO2 (1.05 eq), 0–5 °C in ice bath", "Kept cold (0–5 °C) to prevent explosive nitrogen gas liberation; gateway to Sandmeyer chemistry.", true)
            )
        ),
        SyntheticTransformation(
            id = "t46",
            title = "Electrophilic Aromatic Nitration",
            description = "Installation of the nitro group onto aromatic rings using nitronium ions generated from nitric and sulfuric acids.",
            sourceFunctionalGroup = "Aromatic Ring",
            targetFunctionalGroup = "Nitroarene",
            recommendedReagents = listOf(
                TransformationReagentChoice("hno3", "Conc. HNO3 + conc. H2SO4 (nitrating mixture), 0 °C to 50 °C", "Generates electrophilic NO2+ ion for aromatic substitution.", true)
            )
        ),
        SyntheticTransformation(
            id = "t47",
            title = "Hydroboration Oxidation Stage",
            description = "Alkaline hydrogen peroxide oxidation of alkylboranes to yield anti-Markovnikov alcohols with retention of stereochemistry.",
            sourceFunctionalGroup = "Alkylborane (from Hydroboration)",
            targetFunctionalGroup = "Anti-Markovnikov Alcohol",
            recommendedReagents = listOf(
                TransformationReagentChoice("h2o2", "Aq. NaOH (3 M), 30% H2O2 (excess), 0 °C to 50 °C", "Dropwise addition with ice-cooling controls the vigorous exotherm.", true)
            )
        ),
        SyntheticTransformation(
            id = "t48",
            title = "Alcohol Dehydration with Phosphoric Acid",
            description = "Acid-catalyzed elimination of secondary or tertiary alcohols to alkenes without charring or competing substitution.",
            sourceFunctionalGroup = "Secondary / Tertiary Alcohol",
            targetFunctionalGroup = "Alkene (Zaitsev product)",
            recommendedReagents = listOf(
                TransformationReagentChoice("h3po4", "85% H3PO4, 150–180 °C with distillation head", "Non-oxidizing acid prevents charring and sulfonation side products.", true)
            )
        ),
        SyntheticTransformation(
            id = "t49",
            title = "Fischer Esterification",
            description = "Sulfuric acid-catalyzed condensation of carboxylic acids with alcohols to produce esters.",
            sourceFunctionalGroup = "Carboxylic Acid + Alcohol",
            targetFunctionalGroup = "Ester",
            recommendedReagents = listOf(
                TransformationReagentChoice("h2so4", "Alcohol solvent (excess), cat. conc. H2SO4 (5 mol%), reflux", "Dehydrating power of H2SO4 pulls equilibrium toward esterification.", true)
            )
        ),
        SyntheticTransformation(
            id = "t50",
            title = "Haloform Reaction (Iodoform Test)",
            description = "Exhaustive alpha-iodination of methyl ketones followed by base cleavage to yield yellow iodoform precipitate and carboxylic acids.",
            sourceFunctionalGroup = "Methyl Ketone / Methyl Carbinol",
            targetFunctionalGroup = "Carboxylic Acid + CHI3 (Yellow Solid)",
            recommendedReagents = listOf(
                TransformationReagentChoice("i2", "Aq. NaOH / KI, I2 (3.0 eq), RT", "Diagnostic yellow crystalline CHI3 precipitate (m.p. 119 °C) with medicinal scent.", true)
            )
        ),
        SyntheticTransformation(
            id = "t51",
            title = "Syn-Dihydroxylation of Alkenes",
            description = "Stereospecific syn-addition of two hydroxyl groups across an alkene to form vicinal cis-diols.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "Vicinal cis-Diol (Glycol)",
            recommendedReagents = listOf(
                TransformationReagentChoice("kmno4", "Water / Acetone, cold dilute KMnO4 (1.05 eq), aq. NaOH, 0 °C", "Cold alkaline conditions prevent over-oxidation and cleavage; Celite filtration removes brown MnO2.", true)
            )
        ),
        SyntheticTransformation(
            id = "t52",
            title = "Benzylic Oxidation to Benzoic Acid",
            description = "Exhaustive oxidation of benzylic alkyl groups containing at least one benzylic C-H bond to benzoic acids.",
            sourceFunctionalGroup = "Alkylbenzene (with benzylic C-H)",
            targetFunctionalGroup = "Benzoic Acid",
            recommendedReagents = listOf(
                TransformationReagentChoice("kmno4", "Aqueous KMnO4 (excess), reflux, then acidify with HCl", "Cleaves all carbon-carbon bonds down to the single benzylic carboxyl group.", true)
            )
        ),
        SyntheticTransformation(
            id = "t53",
            title = "Hofmann E2 Elimination (Bulky Base)",
            description = "Sterically guided elimination of alkyl halides to form less substituted (terminal or Hofmann) alkenes.",
            sourceFunctionalGroup = "Secondary / Tertiary Alkyl Halide",
            targetFunctionalGroup = "Less Substituted (Hofmann) Alkene",
            recommendedReagents = listOf(
                TransformationReagentChoice("kotbu", "t-BuOH or THF, KOt-Bu (1.2 eq), 25–60 °C", "Bulky t-butoxide selectively abstracts least hindered beta-proton.", true)
            )
        ),
        SyntheticTransformation(
            id = "t54",
            title = "Gabriel Primary Amine Synthesis",
            description = "Nucleophilic substitution on primary alkyl halides followed by cleavage to prepare pure primary amines.",
            sourceFunctionalGroup = "Primary Alkyl Halide / Tosylate",
            targetFunctionalGroup = "Primary Aliphatic Amine",
            recommendedReagents = listOf(
                TransformationReagentChoice("k_phthalimide", "1. DMF, potassium phthalimide, 60–80 °C; 2. Hydrazine (NH2NH2), EtOH, reflux", "Completely avoids over-alkylation to secondary or tertiary amines.", true)
            )
        ),
        SyntheticTransformation(
            id = "t55",
            title = "Kinetic Enolate Formation",
            description = "Regioselective, irreversible deprotonation of the less hindered alpha-carbon of asymmetric ketones at -78 °C.",
            sourceFunctionalGroup = "Asymmetric Ketone",
            targetFunctionalGroup = "Kinetic Lithium Enolate",
            recommendedReagents = listOf(
                TransformationReagentChoice("lda", "Anhydrous THF, LDA (1.05 eq), -78 °C (dry ice/acetone)", "Sterically bulky amide selectively deprotonates less hindered position.", true)
            )
        ),
        SyntheticTransformation(
            id = "t56",
            title = "Birch Reduction of Arenes",
            description = "Single-electron dissolving-metal reduction of aromatic rings to non-conjugated 1,4-cyclohexadienes.",
            sourceFunctionalGroup = "Aromatic Ring (Benzene / Alkylbenzene)",
            targetFunctionalGroup = "1,4-Cyclohexadiene",
            recommendedReagents = listOf(
                TransformationReagentChoice("li_metal", "Liquid NH3 / THF, Li metal (wire), t-BuOH (proton source), -33 °C to -78 °C", "Delivers non-conjugated diene uniquely; quench with solid NH4Cl.", true)
            )
        ),
        SyntheticTransformation(
            id = "t57",
            title = "Alkyne Partial Hydrogenation to cis-Alkene",
            description = "Poisoned catalytic syn-hydrogenation of alkynes stopping cleanly at the (Z) or cis-alkene stage.",
            sourceFunctionalGroup = "Alkyne",
            targetFunctionalGroup = "cis-Alkene ((Z)-Alkene)",
            recommendedReagents = listOf(
                TransformationReagentChoice("lindlar", "Hexane / EtOAc, Lindlar's catalyst (Pd/CaCO3/PbO), H2 (1 atm balloon), quinoline, RT", "Poisoned metal surface prevents over-hydrogenation to alkane.", true)
            )
        ),
        SyntheticTransformation(
            id = "t58",
            title = "Selective Acyl Halide Reduction to Aldehyde",
            description = "Sterically moderated hydride reduction of acid chlorides halting cleanly at the aldehyde stage.",
            sourceFunctionalGroup = "Acyl Chloride",
            targetFunctionalGroup = "Aldehyde",
            recommendedReagents = listOf(
                TransformationReagentChoice("lialh_otbu3", "Anhydrous diglyme or THF, LiAlH(Ot-Bu)3 (1.0 eq), -78 °C", "Bulky tert-butoxy groups prevent over-reduction to primary alcohol.", true)
            )
        ),
        SyntheticTransformation(
            id = "t59",
            title = "Stereospecific Alkene Epoxidation",
            description = "Peroxyacid electrophilic oxidation of alkenes to form oxiranes (epoxides) with complete retention of alkene stereochemistry.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "Epoxide (Oxirane)",
            recommendedReagents = listOf(
                TransformationReagentChoice("mcpba", "DCM, m-CPBA (1.1 eq), 0 °C to RT, then sat. aq. NaHCO3 wash", "Concerted syn-addition preserves E/Z geometry; m-chlorobenzoic acid byproduct filtered off.", true)
            )
        ),
        SyntheticTransformation(
            id = "t60",
            title = "Baeyer-Villiger Ketone Oxidation",
            description = "Oxidative insertion of oxygen into a carbon-carbon bond adjacent to a carbonyl, converting ketones to esters or cyclic ketones to lactones.",
            sourceFunctionalGroup = "Ketone",
            targetFunctionalGroup = "Ester or Lactone",
            recommendedReagents = listOf(
                TransformationReagentChoice("mcpba", "DCM, m-CPBA (1.2 eq), RT to 40 °C", "Migration aptitude: tertiary alkyl > secondary alkyl > aryl > primary alkyl > methyl.", true)
            )
        ),
        SyntheticTransformation(
            id = "t61",
            title = "Grignard Reagent Preparation",
            description = "Reductive insertion of zero-valent magnesium metal into alkyl, aryl, or vinyl carbon-halogen bonds to generate organomagnesium nucleophiles.",
            sourceFunctionalGroup = "Alkyl / Aryl Halide",
            targetFunctionalGroup = "Grignard Reagent (R-Mg-X)",
            recommendedReagents = listOf(
                TransformationReagentChoice("mg_metal", "Anhydrous Et2O or THF, Mg turnings, cat. I2 / 1,2-dibromoethane, reflux", "Surface activation essential; ethereal solvent stabilizes the Schlenk equilibrium.", true)
            )
        ),
        SyntheticTransformation(
            id = "t62",
            title = "Alcohol Mesylation (Leaving Group Activation)",
            description = "Esterification of alcohols with methanesulfonyl chloride to generate active mesylate leaving groups.",
            sourceFunctionalGroup = "Primary / Secondary Alcohol",
            targetFunctionalGroup = "Alkyl Mesylate (R-OMs)",
            recommendedReagents = listOf(
                TransformationReagentChoice("mscl", "Anhydrous DCM, MsCl (1.1 eq), Et3N or pyridine, 0 °C", "Converts poor -OH leaving group to excellent -OMs with complete retention of carbon stereocenter.", true)
            )
        ),
        SyntheticTransformation(
            id = "t63",
            title = "Azide Nucleophilic Substitution",
            description = "SN2 displacement on alkyl halides/mesylates with azide anion to yield alkyl azides cleanly without E2 competition.",
            sourceFunctionalGroup = "Primary / Secondary Alkyl Halide or Mesylate",
            targetFunctionalGroup = "Alkyl Azide",
            recommendedReagents = listOf(
                TransformationReagentChoice("nan3", "DMF or DMSO, NaN3 (1.2 eq), 50–70 °C", "Powerful nucleophile and weak base; avoids elimination and easily reduces to primary amines.", true)
            )
        ),
        SyntheticTransformation(
            id = "t64",
            title = "Dissolving Metal Reduction to trans-Alkene",
            description = "Stereospecific anti-reduction of internal alkynes using sodium in liquid ammonia to produce pure (E)-alkenes.",
            sourceFunctionalGroup = "Internal Alkyne",
            targetFunctionalGroup = "trans-Alkene ((E)-Alkene)",
            recommendedReagents = listOf(
                TransformationReagentChoice("na_metal", "Liquid NH3 / THF, Na metal, -33 °C, then solid NH4Cl quench", "Radical anion equilibrium favors more stable trans geometry, producing pure (E)-alkene.", true)
            )
        ),
        SyntheticTransformation(
            id = "t65",
            title = "Reductive Amination with STAB",
            description = "One-pot reductive condensation of aldehydes or ketones with primary/secondary amines using sodium triacetoxyborohydride.",
            sourceFunctionalGroup = "Aldehyde or Ketone + Amine",
            targetFunctionalGroup = "Substituted Amine",
            recommendedReagents = listOf(
                TransformationReagentChoice("nabh_oac3", "1,2-DCE or THF, NaBH(OAc)3 (1.4 eq), cat. AcOH, RT", "Selective for protonated iminium ions; does not reduce unreacted starting carbonyl.", true)
            )
        ),
        SyntheticTransformation(
            id = "t66",
            title = "Acid-Tolerant Reductive Amination",
            description = "Chemoselective reduction of in situ generated iminium species in aqueous or alcoholic media at pH 4–5.",
            sourceFunctionalGroup = "Aldehyde / Ketone + Amine (pH 4–5)",
            targetFunctionalGroup = "Substituted Amine",
            recommendedReagents = listOf(
                TransformationReagentChoice("nacnbh3", "MeOH, NaCNBH3 (1.0 eq), pH 4–5 (adjusted with HCl/AcOH), RT", "Stable in mildly acidic conditions; tolerates protic media.", true)
            )
        ),
        SyntheticTransformation(
            id = "t67",
            title = "Irreversible Deprotonation with Sodium Hydride",
            description = "Strong base deprotonation of alcohols, terminal alkynes, or phosphonium salts driven to completion by H2 gas evolution.",
            sourceFunctionalGroup = "Alcohol / Terminal Alkyne / Phosphonium Salt",
            targetFunctionalGroup = "Alkoxide / Acetylide / Phosphonium Ylide",
            recommendedReagents = listOf(
                TransformationReagentChoice("nah", "Anhydrous DMF or THF, NaH (60% disp, washed with hexane), 0 °C to RT", "H2 gas bubbles out of solution, pulling acid-base equilibrium to 100% completion.", true)
            )
        ),
        SyntheticTransformation(
            id = "t68",
            title = "Vicinal Diol Cleavage with Sodium Periodate",
            description = "Water-soluble, non-toxic oxidative cleavage of 1,2-diols to aldehydes and ketones.",
            sourceFunctionalGroup = "1,2-Diol (Vicinal Diol)",
            targetFunctionalGroup = "Aldehydes / Ketones",
            recommendedReagents = listOf(
                TransformationReagentChoice("naio4", "Water / THF (1:1), NaIO4 (1.1 eq), RT", "Stable crystalline oxidant; safe alternative to lead(IV) acetate.", true)
            )
        ),
        SyntheticTransformation(
            id = "t69",
            title = "Alkyne Formation via Double E2 Elimination",
            description = "Consecutive double dehydrohalogenation of vicinal or geminal dihalides using strong sodium amide.",
            sourceFunctionalGroup = "Vicinal or Geminal Dihalide",
            targetFunctionalGroup = "Internal or Terminal Alkyne",
            recommendedReagents = listOf(
                TransformationReagentChoice("nanh2", "Liquid NH3 (-33 °C), NaNH2 (3.0 eq for terminal alkyne), then NH4Cl quench", "Exceptional base strength drives two consecutive anti-periplanar eliminations.", true)
            )
        ),
        SyntheticTransformation(
            id = "t70",
            title = "Ester Saponification",
            description = "Irreversible base-promoted hydrolysis of esters to carboxylate salts and alcohols.",
            sourceFunctionalGroup = "Ester",
            targetFunctionalGroup = "Carboxylic Acid (after acidic quench)",
            recommendedReagents = listOf(
                TransformationReagentChoice("naoh", "Water / EtOH, NaOH (1.5 eq), reflux, then acidify with HCl", "Thermodynamically driven to completion by formation of resonance-stabilized carboxylate.", true)
            )
        ),
        SyntheticTransformation(
            id = "t71",
            title = "Zaitsev E2 Elimination with Sodium Ethoxide",
            description = "Standard base-promoted anti-periplanar elimination of alkyl halides favoring the more substituted Zaitsev alkene.",
            sourceFunctionalGroup = "Secondary / Tertiary Alkyl Halide",
            targetFunctionalGroup = "More Substituted (Zaitsev) Alkene",
            recommendedReagents = listOf(
                TransformationReagentChoice("naoet", "Anhydrous EtOH, NaOEt (1.2 eq), 50–78 °C", "Unencumbered alkoxide selectively abstracts beta-proton to yield thermodynamic Zaitsev alkene.", true)
            )
        ),
        SyntheticTransformation(
            id = "t72",
            title = "Allylic and Benzylic Bromination",
            description = "Radical bromination at allylic or benzylic C-H positions using N-bromosuccinimide.",
            sourceFunctionalGroup = "Allylic or Benzylic Hydrocarbon",
            targetFunctionalGroup = "Allylic or Benzylic Bromide",
            recommendedReagents = listOf(
                TransformationReagentChoice("nbs", "CCl4 or DCM, NBS (1.0 eq), cat. AIBN or light (hv), reflux", "Maintains low [Br2], preventing competing ionic addition across double bonds.", true)
            )
        ),
        SyntheticTransformation(
            id = "t73",
            title = "Halohydrin Formation from Alkenes",
            description = "Electrophilic halohydrin synthesis via anti-addition of halogen and water across double bonds.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "trans-Halohydrin (Bromohydrin / Chlorohydrin / Iodohydrin)",
            recommendedReagents = listOf(
                TransformationReagentChoice("nbs", "DMSO / H2O (4:1) or THF / H2O, NBS (1.1 eq), 0 °C to RT", "Forms trans-bromohydrin with Markovnikov regioselectivity (OH at more substituted carbon).", true),
                TransformationReagentChoice("ncs", "Acetone / H2O, NCS (1.1 eq), RT", "Forms trans-chlorohydrin cleanly without corrosive Cl2 gas.", false),
                TransformationReagentChoice("nis", "THF / H2O, NIS (1.1 eq), 0 °C, dark", "Forms trans-iodohydrin; keep away from light to prevent I2 formation.", false)
            )
        ),
        SyntheticTransformation(
            id = "t74",
            title = "Oxime Formation from Carbonyls",
            description = "Condensation of aldehydes or ketones with hydroxylamine to yield oximes, precursors for Beckmann rearrangement.",
            sourceFunctionalGroup = "Aldehyde or Ketone",
            targetFunctionalGroup = "Oxime",
            recommendedReagents = listOf(
                TransformationReagentChoice("hydroxylamine", "EtOH / H2O, NH2OH·HCl (1.2 eq), NaOAc (buffer base), reflux", "Forms crystalline oxime derivative cleanly; buffered to optimize nucleophilic addition and dehydration.", true)
            )
        ),
        SyntheticTransformation(
            id = "t75",
            title = "Wolff-Kishner Reduction",
            description = "Complete deoxygenation of aldehydes or ketones to alkanes via hydrazone intermediates under strongly basic conditions.",
            sourceFunctionalGroup = "Aldehyde or Ketone",
            targetFunctionalGroup = "Alkane (Methylene Group)",
            recommendedReagents = listOf(
                TransformationReagentChoice("hydrazine", "Ethylene glycol, N2H4·H2O (excess), KOH (excess), heat to 180–200 °C", "Irreversible loss of N2 gas pulls reaction to completion; ideal for acid-sensitive substrates.", true)
            )
        ),
        SyntheticTransformation(
            id = "t76",
            title = "Alkyne Partial Hydrogenation to cis-Alkene (P-2 Nickel)",
            description = "Non-toxic catalytic syn-hydrogenation of alkynes stopping selectively at cis-alkenes using nickel boride.",
            sourceFunctionalGroup = "Internal Alkyne",
            targetFunctionalGroup = "cis-Alkene ((Z)-Alkene)",
            recommendedReagents = listOf(
                TransformationReagentChoice("ni2b", "95% EtOH, Ni2B (P-2 nickel, in situ from Ni(OAc)2 + NaBH4), H2 (1 atm balloon)", "Safe, lead-free alternative to Lindlar's catalyst that cleanly prevents over-reduction to alkane.", true)
            )
        ),
        SyntheticTransformation(
            id = "t77",
            title = "Ozonolysis of Alkenes",
            description = "Oxidative cleavage of double bonds via ozonide intermediates with reductive or oxidative quenching.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "Aldehydes, Ketones, or Carboxylic Acids",
            recommendedReagents = listOf(
                TransformationReagentChoice("o3", "DCM or MeOH, O3 gas, -78 °C, then quench with DMS or Zn/AcOH (for aldehydes/ketones) or H2O2 (for acids)", "Ozonide must be quenched cold (-78 °C) before warming to avoid explosive hazard.", true)
            )
        ),
        SyntheticTransformation(
            id = "t78",
            title = "1,4-Conjugate Addition (Gilman Reagent)",
            description = "Soft nucleophilic addition of organocuprate to the beta-carbon of alpha,beta-unsaturated ketones without 1,2-addition.",
            sourceFunctionalGroup = "alpha,beta-Unsaturated Ketone (Enone)",
            targetFunctionalGroup = "beta-Substituted Saturated Ketone",
            recommendedReagents = listOf(
                TransformationReagentChoice("r2culi", "Anhydrous THF or Et2O, R2CuLi (1.1 eq), -78 °C to 0 °C, then sat. NH4Cl quench", "Soft carbanion selectively attacks beta-position; avoids 1,2-carbonyl addition.", true)
            )
        ),
        SyntheticTransformation(
            id = "t79",
            title = "Organolithium Carbonyl Addition & Carboxylation",
            description = "Hard nucleophilic carbanion addition to aldehydes, ketones, esters, and carbon dioxide.",
            sourceFunctionalGroup = "Carbonyl / Ester / Carbon Dioxide",
            targetFunctionalGroup = "Alcohol or Carboxylic Acid",
            recommendedReagents = listOf(
                TransformationReagentChoice("organolithium", "Anhydrous THF or hexanes, R-Li (1.0–2.0 eq), -78 °C, then dilute acid quench", "Extremely powerful carbanion; converts CO2 into carboxylic acids and esters into tertiary alcohols.", true)
            )
        ),
        SyntheticTransformation(
            id = "t80",
            title = "Upjohn syn-Dihydroxylation",
            description = "Concerted catalytic oxidation of alkenes to cis-1,2-diols using osmium tetroxide and NMO co-oxidant.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "cis-1,2-Diol (syn-Glycol)",
            recommendedReagents = listOf(
                TransformationReagentChoice("oso4", "Acetone / H2O, cat. OsO4 (1 mol%), NMO (1.1 eq), RT", "Stereospecific syn-addition; catalytic protocol minimizes toxic OsO4 exposure.", true)
            )
        ),
        SyntheticTransformation(
            id = "t81",
            title = "Diol Cleavage with Lead Tetraacetate",
            description = "Oxidative cleavage of vicinal 1,2-diols to aldehydes or ketones in organic media.",
            sourceFunctionalGroup = "1,2-Diol (Vicinal Diol)",
            targetFunctionalGroup = "Aldehydes / Ketones",
            recommendedReagents = listOf(
                TransformationReagentChoice("pb_oac4", "Glacial AcOH or DCM, Pb(OAc)4 (1.1 eq), RT", "Efficient in non-aqueous organic solvents where sodium periodate has low solubility.", true)
            )
        ),
        SyntheticTransformation(
            id = "t82",
            title = "Alcohol to Alkyl Bromide via PBr3",
            description = "SN2 conversion of primary or secondary alcohols to alkyl bromides with complete inversion of stereochemistry.",
            sourceFunctionalGroup = "Primary / Secondary Alcohol",
            targetFunctionalGroup = "Alkyl Bromide (Inverted Configuration)",
            recommendedReagents = listOf(
                TransformationReagentChoice("pbr3", "Anhydrous Et2O or DCM, PBr3 (0.35–0.5 eq), 0 °C to RT", "Forms leaving group in situ and displaces via SN2; avoids carbocation rearrangements typical of HBr.", true)
            )
        ),
        SyntheticTransformation(
            id = "t83",
            title = "Alcohol and Acid Chlorination with PCl3",
            description = "Nucleophilic substitution converting alcohols into alkyl chlorides and carboxylic acids into acyl chlorides.",
            sourceFunctionalGroup = "Alcohol or Carboxylic Acid",
            targetFunctionalGroup = "Alkyl Chloride or Acyl Chloride",
            recommendedReagents = listOf(
                TransformationReagentChoice("pcl3", "DCM or neat, PCl3 (0.35 eq), 0 °C to reflux", "Direct conversion with inversion at alcohol carbons; produces phosphorous acid byproduct.", true)
            )
        ),
        SyntheticTransformation(
            id = "t84",
            title = "Halogenation with Phosphorus Pentachloride",
            description = "Vigorous chlorination of alcohols to chlorides, acids to acyl halides, and carbonyls to gem-dichlorides.",
            sourceFunctionalGroup = "Alcohol, Carboxylic Acid, or Carbonyl",
            targetFunctionalGroup = "Alkyl Chloride, Acyl Chloride, or gem-Dichloride",
            recommendedReagents = listOf(
                TransformationReagentChoice("pcl5", "DCM, PCl5 (1.0 eq), 0 °C to RT", "Aggressive chlorinating agent capable of converting aldehydes/ketones to gem-dichlorides.", true)
            )
        ),
        SyntheticTransformation(
            id = "t85",
            title = "Dehydration to Anhydrides and Nitriles (P2O5)",
            description = "Powerful dehydration of carboxylic acids into acid anhydrides and primary amides into nitriles.",
            sourceFunctionalGroup = "Carboxylic Acid or Primary Amide",
            targetFunctionalGroup = "Acid Anhydride or Nitrile",
            recommendedReagents = listOf(
                TransformationReagentChoice("p2o5", "DCM or toluene, P2O5 (excess), reflux", "High affinity for water drives complete dehydration without rearrangement.", true)
            )
        ),
        SyntheticTransformation(
            id = "t86",
            title = "Catalytic Hydrogenation (Pd/C)",
            description = "Clean syn-hydrogenation of alkenes, alkynes, and nitro groups over heterogeneous palladium on carbon.",
            sourceFunctionalGroup = "Alkene, Alkyne, or Nitro Group",
            targetFunctionalGroup = "Alkane or Primary Amine",
            recommendedReagents = listOf(
                TransformationReagentChoice("pd_c", "MeOH or EtOAc, 10% Pd/C (cat.), H2 (1 atm balloon), RT", "Stereospecific syn-addition; catalyst easily filtered off through Celite.", true)
            )
        ),
        SyntheticTransformation(
            id = "t87",
            title = "Aromatic Hydrogenation (Platinum)",
            description = "High-pressure catalytic hydrogenation of aromatic rings and multiple bonds to saturated cycloalkanes.",
            sourceFunctionalGroup = "Aromatic Ring (Benzene / Alkylbenzene)",
            targetFunctionalGroup = "Cyclohexane",
            recommendedReagents = listOf(
                TransformationReagentChoice("pt_metal", "Glacial AcOH, PtO2 (Adams' catalyst, cat.), H2 (3–4 atm), heat", "Active platinum black formed in situ cleanly saturates stubborn aromatic systems.", true)
            )
        ),
        SyntheticTransformation(
            id = "t88",
            title = "Mild Alcohol Oxidation to Aldehyde (PCC)",
            description = "Controlled oxidation of primary alcohols to aldehydes without over-oxidation to carboxylic acids.",
            sourceFunctionalGroup = "Primary Alcohol",
            targetFunctionalGroup = "Aldehyde",
            recommendedReagents = listOf(
                TransformationReagentChoice("pcc", "Anhydrous DCM, PCC (1.5 eq), NaOAc (buffer), RT", "Anhydrous conditions prevent gem-diol formation and arrest oxidation at the aldehyde.", true)
            )
        ),
        SyntheticTransformation(
            id = "t89",
            title = "Alcohol Dehydration to Alkene (POCl3)",
            description = "E2 elimination of secondary and tertiary alcohols to alkenes using phosphorus oxychloride and pyridine at 0 °C.",
            sourceFunctionalGroup = "Secondary / Tertiary Alcohol",
            targetFunctionalGroup = "Alkene",
            recommendedReagents = listOf(
                TransformationReagentChoice("pocl3", "Pyridine (solvent), POCl3 (1.2 eq), 0 °C to RT", "Forms dichlorophosphate leaving group; pyridine promotes clean E2 elimination without carbocation rearrangement.", true)
            )
        ),
        SyntheticTransformation(
            id = "t90",
            title = "Wittig Olefination (Triphenylphosphine)",
            description = "Conversion of aldehydes or ketones to alkenes via in situ generated phosphonium ylides.",
            sourceFunctionalGroup = "Aldehyde or Ketone",
            targetFunctionalGroup = "Alkene",
            recommendedReagents = listOf(
                TransformationReagentChoice("pph3", "1. PPh3 + RCH2X, benzene; 2. n-BuLi/NaH (ylide); 3. Carbonyl substrate, THF", "High chemoselectivity for C=C bond construction with unambiguous regiochemical placement.", true)
            )
        ),
        SyntheticTransformation(
            id = "t91",
            title = "Pyridine-Mediated Sulfonate Formation",
            description = "Acid scavenging in the conversion of alcohols to tosylates or mesylates using sulfonyl chlorides and pyridine.",
            sourceFunctionalGroup = "Alcohol + TsCl/MsCl",
            targetFunctionalGroup = "Alkyl Sulfonate (Tosylate / Mesylate)",
            recommendedReagents = listOf(
                TransformationReagentChoice("pyridine", "DCM or neat pyridine, TsCl or MsCl (1.1 eq), 0 °C", "Neutralizes generated HCl and accelerates substitution via reactive pyridinium intermediates.", true)
            )
        ),
        SyntheticTransformation(
            id = "t92",
            title = "Thioacetal Desulfurization to Alkane (Mozingo)",
            description = "Complete neutral reductive removal of sulfur from cyclic dithioacetals to yield alkanes using Raney nickel.",
            sourceFunctionalGroup = "Thioacetal / Thioketal",
            targetFunctionalGroup = "Alkane (Methylene Group)",
            recommendedReagents = listOf(
                TransformationReagentChoice("raney_ni", "EtOH, Raney Nickel (slurry, excess), reflux", "Mild neutral alternative to Wolff-Kishner or Clemmensen reduction for sensitive compounds.", true)
            )
        ),
        SyntheticTransformation(
            id = "t93",
            title = "Anti-Markovnikov Hydrobromination (Peroxides)",
            description = "Free-radical addition of hydrogen bromide to alkenes inverting regioselectivity to anti-Markovnikov.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "anti-Markovnikov Alkyl Bromide",
            recommendedReagents = listOf(
                TransformationReagentChoice("peroxides", "CCl4 or heptane, HBr, cat. Benzoyl peroxide (ROOR), light or 80 °C", "Radical chain mechanism selectively places bromine at less substituted alkene carbon.", true)
            )
        ),
        SyntheticTransformation(
            id = "t94",
            title = "Aromatic Sulfonation (Sulfur Trioxide)",
            description = "Reversible electrophilic aromatic substitution introducing sulfonic acid groups onto arene rings.",
            sourceFunctionalGroup = "Aromatic Ring (Benzene / Arene)",
            targetFunctionalGroup = "Aryl Sulfonic Acid",
            recommendedReagents = listOf(
                TransformationReagentChoice("so3", "Fuming H2SO4 (oleum, SO3 in H2SO4), heat", "Reversible blocking group; removable by heating in dilute aqueous acid.", true)
            )
        ),
        SyntheticTransformation(
            id = "t95",
            title = "Alcohol and Acid Bromination (SOBr2)",
            description = "Conversion of alcohols into alkyl bromides with stereochemical inversion and carboxylic acids into acyl bromides.",
            sourceFunctionalGroup = "Alcohol or Carboxylic Acid",
            targetFunctionalGroup = "Alkyl Bromide or Acyl Bromide",
            recommendedReagents = listOf(
                TransformationReagentChoice("sobr2", "DCM, SOBr2 (1.0 eq), pyridine, 0 °C to RT", "Inversion of configuration via SN2; volatile SO2 gas drives reaction.", true)
            )
        ),
        SyntheticTransformation(
            id = "t96",
            title = "Alcohol and Acid Chlorination (SOCl2)",
            description = "Clean conversion of alcohols into alkyl chlorides and carboxylic acids into acyl chlorides with gaseous SO2 and HCl byproducts.",
            sourceFunctionalGroup = "Alcohol or Carboxylic Acid",
            targetFunctionalGroup = "Alkyl Chloride or Acyl Chloride",
            recommendedReagents = listOf(
                TransformationReagentChoice("socl2", "DCM or neat, SOCl2 (1.2 eq), cat. DMF or pyridine, reflux", "Gaseous byproducts (SO2 + HCl) simplify workup and drive conversion to completion.", true)
            )
        ),
        SyntheticTransformation(
            id = "t97",
            title = "Nitroarene Reduction to Primary Amine (Tin/HCl)",
            description = "Single-electron reduction of aromatic nitro groups to primary anilines using metallic tin in hydrochloric acid.",
            sourceFunctionalGroup = "Nitroarene (Ar-NO2)",
            targetFunctionalGroup = "Primary Aromatic Amine (Ar-NH2)",
            recommendedReagents = listOf(
                TransformationReagentChoice("sn_metal", "Conc. aq. HCl / EtOH, Sn powder (excess), reflux, then basic workup (NaOH)", "Tolerates esters, amides, and ether groups; neutralize with NaOH to precipitate tin salts.", true)
            )
        ),
        SyntheticTransformation(
            id = "t98",
            title = "Silyl Ether Deprotection (TBAF)",
            description = "Mild, high-yield fluoride-promoted cleavage of silyl ether protecting groups driven by strong Si-F bond formation.",
            sourceFunctionalGroup = "Silyl Ether (TMS, TBS, TIPS, TBDPS)",
            targetFunctionalGroup = "Free Alcohol",
            recommendedReagents = listOf(
                TransformationReagentChoice("tbaf", "THF, 1.0 M TBAF (1.1 eq), 0 °C to RT", "Thermodynamically driven by Si-F bond; neutral conditions preserve acid/base-sensitive functional groups.", true)
            )
        ),
        SyntheticTransformation(
            id = "t99",
            title = "Alcohol Protection as TMS Ether",
            description = "Rapid masking of primary, secondary, or tertiary alcohols as volatile trimethylsilyl ethers using TMSCl.",
            sourceFunctionalGroup = "Alcohol",
            targetFunctionalGroup = "Trimethylsilyl (TMS) Ether",
            recommendedReagents = listOf(
                TransformationReagentChoice("tmscl", "Anhydrous DCM or THF, TMSCl (1.2 eq), Et3N or imidazole, 0 °C", "Converts alcohols into protected silyl ethers; easily deprotected with TBAF or dilute acid.", true)
            )
        ),
        SyntheticTransformation(
            id = "t100",
            title = "Alcohol Tosylation (Tosyl Chloride)",
            description = "Conversion of alcohols into alkyl tosylates with complete retention of stereochemistry at carbon.",
            sourceFunctionalGroup = "Primary / Secondary Alcohol",
            targetFunctionalGroup = "Alkyl Tosylate (R-OTs)",
            recommendedReagents = listOf(
                TransformationReagentChoice("tscl", "Pyridine or anhydrous DCM, TsCl (1.1 eq), 0 °C", "Transforms poor -OH leaving group into excellent -OTs with 100% stereochemical retention.", true)
            )
        ),
        SyntheticTransformation(
            id = "t101",
            title = "Acid-Catalyzed Acetalization (Tosic Acid)",
            description = "Reversible condensation of aldehydes or ketones with diols to form protective cyclic acetals/ketals using TsOH.",
            sourceFunctionalGroup = "Aldehyde or Ketone + Diol",
            targetFunctionalGroup = "Cyclic Acetal / Ketal",
            recommendedReagents = listOf(
                TransformationReagentChoice("tsoh", "Toluene, ethylene glycol (1.2 eq), cat. TsOH (5 mol%), Dean-Stark reflux", "Azeotropic water removal pulls equilibrium to completion; non-nucleophilic counterion prevents side reactions.", true)
            )
        ),
        SyntheticTransformation(
            id = "t102",
            title = "Reductive Ozonolysis Workup (Zinc)",
            description = "Mild reduction of ozonide intermediates stopping oxidation cleanly at aldehydes and ketones.",
            sourceFunctionalGroup = "Secondary Ozonide",
            targetFunctionalGroup = "Aldehydes and Ketones",
            recommendedReagents = listOf(
                TransformationReagentChoice("zn_metal", "DCM / AcOH, Zn dust (excess), -78 °C to RT", "Preserves sensitive aldehydes without over-oxidation to carboxylic acids.", true)
            )
        ),
        SyntheticTransformation(
            id = "t103",
            title = "Simmons-Smith Cyclopropanation (Zn-Cu Couple)",
            description = "Stereospecific syn-addition of a zinc carbenoid across alkenes to synthesize cyclopropanes without free carbenes.",
            sourceFunctionalGroup = "Alkene",
            targetFunctionalGroup = "Cyclopropane",
            recommendedReagents = listOf(
                TransformationReagentChoice("zn_cu", "Anhydrous Et2O, CH2I2, Zn(Cu) couple, reflux", "Concerted transfer of methylene preserves alkene cis/trans geometry; directed by allylic alcohols.", true)
            )
        ),
        SyntheticTransformation(
            id = "t104",
            title = "Clemmensen Carbonyl Deoxygenation (Zinc Amalgam)",
            description = "Strongly acidic reduction converting aldehyde or ketone carbonyls completely into methylene groups (-CH2-).",
            sourceFunctionalGroup = "Aldehyde or Ketone (esp. Aryl Ketones)",
            targetFunctionalGroup = "Alkane / Alkylbenzene",
            recommendedReagents = listOf(
                TransformationReagentChoice("zn_hg", "Conc. aq. HCl / toluene, Zn(Hg) amalgam, heat to reflux", "Direct deoxygenation under acidic conditions; ideal counterpart to basic Wolff-Kishner reduction.", true)
            )
        )
    )

    fun searchReagents(query: String, category: ReagentCategory?): List<ChemicalReagent> {
        return reagents.filter {
            val matchesQuery = it.name.contains(query, ignoreCase = true) ||
                    it.formula.contains(query, ignoreCase = true) ||
                    (it.commonName?.contains(query, ignoreCase = true) ?: false) ||
                    it.primaryFunction.contains(query, ignoreCase = true) ||
                    it.activeSpecies.contains(query, ignoreCase = true)
            val matchesCategory = category == null || it.category == category
            matchesQuery && matchesCategory
        }
    }

    fun searchTransformations(query: String): List<SyntheticTransformation> {
        return transformations.filter {
            it.title.contains(query, ignoreCase = true) ||
            it.sourceFunctionalGroup.contains(query, ignoreCase = true) ||
            it.targetFunctionalGroup.contains(query, ignoreCase = true)
        }
    }

    companion object {
        val aceticAnhydride = Reagent(
            name = "Acetic Anhydride",
            formula = "Ac2O",
            category = "Acylation / Protection Group",
            description = "Converts alcohols to acetates (esters) and acts as a temporary protecting group. Used to convert carboxylic acids to anhydrides, and in Friedel-Crafts acylation of aromatic rings.",
            typicalReactions = listOf(
                "Acetylation of alcohols/amines.",
                "Friedel-Crafts acylation (requires Lewis acid like AlCl3, BF3, or FeCl3)."
            ),
            labConditions = listOf(
                "Alcohol & Amine Acetylation: Conduct in dry DCM or neat at 0 °C to room temperature using a mild base such as Pyridine or Triethylamine (TEA, 1.2–2.0 eq). Add catalytic DMAP (5–10 mol%) to accelerate acetylation of sterically hindered secondary or tertiary alcohols.",
                "Friedel-Crafts Acylation: Requires stoichiometric Lewis acid (e.g., anhydrous AlCl3, BF3·OEt2, or FeCl3, typically 1.1–2.2 eq). Dissolve the aromatic substrate in anhydrous DCM or 1,2-dichloroethane, cool to 0 °C in an ice bath, and add Ac2O dropwise to control the exothermic reaction.",
                "Moisture Sensitivity & Inert Atmosphere: Ac2O is moisture-sensitive and rapidly hydrolyzes to acetic acid (AcOH) in ambient humidity. Carry out reactions under dry inert gas (N2 or Ar) using oven- or flame-dried glassware.",
                "Safety & Handling (Lachrymator): Strong lachrymator and corrosive vesicant with a sharp, vinegar-like vapor. Dispense exclusively inside an operational fume hood while wearing chemical-resistant nitrile gloves and eye protection."
            )
        )

        val silverNitrate = Reagent(
            name = "Silver Nitrate",
            formula = "AgNO3",
            category = "Substitution / Oxidation",
            description = "Reacts with alkyl halides to form silver halides and a carbocation. Facilitates SN1 reactions when a nucleophilic solvent (like water or alcohol) is present. Used in the Tollens reaction to oxidize aldehydes to carboxylic acids.",
            typicalReactions = listOf(
                "Substitution (SN1) of alkyl halides to alcohols (using H2O).",
                "Substitution (SN1) of alkyl halides to ethers (using MeOH).",
                "Tollens oxidation of aldehydes to carboxylic acids (using NH3, H2O)."
            ),
            labConditions = listOf(
                "Light Sensitivity & Storage: Highly light-sensitive; store solid crystals and aqueous stock solutions in opaque or amber glass bottles protected from ambient light. Solutions turn dark gray/black when exposed to light due to photochemical reduction to metallic silver nanoparticles.",
                "Precipitation Driving Force: Halide abstraction reactions are strongly driven thermodynamically by the instantaneous precipitation of insoluble silver halides (AgCl white, AgBr cream/pale yellow, AgI bright yellow; Ksp ~ 10⁻¹⁰ to 10⁻¹⁶). Use stoichiometric to slight excess (1.05–1.2 eq) AgNO3 in polar protic solvents (H2O, MeOH, EtOH) to accelerate SN1 ionization.",
                "Tollens Reagent Preparation: Prepare Tollens reagent freshly in situ before use. Dissolve AgNO3 in deionized water, add dilute NaOH (10%) dropwise to precipitate brown Ag2O, then add concentrated aqueous ammonia (NH4OH) dropwise until the precipitate barely redissolves, yielding the active diamminesilver(I) complex [Ag(NH3)2]⁺.",
                "Explosion & Safety Hazards: Never heat Tollens reagent dry or allow ammoniacal silver solutions to stand on the bench, as dangerously explosive silver nitride (Ag3N) and silver fulminate (AgCNO) precipitate over time. Destroy unused reagent immediately with dilute nitric acid (HNO3) or hydrochloric acid (HCl) prior to disposal.",
                "Skin Staining Prevention: Handle with clean nitrile gloves and avoid direct skin contact. Upon exposure to light, silver ions reduced on the skin epidermis form persistent dark brown or black elemental silver stains that cannot be washed off and only disappear as skin cells naturally shed."
            )
        )

        val silverOxide = Reagent(
            name = "Silver Oxide",
            formula = "Ag2O",
            category = "Oxidation / Base",
            description = "Used in the Tollens reaction to oxidize aldehydes to carboxylic acids (forming a silver mirror). Also acts as a base in the Hoffman elimination to form the less substituted alkene.",
            typicalReactions = listOf(
                "Tollens oxidation of aldehydes to carboxylic acids (using NH3, H2O).",
                "Acts as a base in Hoffman elimination."
            ),
            labConditions = listOf(
                "Mild Oxidizing Agent & Fresh Preparation: Functions as an exceptionally mild, chemoselective oxidant for aldehydes that leaves ketones, double bonds, and acid/base-sensitive protective groups intact. For synthetic preparations requiring high reactivity, prepare fresh Ag2O in situ by mixing aqueous AgNO3 and NaOH, collecting the dense brown-black precipitate by suction filtration, and washing thoroughly with deionized water and ethanol.",
                "Hofmann Elimination Protocol: Employed as an insoluble basic reagent. Stir an aqueous slurry or suspension of Ag2O vigorously with a quaternary ammonium iodide or bromide salt (R4N⁺ X⁻). AgX precipitates quantitatively, leaving quaternary ammonium hydroxide (R4N⁺ OH⁻) in solution. Subsequent filtration and gentle pyrolysis (100–150 °C) cleanly yields the less-substituted Hofmann alkene.",
                "Safety & Explosive Fulminate Mitigation: When generating Tollens reagent or contacting Ag2O with ammoniacal or amine solutions, do not store, evaporate, or leave the mixture unattended. Rapidly acidify all silver-ammonia residues with dilute mineral acid (dilute HNO3) immediately after testing to prevent the formation of shock-sensitive explosive silver fulminate and silver nitride.",
                "Heterogeneous Slurry Handling: Because Ag2O is practically insoluble in water and organic solvents, mechanical agitation (vigorous magnetic or overhead stirring) is essential for efficient interfacial reaction. Filter the reaction mixture through a pad of Celite to easily separate spent silver solids from product solutions."
            )
        )

        val aibn = Reagent(
            name = "AIBN [2,2'-Azobis(2-methylpropionitrile)]",
            formula = "C8H12N4 (or AIBN)",
            category = "Radical Initiator",
            description = "Acts as a free radical initiator. Upon heating, it decomposes to release nitrogen gas and two stabilized cyanoisopropyl radicals. Often used as an alternative to peroxides like benzoyl peroxide.",
            typicalReactions = listOf(
                "Free-radical halogenation of alkenes (e.g., anti-Markovnikov addition of HBr).",
                "Free-radical polymerizations.",
                "Radical reductions and dehalogenations (e.g., used alongside Tributyltin hydride)."
            ),
            labConditions = listOf(
                "Thermal Activation & Temperature Window: Requires gentle heating (typically 65–85 °C, half-life t₁/₂ ≈ 1 h at ~82 °C) or UV light irradiation to initiate homolytic cleavage of the azo linkage and liberate two stabilized cyanoisopropyl radicals.",
                "Off-Gassing & Pressure Hazards: Thermolysis quantitatively releases nitrogen gas (N2); reactions must be properly vented with a reflux condenser or gas bubbler and NEVER heated in a completely sealed, closed system without pressure relief.",
                "Cold Storage & Shelf-Life: Must be stored in a refrigerator (below 10 °C, ideally 2–4 °C) in an amber or opaque container away from light and sources of heat/sparks to prevent slow, spontaneous decomposition and volatile gas buildup.",
                "Toxicity & Handling: Toxic solid; handle with care inside an active fume hood wearing chemical-resistant gloves. Self-termination of initiator radicals generates tetramethylsuccinonitrile (TMSN), a toxic byproduct requiring dedicated chemical waste disposal."
            )
        )

        val aluminumBromide = Reagent(
            name = "Aluminum Bromide",
            formula = "AlBr3",
            category = "Lewis Acid / Electrophilic Aromatic Substitution",
            description = "Acts as a Lewis acid and a promoter for electrophilic aromatic substitution. Similar in reactivity to AlCl3, FeBr3, and FeCl3.",
            typicalReactions = listOf(
                "Electrophilic bromination of arenes to aryl halides (using Br2).",
                "Friedel-Crafts acylation of arenes to aryl ketones.",
                "Friedel-Crafts alkylation of arenes to alkyl arenes."
            ),
            labConditions = listOf(
                "Moisture Reactivity & Violent Hydrolysis: Extremely moisture-sensitive and violently hydrolyzes upon contact with water or humid air, generating dense clouds of corrosive, toxic hydrogen bromide (HBr) gas. Always handle in dry, hermetically sealed vessels.",
                "Inert Atmosphere Operations: Weigh, dispense, and transfer strictly under an inert atmosphere (dry Nitrogen or Argon) inside a glovebox or using anhydrous Schlenk techniques. Oven-dry all glassware (> 130 °C) prior to assembly.",
                "Temperature & Reaction Moderation: Highly exothermic when reacting with substrates and solvents (e.g., DCM, CS2). Cool the reaction mixture to 0 °C in an ice/salt bath before dropwise addition of AlBr3 solutions or liquid bromine.",
                "Safety & Corrosivity: Strongly corrosive; causes deep chemical burns upon contact with skin, eyes, or mucous membranes. Dispense exclusively in a fully certified chemical fume hood with acid-resistant gloves and face shield."
            )
        )

        val aluminumChloride = Reagent(
            name = "Aluminum Chloride",
            formula = "AlCl3",
            category = "Lewis Acid / Friedel-Crafts Catalyst",
            description = "A strong Lewis acid catalyst used extensively in the chlorination of aromatic compounds and Friedel-Crafts reactions. Also employed in the Meerwein-Ponndorf-Verley reduction.",
            typicalReactions = listOf(
                "Electrophilic chlorination of arenes to aryl halides (using Cl2).",
                "Friedel-Crafts acylation and alkylation of arenes.",
                "Meerwein-Ponndorf-Verley reduction (reduction of ketones/alcohols to aldehydes, typically run in alcohol solvents like ethanol or isopropanol)."
            ),
            labConditions = listOf(
                "Fuming Behavior & Water Reactivity: Anhydrous AlCl3 powder fumes vigorously upon exposure to moist air and reacts violently with liquid water, releasing suffocating hydrogen chloride (HCl) gas. Store in a desiccator or sealed inert container.",
                "Stoichiometry in Acylation vs Alkylation: While catalytic quantities (5–15 mol%) suffice for Friedel-Crafts alkylations and halogenations, Friedel-Crafts acylations require > 1.1–1.2 molar equivalents (stoichiometric excess) because AlCl3 forms an irreversible 1:1 complex with the carbonyl oxygen of both the acyl chloride and ketone product.",
                "Quenching & Acidic Aqueous Workup: Carefully quench acylation mixtures by pouring slowly into a well-stirred mixture of crushed ice and concentrated hydrochloric acid (e.g., 10–15% aqueous HCl). The acid prevents precipitation of gelatinous aluminum hydroxide emulsions and cleanly partitions aluminum salts into the aqueous layer.",
                "Atmosphere & Quality Control: Handle under inert gas (N2 or Ar). Ensure the catalyst is an anhydrous, free-flowing pale-yellow or white powder; clumped or gray reagent indicates substantial hydrolysis into catalytically inactive basic salts."
            )
        )

        val boronTrifluoride = Reagent(
            name = "Boron Trifluoride",
            formula = "BF3",
            category = "Lewis Acid",
            description = "A strong Lewis acid. Commonly used for the formation of thioacetals from ketones or aldehydes with thiols.",
            typicalReactions = listOf(
                "Conversion of ketones/aldehydes to thioacetals (activates the carbonyl oxygen towards sulfur attack)."
            ),
            labConditions = listOf(
                "Liquid Etherate Complex (BF3·OEt2): Because pure BF3 is an extremely toxic, suffocating gas, it is almost universally handled on the bench as the stabilized liquid etherate complex (BF3·OEt2, ~46–48% BF3). Dispense strictly via dry syringe or cannula.",
                "Moisture Sensitivity & Fuming: Highly moisture-sensitive and fumes copiously in ambient humid air, releasing toxic, corrosive HF and fluoroboric acid vapors. Reacts exothermically with water.",
                "Inert Atmosphere Operations: Conduct all reactions under an inert atmosphere (dry Argon or Nitrogen) using oven- or flame-dried glassware and anhydrous solvents (e.g., DCM, Et2O, or toluene).",
                "Quench & Glassware Etching: Prolonged contact with BF3 slowly etches ground-glass joints and quartz glassware. Safely quench reaction mixtures by slow addition of cold saturated aqueous sodium bicarbonate (NaHCO3) at 0 °C to neutralize acidic fluoroborate species."
            )
        )

        val borane = Reagent(
            name = "Borane",
            formula = "BH3",
            category = "Hydroboration Reagent / Reducing Agent",
            description = "Used for the anti-Markovnikov, syn-addition hydroboration of alkenes and alkynes.",
            typicalReactions = listOf(
                "Hydroboration-oxidation of alkenes to anti-Markovnikov alcohols (requires NaOH, H2O2 for the oxidation step).",
                "Hydroboration-oxidation of terminal alkynes to aldehydes (via unstable enol intermediate tautomerization)."
            ),
            labConditions = listOf(
                "Stabilized Liquid Solutions: Uncomplexed borane dimerizes into diborane (B2H6), an intensely toxic and pyrophoric gas. In the laboratory, it is used exclusively as commercially available solutions in THF (BH3·THF, 1.0 M) or dimethyl sulfide (BH3·SMe2 / BMS, ~10 M; note: BMS possesses an extremely penetrating, foul sulfide odor).",
                "Anhydrous & Inert Technique: Highly pyrophoric when concentrated; reacts vigorously with atmospheric moisture and protic solvents to release flammable hydrogen gas (H2). Must be maintained strictly anhydrous under an inert Nitrogen/Argon blanket.",
                "Exothermic Alkaline Oxidation Quench: The subsequent oxidation stage utilizing alkaline hydrogen peroxide (aqueous 3 M NaOH followed by 30% H2O2) is fiercely exothermic: maintain reaction temperature at 0 °C with an ice bath and add H2O2 dropwise with rapid mechanical/magnetic stirring.",
                "Storage Precautions: Store BH3·THF refrigerated (2–8 °C) under inert gas, as it slowly decomposes over time by ether cleavage. BH3·SMe2 offers superior room-temperature shelf stability but must only be handled inside a certified fume hood."
            )
        )

        val bromine = Reagent(
            name = "Bromine",
            formula = "Br2",
            category = "Halogenation / Electrophilic Addition",
            description = "A versatile reagent used for bromination of alkenes, alkynes, aromatics, enols, enolates, and alkanes (under light). Also promotes the Hoffmann rearrangement of amides to amines and the Haloform reaction.",
            typicalReactions = listOf(
                "Electrophilic addition to alkenes/alkynes forming vicinal dibromides (or halohydrins in H2O).",
                "Electrophilic aromatic substitution (requires Lewis acid like FeBr3).",
                "Hoffmann rearrangement of amides to amines.",
                "Alpha-bromination of ketones and enolates.",
                "Radical halogenation of alkanes (initiated by light/hv)."
            ),
            labConditions = listOf(
                "High Volatility & Vapor Inhalation Hazard: Dense, dark red-brown liquid (density ~3.1 g/mL) with an exceptionally high vapor pressure that emits suffocating, corrosive reddish fumes at room temperature. Always handle exclusively within a certified high-velocity chemical fume hood.",
                "Protective Equipment & Material Compatibility: Severe vesicant that causes immediate, painful chemical burns on skin and tissue. Standard thin disposable nitrile gloves offer only momentary breakthrough protection (< 5 min); wear heavy SilverShield/4H gloves, neoprene, or double nitrile gloves, along with safety splash goggles and a face shield.",
                "Dispensing & Dilution Technique: Avoid dispensing pure Br2 with plastic pipettes or syringes (bromine dissolves or attacks most polymers). Use clean glass Pasteur pipettes with rubber bulbs or glass Hamilton syringes. Reactions are commonly conducted using pre-measured dilute solutions in dry DCM, chloroform, glacial acetic acid, or saturated bromine water.",
                "Quenching & Spill Mitigation: Always keep a freshly prepared 10% aqueous sodium thiosulfate (Na2S2O3) or sodium bisulfite (NaHSO3) solution ready at the bench to rapidly decolorize and reduce excess bromine spills and reaction residues to benign bromide ions."
            )
        )

        val brosylChloride = Reagent(
            name = "p-Bromobenzenesulfonyl chloride",
            formula = "BsCl (C6H4BrClO2S)",
            category = "Leaving Group Activation",
            description = "Used to convert alcohols into alkyl brosylates, which are excellent leaving groups for subsequent SN1/SN2 or elimination reactions. Practically interchangeable with TsCl and MsCl.",
            typicalReactions = listOf(
                "Conversion of alcohols into alkyl brosylates (requires a weak base to mop up HCl)."
            ),
            labConditions = listOf(
                "Solid Reagent & Moisture Sensitivity: Crystalline solid with high stability, but moisture-sensitive; exposure to ambient humidity slowly hydrolyzes it into p-bromobenzenesulfonic acid and corrosive HCl gas. Store in a tightly capped container placed inside a desiccator.",
                "Solvent & Base Stoichiometry: Typically dissolved in anhydrous DCM, chloroform, or neat anhydrous pyridine. Employ stoichiometric to slight excess (1.2–2.0 eq) of an organic amine base such as dry pyridine, Triethylamine (TEA), or Diisopropylethylamine (DIPEA) to neutralize the stoichiometric HCl byproduct as an insoluble pyridinium or ammonium chloride salt.",
                "Catalytic Acceleration (DMAP): Add catalytic 4-(dimethylamino)pyridine (DMAP, 5–10 mol%) to facilitate rapid activation of sterically hindered secondary or primary alcohols at 0 °C to room temperature.",
                "Aqueous Acidic Workup: Upon reaction completion, quench and wash the organic layer sequentially with cold dilute mineral acid (e.g., 1 M HCl or 10% aqueous citric acid) to extract residual amine bases and pyridinium salts, followed by saturated aqueous NaHCO3 and brine to yield pristine alkyl brosylate."
            )
        )

        val dcc = Reagent(
            name = "DCC (N,N'-dicyclohexylcarbodiimide)",
            formula = "C13H22N2",
            category = "Coupling Reagent / Dehydration",
            description = "Primarily used for the synthesis of amides from amines and carboxylic acids, and esters from alcohols. It functions as a powerful dehydration reagent.",
            typicalReactions = listOf(
                "Formation of amides from carboxylic acids and amines.",
                "Steglich esterification (with catalytic DMAP)."
            ),
            labConditions = listOf(
                "Allergenic Sensitizer: Potent skin sensitizer and severe allergen; handle with strict PPE (gloves, coat, goggles).",
                "Byproduct Removal: The byproduct, dicyclohexylurea (DCU), is largely insoluble in most organic solvents and is typically removed by filtration.",
                "Additive Usage: Often replaced by EDC in modern labs due to EDC's water-soluble byproduct; use catalytic DMAP for esterification or HOBt to minimize racemization.",
                "Reaction Conditions: Run in anhydrous DCM or DMF at 0 °C to room temperature."
            )
        )

        val dimethylSulfide = Reagent(
            name = "Dimethyl Sulfide",
            formula = "C2H6S (or Me2S)",
            category = "Reducing Agent",
            description = "Used primarily in the reductive workup of ozonolysis to reduce the intermediate ozonide to aldehydes or ketones. During this process, DMS is oxidized to dimethyl sulfoxide (DMSO).",
            typicalReactions = listOf(
                "Reductive workup for ozonolysis of alkenes."
            ),
            labConditions = listOf(
                "Odor Control: Extremely foul and pungent odor (smells like rotting cabbage/garlic). MUST be handled in a well-ventilated fume hood.",
                "Flammability: Highly flammable and volatile liquid (b.p. 37 °C). Keep tightly sealed when not in use away from heat sources.",
                "Ozonide Workup: Add slowly to cold (-78 °C) ozonolysis mixture and allow to warm gradually to room temperature.",
                "Deodorization: Clean all glassware and syringes with dilute aqueous bleach (NaOCl) to oxidize lingering DMS to odorless DMSO."
            )
        )

        val diazomethane = Reagent(
            name = "Diazomethane",
            formula = "CH2N2",
            category = "Alkylation / Carbene Precursor",
            description = "Used to cleanly convert carboxylic acids into methyl esters, for cyclopropanation of alkenes, and to extend carboxylic acids by one carbon via the Wolff rearrangement.",
            typicalReactions = listOf(
                "Conversion of carboxylic acids to methyl esters (produces N2 gas).",
                "Cyclopropanation of alkenes.",
                "Wolff Rearrangement (homologation of carboxylic acids)."
            ),
            labConditions = listOf(
                "Glassware Safety: Highly toxic and sensitive yellow gas. MUST be prepared using specialized glassware with polished (Clear-Seal) joints—never use ground-glass joints, as rough surfaces can trigger detonation.",
                "In Situ Preparation: Usually prepared fresh in situ as a dilute ethereal solution behind a blast shield in a certified fume hood.",
                "Environmental Control: Avoid strong light and heat; maintain solutions chilled at 0 °C to -20 °C.",
                "Safe Quenching: Quench residual reagent by slow dropwise addition of dilute acetic acid until nitrogen evolution ceases and the solution decolorizes."
            )
        )

        val deuteriumReagents = Reagent(
            name = "Deuterium (Heavy Hydrogen Reagents)",
            formula = "D (e.g., D2O, NaBD4, BD3)",
            category = "Isotopic Labeling",
            description = "Deuterium is the heavy isotope of hydrogen. Reagents containing deuterium are used to introduce a \"label\" into molecules for examining stereochemistry and reaction mechanisms via 1H/2H NMR or Mass Spectrometry.",
            typicalReactions = listOf(
                "Quenching organometallic reagents (Grignards, enolates, alkynyl anions) with D2O.",
                "Deuteroboration of alkenes using BD3.",
                "Reduction of ketones/aldehydes using NaBD4 or LiAlD4."
            ),
            labConditions = listOf(
                "Hygroscopic Sensitivity: Reagents like D2O are highly hygroscopic; they readily exchange D for H with moisture in ambient air.",
                "Inert Storage: Must be kept strictly sealed under inert atmosphere to maintain isotopic purity.",
                "Glassware Preparation: Glassware should ideally be flame-dried or oven-dried (>120 °C) to remove residual surface H2O.",
                "Handling: Handle deuterated reducing agents (NaBD4, LiAlD4) under anhydrous conditions matching standard hydride protocols."
            )
        )

        val dibalH = Reagent(
            name = "DIBAL-H (Di-isobutyl aluminum hydride)",
            formula = "[(CH3)2CHCH2]2AlH (or i-Bu2AlH)",
            category = "Reduction",
            description = "A strong, bulky reducing agent. Its steric hindrance allows it to selectively reduce esters and nitriles to aldehydes at low temperatures without further reduction to alcohols. It can also reduce ketones, aldehydes, amides, and acyl halides.",
            typicalReactions = listOf(
                "Selective reduction of esters to aldehydes (at -70 °C).",
                "Reduction of nitriles to aldehydes (via imine hydrolysis).",
                "Reduction of ketones/aldehydes to alcohols."
            ),
            labConditions = listOf(
                "Air & Moisture Sensitivity: Extremely moisture and air-sensitive (pyrophoric in concentrated forms). Commonly sold as a 1.0 M solution in hexanes, toluene, or DCM.",
                "Inert Transfer: Must be transferred via syringe techniques under inert atmosphere (N2/Argon).",
                "Cryogenic Control: Reactions are typically run at -78 °C (dry ice/acetone bath) to prevent over-reduction to primary alcohols.",
                "Quenching: Quench carefully, often using the Fieser method or Rochelle's salt (potassium sodium tartrate) to break up gelatinous aluminum emulsions."
            )
        )

        val dessMartinPeriodinane = Reagent(
            name = "Dess-Martin Periodinane (DMP)",
            formula = "C11H13IO8",
            category = "Oxidation",
            description = "A mild and highly selective oxidizing agent. It oxidizes primary alcohols to aldehydes (stopping at the aldehyde stage) and secondary alcohols to ketones. Often preferred over chromium-based oxidants due to milder conditions and lower toxicity.",
            typicalReactions = listOf(
                "Selective oxidation of primary alcohols to aldehydes.",
                "Oxidation of secondary alcohols to ketones."
            ),
            labConditions = listOf(
                "Shock Sensitivity: A shock-sensitive and potentially explosive solid when heated >130 °C. Handle with care using a plastic spatula (avoid metal spatulas).",
                "Moisture Sensitivity: Moisture sensitive; reactions are usually run in anhydrous DCM at room temperature.",
                "Neutral Reaction Medium: Ideal for acid-labile or base-sensitive substrates as it operates under neutral, non-acidic conditions.",
                "Workup & Filtration: The byproduct (an iodinane) can usually be separated by filtering through a pad of silica gel or basic alumina, or via aqueous sodium thiosulfate/bicarbonate workup."
            )
        )

        val ironMetal = Reagent(
            name = "Iron",
            formula = "Fe",
            category = "Reduction",
            description = "Used as a reducing agent. In the presence of a strong acid (such as HCl), it effectively reduces nitro groups to primary amines (Bechamp reduction). Similar in reactivity to Tin (Sn) and Zinc (Zn) for this purpose.",
            typicalReactions = listOf(
                "Reduction of nitroarenes to anilines (e.g., nitrobenzene to aniline)."
            ),
            labConditions = listOf(
                "Surface Area: Typically used as iron powder or iron filings to maximize the surface area.",
                "Hydrogen Generation: The reaction with HCl generates Hydrogen gas (H2), so it must be properly vented in a fume hood.",
                "Sludge Mitigation: The post-reaction workup can be notorious for forming thick, difficult-to-filter \"iron sludge\" (iron oxides/hydroxides); filtration through a pad of Celite is highly recommended.",
                "Basification: Basify the aqueous layer after filtering to extract the free aniline amine into organic solvent."
            )
        )

        val ironBromide = Reagent(
            name = "Iron(III) Bromide",
            formula = "FeBr3",
            category = "Lewis Acid / Electrophilic Aromatic Substitution",
            description = "A Lewis acid that promotes electrophilic aromatic substitution by coordinating to halogens and increasing their electrophilicity.",
            typicalReactions = listOf(
                "Electrophilic bromination of arenes to aryl bromides.",
                "Friedel-Crafts acylation and alkylation."
            ),
            labConditions = listOf(
                "Moisture Sensitivity: Highly moisture-sensitive and hygroscopic.",
                "In Situ Generation: Because pure anhydrous FeBr3 is difficult to store, it is very frequently generated \"in situ\" in the reaction flask by adding a catalytic amount of iron powder to liquid bromine.",
                "Inert Atmosphere: Must be handled under anhydrous conditions to prevent catalyst deactivation.",
                "Acid Byproduct: Evolution of corrosive HBr gas occurs during electrophilic aromatic substitution; use an alkaline scrubber."
            )
        )

        val ironChloride = Reagent(
            name = "Iron(III) Chloride",
            formula = "FeCl3",
            category = "Lewis Acid / Electrophilic Aromatic Substitution",
            description = "A strong Lewis acid used to promote the chlorination of aromatic compounds as well as Friedel-Crafts alkylation and acylation reactions. Used over FeBr3 for chlorinations to avoid halide scrambling.",
            typicalReactions = listOf(
                "Electrophilic chlorination of arenes to aryl chlorides.",
                "Friedel-Crafts acylation and alkylation."
            ),
            labConditions = listOf(
                "Hygroscopic Deactivation: Extremely hygroscopic. If left in open air, it will rapidly absorb moisture to form a yellow-brown hexahydrate (FeCl3·6H2O), which is completely inactive as a Lewis acid catalyst for Friedel-Crafts reactions.",
                "Storage: The anhydrous form (usually a dark, almost black powder) must be stored in a desiccator and handled quickly or under inert gas.",
                "Corrosiveness: Aqueous solutions are highly acidic and corrosive; avoid skin contact and use appropriate chemical PPE.",
                "Halide Pairing: Preferred over FeBr3 for chlorinations to strictly avoid halogen exchange or scrambling."
            )
        )

        val grignardReagents = Reagent(
            name = "Grignard Reagents (Organomagnesiums)",
            formula = "R-Mg-X (X = Cl, Br, I)",
            category = "Organometallic / C-C Bond Formation",
            description = "Extremely powerful nucleophiles and very strong bases. The C-Mg bond is heavily polarized towards carbon, allowing them to react with a wide variety of electrophiles (carbonyls, epoxides, CO2) to build complex carbon frameworks.",
            typicalReactions = listOf(
                "Addition to aldehydes/ketones to yield 2°/3° alcohols (requires acidic workup).",
                "Double addition to esters and acyl halides yielding 3° alcohols.",
                "Regioselective ring-opening of epoxides at the less substituted carbon.",
                "Carboxylation with solid CO2 (dry ice) to form carboxylic acids."
            ),
            labConditions = listOf(
                "Anhydrous Setup: MUST be prepared and handled under strictly anhydrous and inert conditions (N2/Argon) using flame-dried glassware. Even trace amounts of water or acidic protons will violently quench the reagent.",
                "Solvent Choice: Typically prepared in dry ethereal solvents (Diethyl ether or THF), which coordinate to and stabilize the magnesium atom.",
                "Initiation: Initiation of the Mg turnings can be sluggish and may require a crystal of iodine, a few drops of 1,2-dibromoethane, or sonication to remove the unreactive oxide layer.",
                "Workup: Quench carefully with saturated aqueous ammonium chloride (NH4Cl) to prevent forming thick magnesium hydroxide gels."
            )
        )

        val hydrogen = Reagent(
            name = "Hydrogen",
            formula = "H2",
            category = "Reduction / Hydrogenation",
            description = "Used for the reduction of multiple bonds (alkenes, alkynes, arenes) and reducible functional groups (nitro groups, nitriles, imines) in concert with metal catalysts such as Pd/C, Pt, or Lindlar's catalyst.",
            typicalReactions = listOf(
                "Hydrogenation of alkenes and alkynes to alkanes.",
                "Lindlar reduction of alkynes to cis-alkenes.",
                "Reduction of nitro groups and nitriles to primary amines."
            ),
            labConditions = listOf(
                "Flammability: EXTREMELY FLAMMABLE GAS. Typically delivered from a high-pressure gas cylinder or used via a hydrogen balloon for small-scale benchtop reactions.",
                "Pyrophoric Catalysts: Requires a heterogeneous metal catalyst (e.g., Pd/C), which can be highly pyrophoric (catches fire in air), especially when dry or during the filtration of the reaction mixture.",
                "Oxygen Exclusion: Strict exclusion of oxygen and sparks is mandatory.",
                "Filtration Safety: Do not allow catalyst filter pads to suck dry; quench with water or keep wet under solvent."
            )
        )

        val anhydrousAcid = Reagent(
            name = "Anhydrous Acid (Proton Source)",
            formula = "H+ (e.g., TsOH, H2SO4)",
            category = "Acid / Catalyst",
            description = "A shorthand representation for a dry, water-free acid. Used to make neutral species (like alcohols) into better leaving groups (for dehydration/substitution) and to protonate carbonyls, making them more electrophilic and reactive towards nucleophiles.",
            typicalReactions = listOf(
                "Acid-catalyzed dehydration of alcohols.",
                "Activation of carbonyls for nucleophilic attack.",
                "Non-aqueous acidic workup."
            ),
            labConditions = listOf(
                "Acid-Specific Handling: Conditions depend heavily on the specific acid used. Solid acids like p-Toluenesulfonic acid (TsOH) are hygroscopic and must be stored dry.",
                "Corrosive Liquid Acids: Concentrated liquid acids (like pure H2SO4) are extremely corrosive, react exothermically with ambient moisture, and cause severe chemical burns.",
                "PPE: Handle with appropriate PPE (heavy gloves, goggles, face shield) inside a fume hood.",
                "Equilibrium Driving: Often used with Dean-Stark water removal to push dehydration and esterification reactions to completion."
            )
        )

        val aqueousAcid = Reagent(
            name = "Aqueous Acid (Hydronium Ion)",
            formula = "H3O+",
            category = "Acid / Hydrolysis",
            description = "A generic term representing an acid dissolved in water. It is heavily utilized for hydrolysis reactions and as the standard \"acidic workup\" to quench reactions and protonate anionic intermediates (like alkoxides formed from Grignard or hydride additions).",
            typicalReactions = listOf(
                "Acidic workup to yield neutral compounds from anions.",
                "Hydration of alkenes to yield alcohols.",
                "Hydrolysis of esters, amides, nitriles, and acetals.",
                "Acid-catalyzed opening of epoxides to trans-diols."
            ),
            labConditions = listOf(
                "Dilution Safety: Generally prepared by adding a strong mineral acid (e.g., HCl, H2SO4) to water.",
                "Safety Rule: SAFETY RULE: ALWAYS add acid to water slowly, never water to acid, to prevent rapid boiling and highly dangerous splashing.",
                "Protection: Corrosive; standard PPE is required.",
                "Disposal: Acidic waste must be properly neutralized before disposal."
            )
        )

        val hydrobromicAcid = Reagent(
            name = "Hydrobromic Acid",
            formula = "HBr",
            category = "Hydrohalogenation / Acid",
            description = "A strong acid used to add bromine across double and triple bonds, and to convert alcohols to alkyl bromides. Uniquely among hydrogen halides, HBr can undergo anti-Markovnikov addition to alkenes when peroxides (free radicals) are present.",
            typicalReactions = listOf(
                "Markovnikov hydrohalogenation of alkenes and alkynes.",
                "Anti-Markovnikov hydrohalogenation of alkenes (requires peroxides/light).",
                "Conversion of 1°, 2°, and 3° alcohols to alkyl bromides."
            ),
            labConditions = listOf(
                "Toxicity & Corrosiveness: Corrosive and highly toxic. Commonly used as a concentrated aqueous solution (48% w/w) or as a solution in glacial acetic acid (33% w/w) for organic synthesis.",
                "Fuming Vapors: Fumes profusely in moist air; must be handled in a well-ventilated fume hood with thick nitrile or neoprene gloves.",
                "Radical vs Polar Addition: Add organic peroxides for anti-Markovnikov addition; thoroughly exclude peroxides and oxygen for pure Markovnikov addition.",
                "Spill Control: Neutralize spills carefully with sodium bicarbonate."
            )
        )

        val hydrochloricAcid = Reagent(
            name = "Hydrochloric Acid",
            formula = "HCl",
            category = "Hydrohalogenation / Acid",
            description = "A strong acid used for the Markovnikov addition of chlorine to alkenes and alkynes, and for converting alcohols into alkyl chlorides.",
            typicalReactions = listOf(
                "Markovnikov hydrohalogenation of alkenes and alkynes.",
                "Conversion of alcohols to alkyl chlorides (often requires ZnCl2 as a catalyst for 1° and 2° alcohols, known as Lucas reagent).",
                "General strong acid catalysis and acidic workups."
            ),
            labConditions = listOf(
                "Vapors & Inhalation: Extremely corrosive and pungent. Often utilized as a concentrated aqueous solution (37% w/w, fuming HCl).",
                "Anhydrous Formats: For anhydrous reactions, HCl gas dissolved in organic solvents (like HCl in dioxane, diethyl ether, or methanol) is preferred.",
                "PPE: Inhalation of vapors causes severe respiratory tract irritation. Always work in a fume hood and wear safety goggles.",
                "Lucas Reagent Prep: When preparing Lucas reagent, dissolve anhydrous ZnCl2 into conc. HCl with ice cooling to absorb the strong exotherm."
            )
        )

        val chromicAcid = Reagent(
            name = "Chromic Acid",
            formula = "H2CrO4",
            category = "Oxidation",
            description = "A very strong oxidizing agent. Usually formed in situ (e.g., Jones Reagent) by adding sulfuric acid to dichromate salts (Na2Cr2O7 or K2Cr2O7). Oxidizes secondary alcohols to ketones, and primary alcohols all the way to carboxylic acids.",
            typicalReactions = listOf(
                "Oxidation of secondary alcohols to ketones.",
                "Oxidation of primary alcohols to carboxylic acids."
            ),
            labConditions = listOf(
                "Toxicity & Carcinogenicity: WARNING: Contains Hexavalent Chromium (Cr(VI)), which is a known severe human carcinogen and highly toxic.",
                "Acidic Media: Reactions run in strongly acidic aqueous conditions.",
                "Hazardous Waste: All chromium waste must be strictly segregated, often reduced to less toxic Cr(III) before final hazardous waste disposal.",
                "PPE: Handle only in a fume hood with proper PPE."
            )
        )

        val mercuricAcetate = Reagent(
            name = "Mercuric Acetate",
            formula = "Hg(OAc)2",
            category = "Electrophilic Addition / Oxymercuration",
            description = "Used for the oxymercuration of alkenes and alkynes. It allows for the Markovnikov addition of water or alcohols across a double bond without carbocation rearrangements. The mercury is subsequently removed (demercuration) using a reducing agent like NaBH4.",
            typicalReactions = listOf(
                "Oxymercuration-demercuration of alkenes to Markovnikov alcohols (with H2O then NaBH4).",
                "Conversion of alkenes to ethers (using an alcohol solvent then NaBH4).",
                "Conversion of alkynes to ketones."
            ),
            labConditions = listOf(
                "Neurotoxicity: HIGHLY TOXIC. Mercury compounds can be absorbed through the skin and are severe neurotoxins.",
                "PPE: Must be handled with double gloves in a fume hood.",
                "Demercuration Byproduct: The demercuration step with NaBH4 generates elemental mercury (Hg(0)) as a dense, toxic liquid metal precipitate.",
                "Containment: Requires highly specialized hazardous waste containment."
            )
        )

        val mercuricSulfate = Reagent(
            name = "Mercuric Sulfate",
            formula = "HgSO4",
            category = "Hydration / Lewis Acid",
            description = "Acts as a Lewis acid catalyst. In the presence of aqueous acid (e.g., H2SO4 in H2O), it promotes the rapid Markovnikov hydration (oxymercuration) of alkynes to form enols, which quickly tautomerize into stable ketones.",
            typicalReactions = listOf(
                "Hydration of alkynes to form ketones (Markovnikov addition)."
            ),
            labConditions = listOf(
                "Toxicity: HIGHLY TOXIC mercury salt.",
                "Acid Synergy: Often used in conjunction with strong, corrosive acids (like sulfuric acid). Causes severe irritation or burns on contact.",
                "No Drain Disposal: Mercury waste must never be poured down the drain; it requires strict heavy-metal waste segregation and disposal.",
                "Catalytic Loading: Requires only small catalytic amounts (typically 5–10 mol%) to promote rapid hydration."
            )
        )

        val hydroiodicAcid = Reagent(
            name = "Hydroiodic Acid",
            formula = "HI",
            category = "Hydrohalogenation / Acid / Ether Cleavage",
            description = "A very strong acid (stronger than HCl and HBr). It adds across alkenes and alkynes (Markovnikov selectivity), converts alcohols to alkyl iodides, and is particularly useful for the acidic cleavage of ethers.",
            typicalReactions = listOf(
                "Markovnikov hydrohalogenation of alkenes and alkynes.",
                "Conversion of alcohols to alkyl iodides.",
                "Cleavage of ethers into alcohols and alkyl iodides (excess HI yields two equivalents of alkyl iodide)."
            ),
            labConditions = listOf(
                "Toxicity & Corrosiveness: Extremely corrosive and toxic. Usually supplied as a concentrated aqueous solution (57% w/w).",
                "Light Sensitivity: Fresh HI is colorless but rapidly turns deep brown/dark red upon exposure to light and air due to oxidation to Iodine (I2).",
                "Stabilization: Can be stabilized with hypophosphorous acid.",
                "PPE: Always handle in a fume hood wearing thick gloves."
            )
        )

        val periodicAcid = Reagent(
            name = "Periodic Acid",
            formula = "HIO4 (often exists as orthoperiodic acid, H5IO6)",
            category = "Oxidation / Cleavage",
            description = "A strong, highly selective oxidizing agent. It is most commonly used for the oxidative cleavage of vicinal (1,2-) diols to yield the corresponding aldehydes or ketones. Reacts similarly to Lead(IV) acetate (Pb(OAc)4) or Sodium periodate (NaIO4).",
            typicalReactions = listOf(
                "Oxidative cleavage of 1,2-diols (vicinal diols) to aldehydes/ketones."
            ),
            labConditions = listOf(
                "Oxidizer Hazard: Strong oxidizer. Often used as a white crystalline solid (H5IO6) or an aqueous solution.",
                "Solvents: Reactions are typically run in aqueous mixtures (like THF/water).",
                "Exotherm Control: Care must be taken not to mix with easily oxidizable organic materials (like alcohols other than the intended substrate) in high concentrations to avoid vigorous exothermic reactions.",
                "Storage: Keep cool and tightly capped protected from moisture and light."
            )
        )

        val nitrousAcid = Reagent(
            name = "Nitrous Acid",
            formula = "HONO (or HNO2)",
            category = "Diazotization",
            description = "Primarily used to convert primary aromatic amines into diazonium salts (which are key intermediates for Sandmeyer reactions and azo dyes).",
            typicalReactions = listOf(
                "Conversion of aromatic amines to diazonium salts."
            ),
            labConditions = listOf(
                "Instability: Nitrous acid is unstable and cannot be stored. It MUST be prepared freshly in situ, typically by slowly adding a cold aqueous solution of Sodium Nitrite (NaNO2) to an amine dissolved in strong aqueous acid (like HCl or H2SO4).",
                "Cryogenic Control: The reaction must be kept strictly cold (usually 0-5 °C in an ice bath) because diazonium salts can explosively decompose and release N2 gas at higher temperatures.",
                "Immediate Use: Keep in cold solution; never attempt to isolate dry diazonium salts.",
                "Ventilation: Handle in a fume hood to vent any trace nitrous gas (NOx)."
            )
        )

        val nitricAcid = Reagent(
            name = "Nitric Acid",
            formula = "HNO3",
            category = "Nitration / Oxidation",
            description = "A strong mineral acid and powerful oxidizing agent. Used to nitrate aromatic rings (often mixed with sulfuric acid to generate the reactive nitronium ion, NO2+). It can also oxidize primary alcohols and aldehydes to carboxylic acids.",
            typicalReactions = listOf(
                "Electrophilic aromatic substitution (Nitration) of arenes to nitroarenes.",
                "Oxidation of aldehydes and primary alcohols to carboxylic acids (often used in carbohydrate chemistry)."
            ),
            labConditions = listOf(
                "Extreme Corrosiveness: Extremely corrosive and a very strong oxidizer. Commonly used as \"concentrated\" (68-70%) or \"fuming\" (>90%) nitric acid.",
                "Explosion Risk: Reacts violently with many organic solvents (NEVER mix concentrated nitric acid with ethanol or acetone as it can explode).",
                "Nitrating Mixture: Mixing with concentrated sulfuric acid creates \"nitrating mixture,\" which is extremely dangerous and generates significant heat.",
                "PPE: Handle only in a fume hood with thick gloves and a face shield."
            )
        )

        val hydrogenPeroxide = Reagent(
            name = "Hydrogen Peroxide",
            formula = "H2O2",
            category = "Oxidation",
            description = "A strong oxidant. Used extensively in the second step of hydroboration to convert C-B bonds into C-OH bonds. It is also used for the oxidative workup of ozonolysis, converting intermediate ozonides and aldehydes into carboxylic acids.",
            typicalReactions = listOf(
                "Oxidation step in hydroboration-oxidation (requires NaOH base).",
                "Oxidative workup in ozonolysis (yields carboxylic acids)."
            ),
            labConditions = listOf(
                "Concentration & Vented Storage: Typically used as a 30% aqueous solution in organic synthesis. It is a strong oxidizer and can degrade slowly, releasing oxygen gas (store in vented caps in a fridge).",
                "Exotherm Management: The reaction of H2O2 with organoboranes is highly exothermic; the peroxide must be added dropwise with careful cooling (ice bath) to prevent the reaction from boiling over.",
                "Metal Contact Warning: Avoid contact with transition metals, which catalytically decompose it into oxygen and water, sometimes explosively.",
                "PPE: Wear heavy chemical gloves, safety glasses, and lab coat."
            )
        )

        val phosphoricAcid = Reagent(
            name = "Phosphoric Acid",
            formula = "H3PO4",
            category = "Acid / Dehydration",
            description = "A moderately strong acid. Its conjugate base is a very poor nucleophile, making phosphoric acid an excellent choice for acid-catalyzed elimination (E1) reactions, such as the dehydration of alcohols to alkenes, without competing substitution.",
            typicalReactions = listOf(
                "Acid-catalyzed dehydration of alcohols to alkenes (with heat)."
            ),
            labConditions = listOf(
                "Form: Typically supplied as a thick, viscous 85% aqueous syrup.",
                "Safety & Non-Oxidizing: While corrosive, it is generally safer, less oxidizing, and less prone to causing severe charring compared to concentrated sulfuric acid.",
                "PPE: Still requires standard PPE and careful handling.",
                "Distillation: Commonly combined with direct distillation to isolate the alkene overhead as it forms."
            )
        )

        val sulfuricAcid = Reagent(
            name = "Sulfuric Acid",
            formula = "H2SO4",
            category = "Acid / Dehydration",
            description = "A very strong mineral acid. Like phosphoric acid, its conjugate base (HSO4-) is a poor nucleophile, making it ideal for elimination reactions. Also used as a general strong acid catalyst in esterifications and nitrations.",
            typicalReactions = listOf(
                "Acid-catalyzed dehydration of alcohols to alkenes (with heat).",
                "Fischer esterification catalyst.",
                "Nitration of aromatics (when mixed with HNO3)."
            ),
            labConditions = listOf(
                "Extreme Corrosiveness: EXTREMELY CORROSIVE dense, oily liquid. A powerful dehydrating agent that will instantly char organic matter (including skin) upon contact.",
                "Dilution Safety Rule: CRITICAL SAFETY RULE: ALWAYS add acid slowly to water with stirring; NEVER add water to concentrated acid to prevent explosive boiling.",
                "Violent Exotherm: Dissolving concentrated H2SO4 in water is violently exothermic.",
                "PPE: Use heavy chemical-resistant gloves, face shield, and lab apron."
            )
        )

        val iodine = Reagent(
            name = "Iodine",
            formula = "I2",
            category = "Halogenation / Electrophilic Addition",
            description = "A mild electrophile (due to a weak I-I bond). It reacts with carbon-carbon multiple bonds and enols/enolates. It is the key reagent in the haloform (iodoform) reaction to convert methyl ketones into carboxylic acids.",
            typicalReactions = listOf(
                "Electrophilic addition to alkenes to form vicinal diiodides or iodohydrins.",
                "Alpha-iodination of ketones.",
                "Iodoform reaction (methyl ketones to carboxylic acids yielding solid CHI3)."
            ),
            labConditions = listOf(
                "Sublimation & Vapors: Dark purple/black crystalline solid that readily sublimates into a toxic, irritating purple vapor. Must be handled in a fume hood.",
                "Stains: It aggressively stains skin, clothing, and glassware a dark brown color (stains can be neutralized/washed with sodium thiosulfate solution).",
                "Corrosion: Corrosive to metals; handle with plastic, glass, or Teflon spatulas.",
                "Disposal: Quench elemental iodine with aqueous sodium thiosulfate before disposal."
            )
        )

        val potassiumPermanganate = Reagent(
            name = "Potassium Permanganate",
            formula = "KMnO4",
            category = "Oxidation / Cleavage",
            description = "A very strong, deeply colored oxidizing agent. Its reactivity is highly dependent on conditions. It can perform syn-dihydroxylation of alkenes, oxidatively cleave alkenes, oxidize alcohols to ketones/carboxylic acids, and oxidize benzylic carbons to benzoic acids.",
            typicalReactions = listOf(
                "Syn-dihydroxylation of alkenes to vicinal diols (requires cold, dilute, basic conditions).",
                "Oxidative cleavage of alkenes to ketones/carboxylic acids (requires heat/acid).",
                "Oxidation of primary alcohols to carboxylic acids, and secondary alcohols to ketones.",
                "Oxidation of alkylaromatics to benzoic acids (requires at least one benzylic C-H bond)."
            ),
            labConditions = listOf(
                "MnO2 Sludge & Celite: Deep purple crystalline solid. The reaction byproduct is Manganese Dioxide (MnO2), a notorious, insoluble brown sludge that clogs filter paper; filtration through a pad of Celite is highly recommended.",
                "Stain Neutralization: It aggressively stains glassware and skin a muddy brown color (stains can be easily removed with a sodium bisulfite or ascorbic acid wash).",
                "Detonable Oil Hazard: DANGER: NEVER mix solid KMnO4 with concentrated sulfuric acid, as it generates Manganese Heptoxide (Mn2O7), a highly unstable and detonable green oil.",
                "Condition Dependence: Keep cold, dilute, and alkaline for diols; heat with acid for vigorous cleavage or benzylic oxidation."
            )
        )

        val potassiumTertButoxide = Reagent(
            name = "Potassium t-butoxide",
            formula = "KOt-Bu (or KOC(CH3)3)",
            category = "Strong Bulky Base",
            description = "A strong, sterically hindered base. The prototypical \"bulky base\", it is highly useful in elimination reactions to form the less substituted \"non-Zaitsev\" or \"Hofmann\" alkene product due to steric clash.",
            typicalReactions = listOf(
                "Elimination (E2) of alkyl halides to form Hofmann alkenes."
            ),
            labConditions = listOf(
                "Moisture Sensitivity: Highly moisture-sensitive solid. Reacts exothermically with ambient humidity to form t-butanol and KOH, rapidly losing its effectiveness as a bulky base.",
                "Inert Atmosphere: Must be stored tightly sealed under inert gas.",
                "Commercial Packaging: Often purchased and used as a convenient solution in THF or t-butanol.",
                "Steric Driving Force: Extreme steric hindrance channels elimination exclusively to the least hindered Hofmann beta-hydrogen."
            )
        )

        val potassiumPhthalimide = Reagent(
            name = "Potassium Phthalimide",
            formula = "C8H4KNO2 (or KPhth)",
            category = "Nucleophile / Amine Synthesis",
            description = "A nitrogen-containing nucleophile used in the Gabriel synthesis. It reacts with primary alkyl halides via SN2 to form alkyl phthalimides. Subsequent cleavage yields pure primary amines, completely avoiding the over-alkylation issues of direct ammonia substitution.",
            typicalReactions = listOf(
                "SN2 substitution with 1° alkyl halides to form alkyl phthalimides.",
                "Cleavage (usually with hydrazine) to yield primary amines."
            ),
            labConditions = listOf(
                "Reagent Stability: The reagent itself is a relatively stable, fluffy pale-yellow/white powder.",
                "Hydrazine Toxicity Hazard: However, a critical safety note belongs to the cleavage step: this step conventionally uses Hydrazine (NH2NH2), which is highly toxic, carcinogenic, and potentially explosive.",
                "Ventilation: Handle hydrazine in a strictly ventilated fume hood with extreme care.",
                "Pure Primary Amine Yield: Delivers clean mono-alkylated primary amines without dialkyl or trialkyl impurities."
            )
        )

        val lda = Reagent(
            name = "Lithium diisopropylamide",
            formula = "LiN(CH(CH3)2)2 (or LDA)",
            category = "Strong Non-Nucleophilic Base",
            description = "A very strong, sterically bulky, non-nucleophilic base. It is the absolute reagent of choice for selectively removing a proton from the least hindered carbon next to a ketone to form the \"kinetic\" enolate. Also drives eliminations to Hofmann products.",
            typicalReactions = listOf(
                "Formation of kinetic enolates from asymmetric ketones.",
                "Elimination of alkyl halides to Hofmann alkenes."
            ),
            labConditions = listOf(
                "Air/Moisture Sensitivity: Extremely sensitive to moisture and air. Usually prepared fresh in situ by reacting diisopropylamine with n-Butyllithium at low temperatures, though also available as a commercial solution in THF/heptane.",
                "Cryogenic Temperature: Reactions are classically run at -78 °C (dry ice/acetone bath) under strict Argon or N2 atmosphere to maximize kinetic selectivity and prevent decomposition.",
                "Inert Transfer: Dispense exclusively via anhydrous gas-tight syringe or cannula needles.",
                "Kinetic Trapping: Quench or alkylate at -78 °C to prevent equilibration to the thermodynamic enolate."
            )
        )

        val lithiumMetal = Reagent(
            name = "Lithium (Metal)",
            formula = "Li",
            category = "Reduction / Organometallic",
            description = "An alkali metal reducing agent. It is used to synthesize highly reactive alkyllithium reagents from alkyl halides. It is also the key electron donor in the Birch reduction, converting aromatic rings into non-conjugated dienes.",
            typicalReactions = listOf(
                "Birch reduction of arenes to dienes (using liquid NH3 and an alcohol like t-BuOH).",
                "Conversion of alkyl/aryl halides to alkyllithium reagents."
            ),
            labConditions = listOf(
                "Flammable Metal Handling: Highly reactive and flammable metal. Reacts exothermically with water to produce flammable hydrogen gas. Usually stored under mineral oil or in an argon-filled glovebox.",
                "Pre-Reaction Prep: Before use, the oxidized outer layer must be cut away, and the metal washed with anhydrous hexanes.",
                "Ammonia Condensation: Birch reductions require condensing toxic ammonia gas into a liquid at -33 °C using a dry ice/acetone condenser.",
                "Quenching: Add ammonium chloride slowly to quench dissolved solvated electrons before evaporation."
            )
        )

        val lindlarsCatalyst = Reagent(
            name = "Lindlar's Catalyst",
            formula = "Pd/CaCO3/PbO2 (Poisoned Palladium)",
            category = "Partial Hydrogenation",
            description = "A heterogeneous palladium catalyst that has been intentionally \"poisoned\" with lead (Pb) and often quinoline. This lowers its catalytic activity, allowing alkynes to be partially hydrogenated to \"cis\" (Z) alkenes without over-reducing them to alkanes.",
            typicalReactions = listOf(
                "Partial hydrogenation of alkynes to exclusively form cis-alkenes."
            ),
            labConditions = listOf(
                "Lead Toxicity: Solid heterogeneous catalyst. Contains lead (Pb), which is toxic; handle with appropriate gloves and dispose of as heavy metal hazardous waste.",
                "Hydrogen Gas Safety: Must be used in conjunction with Hydrogen (H2) gas. The reaction vessel must be strictly purged with inert gas (N2 or Argon) before introducing H2 to prevent explosive mixtures with air.",
                "Poisoning Additives: Quinoline additive ensures cessation of hydrogenation at the cis-alkene stage.",
                "Celite Separation: Filter while damp through Celite to avoid dry pyrophoric ignition."
            )
        )

        val lithiumAluminumHydride = Reagent(
            name = "Lithium Aluminum Hydride (LAH)",
            formula = "LiAlH4",
            category = "Strong Reduction",
            description = "An extremely strong and highly reactive reducing agent. It reduces aldehydes, ketones, esters, and carboxylic acids to alcohols. It is also used to reduce amides, nitriles, and azides to primary amines, and to ring-open epoxides to alcohols.",
            typicalReactions = listOf(
                "Reduction of esters and carboxylic acids to primary alcohols.",
                "Reduction of amides, nitriles, and azides to amines.",
                "Reduction of ketones and aldehydes to alcohols.",
                "Nucleophilic ring-opening of epoxides."
            ),
            labConditions = listOf(
                "Moisture Danger: EXTREMELY DANGEROUS IF EXPOSED TO MOISTURE. Reacts violently and explosively with water or even ambient humidity to release flammable hydrogen gas.",
                "Inert Atmosphere: Must be weighed and handled under strict inert atmosphere (Argon/N2) using absolutely anhydrous ethereal solvents (dry THF or diethyl ether).",
                "Fieser Quench: Quenching LAH reactions requires extreme caution, classically using the Fieser method (x mL water, x mL 15% NaOH, 3x mL water per x grams of LAH) to form a granular, easily filterable aluminum salt.",
                "Ice Bath Cooling: Always cool in an ice bath during the initial dropwise addition of water/quench reagents."
            )
        )

        val lithiumTriTertButoxyaluminumHydride = Reagent(
            name = "Lithium tri-tert-butoxyaluminum hydride",
            formula = "LiAlH(Ot-Bu)3",
            category = "Selective Reduction",
            description = "A strong, sterically bulky reducing agent. It is significantly less reactive than LAH due to the bulky tert-butoxy groups. Its primary use is the selective reduction of acyl halides to aldehydes without further over-reduction to alcohols.",
            typicalReactions = listOf(
                "Selective reduction of acyl chlorides/bromides to aldehydes."
            ),
            labConditions = listOf(
                "Inert Atmosphere: Moisture and air-sensitive, though remarkably less violently reactive than LAH. Must still be handled under an inert atmosphere (Argon/N2).",
                "Cryogenic Selectivity: Reactions are typically run at low temperatures (e.g., -78 °C in a dry ice/acetone bath) to maximize selectivity and prevent any further reduction of the generated aldehyde.",
                "Storage: Keep tightly sealed under inert gas.",
                "Solvent: Dry diglyme or THF maintains solubility at -78 °C."
            )
        )

        val mcpba = Reagent(
            name = "m-CPBA (m-chloroperoxybenzoic acid)",
            formula = "C7H5ClO3",
            category = "Oxidation / Epoxidation",
            description = "A highly versatile peroxyacid oxidizing agent. It is widely used to convert alkenes into epoxides (stereospecifically) and to transform ketones into esters via the Baeyer-Villiger oxidation.",
            typicalReactions = listOf(
                "Stereospecific epoxidation of alkenes.",
                "Baeyer-Villiger oxidation of ketones to esters."
            ),
            labConditions = listOf(
                "Explosion Risk & Mixture: Pure m-CPBA is potentially shock-sensitive and explosive. For safety, it is commercially sold as a 70-77% mixture with water and m-chlorobenzoic acid.",
                "Solvent & Filtration: It is highly soluble in DCM. The byproduct, m-chlorobenzoic acid, is mostly insoluble in cold DCM and can be filtered off.",
                "Basic Wash: The remainder is washed away using a mildly basic aqueous solution like saturated NaHCO3.",
                "Refrigeration: Store in the refrigerator away from combustible organics."
            )
        )

        val magnesiumMetal = Reagent(
            name = "Magnesium (Metal)",
            formula = "Mg",
            category = "Organometallic Precursor",
            description = "An alkaline earth metal used in organic chemistry almost exclusively to prepare Grignard reagents (organomagnesium halides) from alkyl, aryl, or alkenyl halides.",
            typicalReactions = listOf(
                "Formation of Grignard reagents from halides."
            ),
            labConditions = listOf(
                "Forms & Oxide Layer: Typically supplied as magnesium turnings, ribbon, or powder. The metal surface is naturally coated with a passivating magnesium oxide layer that must be breached to initiate the reaction.",
                "Initiation Methods: Initiation techniques include physical crushing, sonication, or the addition of a small crystal of Iodine (I2) or a few drops of 1,2-dibromoethane.",
                "Ethereal Solvents: Reactions must be strictly anhydrous and run in coordinating ethereal solvents (THF or Et2O).",
                "Rate of Addition: Add alkyl halide dropwise to avoid violent exotherms once initiation begins."
            )
        )

        val methanesulfonylChloride = Reagent(
            name = "Methanesulfonyl chloride (Mesyl Chloride)",
            formula = "MsCl (CH3SO2Cl)",
            category = "Leaving Group Activation",
            description = "Reacts with alcohols to form alkyl methanesulfonates (mesylates). This transforms a poor leaving group (the hydroxyl group) into an excellent leaving group (OMs) for subsequent SN2 substitution or E2 elimination reactions.",
            typicalReactions = listOf(
                "Conversion of alcohols into alkyl mesylates."
            ),
            labConditions = listOf(
                "Lachrymator: Highly toxic, corrosive, and a potent lachrymator (causes severe eye irritation and tearing). Must be handled strictly inside a well-ventilated fume hood.",
                "Moisture Sensitivity: Moisture sensitive; dispense with dry syringes.",
                "Base Scavenger: Reactions are typically run at 0 °C in anhydrous DCM using a slight stoichiometric excess of a weak amine base (like pyridine or triethylamine) to neutralize the HCl gas generated during the reaction.",
                "Retention of Stereochemistry: The C-O bond of the alcohol is never broken, guaranteeing complete retention of configuration."
            )
        )

        val sodiumAzide = Reagent(
            name = "Sodium Azide",
            formula = "NaN3",
            category = "Nucleophile / Rearrangement",
            description = "An excellent nucleophile and weak base, making it ideal for SN2 substitutions to form alkyl azides without competing elimination. It is also the key reagent in the Curtius rearrangement for converting acyl halides to amines.",
            typicalReactions = listOf(
                "SN2 substitution of alkyl halides to alkyl azides.",
                "Curtius rearrangement of acyl halides to primary amines."
            ),
            labConditions = listOf(
                "Extreme Toxicity: EXTREMELY TOXIC and potentially explosive. It behaves similarly to cyanide in the body.",
                "Hydrazoic Acid Gas Hazard: DANGER: Reacts with acids to form Hydrazoic Acid (HN3), a highly toxic and explosive gas.",
                "Plumbing Explosion Hazard: NEVER pour azide solutions down the drain; it reacts with copper and lead plumbing to form shock-sensitive, highly explosive heavy metal azides.",
                "Alkalinity: Keep solutions basic (pH > 9) at all times."
            )
        )

        val sodiumMetal = Reagent(
            name = "Sodium (Metal)",
            formula = "Na",
            category = "Reduction",
            description = "A very strong alkali metal reducing agent. Used to reduce alkynes exclusively to trans-alkenes and to perform the Birch reduction (transforming aromatic rings into non-conjugated dienes). Also used to generate alkoxides from alcohols.",
            typicalReactions = listOf(
                "Dissolving metal reduction of alkynes to trans-alkenes (in liquid NH3).",
                "Birch reduction of arenes to dienes (in liquid NH3 with an alcohol).",
                "Formation of sodium alkoxides from alcohols (releases H2 gas)."
            ),
            labConditions = listOf(
                "Water Reactivity & Flammability: Highly reactive and flammable metal. Reacts violently and exothermically with water to produce flammable hydrogen gas, which frequently ignites. Must be stored under mineral oil.",
                "Liquid Ammonia Condensation: For Birch/alkyne reductions, sodium metal is dissolved in liquid ammonia at -33 °C, generating a characteristic deep blue solution of solvated electrons.",
                "Technique & Tools: Use dry, inert conditions and handle with tweezers.",
                "Quenching: Safely quench unused sodium remnants in anhydrous isopropanol, never water."
            )
        )

        val sodiumBorohydride = Reagent(
            name = "Sodium Borohydride",
            formula = "NaBH4",
            category = "Mild Reduction",
            description = "A mild reducing agent. Unlike LiAlH4, it selectively reduces aldehydes and ketones to alcohols without affecting esters, amides, or carboxylic acids. Also used to replace mercury with hydrogen in the oxymercuration-demercuration reaction.",
            typicalReactions = listOf(
                "Reduction of ketones and aldehydes to alcohols.",
                "Demercuration of organomercury compounds."
            ),
            labConditions = listOf(
                "Handling & Air Stability: Relatively safe and easy to handle compared to LAH. Can be weighed in open air.",
                "Solvent Interaction: Reacts slowly with water and methanol/ethanol, which are often used as solvents for the reaction.",
                "Acid Warning: Avoid contact with strong acids, as this rapidly generates flammable hydrogen gas and diborane.",
                "Workup: Quench with dilute acid or water."
            )
        )

        val sodiumTriacetoxyborohydride = Reagent(
            name = "Sodium Triacetoxyborohydride",
            formula = "NaBH(OAc)3",
            category = "Reductive Amination",
            description = "A mild, selective reducing agent predominantly used for the reductive amination of aldehydes and ketones. It is favored for being less toxic than sodium cyanoborohydride while performing the same function.",
            typicalReactions = listOf(
                "Reductive amination of aldehydes and ketones to yield amines."
            ),
            labConditions = listOf(
                "Moisture Sensitivity: Moisture-sensitive white powder. Safer and less toxic alternative to NaCNBH3 (no cyanide byproducts).",
                "Acidic Media: Typically run in weakly acidic conditions (using acetic acid) in solvents like DCE or THF.",
                "Gas Evolution: Generates hydrogen gas slowly upon contact with moisture.",
                "Convenience: Excellent for one-pot reductive amination without pre-forming imines."
            )
        )

        val sodiumCyanoborohydride = Reagent(
            name = "Sodium Cyanoborohydride",
            formula = "NaCNBH3",
            category = "Reductive Amination",
            description = "A chemoselective reducing agent. Because it is stable in mildly acidic conditions (pH 4-5), it is perfectly suited for reductive aminations, where it selectively reduces the protonated iminium ion over the starting carbonyl compound.",
            typicalReactions = listOf(
                "Reductive amination of aldehydes and ketones (at pH ~4.5)."
            ),
            labConditions = listOf(
                "Cyanide Toxicity: HIGHLY TOXIC. Contains cyanide and can release lethal Hydrogen Cyanide (HCN) gas if exposed to strong acids.",
                "Fume Hood: Must be handled in a strictly ventilated fume hood.",
                "Waste Protocol: Waste must be disposed of carefully according to heavy metal/cyanide protocols.",
                "Substitutes: Often replaced by NaBH(OAc)3 in modern labs due to toxicity concerns."
            )
        )

        val sodiumHydride = Reagent(
            name = "Sodium Hydride",
            formula = "NaH",
            category = "Strong Base",
            description = "A strong, non-nucleophilic base. Used to deprotonate alcohols, terminal alkynes, and phosphonium salts (to form ylides). Its major advantage is that the conjugate acid is hydrogen gas, which bubbles out of the solution, rendering the deprotonation irreversible.",
            typicalReactions = listOf(
                "Deprotonation of alcohols to form alkoxides.",
                "Deprotonation of terminal alkynes to acetylides.",
                "Formation of phosphonium ylides for Wittig reactions."
            ),
            labConditions = listOf(
                "Dangerous Reactivity: DANGEROUSLY REACTIVE. Reacts violently with water/moisture to release highly flammable hydrogen gas.",
                "Mineral Oil Formulation: Commercially sold as a 60% dispersion in mineral oil for safety.",
                "Hexane Wash: Before use, the mineral oil is often washed away using anhydrous hexane under an inert atmosphere (Nitrogen/Argon).",
                "Strict Moisture Exclusion: Use extreme caution and keep away from all moisture."
            )
        )

        val sodiumPeriodate = Reagent(
            name = "Sodium Periodate",
            formula = "NaIO4",
            category = "Oxidation / Cleavage",
            description = "A strong oxidant used primarily for the oxidative cleavage of 1,2-diols (vicinal diols) to yield aldehydes and ketones. It behaves essentially identically to periodic acid (HIO4).",
            typicalReactions = listOf(
                "Oxidative cleavage of vicinal diols to aldehydes or ketones."
            ),
            labConditions = listOf(
                "Stability & Solubility: A stable, white crystalline solid. Soluble in water.",
                "Non-Toxic Alternative: Often used as a milder, easier-to-handle alternative to lead(IV) acetate for diol cleavage.",
                "Combustible Separation: While generally stable, it is a strong oxidizer and should be kept away from finely divided combustible organic materials to prevent fire hazards.",
                "Biphasic Application: Frequently applied in water/THF or water/dioxane mixtures."
            )
        )

        val sodiumAmide = Reagent(
            name = "Sodium Amide (Sodamide)",
            formula = "NaNH2",
            category = "Strong Base",
            description = "A very strong base. It is widely used for the deprotonation of terminal alkynes to form acetylides, the double elimination of dihalides to form alkynes, and generating aryne (benzyne) intermediates from aryl halides.",
            typicalReactions = listOf(
                "Deprotonation of terminal alkynes to acetylides.",
                "Double E2 elimination of vicinal or geminal dihalides to form alkynes.",
                "Formation of aryne intermediates from aryl halides."
            ),
            labConditions = listOf(
                "Corrosiveness & Water Sensitivity: EXTREMELY WATER-SENSITIVE and strongly corrosive. Reacts violently with water to form toxic ammonia gas and sodium hydroxide.",
                "Explosion Risk Upon Aging: Commercial NaNH2 can degrade over time; if the powder looks yellow or brown (instead of grey/white), it may contain highly explosive oxidation products and must be quenched safely.",
                "Inert Operations: Always handle under an inert atmosphere.",
                "Liquid Ammonia Medium: Typically utilized in liquid NH3 at -33 °C."
            )
        )

        val sodiumHydroxide = Reagent(
            name = "Sodium Hydroxide",
            formula = "NaOH",
            category = "Strong Base / Nucleophile",
            description = "A ubiquitous strong base and good nucleophile. Used extensively for the saponification of esters, forming enolates, nucleophilic substitutions (SN2 to form alcohols), and E2 eliminations.",
            typicalReactions = listOf(
                "Saponification of esters and hydrolysis of amides/acid halides.",
                "Deprotonation of moderately acidic protons (e.g., forming enolates or alkoxides).",
                "SN2 substitutions on alkyl halides to form alcohols."
            ),
            labConditions = listOf(
                "Corrosivity & Deliquescence: Highly corrosive and extremely hygroscopic (absorbs moisture from the air until it dissolves into a puddle).",
                "Violent Dissolution Exotherm: Dissolving solid NaOH pellets in water is a violently exothermic process that can cause the water to boil if not properly cooled.",
                "PPE: Causes severe chemical burns and permanent eye damage upon contact; handle with standard PPE.",
                "Polyethylene Storage: Store in HDPE bottles rather than ground-glass stoppered flasks."
            )
        )

        val sodiumEthoxide = Reagent(
            name = "Sodium Ethoxide",
            formula = "NaOEt (or NaOCH2CH3)",
            category = "Strong Base / Nucleophile",
            description = "A strong base and good nucleophile, representing the alkoxide class. Commonly used to drive E2 elimination reactions (usually favoring the Zaitsev product via anti-periplanar geometry) and SN2 substitutions on primary alkyl halides.",
            typicalReactions = listOf(
                "E2 elimination of alkyl halides to form alkenes.",
                "SN2 substitution on alkyl halides to form ethyl ethers (Williamson ether synthesis).",
                "Nucleophilic acyl substitution to form ethyl esters."
            ),
            labConditions = listOf(
                "Moisture Sensitivity: Moisture sensitive. While commercially available as a solid powder, it rapidly degrades upon exposure to ambient humidity (forming NaOH and ethanol).",
                "Fresh In Situ Preparation: For optimal results in sensitive reactions, it is almost always prepared fresh in the lab by adding clean pieces of Sodium metal to anhydrous Ethanol under an inert atmosphere.",
                "Flammability: Ethanolic solutions are highly flammable.",
                "Substrate Compatibility: Ideal for ethyl ester chemistry to prevent transesterification."
            )
        )

        val nBromosuccinimide = Reagent(
            name = "N-Bromosuccinimide (NBS)",
            formula = "C4H4BrNO2",
            category = "Halogenation / Radical Reactions",
            description = "A convenient, solid source of reactive, electrophilic bromine. It is widely used for allylic and benzylic bromination (via a radical mechanism) and for the formation of bromohydrins from alkenes.",
            typicalReactions = listOf(
                "Allylic and benzylic bromination (requires light/hv or a radical initiator like AIBN).",
                "Formation of trans-bromohydrins from alkenes in the presence of water."
            ),
            labConditions = listOf(
                "White to slightly yellow crystalline solid. Much easier and safer to handle than liquid bromine.",
                "Over time, it degrades and releases Br2, turning yellow/brown; it can be purified by recrystallization from boiling water.",
                "In classic allylic brominations using CCl4 as a solvent, the NBS rests at the bottom, while the byproduct succinimide floats to the top, acting as a visual indicator of reaction completion."
            )
        )

        val nChlorosuccinimide = Reagent(
            name = "N-Chlorosuccinimide (NCS)",
            formula = "C4H4ClNO2",
            category = "Halogenation",
            description = "A solid source of electrophilic chlorine. It is primarily used for the formation of chlorohydrins from alkenes, offering a much safer and easily handled alternative to highly toxic chlorine gas.",
            typicalReactions = listOf(
                "Formation of trans-chlorohydrins from alkenes in the presence of water.",
                "Alpha-chlorination of carbonyls and electrophilic aromatic chlorination (under specific conditions)."
            ),
            labConditions = listOf(
                "White crystalline powder with a faint odor of chlorine.",
                "Moisture-sensitive and should be stored tightly sealed in a cool, dry place.",
                "While safer than Cl2 gas, it is still corrosive and causes irritation to the respiratory tract and skin. Handle in a well-ventilated fume hood."
            )
        )

        val nIodosuccinimide = Reagent(
            name = "N-Iodosuccinimide (NIS)",
            formula = "C4H4INO2",
            category = "Halogenation",
            description = "A solid source of electrophilic iodine. It is used to form iodohydrins from alkenes in the presence of water, or iodoethers (iodoetherification) when used in alcoholic solvents.",
            typicalReactions = listOf(
                "Formation of trans-iodohydrins from alkenes (in H2O).",
                "Iodoetherification of alkenes (in alcoholic solvents)."
            ),
            labConditions = listOf(
                "White solid when pure, but highly light and moisture sensitive.",
                "It rapidly decomposes upon exposure to light and ambient humidity to release molecular iodine (I2), causing the crystals to turn a dark brown or purple color.",
                "Must be stored in a dark, tightly sealed bottle in a refrigerator or freezer.",
                "Handle away from strong direct light."
            )
        )

        val hydroxylamine = Reagent(
            name = "Hydroxylamine",
            formula = "NH2OH",
            category = "Nucleophile",
            description = "A strong nitrogen nucleophile. Its primary use is the condensation with aldehydes and ketones to form oximes. These oximes can subsequently undergo the Beckmann rearrangement under acidic conditions to form amides.",
            typicalReactions = listOf(
                "Condensation with ketones/aldehydes to form oximes.",
                "Precursor for the Beckmann rearrangement."
            ),
            labConditions = listOf(
                "Free hydroxylamine is unstable and explosive.",
                "In the lab, it is almost exclusively handled and stored as its stable hydrochloride salt (NH2OH·HCl).",
                "To use it in a reaction, a weak base (such as sodium acetate, pyridine, or triethylamine) must be added to the reaction mixture to deprotonate the salt and liberate the reactive free hydroxylamine in situ."
            )
        )

        val ammonia = Reagent(
            name = "Ammonia",
            formula = "NH3",
            category = "Nucleophile / Base / Solvent",
            description = "The simplest amine. Acts as a decent nucleophile (e.g., attacking acyl chlorides to form amides) and a weak base. Liquid ammonia is profoundly important as a solvent for strongly basic conditions (like using NaNH2) and dissolving metal reductions (Birch reduction).",
            typicalReactions = listOf(
                "Nucleophilic acyl substitution to form primary amides.",
                "Solvent for Birch reductions and alkyne deprotonations."
            ),
            labConditions = listOf(
                "Toxic, corrosive, and pungent gas at room temperature.",
                "For use as a solvent, gaseous anhydrous ammonia must be condensed into a liquid using a dry ice/acetone cold finger condenser (boiling point is -33 °C).",
                "Alternatively, for basic nucleophilic attacks, it is often used as a concentrated aqueous solution (Ammonium Hydroxide, ~28-30% NH3 in water).",
                "Always handle in a fume hood."
            )
        )

        val hydrazine = Reagent(
            name = "Hydrazine",
            formula = "NH2NH2 (or N2H4)",
            category = "Reduction / Nucleophile",
            description = "A powerful bidentate nucleophile and reducing agent. Used to cleave phthalimides in the final step of the Gabriel synthesis, and famously used in the Wolff-Kishner reduction to completely deoxygenate ketones/aldehydes to alkanes via a hydrazone intermediate.",
            typicalReactions = listOf(
                "Wolff-Kishner reduction of ketones/aldehydes to alkanes.",
                "Cleavage of alkyl phthalimides to primary amines (Gabriel synthesis)."
            ),
            labConditions = listOf(
                "EXTREMELY HAZARDOUS. Pure anhydrous hydrazine is highly toxic, a known human carcinogen, and dangerously explosive.",
                "To mitigate explosion risks, it is typically sold and handled as Hydrazine Hydrate (NH2NH2·H2O), which is slightly safer but still highly toxic.",
                "Wolff-Kishner reductions require high-boiling solvents (like ethylene glycol at ~200 °C) and vigorous reflux.",
                "Handle with strict PPE and fume hood containment."
            )
        )

        val nickelBoride = Reagent(
            name = "Nickel boride",
            formula = "Ni2B",
            category = "Partial Reduction",
            description = "A reducing agent that behaves similarly to Lindlar's catalyst. It is used for the partial hydrogenation of alkynes to give exclusively cis-alkenes via syn addition. It does not react with alkenes.",
            typicalReactions = listOf(
                "Partial reduction of alkynes to cis-alkenes."
            ),
            labConditions = listOf(
                "A black solid catalyst typically generated in situ by adding Sodium Borohydride (NaBH4) to Nickel(II) salts like NiCl2 in an alcoholic solvent.",
                "Nickel salts are toxic and known carcinogens; waste must be disposed of as heavy metal hazardous waste.",
                "The reaction is run under a Hydrogen (H2) atmosphere."
            )
        )

        val ozone = Reagent(
            name = "Ozone",
            formula = "O3",
            category = "Oxidation / Cleavage",
            description = "A powerful oxidizing agent used for the oxidative cleavage of alkenes and alkynes. For alkenes, a reductive workup (Zn or DMS) preserves aldehydes, while an oxidative workup (H2O2) converts aldehydes to carboxylic acids. Alkynes are cleaved directly to carboxylic acids.",
            typicalReactions = listOf(
                "Oxidative cleavage of alkenes to aldehydes/ketones (reductive workup).",
                "Oxidative cleavage of alkenes to carboxylic acids/ketones (oxidative workup).",
                "Oxidative cleavage of alkynes to carboxylic acids."
            ),
            labConditions = listOf(
                "Ozone is a toxic, unstable gas. It must be generated continuously during the reaction using an ozone generator and bubbled into the reaction mixture at very low temperatures (typically -78 °C in a dry ice/acetone bath).",
                "WARNING: The intermediate ozonides are highly shock-sensitive and explosive.",
                "The reaction MUST be completely quenched with the appropriate workup reagent at low temperatures before warming up or evaporating the solvent."
            )
        )

        val organocuprates = Reagent(
            name = "Organocuprates (Gilman Reagents)",
            formula = "R2CuLi",
            category = "Organometallic / C-C Bond Formation",
            description = "Carbon nucleophiles prepared by reacting organolithium reagents with copper(I) iodide. They are milder than Grignard or organolithium reagents and are uniquely specialized for 1,4-conjugate additions to alpha,beta-unsaturated carbonyl compounds, as well as selective SN2 displacements.",
            typicalReactions = listOf(
                "Conjugate addition (1,4-addition) to alpha,beta-unsaturated ketones and enones.",
                "Coupling reactions with alkyl, allyl, and benzyl halides (SN2).",
                "Conversion of acyl chlorides to ketones."
            ),
            labConditions = listOf(
                "Extremely air- and moisture-sensitive.",
                "Typically prepared in situ by adding 2 equivalents of an alkyllithium to copper(I) iodide (CuI) or copper(I) cyanide (CuCN) in dry THF at low temperatures (typically -78 °C).",
                "Must be handled strictly under an inert atmosphere of nitrogen or argon."
            )
        )

        val organolithiumReagents = Reagent(
            name = "Organolithium Reagents",
            formula = "R-Li",
            category = "Organometallic / Strong Base",
            description = "Extremely strong bases and powerful carbon nucleophiles. They react with a wide array of electrophiles including aldehydes, ketones, esters, acyl halides, epoxides, and carbon dioxide to form complex carbon frameworks.",
            typicalReactions = listOf(
                "Addition to aldehydes and ketones to yield 2°/3° alcohols.",
                "Double addition to esters and acyl halides to form tertiary alcohols.",
                "Ring-opening of epoxides at the less hindered position.",
                "Carboxylation with CO2 to form carboxylic acids."
            ),
            labConditions = listOf(
                "DANGEROUSLY REACTIVE. Highly pyrophoric (some concentrations spontaneously ignite in air) and violently moisture-sensitive.",
                "Commercially available as solutions in hydrocarbon solvents (e.g., n-BuLi in hexanes).",
                "Must be handled using strict Schlenk line or glovebox techniques.",
                "Accidental exposure to water or air can cause immediate fires."
            )
        )

        val osmiumTetroxide = Reagent(
            name = "Osmium tetroxide",
            formula = "OsO4",
            category = "Oxidation / Dihydroxylation",
            description = "A powerful oxidizing agent used for the syn-dihydroxylation of alkenes to form 1,2-diols (vicinal diols).",
            typicalReactions = listOf(
                "Syn-dihydroxylation of alkenes to cis-1,2-diols."
            ),
            labConditions = listOf(
                "EXTREMELY TOXIC and volatile solid. OsO4 can cause rapid blindness and severe respiratory damage at very low concentrations.",
                "Must be handled strictly in a certified fume hood with proper personal protective equipment.",
                "Often used catalytically in conjunction with a co-oxidant like NMO (N-Methylmorpholine N-oxide) to minimize the amount of toxic OsO4 required."
            )
        )

        val leadTetraacetate = Reagent(
            name = "Lead tetraacetate",
            formula = "Pb(OAc)4",
            category = "Oxidation / Cleavage",
            description = "An oxidizing agent that cleaves 1,2-diols (vicinal diols) into aldehydes and ketones, behaving similarly to sodium periodate (NaIO4) or periodic acid (HIO4).",
            typicalReactions = listOf(
                "Oxidative cleavage of vicinal diols to carbonyl compounds."
            ),
            labConditions = listOf(
                "Toxic heavy metal compound (lead-based).",
                "Moisture-sensitive; it is often supplied moistened with acetic acid to prevent decomposition.",
                "Must be handled with gloves in a fume hood, and lead-containing waste must be strictly segregated for hazardous heavy metal disposal."
            )
        )

        val phosphorusTribromide = Reagent(
            name = "Phosphorus tribromide",
            formula = "PBr3",
            category = "Halogenation / Substitution",
            description = "Converts alcohols into alkyl bromides via an SN2 mechanism, resulting in inversion of configuration. It also converts carboxylic acids into acyl bromides.",
            typicalReactions = listOf(
                "Conversion of 1° and 2° alcohols to alkyl bromides (with inversion).",
                "Conversion of carboxylic acids to acyl bromides."
            ),
            labConditions = listOf(
                "Corrosive, pungent, moisture-sensitive liquid. Reacts violently and exothermically with water to release dangerous HBr gas.",
                "Must be handled under an inert atmosphere in a fume hood with dry glassware.",
                "Addition to alcohols is typically performed at 0 °C to control the exotherm."
            )
        )

        val phosphorusTrichloride = Reagent(
            name = "Phosphorus trichloride",
            formula = "PCl3",
            category = "Halogenation / Substitution",
            description = "Used to convert alcohols to alkyl chlorides (with inversion of configuration) and carboxylic acids to acyl chlorides, operating via a mechanism identical to PBr3.",
            typicalReactions = listOf(
                "Conversion of 1° and 2° alcohols to alkyl chlorides.",
                "Conversion of carboxylic acids to acyl chlorides."
            ),
            labConditions = listOf(
                "Corrosive and moisture-sensitive liquid. Reacts violently with water to produce hydrochloric acid (HCl) fumes and phosphorous acid.",
                "Fumes heavily in moist air.",
                "Must be handled strictly inside a fume hood with dry equipment."
            )
        )

        val phosphorusPentachloride = Reagent(
            name = "Phosphorus pentachloride",
            formula = "PCl5",
            category = "Halogenation / Substitution",
            description = "A solid chlorinating agent used to convert alcohols to alkyl chlorides (with inversion) and carboxylic acids to acyl chlorides.",
            typicalReactions = listOf(
                "Conversion of alcohols to alkyl chlorides.",
                "Conversion of carboxylic acids to acyl chlorides."
            ),
            labConditions = listOf(
                "Corrosive, moisture-sensitive crystalline solid. Reacts violently with water to release HCl gas and phosphoric acid.",
                "It can cause severe burns to the skin, eyes, and respiratory tract.",
                "Keep container tightly closed and handle exclusively in a fume hood."
            )
        )

        val phosphorusPentoxide = Reagent(
            name = "Phosphorus pentoxide",
            formula = "P2O5 (or P4H10 / phosphoric anhydride)",
            category = "Dehydration",
            description = "A powerful dehydrating agent. It is primarily used to convert carboxylic acids into acid anhydrides and amides into nitriles.",
            typicalReactions = listOf(
                "Conversion of carboxylic acids to acid anhydrides.",
                "Dehydration of primary amides to nitriles."
            ),
            labConditions = listOf(
                "Extremely hygroscopic white powder. Reacts violently and exothermically with water to form phosphoric acids.",
                "Must be stored in a tightly sealed container and handled under dry, inert conditions in a fume hood to avoid severe skin and respiratory irritation."
            )
        )

        val palladiumOnCarbon = Reagent(
            name = "Palladium on carbon",
            formula = "Pd/C",
            category = "Catalytic Hydrogenation / Reduction",
            description = "A heterogeneous catalyst used in the presence of hydrogen gas (H2) to reduce alkenes, alkynes, nitro groups, nitriles, and imines via syn-addition.",
            typicalReactions = listOf(
                "Hydrogenation of alkenes and alkynes to alkanes.",
                "Reduction of nitro groups and nitriles to primary amines.",
                "Hydrogenation of arenes to cycloalkanes (under high pressure and heat)."
            ),
            labConditions = listOf(
                "Dry Pd/C is pyrophoric and can easily ignite flammable vapors or solvents (like methanol or ethanol) in the presence of air.",
                "It should be handled as a wet slurry or added to the reaction vessel under inert gas before introducing hydrogen gas.",
                "Filter through Celite carefully during workup to prevent fires."
            )
        )

        val platinumMetal = Reagent(
            name = "Platinum",
            formula = "Pt (Platinum catalyst)",
            category = "Catalytic Hydrogenation / Reduction",
            description = "A noble metal heterogeneous catalyst used alongside hydrogen gas to reduce carbon-carbon multiple bonds and aromatic rings to fully saturated alkanes/cycloalkanes.",
            typicalReactions = listOf(
                "Hydrogenation of alkenes and alkynes to alkanes.",
                "Hydrogenation of aromatic rings to cyclic alkanes (high pressure/heat)."
            ),
            labConditions = listOf(
                "Precious metal catalyst. Usually supplied as platinum black or platinum oxide (Adams' catalyst).",
                "Stable in air but must be handled with care under hydrogen atmospheres. Ensure proper inert purging of the reaction system before introducing H2 gas to avoid explosions."
            )
        )

        val pyridiniumChlorochromate = Reagent(
            name = "Pyridinium chlorochromate (PCC)",
            formula = "C5H5NH[ClCrO3]",
            category = "Oxidation",
            description = "A mild oxidizing agent. Unlike Jones reagent or KMnO4, PCC oxidizes primary alcohols specifically to aldehydes without over-oxidizing them to carboxylic acids. Also oxidizes secondary alcohols to ketones.",
            typicalReactions = listOf(
                "Oxidative of primary alcohols to aldehydes.",
                "Oxidation of secondary alcohols to ketones."
            ),
            labConditions = listOf(
                "Orange-yellow crystalline solid containing toxic hexavalent chromium (Cr(VI)).",
                "Reactions are typically run in anhydrous dichloromethane (DCM).",
                "Generates a dark, tarry chromium byproduct that can be filtered through a pad of Florisil or silica gel.",
                "Handle in a fume hood with proper heavy-metal waste segregation."
            )
        )

        val phosphorusOxychloride = Reagent(
            name = "Phosphorus oxychloride",
            formula = "POCl3",
            category = "Dehydration / Chlorination",
            description = "A reactive phosphorylating and dehydrating agent. It is used to dehydrate alcohols to alkenes (often in the presence of pyridine) and to convert primary amides into nitriles.",
            typicalReactions = listOf(
                "Elimination/dehydration of alcohols to form alkenes.",
                "Dehydration of primary amides to nitriles."
            ),
            labConditions = listOf(
                "Corrosive, volatile, and moisture-sensitive liquid. Reacts violently and exothermically with water to produce phosphoric and hydrochloric acids.",
                "Fumes heavily in moist air. Must be handled strictly inside a certified fume hood with dry glassware."
            )
        )

        val triphenylphosphine = Reagent(
            name = "Triphenylphosphine",
            formula = "PPh3",
            category = "Nucleophile / Wittig Reagent Precursor",
            description = "A widely used phosphine nucleophile. Its primary role is reacting with alkyl halides to form phosphonium salts, which are subsequently deprotonated to form ylides for the Wittig reaction to synthesize alkenes from carbonyls.",
            typicalReactions = listOf(
                "Wittig reaction (conversion of aldehydes/ketones to alkenes).",
                "Reductive workup in ozonolysis (alternative to dimethyl sulfide)."
            ),
            labConditions = listOf(
                "Stable white crystalline solid at room temperature, but has a strong, unpleasant characteristic odor.",
                "Combustible. Incompatible with strong oxidizing agents. Wash hands thoroughly after handling."
            )
        )

        val pyridine = Reagent(
            name = "Pyridine",
            formula = "C5H5N (pyr)",
            category = "Weak Base / Solvent",
            description = "A mild, basic aromatic heterocyclic amine. It is freely soluble in organic solvents and acts as an \"acid sponge\" to trap and neutralize strong acids (like HCl) generated during reactions such as tosylation or mesylation.",
            typicalReactions = listOf(
                "Acid scavenger in sulfonate ester formation (with TsCl or MsCl).",
                "Solvent and base for various organic transformations."
            ),
            labConditions = listOf(
                "Clear, highly flammable liquid with a notoriously foul, pungent, fish-like odor.",
                "Causes severe irritation to the respiratory tract, skin, and eyes. Must always be handled inside a well-ventilated fume hood to avoid lingering unpleasant odors."
            )
        )

        val raneyNickel = Reagent(
            name = "Raney Nickel",
            formula = "Ra-Ni",
            category = "Heterogeneous Reduction / Desulfurization",
            description = "A fine-grained heterogeneous catalyst composed of a nickel-aluminum alloy. It is exceptionally useful for catalytic hydrogenations and uniquely capable of the reductive removal of sulfur (desulfurization), converting thioacetals directly into alkanes.",
            typicalReactions = listOf(
                "Reduction of thioacetals/thioketals to alkanes (removing carbonyl oxygen completely).",
                "Hydrogenation of alkenes and multiple bonds."
            ),
            labConditions = listOf(
                "EXTREMELY PYROPHORIC WHEN DRY. Dry Raney Nickel will instantly catch fire in contact with air.",
                "It is exclusively handled, stored, and measured as a wet slurry (typically in water or ethanol). Used catalyst must never be allowed to dry out and requires careful quenching to prevent fires."
            )
        )

        val peroxides = Reagent(
            name = "Peroxides (General)",
            formula = "RO-OR (e.g., Benzoyl peroxide, AIBN)",
            category = "Radical Initiator",
            description = "Compounds with a weak O-O bond that homolytically cleave upon heating or light exposure to generate free radicals. Used to initiate radical chain reactions, most notably the anti-Markovnikov addition of HBr to alkenes.",
            typicalReactions = listOf(
                "Free-radical addition of HBr to alkenes (anti-Markovnikov product)."
            ),
            labConditions = listOf(
                "Potentially explosive and shock-sensitive compounds. Many organic peroxides can decompose exothermically and violently when heated, exposed to friction, or contaminated with transition metals.",
                "Store in a cool, dark place (often refrigerated) and handle with extreme care in small quantities."
            )
        )

        val sulfurTrioxide = Reagent(
            name = "Sulfur trioxide",
            formula = "SO3",
            category = "Sulfonation",
            description = "A reactive electrophile used for the sulfonation of aromatic rings to form sulfonic acids. Often utilized in the presence of sulfuric acid. Can also serve as a removable \"blocking group\" in aromatic substitution.",
            typicalReactions = listOf(
                "Sulfonation of arenes to aryl sulfonic acids."
            ),
            labConditions = listOf(
                "Extremely corrosive and moisture-sensitive. Reacts violently with water to form sulfuric acid with a massive release of heat.",
                "Fumes heavily in moist air and causes severe burns. Must be handled strictly inside a certified fume hood with dry glassware."
            )
        )

        val thionylBromide = Reagent(
            name = "Thionyl bromide",
            formula = "SOBr2",
            category = "Halogenation / Substitution",
            description = "Converts alcohols into alkyl bromides (with inversion of configuration via SN2) and carboxylic acids into acyl bromides, operating through a mechanism analogous to thionyl chloride.",
            typicalReactions = listOf(
                "Conversion of 1° and 2° alcohols to alkyl bromides.",
                "Conversion of carboxylic acids to acyl bromides."
            ),
            labConditions = listOf(
                "Corrosive, moisture-sensitive liquid. Reacts violently with water to release sulfur dioxide and hydrogen bromide gases.",
                "Fumes in air and causes severe chemical burns. Handle exclusively in a fume hood using dry equipment."
            )
        )

        val thionylChloride = Reagent(
            name = "Thionyl chloride",
            formula = "SOCl2",
            category = "Halogenation / Substitution",
            description = "An exceptionally popular reagent for converting alcohols to alkyl chlorides (with inversion) and carboxylic acids to acyl chlorides. Its major advantage is that all byproducts (HCl and SO2) are gases that simply bubble out of the mixture.",
            typicalReactions = listOf(
                "Conversion of 1° and 2° alcohols to alkyl chlorides.",
                "Conversion of carboxylic acids to acyl chlorides (acid chlorides)."
            ),
            labConditions = listOf(
                "Corrosive, pungent liquid that fumes strongly in moist air. Reacts violently with water to generate HCl and SO2 gases.",
                "Always use in a well-ventilated fume hood with proper PPE. Excess SOCl2 can often be conveniently removed by rotary evaporation under vacuum into a basic trap."
            )
        )

        val tinMetal = Reagent(
            name = "Tin",
            formula = "Sn",
            category = "Reduction",
            description = "A metal reducing agent. In the presence of strong acids (like HCl), it effectively reduces nitro groups on aromatic rings to primary amines, operating similarly to iron (Fe) or zinc (Zn).",
            typicalReactions = listOf(
                "Reduction of nitroarenes to primary amines."
            ),
            labConditions = listOf(
                "Typically used as tin powder or granular metal. The reduction reaction with strong hydrochloric acid is exothermic and evolves flammable hydrogen gas.",
                "Workup often involves neutralization and filtration of tin salts. Handle in a well-ventilated fume hood."
            )
        )

        val tbaf = Reagent(
            name = "Tetrabutylammonium fluoride (TBAF)",
            formula = "(C4H9)4NF",
            category = "Deprotection / Desilylation",
            description = "A primary source of fluoride ions in organic synthesis. It is exceptionally useful for the cleavage (deprotection) of silyl ether protecting groups on alcohols, driven by the formation of extremely strong silicon-fluorine bonds.",
            typicalReactions = listOf(
                "Deprotection of silyl ethers (e.g., TMS, TBS, TIPS ethers) to regenerate alcohols.",
                "Fluoride-induced desilylations and eliminations."
            ),
            labConditions = listOf(
                "Commercially available as a solution in THF (often containing small amounts of water, which actually aids deprotection). Highly hygroscopic.",
                "Store in a cool, dry place under inert atmosphere. The fluoride ion can be basic, so watch for undesired side eliminations."
            )
        )

        val tmscl = Reagent(
            name = "Trimethylsilyl chloride (TMSCl)",
            formula = "(CH3)3SiCl (or TMSCl)",
            category = "Protection / Silylation",
            description = "A standard reagent used for protecting hydroxyl groups (alcohols) as trimethylsilyl (TMS) ethers. These silyl ethers are stable to many reagents but can be easily cleaved later using fluoride sources like TBAF or mild acid.",
            typicalReactions = listOf(
                "Protection of alcohols as TMS ethers."
            ),
            labConditions = listOf(
                "Corrosive, volatile liquid that reacts violently with water, releasing dense white clouds of hydrochloric acid (HCl) fumes.",
                "Must be handled strictly under dry, inert conditions (N2 or Argon) using dry glassware in a certified fume hood."
            )
        )

        val tosylChloride = Reagent(
            name = "p-Toluenesulfonyl chloride (Tosyl chloride)",
            formula = "C7H7ClO2S (TsCl)",
            category = "Leaving Group Activation / Sulfonylation",
            description = "Converts alcohols into tosylates (OTs), transforming the poor hydroxyl leaving group into an exceptional leaving group for substitution and elimination reactions without changing the stereochemical configuration of the carbon.",
            typicalReactions = listOf(
                "Conversion of alcohols to alkyl tosylates (in the presence of a base like pyridine)."
            ),
            labConditions = listOf(
                "Moisture-sensitive white crystalline solid. Reacts with water to form toxic HCl and tosyl acid.",
                "Must be stored in a cool, dry place and handled in a fume hood. Pyridine or triethylamine is typically added to scavenge the generated HCl."
            )
        )

        val tosicAcid = Reagent(
            name = "p-Toluenesulfonic acid (Tosic acid)",
            formula = "C7H8O3S (TsOH)",
            category = "Acid Catalyst / Dehydration",
            description = "A strong organic acid (pKa ~ -2.8), comparable in strength to sulfuric acid. Because it is a solid crystalline compound with a non-nucleophilic conjugate base, it is often more convenient to handle than liquid sulfuric acid for acid-catalyzed dehydrations and esterifications.",
            typicalReactions = listOf(
                "Acid-catalyzed dehydration of alcohols to alkenes (with heat).",
                "Acid catalyst for Fischer esterifications and acetal formation."
            ),
            labConditions = listOf(
                "White crystalline solid, slightly hygroscopic. Corrosive and causes skin/eye burns; use standard PPE.",
                "Much easier to weigh and handle than concentrated sulfuric acid, but still requires proper storage in tightly closed containers."
            )
        )

        val zincMetal = Reagent(
            name = "Zinc (Metal)",
            formula = "Zn",
            category = "Reduction / Workup",
            description = "A metal reducing agent. It is widely used for the reductive workup of ozonides to preserve aldehydes/ketones and can reduce nitro groups to primary amines in the presence of strong acid.",
            typicalReactions = listOf(
                "Reductive workup of ozonolysis (converting ozonides to aldehydes/ketones).",
                "Reduction of nitroaromatics to primary amines (with HCl)."
            ),
            labConditions = listOf(
                "Typically used as zinc dust, foil, or granules. Zinc dust is flammable and fine powder can form explosive dust clouds in air.",
                "Reacts with acids to release flammable hydrogen gas. Handle with proper ventilation and standard PPE."
            )
        )

        val zincCopperCouple = Reagent(
            name = "Zinc-copper couple",
            formula = "Zn(Cu)",
            category = "Carbenoid Formation / Cyclopropanation",
            description = "An alloy of zinc and copper used in the Simmons-Smith reaction. It reacts with diiodomethane (CH2I2) to generate an iodomethylzinc iodide carbenoid, which adds stereospecifically (syn-addition) to alkenes to form cyclopropanes.",
            typicalReactions = listOf(
                "Simmons-Smith cyclopropanation of alkenes."
            ),
            labConditions = listOf(
                "Prepared fresh or handled as a heterogeneous solid mixture. Often activated using dilute acid or iodine before use.",
                "Moisture-sensitive; reactions are typically run in dry ethereal or chlorinated solvents (like ether or DCM) under inert atmosphere."
            )
        )

        val zincAmalgam = Reagent(
            name = "Zinc amalgam",
            formula = "Zn(Hg)",
            category = "Deoxygenation / Reduction",
            description = "An alloy of zinc and liquid mercury. Used in the Clemmensen reduction to completely deoxygenate aldehydes and ketones, converting the carbonyl oxygen into two hydrogens (yielding an alkane) under strongly acidic conditions.",
            typicalReactions = listOf(
                "Clemmensen reduction of ketones/aldehydes to alkanes."
            ),
            labConditions = listOf(
                "HIGHLY TOXIC due to the presence of elemental mercury (Hg) amalgamated with zinc. Clemmensen reductions are performed using concentrated aqueous HCl with heating.",
                "Mercury-containing waste must be strictly separated and disposed of according to heavy metal protocols. Handle in a fume hood."
            )
        )

        val allReagents: List<Reagent> = listOf(
            aceticAnhydride,
            silverNitrate,
            silverOxide,
            aibn,
            aluminumBromide,
            aluminumChloride,
            boronTrifluoride,
            borane,
            bromine,
            brosylChloride,
            dcc,
            dimethylSulfide,
            diazomethane,
            deuteriumReagents,
            dibalH,
            dessMartinPeriodinane,
            ironMetal,
            ironBromide,
            ironChloride,
            grignardReagents,
            hydrogen,
            anhydrousAcid,
            aqueousAcid,
            hydrobromicAcid,
            hydrochloricAcid,
            chromicAcid,
            mercuricAcetate,
            mercuricSulfate,
            hydroiodicAcid,
            periodicAcid,
            nitrousAcid,
            nitricAcid,
            hydrogenPeroxide,
            phosphoricAcid,
            sulfuricAcid,
            iodine,
            potassiumPermanganate,
            potassiumTertButoxide,
            potassiumPhthalimide,
            lda,
            lithiumMetal,
            lindlarsCatalyst,
            lithiumAluminumHydride,
            lithiumTriTertButoxyaluminumHydride,
            mcpba,
            magnesiumMetal,
            methanesulfonylChloride,
            sodiumAzide,
            sodiumMetal,
            sodiumBorohydride,
            sodiumTriacetoxyborohydride,
            sodiumCyanoborohydride,
            sodiumHydride,
            sodiumPeriodate,
            sodiumAmide,
            sodiumHydroxide,
            sodiumEthoxide,
            nBromosuccinimide,
            nChlorosuccinimide,
            nIodosuccinimide,
            hydroxylamine,
            ammonia,
            hydrazine,
            nickelBoride,
            ozone,
            organocuprates,
            organolithiumReagents,
            osmiumTetroxide,
            leadTetraacetate,
            phosphorusTribromide,
            phosphorusTrichloride,
            phosphorusPentachloride,
            phosphorusPentoxide,
            palladiumOnCarbon,
            platinumMetal,
            pyridiniumChlorochromate,
            phosphorusOxychloride,
            triphenylphosphine,
            pyridine,
            raneyNickel,
            peroxides,
            sulfurTrioxide,
            thionylBromide,
            thionylChloride,
            tinMetal,
            tbaf,
            tmscl,
            tosylChloride,
            tosicAcid,
            zincMetal,
            zincCopperCouple,
            zincAmalgam
        )
    }
}
