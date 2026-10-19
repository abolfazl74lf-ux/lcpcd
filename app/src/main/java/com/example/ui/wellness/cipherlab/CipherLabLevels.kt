package com.example.ui.wellness.cipherlab

object CipherLabLevels {

    val LEVELS: List<CipherFactLevel> = listOf(
        // Level 1: Spectroscopy
        CipherFactLevel(
            id = "level_1_spectroscopy",
            levelNumber = 1,
            title = "Molecular Spectroscopy",
            discipline = "Analytical & Physical Chemistry",
            clues = listOf(
                CipherWordClue(
                    id = "w_1_1",
                    targetWord = "INFRARED",
                    clueText = "Electromagnetic region beyond red visible light, resonant with molecular bond stretches (8 letters)",
                    category = "Electromagnetic Spectrum",
                    iconEmoji = "🔴"
                ),
                CipherWordClue(
                    id = "w_1_2",
                    targetWord = "VIBRATION",
                    clueText = "Periodic oscillating motion of bonded atoms altering dipole moments (9 letters)",
                    category = "Quantum Dynamics",
                    iconEmoji = "〰️"
                )
            ),
            sentenceTokens = listOf(
                FactToken.Text("Molecules absorb "),
                FactToken.Slot(slotIndex = 0, expectedWord = "INFRARED"),
                FactToken.Text(" radiation when the frequency matches their natural "),
                FactToken.Slot(slotIndex = 1, expectedWord = "VIBRATION"),
                FactToken.Text(" modes.")
            ),
            verifiedSentence = "Molecules absorb INFRARED radiation when the frequency matches their natural VIBRATION modes.",
            scientificExplanation = "In Infrared (IR) Spectroscopy, photons in the 4000–400 cm⁻¹ wavenumber range excite transitions between quantized vibrational states. Only vibrations that induce a net change in the molecular dipole moment are IR-active, generating diagnostic absorption bands like C=O carbonyl (1700 cm⁻¹) and O-H hydroxyl (3300 cm⁻¹).",
            formulaOrPrinciple = "Hooke's Law: ν̃ = (1 / 2πc) · √(k / μ)",
            parSeconds = 75
        ),

        // Level 2: Acids & Bases
        CipherFactLevel(
            id = "level_2_buffers",
            levelNumber = 2,
            title = "Aqueous Acid-Base Equilibria",
            discipline = "General & Biochemistry",
            clues = listOf(
                CipherWordClue(
                    id = "w_2_1",
                    targetWord = "BUFFER",
                    clueText = "Solution that resists pH changes upon addition of small amounts of strong acid or base (6 letters)",
                    category = "Equilibrium Chemistry",
                    iconEmoji = "🧪"
                ),
                CipherWordClue(
                    id = "w_2_2",
                    targetWord = "CONJUGATE",
                    clueText = "Paired chemical species formed when an acid donates or a base accepts a proton (9 letters)",
                    category = "Brønsted-Lowry Theory",
                    iconEmoji = "⚖️"
                )
            ),
            sentenceTokens = listOf(
                FactToken.Text("A "),
                FactToken.Slot(slotIndex = 0, expectedWord = "BUFFER"),
                FactToken.Text(" solution resists pH changes via an equilibrium between a weak acid and its "),
                FactToken.Slot(slotIndex = 1, expectedWord = "CONJUGATE"),
                FactToken.Text(" base.")
            ),
            verifiedSentence = "A BUFFER solution resists pH changes via an equilibrium between a weak acid and its CONJUGATE base.",
            scientificExplanation = "The Henderson-Hasselbalch equation defines buffer action: pH = pKa + log([A⁻]/[HA]). When strong hydronium (H₃O⁺) enters, the conjugate base A⁻ neutralizes it. When hydroxide (OH⁻) enters, weak acid HA neutralizes it, keeping physiological fluids like blood strictly at pH 7.4.",
            formulaOrPrinciple = "Henderson-Hasselbalch: pH = pKa + log([A⁻] / [HA])",
            parSeconds = 80
        ),

        // Level 3: Chemical Thermodynamics & Kinetics
        CipherFactLevel(
            id = "level_3_thermo",
            levelNumber = 3,
            title = "Chemical Thermodynamics & Kinetics",
            discipline = "Physical Chemistry",
            clues = listOf(
                CipherWordClue(
                    id = "w_3_1",
                    targetWord = "ENTHALPY",
                    clueText = "State function measuring total heat content and thermal energy at constant pressure (8 letters)",
                    category = "First Law of Thermo",
                    iconEmoji = "🔥"
                ),
                CipherWordClue(
                    id = "w_3_2",
                    targetWord = "ENTROPY",
                    clueText = "Thermodynamic measure of disorder, molecular dispersal, and microstates (7 letters)",
                    category = "Second Law of Thermo",
                    iconEmoji = "🎲"
                ),
                CipherWordClue(
                    id = "w_3_3",
                    targetWord = "CATALYST",
                    clueText = "Substance that accelerates reaction rate without being consumed by lowering activation energy (8 letters)",
                    category = "Reaction Kinetics",
                    iconEmoji = "⚡"
                )
            ),
            sentenceTokens = listOf(
                FactToken.Text("Spontaneous reactions depend on the interplay of "),
                FactToken.Slot(slotIndex = 0, expectedWord = "ENTHALPY"),
                FactToken.Text(" and "),
                FactToken.Slot(slotIndex = 1, expectedWord = "ENTROPY"),
                FactToken.Text(" while a "),
                FactToken.Slot(slotIndex = 2, expectedWord = "CATALYST"),
                FactToken.Text(" accelerates rates without shifting equilibrium.")
            ),
            verifiedSentence = "Spontaneous reactions depend on the interplay of ENTHALPY and ENTROPY while a CATALYST accelerates rates without shifting equilibrium.",
            scientificExplanation = "Gibbs Free Energy is defined as ΔG = ΔH - TΔS. A negative ΔG dictates spontaneous progression. A catalyst stabilizes the transition state and lowers the activation energy barrier (Ea), speeding up both forward and reverse rates symmetrically without altering equilibrium constants (Keq).",
            formulaOrPrinciple = "Gibbs Free Energy: ΔG = ΔH - TΔS",
            parSeconds = 110
        ),

        // Level 4: Chromatography & Separation Science
        CipherFactLevel(
            id = "level_4_chromatography",
            levelNumber = 4,
            title = "Chromatography & Separation",
            discipline = "Separation Science & HPLC",
            clues = listOf(
                CipherWordClue(
                    id = "w_4_1",
                    targetWord = "MOBILE",
                    clueText = "Liquid or carrier gas stream that percolates through the packed column bed (6 letters)",
                    category = "Chromatographic Phases",
                    iconEmoji = "💧"
                ),
                CipherWordClue(
                    id = "w_4_2",
                    targetWord = "STATIONARY",
                    clueText = "Immobile bonded phase inside column that selectively retards passing analytes (10 letters)",
                    category = "Column Packing",
                    iconEmoji = "🧱"
                ),
                CipherWordClue(
                    id = "w_4_3",
                    targetWord = "ELUTION",
                    clueText = "Process of washing, migrating, and collecting resolved solutes off the column matrix (7 letters)",
                    category = "Fraction Collection",
                    iconEmoji = "🏁"
                )
            ),
            sentenceTokens = listOf(
                FactToken.Text("Chromatographic separation occurs as the "),
                FactToken.Slot(slotIndex = 0, expectedWord = "MOBILE"),
                FactToken.Text(" phase drives differential "),
                FactToken.Slot(slotIndex = 1, expectedWord = "ELUTION"),
                FactToken.Text(" through the "),
                FactToken.Slot(slotIndex = 2, expectedWord = "STATIONARY"),
                FactToken.Text(" bed.")
            ),
            verifiedSentence = "Chromatographic separation occurs as the MOBILE phase drives differential ELUTION through the STATIONARY bed.",
            scientificExplanation = "Separation in HPLC, GC, and TLC relies on the partition coefficient Kd between stationary (e.g. C18 silica) and mobile phases. Solutes with higher partition affinity for the mobile phase elute faster, producing resolved peaks governed by the van Deemter equation for plate height.",
            formulaOrPrinciple = "Capacity Factor: k' = (tR - t0) / t0",
            parSeconds = 120
        ),

        // Level 5: Nuclear Magnetic Resonance
        CipherFactLevel(
            id = "level_5_nmr",
            levelNumber = 5,
            title = "Nuclear Magnetic Resonance",
            discipline = "Organic Spectroscopy",
            clues = listOf(
                CipherWordClue(
                    id = "w_5_1",
                    targetWord = "SPIN",
                    clueText = "Intrinsic quantum angular momentum property of atomic nuclei like ¹H and ¹³C (4 letters)",
                    category = "Quantum Mechanics",
                    iconEmoji = "🔄"
                ),
                CipherWordClue(
                    id = "w_5_2",
                    targetWord = "CHEMICAL",
                    clueText = "Shift in resonant frequency caused by the diamagnetic shielding of neighboring electrons (8 letters)",
                    category = "Shielding Effect",
                    iconEmoji = "🛡️"
                )
            ),
            sentenceTokens = listOf(
                FactToken.Text("Nuclear "),
                FactToken.Slot(slotIndex = 0, expectedWord = "SPIN"),
                FactToken.Text(" orientation splits NMR resonance frequencies into unique "),
                FactToken.Slot(slotIndex = 1, expectedWord = "CHEMICAL"),
                FactToken.Text(" shift signatures.")
            ),
            verifiedSentence = "Nuclear SPIN orientation splits NMR resonance frequencies into unique CHEMICAL shift signatures.",
            scientificExplanation = "In NMR spectroscopy, nuclei with nuclear spin I = 1/2 precess at the Larmor frequency ω = γB₀ in an external magnetic field. Surrounding electron density generates opposing local magnetic fields, creating characteristic chemical shifts (δ in ppm relative to TMS) that map molecular connectivity.",
            formulaOrPrinciple = "Larmor Frequency: ω₀ = γ · B₀",
            parSeconds = 90
        ),

        // Level 6: Electrochemistry
        CipherFactLevel(
            id = "level_6_electrochem",
            levelNumber = 6,
            title = "Galvanic Cells & Electrochemistry",
            discipline = "Physical Chemistry",
            clues = listOf(
                CipherWordClue(
                    id = "w_6_1",
                    targetWord = "ANODE",
                    clueText = "Electrochemical half-cell electrode where oxidation occurs and electrons are liberated (5 letters)",
                    category = "Cell Electrodes",
                    iconEmoji = "🔋"
                ),
                CipherWordClue(
                    id = "w_6_2",
                    targetWord = "REDUCTION",
                    clueText = "Process involving the gain of electrons or decrease in formal oxidation state (9 letters)",
                    category = "Redox Reactions",
                    iconEmoji = "➕"
                )
            ),
            sentenceTokens = listOf(
                FactToken.Text("Electrons migrate away from the "),
                FactToken.Slot(slotIndex = 0, expectedWord = "ANODE"),
                FactToken.Text(" while "),
                FactToken.Slot(slotIndex = 1, expectedWord = "REDUCTION"),
                FactToken.Text(" occurs at the positive cathode surface.")
            ),
            verifiedSentence = "Electrons migrate away from the ANODE while REDUCTION occurs at the positive cathode surface.",
            scientificExplanation = "In all electrochemical cells, oxidation takes place at the anode ('An Ox') and reduction takes place at the cathode ('Red Cat'). The spontaneous flow of electrons creates an electrical potential quantified by the Nernst equation: E = E° - (RT/nF)ln(Q).",
            formulaOrPrinciple = "Nernst Equation: E = E° - (0.0592 / n) · log(Q)",
            parSeconds = 85
        )
    )
}
