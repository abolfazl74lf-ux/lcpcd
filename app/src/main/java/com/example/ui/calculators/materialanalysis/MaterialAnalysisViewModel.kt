package com.example.ui.calculators.materialanalysis

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MaterialAnalysisViewModel : ViewModel() {

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _filteredTechniques = MutableStateFlow<List<AnalysisTechnique>>(emptyList())
    val filteredTechniques: StateFlow<List<AnalysisTechnique>> = _filteredTechniques.asStateFlow()

    private val techniquesDatabase = listOf(
        // Morphology & Size
        AnalysisTechnique(
            name = "Scanning Electron Microscopy (SEM)",
            targetProperty = "Surface topography and morphology",
            category = "Morphology & Size",
            sampleRequirements = "Requires conductive gold/carbon coating for non-conductive samples. Must be completely dry/lyophilized and vacuum compatible.",
            limitations = "Cannot analyze wet or outgassing samples. Only provides surface information."
        ),
        AnalysisTechnique(
            name = "Field Emission SEM (FESEM)",
            targetProperty = "High-resolution surface topography",
            category = "Morphology & Size",
            sampleRequirements = "Requires very thin conductive coating or conductive samples. Must be perfectly dry and highly stable under ultra-high vacuum.",
            limitations = "Highly sensitive to sample charging and contamination. Limited elemental contrast without EDS."
        ),
        AnalysisTechnique(
            name = "Transmission Electron Microscopy (TEM)",
            targetProperty = "Internal structure, morphology, and crystallinity",
            category = "Morphology & Size",
            sampleRequirements = "Requires ultra-thin samples (<100 nm). Usually supported on copper/carbon grids. Must be completely dry and vacuum stable.",
            limitations = "Extremely difficult sample preparation. Small sampling volume may not be representative."
        ),
        AnalysisTechnique(
            name = "Atomic Force Microscopy (AFM)",
            targetProperty = "Nanoscale 3D surface topography and roughness",
            category = "Morphology & Size",
            sampleRequirements = "Requires flat, pristine surface. Can be analyzed in air or liquid. Sample must be immobilized on a substrate (e.g., mica).",
            limitations = "Very slow scanning speed. Tip convolution can distort features. Max scan area is typically ~100 µm."
        ),
        AnalysisTechnique(
            name = "Dynamic Light Scattering (DLS)",
            targetProperty = "Hydrodynamic diameter and size distribution",
            category = "Morphology & Size",
            sampleRequirements = "Needs a stable, dilute liquid suspension. Sample must be free of dust, aggregates, and bubbles. Known solvent viscosity required.",
            limitations = "Biased towards larger particles (intensity scales with r^6). Assumes spherical particles."
        ),
        
        // Chemical Structure & Bonding
        AnalysisTechnique(
            name = "Fourier Transform Infrared Spectroscopy (FTIR)",
            targetProperty = "Functional groups and chemical bonding",
            category = "Chemical Structure & Bonding",
            sampleRequirements = "Can be solid (KBr pellet/ATR), liquid, or gas. Must be free of water if possible, as strong O-H stretching can mask other peaks.",
            limitations = "Not suitable for homonuclear diatomic molecules. Aqueous solutions are difficult to analyze."
        ),
        AnalysisTechnique(
            name = "Raman Spectroscopy",
            targetProperty = "Vibrational modes and crystalline symmetry",
            category = "Chemical Structure & Bonding",
            sampleRequirements = "Solid, liquid, or gas. Minimal preparation. Can analyze through transparent packaging (e.g., glass).",
            limitations = "Fluorescence interference from sample or impurities can completely overwhelm the weak Raman signal."
        ),
        AnalysisTechnique(
            name = "X-ray Photoelectron Spectroscopy (XPS)",
            targetProperty = "Elemental composition and chemical state (oxidation states)",
            category = "Chemical Structure & Bonding",
            sampleRequirements = "Must be completely dry/lyophilized and highly stable under ultra-high vacuum. Surface must be pristine (top 1-10 nm analyzed).",
            limitations = "Only analyzes the extreme surface. Cannot detect H or He. Very slow and expensive."
        ),
        AnalysisTechnique(
            name = "Nuclear Magnetic Resonance (NMR)",
            targetProperty = "Molecular structure and atomic connectivity",
            category = "Chemical Structure & Bonding",
            sampleRequirements = "Typically requires sample dissolved in a deuterated solvent (e.g., CDCl3, D2O). Must be homogeneous and free of paramagnetic impurities.",
            limitations = "Inherently low sensitivity. Solid-state NMR requires specialized magic-angle spinning (MAS) equipment."
        ),
        
        // Crystal Structure
        AnalysisTechnique(
            name = "X-ray Diffraction (XRD)",
            targetProperty = "Crystal structure, phase identification, and crystallinity",
            category = "Crystal Structure",
            sampleRequirements = "Preferably a finely ground, homogeneous powder to ensure random grain orientation. Can also be a thin film or bulk solid.",
            limitations = "Cannot analyze amorphous materials well. Requires at least ~1-5% of a phase to detect it reliably."
        ),
        
        // Thermal Properties
        AnalysisTechnique(
            name = "Thermogravimetric Analysis (TGA)",
            targetProperty = "Thermal stability and composition (mass loss vs temperature)",
            category = "Thermal Properties",
            sampleRequirements = "Small amount (5-20 mg) of solid or liquid. Sample should be representative and packed uniformly in the crucible.",
            limitations = "Does not identify the gases evolved unless coupled with MS or FTIR. Cannot distinguish between simultaneous processes."
        ),
        AnalysisTechnique(
            name = "Differential Scanning Calorimetry (DSC)",
            targetProperty = "Phase transitions (Tg, Tm, crystallization) and heat capacity",
            category = "Thermal Properties",
            sampleRequirements = "Small amount (2-10 mg). Good thermal contact with the pan bottom is crucial (e.g., flat solid or crimped powder).",
            limitations = "Thermal lag can shift peak temperatures depending on the heating rate. Volatiles can burst the pan if not hermetically sealed."
        ),
        
        // Elemental Analysis
        AnalysisTechnique(
            name = "Inductively Coupled Plasma Optical Emission (ICP-OES)",
            targetProperty = "Trace elemental composition (ppm to ppb level)",
            category = "Elemental Analysis",
            sampleRequirements = "Sample must be completely digested into a clear, aqueous (usually acidic, like HNO3) solution with no particulates.",
            limitations = "Destructive technique. Spectral interferences can occur in complex matrices. Cannot detect halogens easily."
        ),
        AnalysisTechnique(
            name = "Atomic Absorption Spectroscopy (AAS)",
            targetProperty = "Specific elemental concentration",
            category = "Elemental Analysis",
            sampleRequirements = "Sample must be completely dissolved in an aqueous or appropriate solvent matrix. No suspended solids.",
            limitations = "Can usually only analyze one element at a time (requires specific hollow cathode lamps). Slower than ICP for multi-element analysis."
        ),
        AnalysisTechnique(
            name = "Energy Dispersive X-ray Spectroscopy (EDS)",
            targetProperty = "Localized elemental composition and mapping",
            category = "Elemental Analysis",
            sampleRequirements = "Coupled with SEM/TEM. Sample must be stable under vacuum and electron beam. Conductive coating shouldn't mask elements of interest.",
            limitations = "Poor sensitivity for light elements (Z < 11). Overlapping peaks (e.g., S Kα and Mo Lα) can cause misidentification."
        ),
        
        // Mechanical & Rheological
        AnalysisTechnique(
            name = "Rheometry (Shear Rheology)",
            targetProperty = "Viscoelasticity (G', G''), viscosity, and yield stress",
            category = "Mechanical & Rheological",
            sampleRequirements = "Liquid, gel, or soft solid. Must avoid air bubbles during loading. Volume depends on the chosen geometry (cone-plate, cup-bob).",
            limitations = "Sample can dry out or degrade during long tests. Edge fracture can occur at high shear rates."
        ),
        AnalysisTechnique(
            name = "Dynamic Mechanical Analysis (DMA)",
            targetProperty = "Viscoelastic properties of solids (storage/loss modulus, tan delta)",
            category = "Mechanical & Rheological",
            sampleRequirements = "Solid sample machined or molded to precise geometric dimensions (e.g., rectangular bar, cylinder) depending on the clamp type.",
            limitations = "Highly sensitive to sample dimensions and clamping force. Requires perfectly uniform samples without voids."
        ),
        
        // Physical & Surface
        AnalysisTechnique(
            name = "BET Surface Area Analysis",
            targetProperty = "Specific surface area and pore size distribution",
            category = "Physical & Surface",
            sampleRequirements = "Solid powder or porous material. Must be completely outgassed (heated under vacuum or inert gas) to remove adsorbed moisture/gases prior to analysis.",
            limitations = "Time-consuming outgassing step. Not suitable for non-porous materials with very low surface areas unless krypton gas is used."
        ),
        AnalysisTechnique(
            name = "Swelling Ratio Analysis",
            targetProperty = "Hydrogel/polymer fluid absorption capacity and crosslink density",
            category = "Physical & Surface",
            sampleRequirements = "Requires completely dry/lyophilized pre-weighed samples. Immersed in a specific solvent (e.g., PBS, water) at controlled temperature.",
            limitations = "Samples can disintegrate if weakly crosslinked. Requires careful blotting to remove surface water without extracting internal water."
        ),
        AnalysisTechnique(
            name = "Zeta Potential",
            targetProperty = "Colloidal stability and surface charge",
            category = "Physical & Surface",
            sampleRequirements = "Needs a stable, dilute liquid suspension. Known solvent refractive index, viscosity, and dielectric constant required. Should be salt-controlled.",
            limitations = "High salt concentrations compress the electrical double layer and cause Joule heating, degrading the measurement."
        )
    )

    val categories = listOf(
        "All",
        "Morphology & Size",
        "Chemical Structure & Bonding",
        "Crystal Structure",
        "Thermal Properties",
        "Elemental Analysis",
        "Mechanical & Rheological",
        "Physical & Surface"
    )

    fun setCategory(category: String) {
        _selectedCategory.value = category
        filterTechniques(category)
    }

    private fun filterTechniques(category: String) {
        if (category == "All") {
            _filteredTechniques.value = techniquesDatabase
        } else {
            _filteredTechniques.value = techniquesDatabase.filter { it.category == category }
        }
    }

    init {
        filterTechniques("All")
    }
}
