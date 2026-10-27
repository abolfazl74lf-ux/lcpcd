package com.example.ui.calculators.labtape

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

// High-contrast Scientific Dark Theme Colors
private val BgDark = Color(0xFF121820)
private val SurfaceDark = Color(0xFF17202B)
private val CardBgDark = Color(0xFF1E2632)
private val CardBgActive = Color(0xFF253140)
private val AccentCyan = Color(0xFF00D2D3)
private val AccentCyanDim = Color(0x2A00D2D3)
private val TextPrimary = Color(0xFFF8FAFC)
private val TextSecondary = Color(0xFFCBD5E1)
private val TextMuted = Color(0xFF8395A7)
private val DangerColor = Color(0xFFFF6B6B)
private val KeyOpBg = Color(0xFF1F2B3B)
private val KeyFnBg = Color(0xFF192330)
private val KeyNumBg = Color(0xFF222C3A)

/**
 * Model representing standalone lab tools available in the bottom sheet.
 */
data class StandaloneLabTool(
    val id: String,
    val title: String,
    val subtitle: String,
    val route: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val testTag: String,
    val category: String = "Solutions"
)

val STANDALONE_LAB_TOOLS = listOf(
    // 1. Solutions (12 tools)
    StandaloneLabTool(
        id = "molarity",
        title = "Molarity Calculator",
        subtitle = "Mass / (MW × Vol) → Molarity formula",
        route = "molarity_calculator?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_molarity",
        category = "Solutions"
    ),
    StandaloneLabTool(
        id = "dilution",
        title = "Solution Dilution (C1V1 = C2V2)",
        subtitle = "Concentration & volume serial/stock dilution",
        route = "solution_dilution?importMode=true",
        icon = Icons.Default.WaterDrop,
        testTag = "tool_item_dilution",
        category = "Solutions"
    ),
    StandaloneLabTool(
        id = "species_conc",
        title = "Species Concentration",
        subtitle = "Liquid stock & solid salt preparation",
        route = "species_concentration?importMode=true",
        icon = Icons.Default.Biotech,
        testTag = "tool_item_species_conc",
        category = "Solutions"
    ),
    StandaloneLabTool(
        id = "normality",
        title = "Normality Calculator",
        subtitle = "Equivalent weight & n-factor calculation",
        route = "normality?importMode=true",
        icon = Icons.Default.Scale,
        testTag = "tool_item_normality",
        category = "Solutions"
    ),
    StandaloneLabTool(
        id = "concentration",
        title = "Concentration Converter",
        subtitle = "Convert M, mM, µM, g/L, mg/L, %, ppm",
        route = "concentration?importMode=true",
        icon = Icons.Default.Transform,
        testTag = "tool_item_concentration",
        category = "Solutions"
    ),
    StandaloneLabTool(
        id = "buffer_ph",
        title = "Buffer pH Calculator",
        subtitle = "Henderson-Hasselbalch buffer calculations",
        route = "buffer_ph?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_buffer_ph",
        category = "Solutions"
    ),
    StandaloneLabTool(
        id = "molality",
        title = "Molality Calculator",
        subtitle = "Moles of solute per kilogram solvent",
        route = "molality?importMode=true",
        icon = Icons.Default.Scale,
        testTag = "tool_item_molality",
        category = "Solutions"
    ),
    StandaloneLabTool(
        id = "salt_dissolution",
        title = "Salt Formation & Dissolution",
        subtitle = "Calculate stoichiometric base for acid neutralization & final salt concentration",
        route = "salt_dissolution?importMode=true",
        icon = com.example.ui.dashboard.SaltFormationDissolutionVectorIcon,
        testTag = "tool_item_salt_dissolution",
        category = "Solutions"
    ),
    StandaloneLabTool(
        id = "solubility_predictor",
        title = "Solubility Predictor",
        subtitle = "Predict salt solubility and view precipitation rules",
        route = "solubility_predictor?importMode=true",
        icon = com.example.ui.dashboard.SolubilityPredictorVectorIcon,
        testTag = "tool_item_solubility_predictor",
        category = "Solutions"
    ),
    StandaloneLabTool(
        id = "target_ph_adjuster",
        title = "Target pH Adjuster",
        subtitle = "Calculate stock volume to reach target pH",
        route = "target_ph_adjuster?importMode=true",
        icon = Icons.Default.Colorize,
        testTag = "tool_item_target_ph_adjuster",
        category = "Solutions"
    ),
    StandaloneLabTool(
        id = "ph_h_ion",
        title = "pH & H+ Ion Concentration",
        subtitle = "pH, pOH, [H+], and [OH-] calculations",
        route = "ph_h_ion?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_ph_h_ion",
        category = "Solutions"
    ),
    StandaloneLabTool(
        id = "pka",
        title = "pKa Calculator",
        subtitle = "Acid dissociation constants Ka and pKa",
        route = "pka?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_pka",
        category = "Spectroscopy"
    ),
    StandaloneLabTool(
        id = "serial_dilution",
        title = "Serial Dilution Calculator",
        subtitle = "Geometric series & microplate dilution",
        route = "serial_dilution?importMode=true",
        icon = Icons.Default.Transform,
        testTag = "tool_item_serial_dilution",
        category = "Solutions"
    ),

    // 2. Reactions (10 tools)
    StandaloneLabTool(
        id = "universal_stoichiometry",
        title = "Universal Stoichiometry",
        subtitle = "Grams, moles, atoms stoichiometric conversion",
        route = "universal_stoichiometry?importMode=true",
        icon = Icons.Default.AutoMode,
        testTag = "tool_item_stoichiometry",
        category = "Reactions"
    ),
    StandaloneLabTool(
        id = "molar_mass",
        title = "Molar Mass Calculator",
        subtitle = "Formula weight & elemental breakdown",
        route = "molar_mass?importMode=true",
        icon = Icons.Default.Calculate,
        testTag = "tool_item_molar_mass",
        category = "Reactions"
    ),
    StandaloneLabTool(
        id = "titration",
        title = "Titration Calculator",
        subtitle = "Equivalence point & neutralization volume",
        route = "titration?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_titration",
        category = "Reactions"
    ),
    StandaloneLabTool(
        id = "percent_yield",
        title = "Percent Yield Calculator",
        subtitle = "Theoretical yield & limiting reactant",
        route = "percent_yield?importMode=true",
        icon = Icons.Default.Scale,
        testTag = "tool_item_percent_yield",
        category = "Reactions"
    ),
    StandaloneLabTool(
        id = "chemical_equation_balancer",
        title = "Equation Balancer",
        subtitle = "Balance stoichiometric coefficients",
        route = "chemical_equation_balancer?importMode=true",
        icon = Icons.Default.AutoMode,
        testTag = "tool_item_chemical_equation_balancer",
        category = "Reactions"
    ),
    StandaloneLabTool(
        id = "molar_mass_gas",
        title = "Molar Mass of Gas",
        subtitle = "Ideal gas law PV=nRT density and MW",
        route = "molar_mass_gas?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_molar_mass_gas",
        category = "Reactions"
    ),
    StandaloneLabTool(
        id = "atom_economy",
        title = "Atom Economy Calculator",
        subtitle = "Green chemistry atom utilization metric",
        route = "atom_economy?importMode=true",
        icon = Icons.Default.AutoMode,
        testTag = "tool_item_atom_economy",
        category = "Reactions"
    ),
    StandaloneLabTool(
        id = "ton_tof",
        title = "Catalyst TON & TOF",
        subtitle = "Turnover number and frequency",
        route = "ton_tof?importMode=true",
        icon = Icons.Default.AutoMode,
        testTag = "tool_item_ton_tof",
        category = "Reactions"
    ),
    StandaloneLabTool(
        id = "limiting_reactant",
        title = "Limiting Reactant Finder",
        subtitle = "Identify excess and limiting reagents",
        route = "percent_yield?importMode=true",
        icon = Icons.Default.Scale,
        testTag = "tool_item_limiting_reactant",
        category = "Reactions"
    ),
    StandaloneLabTool(
        id = "ppm_molarity",
        title = "PPM to Molarity",
        subtitle = "Parts per million to molar concentration",
        route = "ppm_molarity?importMode=true",
        icon = Icons.Default.Transform,
        testTag = "tool_item_ppm_molarity",
        category = "Reactions"
    ),

    // 3. Physical Chemistry (8 tools)
    StandaloneLabTool(
        id = "chemical_kinetics",
        title = "Chemical Kinetics",
        subtitle = "Arrhenius equation, rate laws & half-life",
        route = "chemical_kinetics?importMode=true",
        icon = Icons.Default.AutoMode,
        testTag = "tool_item_chemical_kinetics",
        category = "Physical"
    ),
    StandaloneLabTool(
        id = "thermodynamics",
        title = "Thermodynamics & Equilibrium",
        subtitle = "Gibbs free energy, enthalpy & entropy",
        route = "thermodynamics?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_thermodynamics",
        category = "Physical"
    ),
    StandaloneLabTool(
        id = "colligative_properties",
        title = "Colligative Properties",
        subtitle = "Boiling elevation, freezing depression & osmosis",
        route = "colligative_properties?importMode=true",
        icon = Icons.Default.WaterDrop,
        testTag = "tool_item_colligative_properties",
        category = "Physical"
    ),
    StandaloneLabTool(
        id = "beer_lambert",
        title = "Beer-Lambert Law",
        subtitle = "Absorbance, path length & molar extinction",
        route = "beer_lambert?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_beer_lambert",
        category = "Physical"
    ),
    StandaloneLabTool(
        id = "electrochemistry",
        title = "Electrochemistry (Nernst)",
        subtitle = "Cell potential & redox equilibrium",
        route = "electrochemistry?importMode=true",
        icon = Icons.Default.AutoMode,
        testTag = "tool_item_electrochemistry",
        category = "Physical"
    ),
    StandaloneLabTool(
        id = "real_gases",
        title = "Real Gases (Van der Waals)",
        subtitle = "Non-ideal gas compression factor",
        route = "real_gases?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_real_gases",
        category = "Physical"
    ),
    StandaloneLabTool(
        id = "osmotic_pressure",
        title = "Osmotic Pressure Calculator",
        subtitle = "van 't Hoff equation for solution pressure",
        route = "colligative_properties?importMode=true",
        icon = Icons.Default.WaterDrop,
        testTag = "tool_item_osmotic_pressure",
        category = "Physical"
    ),
    StandaloneLabTool(
        id = "kinetics_arrhenius",
        title = "Arrhenius Activation Energy",
        subtitle = "Temperature dependence of rate constant",
        route = "chemical_kinetics?importMode=true",
        icon = Icons.Default.AutoMode,
        testTag = "tool_item_kinetics_arrhenius",
        category = "Physical"
    ),

    // 4. Spectroscopy & Analysis (10 tools)
    StandaloneLabTool(
        id = "nmr_analyzer",
        title = "1H NMR Peak Analyzer",
        subtitle = "Proton chemical shift & multiplet assignment",
        route = "nmr_analyzer?importMode=true",
        icon = Icons.Default.Biotech,
        testTag = "tool_item_nmr_analyzer",
        category = "Spectroscopy"
    ),
    StandaloneLabTool(
        id = "carbon_nmr_analyzer",
        title = "13C NMR Analyzer",
        subtitle = "Carbon-13 chemical shift tables & DEPT",
        route = "carbon_nmr_analyzer?importMode=true",
        icon = Icons.Default.Biotech,
        testTag = "tool_item_carbon_nmr_analyzer",
        category = "Spectroscopy"
    ),
    StandaloneLabTool(
        id = "heteroatom_nmr_analyzer",
        title = "31P & 19F NMR Analyzer",
        subtitle = "Heteroatom chemical shifts & coupling",
        route = "heteroatom_nmr_analyzer?importMode=true",
        icon = Icons.Default.Biotech,
        testTag = "tool_item_heteroatom_nmr_analyzer",
        category = "Spectroscopy"
    ),
    StandaloneLabTool(
        id = "ir_lookup",
        title = "IR Frequency Lookup",
        subtitle = "Vibrational functional group frequencies",
        route = "ir_lookup?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_ir_lookup",
        category = "Spectroscopy"
    ),
    StandaloneLabTool(
        id = "raman_analyzer",
        title = "Raman Peak Analyzer",
        subtitle = "Raman vibrational shift database",
        route = "raman_analyzer?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_raman_analyzer",
        category = "Spectroscopy"
    ),
    StandaloneLabTool(
        id = "structure_analyzer",
        title = "ChemSketch Structure Analyzer",
        subtitle = "2D molecule drawing, SMILES & PubChem lookup",
        route = "structure_analyzer?importMode=true",
        icon = Icons.Default.Edit,
        testTag = "tool_item_structure_analyzer",
        category = "Spectroscopy"
    ),
    StandaloneLabTool(
        id = "eds_analyzer",
        title = "EDS X-Ray Microanalysis",
        subtitle = "Energy-dispersive spectroscopy peak ID",
        route = "eds_analyzer?importMode=true",
        icon = Icons.Default.Biotech,
        testTag = "tool_item_eds_analyzer",
        category = "Spectroscopy"
    ),
    StandaloneLabTool(
        id = "solvent_miscibility",
        title = "Solvent Miscibility & Polarity",
        subtitle = "Dielectric constant & phase compatibility",
        route = "solvent_miscibility?importMode=true",
        icon = Icons.Default.WaterDrop,
        testTag = "tool_item_solvent_miscibility",
        category = "Spectroscopy"
    ),
    StandaloneLabTool(
        id = "material_analysis",
        title = "Material Characterization Recommender",
        subtitle = "XRD, TEM, SEM, AFM, TGA selection guide",
        route = "material_analysis?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_material_analysis",
        category = "Spectroscopy"
    ),
    StandaloneLabTool(
        id = "chemical_databases",
        title = "Chemical Databases Hub",
        subtitle = "PubChem, ChemSpider, NIST quick access",
        route = "chemical_databases?importMode=true",
        icon = Icons.Default.Folder,
        testTag = "tool_item_chemical_databases",
        category = "Spectroscopy"
    ),

    // 5. Safety (8 tools)
    StandaloneLabTool(
        id = "offline_sds",
        title = "Offline SDS Library",
        subtitle = "Safety Data Sheets & hazard statements",
        route = "offline_sds?importMode=true",
        icon = Icons.Default.Folder,
        testTag = "tool_item_offline_sds",
        category = "Safety"
    ),
    StandaloneLabTool(
        id = "chemical_incompatibility",
        title = "Chemical Incompatibility Matrix",
        subtitle = "Hazardous mixing matrix & storage segregation",
        route = "chemical_incompatibility?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_chemical_incompatibility",
        category = "Safety"
    ),
    StandaloneLabTool(
        id = "emergency_first_aid",
        title = "Emergency First Aid Guide",
        subtitle = "Chemical burns, splashes & eyewash steps",
        route = "emergency_first_aid?importMode=true",
        icon = Icons.Default.Biotech,
        testTag = "tool_item_emergency_first_aid",
        category = "Safety"
    ),
    StandaloneLabTool(
        id = "nfpa_704",
        title = "NFPA 704 Diamond Guide",
        subtitle = "Health, flammability & instability codes",
        route = "nfpa_704?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_nfpa_704",
        category = "Safety"
    ),
    StandaloneLabTool(
        id = "ghs_symbols",
        title = "GHS Hazard Symbols",
        subtitle = "Standard pictograms & risk phrases",
        route = "ghs_symbols?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_ghs_symbols",
        category = "Safety"
    ),
    StandaloneLabTool(
        id = "labware_cleaning",
        title = "Labware Cleaning Protocols",
        subtitle = "Acid bath, base bath & piranha safety",
        route = "labware_cleaning_guide?importMode=true",
        icon = Icons.Default.Clear,
        testTag = "tool_item_labware_cleaning",
        category = "Safety"
    ),
    StandaloneLabTool(
        id = "waste_disposal",
        title = "Hazardous Waste Classification",
        subtitle = "Aqueous, halogenated & heavy metal waste",
        route = "chemical_incompatibility?importMode=true",
        icon = Icons.Default.Delete,
        testTag = "tool_item_waste_disposal",
        category = "Safety"
    ),
    StandaloneLabTool(
        id = "spill_neutralization",
        title = "Chemical Spill Neutralization",
        subtitle = "Neutralizing acid and base spills safely",
        route = "emergency_first_aid?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_spill_neutralization",
        category = "Safety"
    ),

    // 6. Hardware & Reference (9 tools)
    StandaloneLabTool(
        id = "unit_converter",
        title = "Scientific Unit Converter",
        subtitle = "Pressure, temperature, volume & energy units",
        route = "unit_converter?importMode=true",
        icon = Icons.Default.Transform,
        testTag = "tool_item_unit_converter",
        category = "Hardware & Ref"
    ),
    StandaloneLabTool(
        id = "periodic_table",
        title = "Interactive Periodic Table",
        subtitle = "Elements, electron configurations & weights",
        route = "periodic_table?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_periodic_table",
        category = "Hardware & Ref"
    ),
    StandaloneLabTool(
        id = "lab_calc_sheet",
        title = "Lab Calc Sheet",
        subtitle = "Mini laboratory spreadsheet and CSV export",
        route = "lab_calc_sheet?importMode=true",
        icon = Icons.Default.Calculate,
        testTag = "tool_item_lab_calc_sheet",
        category = "Hardware & Ref"
    ),
    StandaloneLabTool(
        id = "ph_strip_analyzer",
        title = "4-Row pH Strip Analyzer",
        subtitle = "Camera colorimetric pH estimation",
        route = "ph_strip_analyzer?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_ph_strip_analyzer",
        category = "Hardware & Ref"
    ),
    StandaloneLabTool(
        id = "color_meter",
        title = "Colorimeter & Color Extractor",
        subtitle = "RGB, CIELAB & absorbance extraction",
        route = "color_meter?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_color_meter",
        category = "Hardware & Ref"
    ),
    StandaloneLabTool(
        id = "color_difference",
        title = "Color Difference (Delta E)",
        subtitle = "CIELAB Delta E comparison for sample QC",
        route = "color_difference?importMode=true",
        icon = Icons.Default.Science,
        testTag = "tool_item_color_difference",
        category = "Hardware & Ref"
    ),
    StandaloneLabTool(
        id = "calibration_curve",
        title = "Calibration Curve Regression",
        subtitle = "Linear regression slope, intercept & LOD/LOQ",
        route = "calibration_curve?importMode=true",
        icon = Icons.Default.Calculate,
        testTag = "tool_item_calibration_curve",
        category = "Hardware & Ref"
    ),
    StandaloneLabTool(
        id = "stopwatch",
        title = "Multi-Step Lab Stopwatch",
        subtitle = "Precision reaction timing and lap recording",
        route = "stopwatch?importMode=true",
        icon = Icons.Default.History,
        testTag = "tool_item_stopwatch",
        category = "Hardware & Ref"
    ),
    StandaloneLabTool(
        id = "multitimer",
        title = "Lab Multi-Timer",
        subtitle = "Simultaneous reaction and incubation alerts",
        route = "multitimer?importMode=true",
        icon = Icons.Default.History,
        testTag = "tool_item_multitimer",
        category = "Hardware & Ref"
    ),

    // 7. Research & AI (8 tools)
    StandaloneLabTool(
        id = "voice_lab_copilot",
        title = "Voice Lab Copilot",
        subtitle = "Hands-free voice note logger and assistant",
        route = "voice-lab-copilot?importMode=true",
        icon = Icons.Default.Biotech,
        testTag = "tool_item_voice_copilot",
        category = "Research & AI"
    ),
    StandaloneLabTool(
        id = "spectra_vision_analyzer",
        title = "Spectra Vision AI Analyzer",
        subtitle = "Multimodal AI spectrum interpretation",
        route = "spectra-vision-analyzer?importMode=true",
        icon = Icons.Default.Biotech,
        testTag = "tool_item_spectra_vision",
        category = "Research & AI"
    ),
    StandaloneLabTool(
        id = "digital_ruler",
        title = "Digital Ruler & Particle Size",
        subtitle = "Physical screen caliper, TEM/SEM nanoparticle auto-measurement & CSV data export",
        route = "digital_ruler?importMode=true",
        icon = Icons.Default.Scale,
        testTag = "tool_item_digital_ruler",
        category = "Research & AI"
    ),
    StandaloneLabTool(
        id = "nanoparticle_analyzer",
        title = "TEM/SEM Nanoparticle Analyzer",
        subtitle = "Cluster separation & size distribution CV",
        route = "nanoparticle_analyzer?importMode=true",
        icon = Icons.Default.Grain,
        testTag = "tool_item_nanoparticle_analyzer",
        category = "Research & AI"
    ),
    StandaloneLabTool(
        id = "my_materials",
        title = "My Materials Chemical Inventory",
        subtitle = "Offline inventory with PubChem CAS auto-fill",
        route = "my_materials?importMode=true",
        icon = Icons.Default.Folder,
        testTag = "tool_item_my_materials",
        category = "Research & AI"
    ),
    StandaloneLabTool(
        id = "notebook",
        title = "Electronic Lab Notebook (ELN)",
        subtitle = "Markdown records, observations & protocol logs",
        route = "notebook?importMode=true",
        icon = Icons.Default.Edit,
        testTag = "tool_item_notebook",
        category = "Research & AI"
    ),
    StandaloneLabTool(
        id = "project_workflow",
        title = "Project Workflow Mind Map",
        subtitle = "Visual flowchart protocol milestones & canvas",
        route = "project_workflow?importMode=true",
        icon = Icons.Default.AutoMode,
        testTag = "tool_item_project_workflow",
        category = "Research & AI"
    ),
    StandaloneLabTool(
        id = "scientific_reference_center",
        title = "Scientific Reference Center",
        subtitle = "PDF ingestion, DOI search & citation manager",
        route = "scientific_reference_center?importMode=true",
        icon = Icons.Default.Folder,
        testTag = "tool_item_reference_center",
        category = "Research & AI"
    ),
    StandaloneLabTool(
        id = "chem_sketch",
        title = "ChemSketch Studio",
        subtitle = "92+ glassware, equipment & schematic canvas",
        route = "chem_sketch?importMode=true",
        icon = Icons.Default.Build,
        testTag = "tool_item_chem_sketch",
        category = "Reference"
    )
)

/**
 * 100% Native Jetpack Compose implementation of the Smart Lab Tape Calculator.
 * Eliminates all WebView, HTML, JS, and CORS black screen issues.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartTapeCalculatorScreen(
    onBack: () -> Unit,
    tapeId: String? = null,
    stepLabel: String? = null,
    formula: String? = null,
    toolName: String? = null,
    paramsJson: String? = null,
    finalResult: String? = null,
    onNavigateToTool: ((String) -> Unit)? = null,
    navController: NavController? = null,
    savedStateHandle: SavedStateHandle? = null,
    viewModel: SmartTapeViewModel = viewModel(
        factory = SmartTapeViewModel.Factory(
            androidx.compose.ui.platform.LocalContext.current.applicationContext as Application,
            savedStateHandle ?: navController?.currentBackStackEntry?.savedStateHandle
        )
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedTapes by viewModel.savedTapes.collectAsStateWithLifecycle()
    val savedTapesSearchQuery by viewModel.savedTapesSearchQuery.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var showToolsBottomSheet by remember { mutableStateOf(false) }

    // Initialize or load tape according to tapeId / formula import parameters
    LaunchedEffect(tapeId, stepLabel, formula) {
        if (!formula.isNullOrBlank()) {
            val label = stepLabel ?: toolName ?: "Calculation"
            viewModel.importFormulaStep(label, formula)
        } else if (!tapeId.isNullOrBlank() && tapeId != "new" && tapeId != "active") {
            viewModel.loadTapeById(tapeId)
        } else if (tapeId == "new") {
            if (viewModel.uiState.value.steps.isEmpty() && viewModel.uiState.value.currentInput.isEmpty()) {
                viewModel.newSession(notifyUser = false)
            }
        }
    }

    // Dialog states
    var showSavedTapesSheet by remember { mutableStateOf(false) }
    var showTitleEditDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showNewSessionConfirmDialog by remember { mutableStateOf(false) }
    var stepTitleEditingIndex by remember { mutableStateOf<Int?>(null) }

    // Intercept hardware back button
    BackHandler {
        if (uiState.activeStepId != null || uiState.activeStepIndex != null) {
            viewModel.cancelEditing()
        } else {
            onBack()
        }
    }

    val activeStep = uiState.steps.find { it.id == uiState.activeStepId }
    val activeExpressionLength = activeStep?.expression?.length ?: 0
    val activeStepIndex = remember(uiState.steps, uiState.activeStepId, uiState.activeStepIndex) {
        val found = uiState.steps.indexOfFirst { it.id == uiState.activeStepId }
        if (found >= 0) found else uiState.activeStepIndex
    }

    // Auto-scroll to ensure the active/editing card remains fully visible above the keypad
    LaunchedEffect(uiState.activeStepId, activeStepIndex, activeExpressionLength, uiState.steps.size) {
        val targetIndex = activeStepIndex ?: (uiState.steps.size - 1).takeIf { it >= 0 }
        if (targetIndex != null && targetIndex in uiState.steps.indices) {
            listState.animateScrollToItem(targetIndex)
        }
    }

    // Show toast / snackbar messages
    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .testTag("smart_tape_calculator_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Smart Lab Tape",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = uiState.sessionTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("smart_tape_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    var showOverflowMenu by remember { mutableStateOf(false) }

                    // 0. Saved Tapes Archive / History
                    IconButton(
                        onClick = { showSavedTapesSheet = true },
                        modifier = Modifier.testTag("smart_tape_archive_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = "Saved Tapes Archive",
                            tint = AccentCyan
                        )
                    }

                    // 1. Primary Action: Save Calculation Tape
                    IconButton(
                        onClick = { viewModel.promptSaveTape() },
                        modifier = Modifier.testTag("smart_tape_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Save Calculations",
                            tint = AccentCyan
                        )
                    }

                    // 2. Primary Action: Share / Export Tape
                    IconButton(
                        onClick = { viewModel.openExportDialog() },
                        modifier = Modifier.testTag("smart_tape_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Export Tape",
                            tint = TextSecondary
                        )
                    }

                    // 3. Overflow 3-dot Menu (DropdownMenu)
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("smart_tape_overflow_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = TextSecondary
                            )
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            modifier = Modifier.background(SurfaceDark)
                        ) {
                            // Edit Name
                            DropdownMenuItem(
                                text = { Text("Edit Title", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = TextSecondary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showTitleEditDialog = true
                                },
                                modifier = Modifier.testTag("smart_tape_edit_title_button")
                            )

                            // Add Item / New Session
                            DropdownMenuItem(
                                text = { Text("New Session", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = TextSecondary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showNewSessionConfirmDialog = true
                                },
                                modifier = Modifier.testTag("smart_tape_new_session_button")
                            )

                            // Delete Tape / Clear All
                            DropdownMenuItem(
                                text = { Text("Clear All", color = DangerColor) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = DangerColor
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showClearConfirmDialog = true
                                },
                                modifier = Modifier.testTag("smart_tape_clear_all_button")
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceDark
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(BgDark)
        ) {
            // Receipt Tape (Scrollable list of calculation steps)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (uiState.steps.isEmpty()) {
                    EmptyTapePlaceholder(
                        onStartSample = { viewModel.newSession() }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(
                            items = uiState.steps,
                            key = { _, step -> step.id }
                        ) { index, step ->
                            val isSelected = (step.id == uiState.activeStepId) || (uiState.activeStepIndex == index)
                            TapeStepCard(
                                step = step,
                                isSelected = isSelected,
                                onCardClick = { viewModel.selectStepForEditing(index) },
                                onVariableBadgeClick = { viewModel.appendToken(step.variableName) },
                                onDeleteClick = { viewModel.deleteStep(index) },
                                onUnitClick = { viewModel.openUnitPicker() },
                                onEditTitleClick = { stepTitleEditingIndex = index }
                            )
                        }
                    }
                }
            }

            // Bottom Docked Panel: Active Formula Bar & Scientific Keypad
            BottomDockedKeypadPanel(
                uiState = uiState,
                onOpenTools = { showToolsBottomSheet = true },
                onTokenClick = { viewModel.appendToken(it) },
                onBackspaceClick = { viewModel.backspace() },
                onClearClick = { viewModel.clearInput() },
                onNegateClick = { viewModel.toggleNegate() },
                onCalculateClick = { viewModel.calculate() },
                onToggleKeypad = { viewModel.toggleKeypad() },
                onUnitPickerClick = { viewModel.openUnitPicker() },
                onConstantsPickerClick = { viewModel.openConstantsPicker() },
                onAnsClick = { viewModel.handleKeypadAns() },
                onCancelEdit = { viewModel.cancelEditing() }
            )
        }
    }

    // =========================================================================
    // Dialogs
    // =========================================================================

    // Standalone Chemistry Tools Modal Bottom Sheet
    if (showToolsBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showToolsBottomSheet = false },
            containerColor = SurfaceDark,
            tonalElevation = 16.dp,
            dragHandle = {
                BottomSheetDefaults.DragHandle(color = TextSecondary.copy(alpha = 0.5f))
            }
        ) {
            LabToolsBottomSheetContent(
                onSelectTool = { route ->
                    showToolsBottomSheet = false
                    onNavigateToTool?.invoke(route)
                }
            )
        }
    }

    // Unit Picker Dialog
    if (uiState.showUnitPicker) {
        UnitPickerDialog(
            currentUnit = uiState.activeUnit,
            onUnitSelected = { unit -> viewModel.setActiveUnit(unit) },
            onDismiss = { viewModel.closeUnitPicker() }
        )
    }

    // Constants Picker Dialog
    if (uiState.showConstantsPicker) {
        ConstantsPickerDialog(
            onConstantSelected = { constKey -> viewModel.insertConstant(constKey) },
            onDismiss = { viewModel.closeConstantsPicker() }
        )
    }

    // Export Dialog
    if (uiState.showExportDialog) {
        ExportTapeDialog(
            sessionTitle = uiState.sessionTitle,
            steps = uiState.steps,
            onDismiss = { viewModel.closeExportDialog() },
            onCopy = { text ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Lab Tape Report", text)
                clipboard.setPrimaryClip(clip)
            }
        )
    }

    // 1. Save Calculation Tape Prompt Dialog
    if (uiState.showSaveTapeDialog) {
        var tapeTitleInput by remember(uiState.sessionTitle) { mutableStateOf(uiState.sessionTitle) }
        AlertDialog(
            onDismissRequest = { viewModel.dismissSavePrompt() },
            title = { Text("Save Calculation Tape", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "Enter a title for this calculation session to save it to your lab archive:",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tapeTitleInput,
                        onValueChange = { tapeTitleInput = it },
                        singleLine = true,
                        label = { Text("Calculation Session Title") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AccentCyan,
                            unfocusedBorderColor = TextSecondary.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("save_tape_title_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCurrentTape(tapeTitleInput)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    modifier = Modifier.testTag("save_tape_confirm_button")
                ) {
                    Text("Save to Archive", color = BgDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissSavePrompt() }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = SurfaceDark
        )
    }

    // Edit Session Title Dialog
    if (showTitleEditDialog) {
        var tempTitle by remember { mutableStateOf(uiState.sessionTitle) }
        AlertDialog(
            onDismissRequest = { showTitleEditDialog = false },
            title = { Text("Experiment Title", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = tempTitle,
                    onValueChange = { tempTitle = it },
                    singleLine = true,
                    label = { Text("Experiment title or note") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentCyan
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setSessionTitle(tempTitle)
                        showTitleEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
                ) {
                    Text("Save", color = BgDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTitleEditDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = SurfaceDark
        )
    }

    // Edit Step Title Dialog
    stepTitleEditingIndex?.let { editIdx ->
        val step = uiState.steps.getOrNull(editIdx)
        if (step != null) {
            var stepTitleText by remember { mutableStateOf(step.title) }
            AlertDialog(
                onDismissRequest = { stepTitleEditingIndex = null },
                title = { Text("Title for Step ${step.variableName}", color = TextPrimary) },
                text = {
                    OutlinedTextField(
                        value = stepTitleText,
                        onValueChange = { stepTitleText = it },
                        singleLine = true,
                        label = { Text("Step description (e.g. Molar Mass)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AccentCyan
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updateStepTitle(editIdx, stepTitleText)
                            stepTitleEditingIndex = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
                    ) {
                        Text("Apply", color = BgDark, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { stepTitleEditingIndex = null }) {
                        Text("Cancel", color = TextSecondary)
                    }
                },
                containerColor = SurfaceDark
            )
        }
    }

    // Confirm Clear All Dialog
    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Clear Calculation Tape", color = TextPrimary) },
            text = { Text("All current calculation steps will be cleared. Are you sure?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAll()
                        showClearConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerColor)
                ) {
                    Text("Clear All", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = SurfaceDark
        )
    }

    // Confirm New Session Dialog
    if (showNewSessionConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showNewSessionConfirmDialog = false },
            title = { Text("New Laboratory Session", color = TextPrimary) },
            text = { Text("Start a fresh calculation session?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.newSession()
                        showNewSessionConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
                ) {
                    Text("Start New Session", color = BgDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewSessionConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = SurfaceDark
        )
    }

    // Saved Tapes Archive Panel
    if (showSavedTapesSheet) {
        SavedTapesPanel(
            savedTapes = savedTapes,
            searchQuery = savedTapesSearchQuery,
            onSearchQueryChange = { viewModel.setSavedTapesSearchQuery(it) },
            onLoadTape = { tape ->
                viewModel.loadSavedTape(tape)
                showSavedTapesSheet = false
            },
            onDeleteTape = { id -> viewModel.deleteSavedTape(id) },
            onDismiss = { showSavedTapesSheet = false }
        )
    }
}

/**
 * Calculation Step Card in the Tape.
 * Rendered as a standard, editable math formula row with variable badge, title,
 * expression, and evaluated result.
 */
@Composable
private fun TapeStepCard(
    step: TapeStep,
    isSelected: Boolean,
    onCardClick: () -> Unit,
    onVariableBadgeClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onUnitClick: () -> Unit,
    onEditTitleClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) AccentCyan else Color(0x22FFFFFF),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onCardClick() }
            .testTag("tape_step_card_${step.variableName}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) CardBgActive else CardBgDark
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Header Row: Variable badge, Title, Unit badge, Active indicator, Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Variable badge (Click to insert token)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) AccentCyan else Color(0x3300D2D3))
                        .clickable { onVariableBadgeClick() }
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = step.variableName,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) BgDark else AccentCyan,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Active "LIVE EDITING" Pill if selected
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFFECA57).copy(alpha = 0.2f))
                            .border(1.dp, Color(0xFFFECA57), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "LIVE EDITING",
                            color = Color(0xFFFECA57),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                // Step Title: R{N} | <Tool>
                val titleText = if (step.title.isNotEmpty()) {
                    if (step.title.startsWith(step.variableName)) step.title else "${step.variableName} | ${step.title}"
                } else {
                    "Step ${step.variableName}"
                }
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (step.title.isNotEmpty()) TextPrimary else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onEditTitleClick() }
                )

                // Unit Chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x1A00D2D3))
                        .clickable { onUnitClick() }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (step.unit != "none") step.unit else "No unit",
                        color = AccentCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Delete button
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("delete_step_${step.variableName}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Delete Step",
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Expression line: LIVE in-place editing display with no line limits and natural wrapping
            val expressionDisplay = if (step.expression.isNotEmpty()) {
                step.expression
            } else if (isSelected) {
                "Type formula with keypad..."
            } else {
                "—"
            }

            Text(
                text = expressionDisplay,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = when {
                        step.expression.isEmpty() -> TextMuted
                        isSelected -> Color(0xFFE2E8F0)
                        else -> TextSecondary
                    }
                ),
                maxLines = Int.MAX_VALUE,
                softWrap = true,
                overflow = TextOverflow.Clip,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tape_step_expression_${step.variableName}")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Result line: Real-time evaluated result displayed dynamically inside the active card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "=",
                    style = MaterialTheme.typography.titleLarge,
                    color = AccentCyan,
                    fontWeight = FontWeight.Light,
                    modifier = Modifier.padding(end = 6.dp)
                )

                if (step.isValid) {
                    val formatted = step.resultFormatted
                    val displayResult = if (formatted.isNotEmpty() && formatted != "—") {
                        formatted
                    } else if (isSelected && step.expression.isNotEmpty()) {
                        "..."
                    } else {
                        "—"
                    }

                    Text(
                        text = displayResult,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (displayResult == "...") TextMuted else TextPrimary,
                            fontFamily = FontFamily.Monospace
                        ),
                        modifier = Modifier.testTag("tape_step_result_${step.variableName}")
                    )
                    if (step.unit != "none" && displayResult != "..." && displayResult != "—") {
                        Text(
                            text = " ${step.unit}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AccentCyan,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = if (isSelected) "..." else (step.errorMessage ?: "Calculation Error"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSelected) TextMuted else DangerColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("tape_step_error_${step.variableName}")
                    )
                }
            }
        }
    }
}

/**
 * Bottom Docked Input Bar and Scientific Keypad.
 */
@Composable
private fun BottomDockedKeypadPanel(
    uiState: SmartTapeUiState,
    onOpenTools: () -> Unit,
    onTokenClick: (String) -> Unit,
    onBackspaceClick: () -> Unit,
    onClearClick: () -> Unit,
    onNegateClick: () -> Unit,
    onCalculateClick: () -> Unit,
    onToggleKeypad: () -> Unit,
    onUnitPickerClick: () -> Unit,
    onConstantsPickerClick: () -> Unit,
    onAnsClick: () -> Unit,
    onCancelEdit: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceDark,
        tonalElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 1.dp)

            // Simplified Indicator & Action Bar (Formula text display removed; handled in-place in active card)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isEditing = uiState.activeStepId != null || uiState.activeStepIndex != null
                val activeStep = uiState.steps.find { it.id == uiState.activeStepId }
                    ?: uiState.activeStepIndex?.let { uiState.steps.getOrNull(it) }

                // Simplified Indicator: Tag saying "Editing R1" (or "Editing R{n}" / "New Step R{n}")
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isEditing) Color(0xFFFECA57).copy(alpha = 0.2f) else AccentCyanDim,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isEditing) Color(0xFFFECA57) else AccentCyan.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.testTag("tape_editing_indicator_tag")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isEditing) Color(0xFFFECA57) else AccentCyan)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val indicatorLabel = if (activeStep != null) {
                            "Editing ${activeStep.variableName}"
                        } else {
                            "New Step R${uiState.steps.size + 1}"
                        }
                        Text(
                            text = indicatorLabel,
                            color = if (isEditing) Color(0xFFFECA57) else AccentCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                if (isEditing) {
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onCancelEdit,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("cancel_edit_indicator_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel Editing",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Dedicated Tools Button (Flask icon)
                IconButton(
                    onClick = onOpenTools,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("smart_tape_tools_icon_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = "Open Standalone Tools",
                        tint = AccentCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Toggle keypad button
                IconButton(
                    onClick = onToggleKeypad,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("toggle_keypad_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isKeypadExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        contentDescription = "Toggle Keypad",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Scientific Keypad
            AnimatedVisibility(
                visible = uiState.isKeypadExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Row 1: Function Controls (Unit, Const, C, ⌫)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KeypadButton(
                            text = "Unit",
                            subText = uiState.activeUnit.take(4),
                            bg = KeyFnBg,
                            modifier = Modifier.weight(1f),
                            onClick = onUnitPickerClick
                        )
                        KeypadButton(
                            text = "Const",
                            subText = "Values",
                            bg = KeyFnBg,
                            modifier = Modifier.weight(1f),
                            onClick = onConstantsPickerClick
                        )
                        KeypadButton(
                            text = "C",
                            subText = "Clear",
                            bg = Color(0xFF3B252C),
                            textColor = DangerColor,
                            modifier = Modifier.weight(1f),
                            onClick = onClearClick
                        )
                        KeypadButton(
                            text = "⌫",
                            bg = KeyOpBg,
                            textColor = AccentCyan,
                            modifier = Modifier.weight(1f),
                            onClick = onBackspaceClick
                        )
                    }

                    // Row 2: Parentheses, Power, Sqrt, Division
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KeypadButton(text = "(", bg = KeyOpBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("(") })
                        KeypadButton(text = ")", bg = KeyOpBg, modifier = Modifier.weight(1f), onClick = { onTokenClick(")") })
                        KeypadButton(text = "^", bg = KeyOpBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("^") })
                        KeypadButton(text = "√", bg = KeyOpBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("sqrt(") })
                        KeypadButton(text = "÷", bg = KeyOpBg, textColor = AccentCyan, modifier = Modifier.weight(1f), onClick = { onTokenClick(" / ") })
                    }

                    // Row 3: 7, 8, 9, Multiply, Log
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KeypadButton(text = "7", bg = KeyNumBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("7") })
                        KeypadButton(text = "8", bg = KeyNumBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("8") })
                        KeypadButton(text = "9", bg = KeyNumBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("9") })
                        KeypadButton(text = "×", bg = KeyOpBg, textColor = AccentCyan, modifier = Modifier.weight(1f), onClick = { onTokenClick(" * ") })
                        KeypadButton(text = "log", subText = "log10", bg = KeyFnBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("log(") })
                    }

                    // Row 4: 4, 5, 6, Subtract, Ln
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KeypadButton(text = "4", bg = KeyNumBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("4") })
                        KeypadButton(text = "5", bg = KeyNumBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("5") })
                        KeypadButton(text = "6", bg = KeyNumBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("6") })
                        KeypadButton(text = "−", bg = KeyOpBg, textColor = AccentCyan, modifier = Modifier.weight(1f), onClick = { onTokenClick(" - ") })
                        KeypadButton(text = "ln", subText = "loge", bg = KeyFnBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("ln(") })
                    }

                    // Row 5: 1, 2, 3, Add, Previous Result (ANS)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KeypadButton(text = "1", bg = KeyNumBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("1") })
                        KeypadButton(text = "2", bg = KeyNumBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("2") })
                        KeypadButton(text = "3", bg = KeyNumBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("3") })
                        KeypadButton(text = "+", bg = KeyOpBg, textColor = AccentCyan, modifier = Modifier.weight(1f), onClick = { onTokenClick(" + ") })
                        KeypadButton(text = "ANS", subText = "R_prev", bg = KeyFnBg, textColor = AccentCyan, modifier = Modifier.weight(1f), onClick = onAnsClick)
                    }

                    // Row 6: 0, Dot, Negate, Equal (Calculate)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KeypadButton(text = "0", bg = KeyNumBg, modifier = Modifier.weight(1f), onClick = { onTokenClick("0") })
                        KeypadButton(text = ".", bg = KeyNumBg, modifier = Modifier.weight(1f), onClick = { onTokenClick(".") })
                        KeypadButton(text = "±", bg = KeyOpBg, modifier = Modifier.weight(1f), onClick = onNegateClick)
                        KeypadButton(
                            text = "= Calculate",
                            bg = AccentCyan,
                            textColor = BgDark,
                            isPrimary = true,
                            modifier = Modifier.weight(2f),
                            onClick = onCalculateClick
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

/**
 * Reusable Keypad Button with standard 48dp minimum touch target.
 */
@Composable
private fun KeypadButton(
    text: String,
    modifier: Modifier = Modifier,
    subText: String? = null,
    bg: Color = KeyNumBg,
    textColor: Color = TextPrimary,
    isPrimary: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = text,
                fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
                fontSize = if (isPrimary) 15.sp else 16.sp,
                color = textColor
            )
            if (subText != null) {
                Text(
                    text = subText,
                    fontSize = 9.sp,
                    color = if (isPrimary) BgDark.copy(alpha = 0.7f) else TextMuted
                )
            }
        }
    }
}

/**
 * Placeholder when no calculations are present.
 */
@Composable
private fun EmptyTapePlaceholder(
    onStartSample: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(AccentCyanDim),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Science,
                contentDescription = null,
                tint = AccentCyan,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "The calculation tape is empty",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Use the keypad below to write formulas and steps. Sequential results are accessible via R1, R2... in subsequent steps.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onStartSample,
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
        ) {
            Text("Load Stoichiometry Template", color = BgDark, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Unit Selection Dialog.
 */
@Composable
private fun UnitPickerDialog(
    currentUnit: String,
    onUnitSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Laboratory Unit",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmartTapeViewModel.UNIT_CATEGORIES.forEach { (catName, units) ->
                    item {
                        Text(
                            text = catName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AccentCyan,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            units.forEach { unit ->
                                val isSelected = currentUnit == unit
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) AccentCyan else Color(0x1FFFFFFF))
                                        .clickable { onUnitSelected(unit) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = unit,
                                        color = if (isSelected) BgDark else TextPrimary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = AccentCyan)
            }
        },
        containerColor = SurfaceDark
    )
}

/**
 * Constants Picker Dialog.
 */
@Composable
private fun ConstantsPickerDialog(
    onConstantSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val constantsList = listOf(
        Triple("NA", "Avogadro's Number", "6.022 × 10²³ mol⁻¹"),
        Triple("R_gas", "Gas Constant (L·atm)", "0.082057 L·atm/(mol·K)"),
        Triple("R_si", "Gas Constant (SI)", "8.31446 J/(mol·K)"),
        Triple("F_const", "Faraday Constant", "96485.33 C/mol"),
        Triple("h_const", "Planck Constant", "6.626 × 10⁻³⁴ J·s"),
        Triple("c_light", "Speed of Light", "2.998 × 10⁸ m/s"),
        Triple("pi", "Pi (π)", "3.14159265..."),
        Triple("e", "Euler's Number (e)", "2.71828182...")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Scientific Constants",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(constantsList.size) { idx ->
                    val (key, name, value) = constantsList[idx]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onConstantSelected(key) },
                        colors = CardDefaults.cardColors(containerColor = CardBgDark)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = key, fontWeight = FontWeight.Bold, color = AccentCyan)
                                Text(text = name, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Text(text = value, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = AccentCyan)
            }
        },
        containerColor = SurfaceDark
    )
}

/**
 * Export Tape Report Dialog.
 */
@Composable
private fun ExportTapeDialog(
    sessionTitle: String,
    steps: List<TapeStep>,
    onDismiss: () -> Unit,
    onCopy: (String) -> Unit
) {
    val reportText = remember(sessionTitle, steps) {
        buildString {
            appendLine("# Lab Calculation Tape Report: $sessionTitle")
            appendLine("--------------------------------------------")
            steps.forEachIndexed { idx, s ->
                appendLine("Step ${s.variableName}: ${s.title.ifEmpty { "Step " + (idx + 1) }}")
                appendLine("Formula: ${s.expression}")
                appendLine("Result: ${s.resultFormatted} ${if (s.unit != "none") s.unit else ""}")
                appendLine()
            }
            appendLine("Generated: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date())}")
        }
    }

    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Export Calculation Tape", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = reportText,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentCyan
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCopy(reportText)
                    copied = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    tint = BgDark,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (copied) "Copied! ✓" else "Copy to Clipboard",
                    color = BgDark,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        },
        containerColor = SurfaceDark
    )
}

/**
 * Clean ModalBottomSheet content displaying standalone chemistry tools and calculators.
 */
@Composable
private fun LabToolsBottomSheetContent(
    onSelectTool: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .testTag("lab_tools_bottom_sheet")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Science,
                contentDescription = null,
                tint = AccentCyan,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Chemistry Tools & Calculators",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Calculate in standalone tool and import formula directly to Tape",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        HorizontalDivider(color = Color(0x1FFFFFFF), modifier = Modifier.padding(bottom = 12.dp))

        androidx.compose.foundation.lazy.LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            items(STANDALONE_LAB_TOOLS.size) { index ->
                val tool = STANDALONE_LAB_TOOLS[index]
                Surface(
                    onClick = { onSelectTool(tool.route) },
                    shape = RoundedCornerShape(12.dp),
                    color = CardBgDark,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x22FFFFFF)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(tool.testTag)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentCyanDim),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = null,
                                tint = AccentCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tool.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(
                                text = tool.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
