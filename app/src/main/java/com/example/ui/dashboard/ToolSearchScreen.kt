package com.example.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.*
import kotlinx.coroutines.launch

data class SearchableToolItem(
    val id: String,
    val name: String,
    val route: String,
    val subtitle: String,
    val categoryId: String,
    val categoryName: String,
    val categoryColor: Color,
    val icon: ImageVector,
    val badge: String? = null,
    val isComingSoon: Boolean = false,
    val keywords: List<String> = emptyList()
)

object ToolSearchCatalog {
    fun getAllSearchableTools(): List<SearchableToolItem> {
        val list = mutableListOf<SearchableToolItem>()

        // Core App Tools
        list.add(
            SearchableToolItem(
                id = "smart_tape",
                name = "Smart Lab Tape Calculator",
                route = "lab_calculator",
                subtitle = "Interactive calculation paper tape, step-by-step history & session exports",
                categoryId = "reference",
                categoryName = "Core Tools",
                categoryColor = Color(0xFFEDE7F6),
                icon = Icons.Default.Calculate,
                badge = "Essential",
                keywords = listOf("tape", "history", "paper tape", "scratchpad", "chain", "calculator", "session", "archive", "export")
            )
        )
        list.add(
            SearchableToolItem(
                id = "project_workflow",
                name = "Project Workflow Mind Map",
                route = "project_workflow",
                subtitle = "Visual experimental flowchart tree, protocol milestones & synthesis tracks",
                categoryId = "reference",
                categoryName = "Core Tools",
                categoryColor = Color(0xFFE8EAF6),
                icon = Icons.Default.AccountTree,
                badge = "Visual",
                keywords = listOf("mind map", "workflow", "flowchart", "protocol", "tree", "experiment plan", "nodes", "project")
            )
        )
        list.add(
            SearchableToolItem(
                id = "notebook",
                name = "Electronic Lab Notebook",
                route = "notebook",
                subtitle = "Structured lab notes, Markdown records, observations & image attachments",
                categoryId = "reference",
                categoryName = "Core Tools",
                categoryColor = Color(0xFFF3E5F5),
                icon = Icons.Default.Book,
                keywords = listOf("notebook", "notes", "eln", "log", "journal", "observations", "markdown")
            )
        )
        list.add(
            SearchableToolItem(
                id = "ai_key_vault",
                name = "AI API Key Vault",
                route = "ai_key_vault",
                subtitle = "Configure Gemini, OpenRouter & local LLM inference credentials securely",
                categoryId = "ai_assistant",
                categoryName = "AI Assistant",
                categoryColor = Color(0xFFEDE7F6),
                icon = Icons.Default.Key,
                keywords = listOf("api key", "gemini", "openrouter", "vault", "credentials", "token", "settings")
            )
        )

        val seenRoutes = list.map { it.route }.toMutableSet()

        // Iterate through categories
        for (category in categories) {
            for (calc in category.calculators) {
                // Avoid duplicates with core tools or across categories (e.g., chemical_kinetics)
                if (calc.route == "smart_tape" || !seenRoutes.add(calc.route)) continue

                val icon = calc.icon ?: when (calc.route) {
                    "salt_dissolution" -> SaltFormationDissolutionVectorIcon
                    "solubility_predictor" -> SolubilityPredictorVectorIcon
                    "molarity" -> MolarityVectorIcon
                    "buffer_ph" -> BufferPreparationVectorIcon
                    "concentration" -> Icons.Default.BubbleChart
                    "serial_dilution" -> Icons.Default.LinearScale
                    "solution_dilution" -> Icons.Default.InvertColors
                    "molality" -> Icons.Default.Scale
                    "ppm_molarity" -> Icons.Default.SyncAlt
                    "normality" -> Icons.Default.Percent
                    "heteroatom_nmr_analyzer" -> Icons.Default.GraphicEq
                    "carbon_nmr_analyzer" -> Icons.Default.Insights
                    "nmr_analyzer" -> Icons.Default.ShowChart
                    "raman_analyzer" -> Icons.Default.Sensors
                    "ir_lookup" -> Icons.Default.Waves
                    "chemical_databases" -> Icons.Default.Storage
                    "my_materials" -> Icons.Default.Inventory2
                    "solvent_miscibility" -> Icons.Default.Water
                    "eds_analyzer" -> Icons.Default.BarChart
                    "chem_sketch" -> Icons.Default.Architecture
                    "structure_analyzer" -> Icons.Default.Hub
                    "material_analysis" -> Icons.Default.Lightbulb
                    "nfpa_704" -> Icons.Default.Warning
                    "chemical_incompatibility" -> Icons.Default.ReportProblem
                    "emergency_first_aid" -> Icons.Default.MedicalServices
                    "ghs_symbols" -> Icons.Default.Dangerous
                    "labware_cleaning_guide" -> Icons.Default.CleaningServices
                    "offline_sds" -> Icons.Default.MenuBook
                    "calibration_curve" -> Icons.Default.Timeline
                    "ph_strip_analyzer" -> Icons.Default.Colorize
                    "stopwatch" -> Icons.Default.Timer
                    "multitimer" -> Icons.Default.HourglassTop
                    "unit_converter" -> Icons.Default.Calculate
                    "color_meter" -> Icons.Default.Palette
                    "lux_meter" -> Icons.Default.WbSunny
                    "audio_logger" -> Icons.Default.Mic
                    "digital_ruler" -> Icons.Default.Straighten
                    else -> Icons.Default.Biotech
                }

                val keywords = mutableListOf<String>()
                when (calc.route) {
                    "molarity" -> keywords.addAll(listOf("molar", "volume", "concentration", "solute", "solution", "mol/L", "mass", "MW"))
                    "buffer_ph" -> keywords.addAll(listOf("henderson", "hasselbalch", "buffer", "pH", "pKa", "acid", "conjugate base", "salt", "pOH"))
                    "ph_h_ion" -> keywords.addAll(listOf("pH", "pOH", "hydrogen", "hydronium", "hydroxide", "H+", "OH-", "acid", "base", "acidity"))
                    "pka" -> keywords.addAll(listOf("Ka", "pKa", "acid dissociation", "weak acid", "equilibrium", "constant", "pKb"))
                    "target_ph_adjuster" -> keywords.addAll(listOf("target pH", "adjuster", "pH adjustment", "stock acid", "stock base", "unbuffered", "titration", "volume added", "pipette", "dropper", "acid base adjust", "reach pH"))
                    "solution_dilution" -> keywords.addAll(listOf("C1V1", "M1V1", "dilute", "stock", "solution", "volume", "concentration", "dilution"))
                    "serial_dilution" -> keywords.addAll(listOf("dilution factor", "tube", "well", "plate", "series", "concentration", "microwell"))
                    "salt_dissolution" -> keywords.addAll(listOf("salt", "dissolve", "hydrate", "solvation", "ionic", "crystal", "precipitation"))
                    "solubility_predictor" -> keywords.addAll(listOf("solubility", "insoluble", "rules", "precipitate", "Ksp", "aqueous", "ions"))
                    "molality" -> keywords.addAll(listOf("molal", "m", "kg", "solvent mass", "solute", "temperature independent"))
                    "normality" -> keywords.addAll(listOf("equivalents", "N", "equivalent weight", "valence", "titration norm"))
                    "ppm_molarity" -> keywords.addAll(listOf("parts per million", "ppm", "ppb", "mg/L", "converter", "microgram"))
                    "species_concentration" -> keywords.addAll(listOf("precursor", "elemental", "species", "formula", "stock mass", "trace"))
                    "universal_stoichiometry" -> keywords.addAll(listOf("stoichiometry", "reaction", "molar ratio", "moles", "grams", "Avogadro", "molecules", "gas volume", "particles"))
                    "molar_mass" -> keywords.addAll(listOf("molecular weight", "MW", "formula weight", "molar mass", "elements", "grams/mol", "composition", "mass percent"))
                    "molar_mass_gas" -> keywords.addAll(listOf("ideal gas", "PV=nRT", "gas law", "density", "pressure", "temperature", "R constant", "vapor"))
                    "percent_yield" -> keywords.addAll(listOf("yield", "theoretical", "actual", "limiting reactant", "recovery", "percentage", "reagent"))
                    "chemical_equation_balancer" -> keywords.addAll(listOf("balance", "equation", "reaction", "coefficients", "conservation", "reactants", "products", "balancer"))
                    "titration" -> keywords.addAll(listOf("titrate", "buret", "equivalence point", "analyte", "titrant", "neutralization", "curve", "inflection"))
                    "chemical_kinetics" -> keywords.addAll(listOf("kinetics", "rate law", "Arrhenius", "activation energy", "Ea", "half life", "reaction order", "rate constant"))
                    "/reactions/ton-tof" -> keywords.addAll(listOf("catalyst", "TON", "TOF", "turnover number", "turnover frequency", "catalytic activity"))
                    "atom_economy" -> keywords.addAll(listOf("green chemistry", "atom economy", "waste", "sustainability", "atom utilization", "E factor"))
                    "reagent_selector_screen" -> keywords.addAll(listOf("reagents", "reactants", "catalog", "properties", "synthesis", "organic"))
                    "thermodynamics" -> keywords.addAll(listOf("Gibbs", "free energy", "enthalpy", "entropy", "delta G", "delta H", "delta S", "van t hoff", "spontaneous"))
                    "colligative_properties" -> keywords.addAll(listOf("boiling point", "freezing point", "osmotic pressure", "Raoult", "van t hoff", "vapor pressure", "colligative"))
                    "electrochemistry" -> keywords.addAll(listOf("Nernst", "redox", "potential", "galvanic", "electrolysis", "Faraday", "voltage", "E cell", "battery"))
                    "real_gases" -> keywords.addAll(listOf("Van der Waals", "compressibility", "non-ideal", "Clausius Clapeyron", "vapor pressure", "real gas"))
                    "beer_lambert" -> keywords.addAll(listOf("spectrophotometer", "absorbance", "transmittance", "extinction coefficient", "path length", "UV-Vis", "OD600"))
                    "nmr_analyzer" -> keywords.addAll(listOf("proton", "1H-NMR", "chemical shift", "ppm", "multiplet", "splitting", "coupling constant", "J coupling"))
                    "carbon_nmr_analyzer" -> keywords.addAll(listOf("carbon", "13C-NMR", "DEPT", "chemical shift", "ppm", "broadband", "quaternary"))
                    "heteroatom_nmr_analyzer" -> keywords.addAll(listOf("fluorine", "phosphorus", "19F", "31P", "heteroatom", "NMR", "organophosphorus"))
                    "ir_lookup" -> keywords.addAll(listOf("infrared", "FTIR", "vibrational", "functional group", "wavenumber", "cm-1", "carbonyl", "hydroxyl", "peaks"))
                    "raman_analyzer" -> keywords.addAll(listOf("Raman scattering", "shifts", "spectroscopy", "laser", "wavenumbers", "Stokes"))
                    "eds_analyzer" -> keywords.addAll(listOf("energy dispersive", "x-ray", "EDS", "EDX", "SEM", "elemental analysis", "spectra"))
                    "chem_sketch" -> keywords.addAll(listOf("chem sketch", "chemsketch", "chemschem", "schematic", "glassware", "apparatus", "flask", "condenser", "reaction arrow", "benzene", "draw"))
                    "structure_analyzer" -> keywords.addAll(listOf("chemical structure", "chem sketch", "chemsketch", "SMILES", "mol", "JSME", "sketcher", "draw molecule", "2D structure", "benzene"))
                    "solvent_miscibility" -> keywords.addAll(listOf("polarity", "boiling point", "density", "miscible", "dielectric", "organic solvent", "solvent table"))
                    "my_materials" -> keywords.addAll(listOf("materials", "inventory", "chemicals", "chemical stock", "reagents", "CAS", "PubChem", "auto-fill", "bottles", "storage", "molar mass", "SMILES"))
                    "chemical_databases" -> keywords.addAll(listOf("PubChem", "ChemSpider", "NIST", "SDBS", "ChEMBL", "lookup", "CAS", "database"))
                    "material_analysis" -> keywords.addAll(listOf("characterization", "XRD", "TEM", "SEM", "TGA", "DSC", "recommender", "material"))
                    "nfpa_704" -> keywords.addAll(listOf("diamond", "flammability", "health", "instability", "special hazard", "hazard rating", "fire diamond"))
                    "chemical_incompatibility" -> keywords.addAll(listOf("incompatible", "mixing", "explosion", "reactive", "storage matrix", "hazards", "segregation"))
                    "emergency_first_aid" -> keywords.addAll(listOf("first aid", "spill", "splash", "burn", "inhalation", "eyewash", "safety shower", "poison", "emergency"))
                    "ghs_symbols" -> keywords.addAll(listOf("pictograms", "hazard symbols", "corrosive", "toxic", "flammable", "explosive", "environmental", "GHS"))
                    "labware_cleaning_guide" -> keywords.addAll(listOf("wash", "base bath", "acid bath", "aqua regia", "piranha", "glassware", "cuvettes", "cleaning protocol"))
                    "offline_sds" -> keywords.addAll(listOf("safety data sheet", "SDS", "MSDS", "PubChem SDS", "hazard statements", "precautionary"))
                    "scientific_reference_center" -> keywords.addAll(listOf("reference", "PDF", "papers", "DOI", "literature", "library", "citations"))
                    "periodic_table" -> keywords.addAll(listOf("elements", "atomic number", "electronegativity", "electron configuration", "metals", "halogens", "table"))
                    "lab_calc_sheet" -> keywords.addAll(listOf("spreadsheet", "table", "excel", "CSV", "data sheet", "formulas", "grid"))
                    "calibration_curve" -> keywords.addAll(listOf("linear regression", "R squared", "standard curve", "slope", "intercept", "LOD", "LOQ", "calibration"))
                    "ph_strip_analyzer" -> keywords.addAll(listOf("pH paper", "strip", "colorimetry", "camera", "color comparison", "analyzer"))
                    "stopwatch" -> keywords.addAll(listOf("chronometer", "laps", "reaction timer", "seconds", "stopwatch"))
                    "multitimer" -> keywords.addAll(listOf("lab timer", "alarms", "incubator", "multiple timers", "countdown", "timer"))
                    "unit_converter" -> keywords.addAll(listOf("conversion", "pressure", "temperature", "volume", "mass", "atm", "bar", "psi", "Kelvin", "unit"))
                    "color_meter" -> keywords.addAll(listOf("colorimeter", "RGB", "CIELAB", "HEX", "absorbance", "color extraction", "camera"))
                    "color_difference" -> keywords.addAll(listOf("Delta E", "CIELAB", "color tolerance", "reference comparison", "difference"))
                    "timelapse" -> keywords.addAll(listOf("time lapse", "interval camera", "crystal growth", "reaction video", "stitcher", "timelapse"))
                    "lux_meter" -> keywords.addAll(listOf("light", "photometer", "lux", "illuminance", "photochemistry", "sensor"))
                    "audio_logger" -> keywords.addAll(listOf("voice dictation", "lab notes", "audio transcription", "speech", "dual logger"))
                    "digital_ruler" -> keywords.addAll(listOf("measure", "ruler", "mm", "inches", "TLC plate", "Rf value", "scale", "nanoparticle", "TEM", "SEM", "auto measure"))
                    "nanoparticle_analyzer" -> keywords.addAll(listOf("nanoparticle", "TEM", "SEM", "particle size", "cluster", "separation", "distance transform", "auto measure", "diameter", "microscopy"))
                    "voice-lab-copilot" -> keywords.addAll(listOf("AI", "gemini", "voice", "hands-free", "assistant", "copilot", "voice control"))
                    "reaction-ai-predictor" -> keywords.addAll(listOf("retrosynthesis", "reaction path", "predictor", "AI", "organic synthesis"))
                    "spectra-vision-analyzer" -> keywords.addAll(listOf("AI vision", "gemini vision", "spectrum image", "peak finder", "vision AI", "spectrum"))
                    "lab_pomodoro" -> keywords.addAll(listOf("pomodoro", "focus", "sprint", "incubation sync", "break timer", "wellness"))
                    "caffeine_hydration" -> keywords.addAll(listOf("water", "coffee", "caffeine", "hydration", "half-life", "wellness", "sleep"))
                    "ergonomics_stretch" -> keywords.addAll(listOf("posture", "pipetting strain", "carpal tunnel", "microscope neck", "stretches", "ergonomics"))
                    "ambient_soundscapes" -> keywords.addAll(listOf("white noise", "binaural beats", "focus music", "hood noise masking", "soundscape"))
                    "lab_flow" -> keywords.addAll(listOf("glassware", "puzzle", "flow", "apparatus architect", "game", "synthesis challenge"))
                    "cipher_lab" -> keywords.addAll(listOf("cipher", "puzzle", "trivia", "word search", "fact architect", "scientific riddle"))
                    "lab-timeline-scheduler" -> keywords.addAll(listOf("gantt", "protocol", "timeline", "routine", "scheduling", "parallel steps", "alerts"))
                }

                list.add(
                    SearchableToolItem(
                        id = calc.id ?: calc.route,
                        name = calc.name,
                        route = calc.route,
                        subtitle = calc.subtitle ?: "${category.name} analysis & calculation utility",
                        categoryId = category.id,
                        categoryName = category.name,
                        categoryColor = category.color,
                        icon = icon,
                        badge = calc.badge,
                        isComingSoon = calc.isComingSoon,
                        keywords = keywords
                    )
                )
            }
        }

        return list
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolSearchScreen(
    dashboardViewModel: DashboardViewModel,
    onNavigateToTool: (String) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>("ALL") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val allTools = remember { ToolSearchCatalog.getAllSearchableTools() }

    val trendingKeywords = listOf(
        "Molarity",
        "Buffer pH",
        "Molar Mass",
        "1H-NMR",
        "Periodic Table",
        "Dilution",
        "SDS Library",
        "Titration",
        "Colligative",
        "Beer-Lambert",
        "Kinetics",
        "First-Aid"
    )

    val filteredTools = remember(searchQuery, selectedCategoryFilter, favorites) {
        allTools.filter { tool ->
            // Category / Favorite filter
            val matchesCategory = when (selectedCategoryFilter) {
                null, "ALL" -> true
                "FAVORITES" -> favorites.contains(tool.route)
                else -> tool.categoryId == selectedCategoryFilter
            }

            if (!matchesCategory) return@filter false

            if (searchQuery.isBlank()) return@filter true

            val queryTokens = searchQuery.trim().lowercase().split(" ").filter { it.isNotBlank() }
            queryTokens.all { token ->
                tool.name.lowercase().contains(token) ||
                tool.subtitle.lowercase().contains(token) ||
                tool.categoryName.lowercase().contains(token) ||
                tool.keywords.any { it.lowercase().contains(token) }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("btnBack")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester)
                                .testTag("search_text_field"),
                            placeholder = {
                                Text(
                                    "Search 50+ tools, formulas, SDS...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.testTag("btnClearSearch")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear search",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Category Filter Chips Row
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategoryFilter == "ALL",
                                onClick = { selectedCategoryFilter = "ALL" },
                                label = { Text("All (${allTools.size})") },
                                leadingIcon = if (selectedCategoryFilter == "ALL") {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("filter_chip_all")
                            )
                        }

                        item {
                            FilterChip(
                                selected = selectedCategoryFilter == "FAVORITES",
                                onClick = { selectedCategoryFilter = "FAVORITES" },
                                label = { Text("Starred (${favorites.size})") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = if (selectedCategoryFilter == "FAVORITES") Color(0xFFFFB300) else OutlineColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("filter_chip_favorites")
                            )
                        }

                        items(categories) { category ->
                            val isSelected = selectedCategoryFilter == category.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedCategoryFilter = if (isSelected) "ALL" else category.id
                                },
                                label = { Text(category.name.substringBefore("/")) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = category.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("filter_chip_${category.id}")
                            )
                        }
                    }
                }
            }
        },
        containerColor = BackgroundLight
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Trending suggestions pill section (only when searchQuery is empty)
            if (searchQuery.isEmpty() && selectedCategoryFilter == "ALL") {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = "QUICK LAB SEARCHES",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(trendingKeywords) { keyword ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            searchQuery = keyword
                                        }
                                        .testTag("chip_trending_$keyword")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.TrendingUp,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = keyword,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Results count header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val countText = if (searchQuery.isBlank() && selectedCategoryFilter == "ALL") {
                        "All Tools (${filteredTools.size})"
                    } else {
                        "Found ${filteredTools.size} tool${if (filteredTools.size != 1) "s" else ""}"
                    }
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (searchQuery.isNotEmpty() || selectedCategoryFilter != "ALL") {
                        TextButton(
                            onClick = {
                                searchQuery = ""
                                selectedCategoryFilter = "ALL"
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp).testTag("btnResetFilters")
                        ) {
                            Text("Reset", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (filteredTools.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No tools found",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "No laboratory tools matched '$searchQuery'. Try searching with broader chemical terms like 'molar', 'pH', 'NMR', or 'yield'."
                            } else {
                                "No items in this filter. Add tools to Starred or choose another category."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = {
                                searchQuery = ""
                                selectedCategoryFilter = "ALL"
                            },
                            modifier = Modifier.testTag("btnClearFilterButton")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Show All Tools")
                        }
                    }
                }
            } else {
                items(
                    items = filteredTools,
                    key = { "${it.categoryId}_${it.id}_${it.route}" }
                ) { tool ->
                    val isFavorite = favorites.contains(tool.route)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (tool.isComingSoon) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "${tool.name} is scheduled for an upcoming AI update!",
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                } else {
                                    onNavigateToTool(tool.route)
                                }
                            }
                            .testTag("tool_item_${tool.route}"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Icon Box
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tool.categoryColor,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = null,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            // Details
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = tool.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )

                                    if (tool.badge != null) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (tool.isComingSoon) Color(0xFFF3E8FF) else Color(0xFFE8F5E9)
                                        ) {
                                            Text(
                                                text = tool.badge,
                                                color = if (tool.isComingSoon) Color(0xFF7C3AED) else Color(0xFF2E7D32),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                Text(
                                    text = tool.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 16.sp
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                // Category Pill Tag
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Text(
                                        text = tool.categoryName.substringBefore("/").trim(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Favorite Toggle & Navigation Indicator
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!tool.isComingSoon) {
                                    IconButton(
                                        onClick = { dashboardViewModel.toggleFavorite(tool.route) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("btnFavorite_${tool.route}")
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                                            tint = if (isFavorite) Color(0xFFFFB300) else OutlineColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Coming Soon",
                                        tint = OutlineColor.copy(alpha = 0.5f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = OutlineColor.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
