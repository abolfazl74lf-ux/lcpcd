package com.example.ui.dashboard

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.*
import kotlinx.coroutines.launch

data class Category(
    val id: String,
    val name: String,
    val icon: ImageVector,
    val color: Color,
    val calculators: List<CalculatorItem>,
    val subtitle: String? = null,
    val badge: String? = null,
    val gradientColors: List<Color>? = null
)
data class CalculatorItem(
    val name: String,
    val route: String,
    val icon: ImageVector? = null,
    val subtitle: String? = null,
    val badge: String? = null,
    val isComingSoon: Boolean = false,
    val id: String? = null,
    val status: String = "active"
)

val categories = listOf(
    Category(
        id = "ai_assistant",
        name = "AI Assistant",
        subtitle = "Next-Gen Voice & Prediction Tools",
        badge = "AI Powered",
        icon = Icons.Default.AutoAwesome,
        color = Color(0xFFEDE7F6),
        gradientColors = listOf(Color(0xFF6366F1), Color(0xFF9333EA)),
        calculators = listOf(
            CalculatorItem(
                name = "Voice Lab Copilot",
                route = "voice-lab-copilot",
                icon = Icons.Default.Mic,
                subtitle = "Hands-free voice note logger & calculator controller",
                badge = "Active",
                id = "voice-lab-copilot",
                status = "active"
            ),
            CalculatorItem(
                name = "Reaction Path Predictor",
                route = "reaction-ai-predictor",
                icon = Icons.Default.Psychology,
                subtitle = "Predict organic reaction pathways & retrosynthesis",
                badge = "Coming Soon",
                id = "reaction-ai-predictor",
                isComingSoon = true,
                status = "coming_soon"
            ),
            CalculatorItem(
                name = "Spectra Auto-Interpreter (IR/NMR)",
                route = "spectra-vision-analyzer",
                icon = Icons.Default.Analytics,
                subtitle = "Multimodal AI spectrum interpretation & peak assignment",
                badge = "Vision AI",
                id = "spectra-vision-analyzer",
                isComingSoon = false,
                status = "ready"
            )
        )
    ),
    Category(
        id = "solutions",
        name = "Solution / Analytical Chem",
        icon = Icons.Default.Science,
        color = Bento1,
        calculators = listOf(
            CalculatorItem("pH & Hydrogen Ion Concentration", "ph_h_ion", icon = Icons.Default.Science, subtitle = "Calculate pH, pOH, [H+], [OH-]"),
            CalculatorItem("pKa Calculator", "pka", icon = Icons.Default.Science, subtitle = "Acid dissociation constants Ka and pKa"),
            CalculatorItem("Salt Formation & Dissolution", "salt_dissolution"),
            CalculatorItem("Chemical Solubility Predictor", "solubility_predictor"),
            CalculatorItem("Molarity Calculator", "molarity"),
            CalculatorItem("Buffer pH (Henderson-Hasselbalch)", "buffer_ph"),
            CalculatorItem("Concentration Calculator", "concentration"),
            CalculatorItem("Serial Dilution Calculator", "serial_dilution"),
            CalculatorItem("Solution Dilution Calculator", "solution_dilution"),
            CalculatorItem("Species Concentration Calculator", "species_concentration", icon = Icons.Default.Science, subtitle = "Precursor mass & stock volume from formula and target elemental species"),
            CalculatorItem("Molality Calculator", "molality"),
            CalculatorItem("Concentration Converter", "ppm_molarity"),
            CalculatorItem("Normality Calculator", "normality")
        )
    ),
    Category(
        id = "reactions",
        name = "Reactions & Stoichiometry",
        subtitle = "Stoichiometry, yield, limiting reagents & equation balancing",
        icon = Icons.Default.FlashOn,
        color = Bento3,
        calculators = listOf(
            CalculatorItem(
                name = "Universal Stoichiometry & Molar Converter",
                route = "universal_stoichiometry",
                icon = Icons.Default.SwapHoriz,
                subtitle = "Omnidirectional mass, moles, molecules & gas volume"
            ),
            CalculatorItem(
                name = "Molar Mass & Molecular Weight Calculator",
                route = "molar_mass",
                icon = Icons.Default.Scale,
                subtitle = "Empirical/molecular formula & mass % breakdown"
            ),
            CalculatorItem(
                name = "Molar Mass of Gas Calculator",
                route = "molar_mass_gas",
                icon = Icons.Default.Air,
                subtitle = "Ideal Gas Law PV=nRT & gas density"
            ),
            CalculatorItem(
                name = "Percent Yield Calculator",
                route = "percent_yield",
                icon = Icons.Default.Percent,
                subtitle = "Limiting reactant, theoretical yield & actual % recovery"
            ),
            CalculatorItem(
                name = "Chemical Equation Balancer",
                route = "chemical_equation_balancer",
                icon = Icons.Default.Balance,
                subtitle = "Stoichiometric coefficients & atom conservation audit"
            ),
            CalculatorItem(
                name = "Titration & Neutralization Calculator",
                route = "titration",
                icon = Icons.Default.Science,
                subtitle = "Equivalence point, pH curves & neutralization stoichiometry"
            ),
            CalculatorItem(
                name = "Reaction Kinetics & Arrhenius",
                route = "chemical_kinetics",
                icon = Icons.Default.Speed,
                subtitle = "Rate laws, activation energy (Ea) & half-life"
            ),
            CalculatorItem(
                name = "Catalyst TON & TOF Calculator",
                route = "/reactions/ton-tof",
                icon = Icons.Default.ElectricBolt,
                subtitle = "Turnover Number (TON), Turnover Frequency (TOF) & loading"
            ),
            CalculatorItem(
                name = "Atom Economy Calculator",
                route = "atom_economy",
                icon = Icons.Default.Eco,
                subtitle = "Green chemistry metric & theoretical atom utilization"
            ),
            CalculatorItem(
                name = "Reagent Selector",
                route = "reagent_selector_screen",
                icon = Icons.Default.ListAlt,
                subtitle = "Comprehensive analytical reagent lookup & properties"
            )
        )
    ),
    Category(
        id = "physical",
        name = "Physical Chemistry",
        icon = Icons.Default.Thermostat,
        color = Bento4,
        calculators = listOf(
            CalculatorItem(
                name = "Chemical Kinetics & Arrhenius",
                route = "chemical_kinetics",
                icon = Icons.Default.Speed,
                subtitle = "Activation Energy (Ea), Integrated Rate Laws (0, 1st, 2nd order), Half-Life"
            ),
            CalculatorItem(
                name = "Thermodynamics & Equilibrium",
                route = "thermodynamics",
                icon = Icons.Default.Thermostat,
                subtitle = "Gibbs Free Energy (ΔG), Enthalpy (ΔH), Entropy (ΔS), Van 't Hoff Eq"
            ),
            CalculatorItem(
                name = "Colligative Properties Suite",
                route = "colligative_properties",
                icon = Icons.Default.Opacity,
                subtitle = "Osmotic Pressure, Freezing Point Depression, Boiling Point Elevation, Raoult's Law"
            ),
            CalculatorItem(
                name = "Electrochemistry & Nernst Equation",
                route = "electrochemistry",
                icon = Icons.Default.Bolt,
                subtitle = "Cell Potential (E_cell), Nernst Non-Standard Eq, Faraday's Electrolysis"
            ),
            CalculatorItem(
                name = "Real Gases & Phase Equilibria",
                route = "real_gases",
                icon = Icons.Default.Air,
                subtitle = "Van der Waals Real Gas Eq, Clausius-Clapeyron Vapor Pressure"
            ),
            CalculatorItem(
                name = "Beer-Lambert & Spectrophotometry",
                route = "beer_lambert",
                icon = Icons.Default.LightMode,
                subtitle = "Absorbance, Transmittance (%T), Molar Extinction (ε), Path Length"
            )
        )
    ),
    Category(
        id = "spectroscopy",
        name = "Spectroscopy & Analysis",
        icon = Icons.Default.Visibility,
        color = Color(0xFFE8F5E9),
        calculators = listOf(
            CalculatorItem("31P / 19F NMR Analyzer", "heteroatom_nmr_analyzer"),
            CalculatorItem("13C-NMR Analyzer", "carbon_nmr_analyzer"),
            CalculatorItem("1H-NMR Peak Analyzer", "nmr_analyzer"),
            CalculatorItem("Raman Peak Analyzer", "raman_analyzer"),
            CalculatorItem("IR Frequency Lookup", "ir_lookup"),
            CalculatorItem("Free Chemical Databases", "chemical_databases"),
            CalculatorItem("Solvent & Miscibility Guide", "solvent_miscibility"),
            CalculatorItem("EDS Peak Analyzer", "eds_analyzer"),
            CalculatorItem(
                name = "Nanoparticle Analyzer",
                route = "nanoparticle_analyzer",
                icon = Icons.Default.Grain,
                subtitle = "Distance-transform cluster separation, size distribution & tap-to-edit CV"
            ),
            CalculatorItem(
                name = "ChemSketch Studio",
                route = "chem_sketch",
                icon = Icons.Default.Architecture,
                subtitle = "92+ glassware, lab equipment, reaction arrows & schematic export"
            ),
            CalculatorItem(
                name = "JSME Molecule Editor",
                route = "structure_analyzer",
                icon = Icons.Default.Hub,
                subtitle = "Native 2D molecule sketcher, ring fusion, X-groups, SMILES & Molfile"
            ),
            CalculatorItem("Material Analysis Recommender", "material_analysis")
        )
    ),
    Category(
        id = "safety",
        name = "Lab Safety",
        icon = Icons.Default.Warning,
        color = Color(0xFFFFEBEE),
        calculators = listOf(
            CalculatorItem("NFPA 704 Diamond Guide", "nfpa_704"),
            CalculatorItem("Chemical Incompatibility", "chemical_incompatibility"),
            CalculatorItem("Emergency First-Aid", "emergency_first_aid"),
            CalculatorItem("GHS Hazard Symbols", "ghs_symbols"),
            CalculatorItem("Labware Cleaning Protocols", "labware_cleaning_guide"),
            CalculatorItem("Offline SDS Library", "offline_sds")
        )
    ),
    Category(
        id = "reference",
        name = "Reference Tools / General Chem",
        icon = Icons.Default.MenuBook,
        color = Color(0xFFF3E5F5),
        calculators = listOf(
            CalculatorItem(
                name = "JSME Molecule Editor",
                route = "structure_analyzer",
                icon = Icons.Default.Hub,
                subtitle = "Native 2D molecule sketcher, ring fusion, FG coloring & SMILES"
            ),
            CalculatorItem(
                name = "ChemSketch Studio",
                route = "chem_sketch",
                icon = Icons.Default.Architecture,
                subtitle = "92+ glassware, equipment, reaction arrows & schematic canvas"
            ),
            CalculatorItem("My Materials (Inventory)", "my_materials", icon = Icons.Default.Inventory2, subtitle = "Manage lab chemicals offline with PubChem CAS auto-fill"),
            CalculatorItem("Lab Notebook", "notebook", icon = Icons.Default.Book, subtitle = "Observations, rich text, voice notes & experimental protocol log"),
            CalculatorItem("Project Workflow Mind Map", "project_workflow", icon = Icons.Default.AccountTree, subtitle = "Interactive visual experiment protocol & flowchart canvas"),
            CalculatorItem("Scientific Reference Center", "scientific_reference_center", icon = Icons.Default.LibraryBooks, subtitle = "PDF ingestion, full-text search, DOI metadata & nested folders"),
            CalculatorItem("Periodic Table", "periodic_table", icon = Icons.Default.TableChart, subtitle = "Interactive elements, electron configs, molar weights"),
            CalculatorItem("Lab Calc Sheet", "lab_calc_sheet", icon = Icons.Default.TableView, subtitle = "Mini spreadsheet, cell formulas, SUM/AVERAGE & CSV export"),
            CalculatorItem("Calibration Curve & Regression", "calibration_curve"),
            CalculatorItem("4-Row pH Strip Analyzer", "ph_strip_analyzer"),
            CalculatorItem("Multi-Step Lab Stopwatch", "stopwatch"),
            CalculatorItem("Multi-Timer (Lab Timer)", "multitimer"),
            CalculatorItem("Scientific Unit Converter", "unit_converter"),
            CalculatorItem("Colorimeter & Color Extractor", "color_meter"),
            CalculatorItem("Color Difference (Delta E)", "color_difference", icon = Icons.Default.Compare, subtitle = "CIELAB ΔE*ab color comparison between reference & sample"),
            CalculatorItem("ChronoLens Time-Lapse", "timelapse", icon = Icons.Default.Timelapse, subtitle = "Background interval camera, screen-off headless capture & MP4 stitcher"),
            CalculatorItem("Lux Meter", "lux_meter"),
            CalculatorItem("Voice Data Logger", "audio_logger"),
            CalculatorItem("Digital Ruler & Particle CV", "digital_ruler", icon = Icons.Default.Straighten, subtitle = "Scale bar calibration, caliper & TEM/SEM nanoparticle auto-measurement")
        )
    ),
    Category(
        id = "wellness",
        name = "Lab Wellness & Focus",
        subtitle = "Ergonomics, Smart Timers, Soundscapes & Researcher Health",
        icon = Icons.Default.SelfImprovement,
        color = Color(0xFFE2EFE9),
        calculators = listOf(
            CalculatorItem(
                name = "Lab Pomodoro & Incubation Sync",
                route = "lab_pomodoro",
                icon = Icons.Default.Timer,
                subtitle = "Sync focus sprints with bench incubation steps"
            ),
            CalculatorItem(
                name = "Researcher Caffeine & Hydration Tracker",
                route = "caffeine_hydration",
                icon = Icons.Default.WaterDrop,
                subtitle = "Fluid balance, caffeine half-life & sleep readiness"
            ),
            CalculatorItem(
                name = "Pipetting & Microscope Stretch Coach",
                route = "ergonomics_stretch",
                icon = Icons.Default.AccessibilityNew,
                subtitle = "Guided ergonomics for RSI, carpal tunnel & neck strain"
            ),
            CalculatorItem(
                name = "Ambient Soundscapes & Focus Beats",
                route = "ambient_soundscapes",
                icon = Icons.Default.GraphicEq,
                subtitle = "Binaural beats & fume hood acoustic masking"
            ),
            CalculatorItem(
                name = "LabFlow: The Apparatus Architect",
                route = "lab_flow",
                icon = Icons.Default.Science,
                subtitle = "Glassware puzzle, fluid dynamics & daily synthesis challenge"
            ),
            CalculatorItem(
                name = "CipherLab: Fact Architect",
                route = "cipher_lab",
                icon = Icons.Default.Psychology,
                subtitle = "Two-stage scientific riddle word hunt & fact reconstruction"
            ),
            CalculatorItem(
                name = "Lab Timeline & Routine Scheduler",
                route = "lab-timeline-scheduler",
                icon = Icons.Default.ViewTimeline,
                subtitle = "Concurrent Gantt timeline, parallel tracks & sync alerts"
            )
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    dashboardViewModel: DashboardViewModel,
    onNavigateToCategory: (String) -> Unit,
    onNavigateToCalculator: (String) -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToNotebook: () -> Unit,
    onNavigateToWorkflow: () -> Unit,
    onNavigateToEmergency: () -> Unit = { onNavigateToCalculator("emergency_first_aid") },
    onNavigateToLabCalculator: () -> Unit = { onNavigateToCalculator("lab_calculator") },
    onNavigateToSearch: () -> Unit = { onNavigateToCalculator("search_tools") }
) {
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val scale by animateFloatAsState(
                            targetValue = if (isPressed) 0.95f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            label = "launcherBadgeScale"
                        )
                        val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")
                        val pulseAlpha by infiniteTransition.animateFloat(
                            initialValue = 0.35f,
                            targetValue = 0.85f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1400, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulseAlpha"
                        )

                        val tooltipState = rememberTooltipState()
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip(
                                    containerColor = Color(0xFF1E293B),
                                    contentColor = Color.White,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Smart Lab Tape Calculator", fontSize = 12.sp)
                                }
                            },
                            state = tooltipState
                        ) {
                            Box(
                                modifier = Modifier
                                    .testTag("btnOpenLabCalculator")
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF5E35B1),
                                                Color(0xFF7E57C2)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.2.dp,
                                        color = Color(0xFFD1C4E9).copy(alpha = pulseAlpha),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = ripple(bounded = true, color = Color.White),
                                        onClick = onNavigateToLabCalculator
                                    )
                                    .focusable()
                                    .semantics {
                                        contentDescription = "Smart Lab Tape Calculator"
                                        role = Role.Button
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("C", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("LabCalc Pro", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    }
                },
                actions = {
                    IconButton(
                        onClick = onNavigateToSearch,
                        modifier = Modifier.testTag("btnSearchTools")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search Tools",
                            tint = PrimaryPurple
                        )
                    }
                    IconButton(
                        onClick = { onNavigateToCalculator("chem_sketch") },
                        modifier = Modifier.testTag("btnChemSketch")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Architecture,
                            contentDescription = "ChemSketch Studio",
                            tint = PrimaryPurple
                        )
                    }
                    IconButton(
                        onClick = onNavigateToWorkflow,
                        modifier = Modifier.testTag("btnProjectWorkflow")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = "Project Workflow Mind Map",
                            tint = PrimaryPurple
                        )
                    }
                    IconButton(
                        onClick = onNavigateToNotebook,
                        modifier = Modifier.testTag("btnLabNotebook")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Book,
                            contentDescription = "Lab Notebook",
                            tint = PrimaryPurple
                        )
                    }
                    IconButton(
                        onClick = onNavigateToFavorites,
                        modifier = Modifier.testTag("btnFavorites")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Quick Access Favorites",
                            tint = Color(0xFFFFB300)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = TextDark
                )
            )
        },
        containerColor = BackgroundLight
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(categories) { category ->
                    CategoryCard(
                        category = category,
                        onClick = { onNavigateToCategory(category.id) }
                    )
                }
            }

            // Dedicated Emergency Floating Action Button (Fixed Bottom-Left, Symmetrical to Bottom-Right Gadget)
            EmergencySosFab(
                onClick = onNavigateToEmergency,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 24.dp)
            )

            // Lab Task Gadget (Bottom-Right)
            com.example.ui.todo.LabTaskGadget()
        }
    }
}

@Composable
fun EmergencySosFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "emergency_sos_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sos_scale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.60f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sos_glow"
    )

    Box(
        modifier = modifier
            .testTag("emergency_sos_fab_wrapper")
            .size(56.dp),
        contentAlignment = Alignment.Center
    ) {
        // Red subtle radiating glow aura for active readiness (scaled without inflating layout bounds)
        Box(
            modifier = Modifier
                .size(56.dp)
                .scale(pulseScale * 1.15f)
                .clip(CircleShape)
                .background(Color(0xFFEF4444).copy(alpha = glowAlpha))
        )

        // 56dp Circular Medical Red/Crimson Floating Action Button
        Surface(
            onClick = onClick,
            modifier = Modifier
                .size(56.dp)
                .scale(pulseScale)
                .testTag("emergency_sos_fab"),
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = 6.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFEF4444), Color(0xFFB91C1C))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocalHospital,
                    contentDescription = "Emergency First-Aid SOS (1-Tap)",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun CategoryCard(category: Category, onClick: () -> Unit) {
    val isGradient = category.gradientColors != null
    val isWellness = category.id == "wellness" || category.name.contains("Wellness", ignoreCase = true)
    val activeTimelineSession by com.example.ui.wellness.timeline.LabTimelineSessionManager.activeSession.collectAsStateWithLifecycle()
    val activeTimelineSeconds by com.example.ui.wellness.timeline.LabTimelineSessionManager.elapsedSeconds.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isGradient) Color.Transparent else category.color
        )
    ) {
        val backgroundModifier = if (isGradient && category.gradientColors != null) {
            Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(category.gradientColors))
        } else {
            Modifier.fillMaxSize()
        }

        val contentTextColor = if (isGradient) Color.White else TextDark
        val iconTint = if (isGradient) Color.White else TextDark
        val iconBg = if (isGradient) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.6f)

        Column(
            modifier = backgroundModifier
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                if (isWellness && activeTimelineSession?.isRunning == true) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF065F46)
                    ) {
                        Text(
                            text = "🟢 ${com.example.ui.wellness.timeline.LabTimelineSessionManager.formatTime(activeTimelineSeconds)}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6EE7B7),
                            fontSize = 10.sp
                        )
                    }
                } else if (!category.badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isGradient) Color.White.copy(alpha = 0.25f) else PrimaryPurple.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = category.badge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isGradient) Color.White else PrimaryPurple,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Column {
                Text(
                    text = category.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = contentTextColor,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                if (!category.subtitle.isNullOrBlank()) {
                    Text(
                        text = category.subtitle,
                        fontSize = 10.sp,
                        color = contentTextColor.copy(alpha = 0.85f),
                        lineHeight = 12.sp,
                        maxLines = 2,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Text(
                    text = "${category.calculators.size} Tools",
                    fontSize = 11.sp,
                    color = contentTextColor.copy(alpha = 0.75f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryListScreen(
    categoryName: String,
    dashboardViewModel: DashboardViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val category = categories.find {
        it.id.equals(categoryName, ignoreCase = true) ||
        it.name.equals(categoryName, ignoreCase = true) ||
        (categoryName == "ai_assistant" && (it.id == "ai_assistant" || it.name == "AI Assistant")) ||
        (categoryName == "ai-assistant" && (it.id == "ai_assistant" || it.name == "AI Assistant")) ||
        (categoryName == "AI Assistant" && (it.id == "ai_assistant" || it.name == "AI Assistant")) ||
        (categoryName == "stoichiometry" && (it.id == "reactions" || it.name == "Reactions & Stoichiometry")) ||
        (categoryName == "Chemical Reactions" && (it.id == "reactions" || it.name == "Reactions & Stoichiometry")) ||
        (categoryName == "wellness" && (it.id == "wellness" || it.name == "Lab Wellness & Focus")) ||
        (categoryName == "Physical & General Chem" && (it.id == "physical" || it.name == "Physical Chemistry")) ||
        (categoryName == "Mixtures & Solutions" && (it.id == "solutions" || it.name == "Solution / Analytical Chem")) ||
        (categoryName == "Other Tools" && (it.id == "reference" || it.name == "Reference Tools / General Chem"))
    }
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isWellnessCategory = category?.id == "wellness" || category?.name?.contains("Wellness", ignoreCase = true) == true
    val isAiCategory = category?.id == "ai_assistant" || category?.name?.contains("AI Assistant", ignoreCase = true) == true
    val context = androidx.compose.ui.platform.LocalContext.current
    val activeAiProvider by com.example.data.ai.AiKeyVaultRepository.getInstance(context).activeProvider.collectAsStateWithLifecycle()
    val activeTimelineSession by com.example.ui.wellness.timeline.LabTimelineSessionManager.activeSession.collectAsStateWithLifecycle()
    val activeTimelineSeconds by com.example.ui.wellness.timeline.LabTimelineSessionManager.elapsedSeconds.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (category != null) {
                            val isGradient = category.gradientColors != null
                            val headerBg = if (isGradient && category.gradientColors != null) {
                                Brush.linearGradient(category.gradientColors)
                            } else {
                                Brush.linearGradient(listOf(category.color, category.color))
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(headerBg, RoundedCornerShape(8.dp))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        category.icon,
                                        contentDescription = null,
                                        tint = if (isGradient) Color.White else PrimaryPurple,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Column {
                            Text(
                                text = category?.name ?: categoryName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (!category?.subtitle.isNullOrBlank()) {
                                Text(
                                    text = category!!.subtitle!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isAiCategory) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF6366F1).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFF6366F1).copy(alpha = 0.35f)),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigate("ai_key_vault") }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = "API Keys",
                                    tint = Color(0xFF6366F1),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "API Keys",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF4F46E5)
                                )
                            }
                        }
                    }
                }
            )
        },
        containerColor = BackgroundLight
    ) { padding ->
        if (category != null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
            ) {
                if (isAiCategory) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onNavigate("ai_key_vault") },
                            color = Color(0xFFF5F3FF),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFDDD6FE)),
                            tonalElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF6366F1)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Key,
                                            contentDescription = "API Keys",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "API Key Vault",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF1E1B4B)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = Color(0xFF10B981).copy(alpha = 0.15f)
                                            ) {
                                                val providerDisplayName = com.example.data.ai.AiProvidersRegistry.providers[activeAiProvider]?.name ?: activeAiProvider.name
                                                Text(
                                                    text = "Active: $providerDisplayName",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                    color = Color(0xFF047857),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Configure Gemini, OpenAI, Claude, Grok, OpenRouter, Groq",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = Color(0xFF6B7280),
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF6366F1),
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Configure",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val displayCalculators = if (isAiCategory) {
                    category.calculators.filter { it.route != "ai_key_vault" && it.id != "ai_key_vault" }
                } else {
                    category.calculators
                }

                items(displayCalculators) { calc ->
                    val isFavorite = favorites.contains(calc.route)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (calc.isComingSoon) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "${calc.name} is coming soon in the next AI update!",
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                } else {
                                    onNavigate(calc.route)
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = category.color,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = calc.icon ?: Icons.Default.Biotech,
                                    contentDescription = null,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = calc.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextDark,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (calc.badge != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (calc.isComingSoon) Color(0xFFF3E8FF) else Color(0xFFE8F5E9)
                                    ) {
                                        Text(
                                            text = calc.badge,
                                            color = if (calc.isComingSoon) Color(0xFF7C3AED) else Color(0xFF2E7D32),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (!calc.subtitle.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = calc.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        if (!calc.isComingSoon) {
                            IconButton(onClick = { dashboardViewModel.toggleFavorite(calc.route) }) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                                    tint = if (isFavorite) Color(0xFFFFC107) else OutlineColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Coming Soon",
                                tint = OutlineColor.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = OutlineColor.copy(alpha = 0.3f))
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Category not found")
            }
        }
    }
}
