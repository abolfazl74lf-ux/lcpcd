package com.example.ui.calculators.percentyield

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ShareAction
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor

enum class PercentYieldTab(val title: String, val icon: ImageVector, val description: String) {
    ALL("All", Icons.Default.AllInclusive, "Full Stoichiometry & Yield Workflow"),
    LIMITING("Limiting Reactant", Icons.Default.Scale, "Reactant Quantities & Limiting Reagent"),
    THEORETICAL("Theoretical Yield", Icons.Default.Calculate, "Product Formation & Theoretical Maximum"),
    PERCENT("Percent Yield", Icons.Default.Percent, "Actual Yield & % Recovery Analysis")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PercentYieldCalculatorScreen(
    viewModel: PercentYieldViewModel,
    onBack: () -> Unit,
    initialTab: String? = null
) {
    val reactants by viewModel.reactants.collectAsStateWithLifecycle()
    val product by viewModel.product.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()

    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("percent_yield")

    val defaultTab = when (initialTab?.lowercase()) {
        "limiting", "limiting_reactant" -> PercentYieldTab.LIMITING
        "theoretical", "yield" -> PercentYieldTab.THEORETICAL
        "percent", "percent_yield" -> PercentYieldTab.PERCENT
        else -> PercentYieldTab.ALL
    }
    var selectedTab by remember(initialTab) { mutableStateOf(defaultTab) }

    var showPresetDialog by remember { mutableStateOf(false) }
    var showWorkingsSheet by remember { mutableStateOf(false) }
    var showGreenChemistryDetails by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            "Percent Yield & Stoichiometry",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("btn_back")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        // Presets
                        IconButton(
                            onClick = { showPresetDialog = true },
                            modifier = Modifier.testTag("btn_presets")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Reaction Presets")
                        }
                        // Reset
                        IconButton(
                            onClick = { viewModel.reset() },
                            modifier = Modifier.testTag("btn_reset")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Inputs")
                        }
                        // Share
                        ShareAction(text = viewModel.generateShareSummary())
                        // Favorite
                        IconButton(
                            onClick = { dashboardViewModel.toggleFavorite("percent_yield") },
                            modifier = Modifier.testTag("btn_favorite")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Favorite",
                                tint = if (isFavorite) Color(0xFFFFC107) else OutlineColor
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Sub-tabs row for Limiting Reactant, Theoretical Yield, and Percent Yield
                ScrollableTabRow(
                    selectedTabIndex = selectedTab.ordinal,
                    edgePadding = 12.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("yield_sub_tabs")
                ) {
                    PercentYieldTab.entries.forEach { tab ->
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            text = {
                                Text(
                                    text = tab.title,
                                    fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }
    ) { padding ->
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (selectedTab) {
                PercentYieldTab.ALL -> {
                    // Full Workflow View
                    ReactionHeaderBar(
                        reactantsCount = reactants.size,
                        onAddReactant = { viewModel.addReactant() },
                        onShowWorkings = { showWorkingsSheet = true },
                        isResultValid = result.isValid
                    )

                    // SECTION 1: REACTANTS
                    Text(
                        text = "1. REACTION REACTANTS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )

                    reactants.forEachIndexed { index, reactant ->
                        val analysis = result.excessAnalysis.find { it.reactantId == reactant.id }
                        ReactantCard(
                            index = index,
                            reactant = reactant,
                            totalReactants = reactants.size,
                            analysis = analysis,
                            onUpdate = { transform -> viewModel.updateReactant(reactant.id, transform) },
                            onRemove = { viewModel.removeReactant(reactant.id) },
                            viewModel = viewModel
                        )
                    }

                    // Add Reactant Button
                    OutlinedButton(
                        onClick = { viewModel.addReactant() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_add_reactant"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Another Reactant")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // SECTION 2: TARGET PRODUCT
                    Text(
                        text = "2. TARGET PRODUCT & ACTUAL YIELD",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )

                    ProductCard(
                        product = product,
                        onUpdate = { transform -> viewModel.updateProduct(transform) },
                        theoreticalGrams = if (result.isValid) result.theoreticalYieldGrams else null,
                        theoreticalMmol = if (result.isValid) result.theoreticalYieldMmol else null
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // SECTION 3: RESULTS & ANALYTICS
                    Text(
                        text = "3. LIVE COMPUTATION & ANALYTICS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )

                    if (result.isValid) {
                        PercentYieldHeroCard(result = result)
                        TheoreticalBreakdownCard(result = result)
                        if (result.excessAnalysis.isNotEmpty()) {
                            ExcessReagentsCard(excessList = result.excessAnalysis)
                        }
                        GreenChemistryCard(
                            result = result,
                            expanded = showGreenChemistryDetails,
                            onToggleExpand = { showGreenChemistryDetails = !showGreenChemistryDetails }
                        )
                        FilledTonalButton(
                            onClick = { showWorkingsSheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_view_workings"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View Step-by-Step Calculation")
                        }
                    } else {
                        ReactionIncompleteCard(message = result.errorMessage)
                    }
                }
                PercentYieldTab.LIMITING -> {
                    // Sub-tab 1: Reactant quantities & Stoichiometric ratios (to find Limiting Reactant)
                    ReactionStepGuideCard(
                        step = "STEP 1: STOICHIOMETRY",
                        title = "Reactant Quantities & Limiting Reactant",
                        subtitle = "Enter reactant quantities and stoichiometric coefficients (ν). The calculator computes molar ratios (n / ν) to identify the limiting reagent and determine unreacted excess.",
                        icon = Icons.Default.Scale,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        iconTint = MaterialTheme.colorScheme.primary
                    )

                    ReactionHeaderBar(
                        reactantsCount = reactants.size,
                        onAddReactant = { viewModel.addReactant() },
                        onShowWorkings = { showWorkingsSheet = true },
                        isResultValid = result.isValid
                    )

                    reactants.forEachIndexed { index, reactant ->
                        val analysis = result.excessAnalysis.find { it.reactantId == reactant.id }
                        ReactantCard(
                            index = index,
                            reactant = reactant,
                            totalReactants = reactants.size,
                            analysis = analysis,
                            onUpdate = { transform -> viewModel.updateReactant(reactant.id, transform) },
                            onRemove = { viewModel.removeReactant(reactant.id) },
                            viewModel = viewModel
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.addReactant() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_add_reactant"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Another Reactant")
                    }

                    if (result.limitingReactantName.isNotBlank()) {
                        // Limiting reactant callout card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Limiting Reactant Identified", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = result.limitingReactantName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Limiting molar basis: ${String.format("%.3f", result.limitingStoichMmol)} mmol. This reactant will be completely consumed first and sets the theoretical ceiling.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (result.excessAnalysis.isNotEmpty()) {
                            ExcessReagentsCard(excessList = result.excessAnalysis)
                        }

                        Button(
                            onClick = { selectedTab = PercentYieldTab.THEORETICAL },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_proceed_to_theoretical"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Proceed to Theoretical Yield")
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        }
                    } else {
                        ReactionIncompleteCard(message = result.errorMessage ?: "Specify molecular weight and quantities for all reactants to compute stoichiometric ratios.")
                    }
                }
                PercentYieldTab.THEORETICAL -> {
                    // Sub-tab 2: Theoretical Yield calculation
                    ReactionStepGuideCard(
                        step = "STEP 2: THEORETICAL CEILING",
                        title = "Theoretical Yield Calculation",
                        subtitle = "Multiplies limiting reactant mmol by the stoichiometric product factor (ν_product / ν_limiting) and molar mass to determine the 100% maximum expected yield.",
                        icon = Icons.Default.Calculate,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                        iconTint = MaterialTheme.colorScheme.secondary
                    )

                    ProductCard(
                        product = product,
                        onUpdate = { transform -> viewModel.updateProduct(transform) },
                        theoreticalGrams = if (result.isValid) result.theoreticalYieldGrams else null,
                        theoreticalMmol = if (result.isValid) result.theoreticalYieldMmol else null
                    )

                    if (result.theoreticalYieldGrams > 0.0) {
                        TheoreticalBreakdownCard(result = result)

                        FilledTonalButton(
                            onClick = { showWorkingsSheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_view_workings"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View Step-by-Step Stoichiometric Proof")
                        }

                        Button(
                            onClick = { selectedTab = PercentYieldTab.PERCENT },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_proceed_to_percent"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Proceed to Percent Yield")
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        }
                    } else {
                        ReactionIncompleteCard(message = result.errorMessage ?: "Ensure reactants and product stoichiometric coefficient + molecular weight are filled to compute theoretical yield.")
                    }
                }
                PercentYieldTab.PERCENT -> {
                    // Sub-tab 3: Actual Yield input -> Final Percent Yield (% Yield = [Actual / Theoretical] * 100)
                    ReactionStepGuideCard(
                        step = "STEP 3: RECOVERY & EFFICIENCY",
                        title = "Actual Yield & % Recovery",
                        subtitle = "Enter your isolated actual yield to calculate synthetic efficiency: % Yield = (Actual Yield / Theoretical Yield) × 100.",
                        icon = Icons.Default.Percent,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                        iconTint = MaterialTheme.colorScheme.tertiary
                    )

                    ProductCard(
                        product = product,
                        onUpdate = { transform -> viewModel.updateProduct(transform) },
                        theoreticalGrams = if (result.isValid) result.theoreticalYieldGrams else null,
                        theoreticalMmol = if (result.isValid) result.theoreticalYieldMmol else null
                    )

                    if (result.isValid) {
                        PercentYieldHeroCard(result = result)
                        GreenChemistryCard(
                            result = result,
                            expanded = showGreenChemistryDetails,
                            onToggleExpand = { showGreenChemistryDetails = !showGreenChemistryDetails }
                        )
                        FilledTonalButton(
                            onClick = { showWorkingsSheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_view_workings"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View Complete Step-by-Step Breakdown")
                        }
                    } else {
                        ReactionIncompleteCard(message = result.errorMessage ?: "Enter reactant quantities, product molecular weight, and isolated actual yield to compute % yield.")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Reaction Presets Dialog
    if (showPresetDialog) {
        AlertDialog(
            onDismissRequest = { showPresetDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Laboratory Reaction Presets", style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Select a verified synthesis protocol to prefill stoichiometry, molar masses, and quantities:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ReactionPresetsData.presets.forEach { preset ->
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.loadPreset(preset)
                                    showPresetDialog = false
                                },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(preset.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    preset.equation,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(preset.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPresetDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Step-by-Step Workings Bottom Sheet
    if (showWorkingsSheet && result.isValid) {
        ModalBottomSheet(
            onDismissRequest = { showWorkingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            CalculationWorkingsContent(
                result = result,
                reactants = reactants,
                product = product,
                onDismiss = { showWorkingsSheet = false }
            )
        }
    }
}

@Composable
private fun ReactionStepGuideCard(
    step: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = iconTint.copy(alpha = 0.15f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = step,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = iconTint,
                    letterSpacing = 1.sp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun ReactionIncompleteCard(message: String?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message ?: "Enter molecular weights, quantities, and actual isolated yield to view real-time stoichiometry and percent yield.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReactionHeaderBar(
    reactantsCount: Int,
    onAddReactant: () -> Unit,
    onShowWorkings: () -> Unit,
    isResultValid: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Stoichiometric Reactor",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "$reactantsCount Reactant${if (reactantsCount > 1) "s" else ""} • 1 Product",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
            if (isResultValid) {
                TextButton(onClick = onShowWorkings) {
                    Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Formula")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReactantCard(
    index: Int,
    reactant: ReactantItemState,
    totalReactants: Int,
    analysis: ExcessReagentAnalysis?,
    onUpdate: ((ReactantItemState) -> ReactantItemState) -> Unit,
    onRemove: () -> Unit,
    viewModel: PercentYieldViewModel
) {
    val isLimiting = analysis?.isLimiting == true
    val calculatedMmol = viewModel.calculateMmol(reactant)
    val calculatedGrams = viewModel.calculateMassGrams(reactant)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reactant_card_$index"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLimiting) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            }
        ),
        border = if (isLimiting) {
            androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header with Name & Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                ('A' + index).toString(),
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = reactant.name,
                        onValueChange = { newName -> onUpdate { it.copy(name = newName) } },
                        placeholder = { Text("Reactant ${'A' + index}") },
                        textStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reactant_name_$index"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                // Dynamic Reagent Badge
                if (analysis != null) {
                    if (isLimiting) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("badge_limiting_$index")
                        ) {
                            Text(
                                "LIMITING REAGENT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.testTag("badge_excess_$index")
                        ) {
                            Text(
                                "EXCESS (+${String.format("%.0f", analysis.percentExcess)}%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Delete Button
                if (totalReactants > 1) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("btn_remove_reactant_$index")
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Remove Reactant",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Input 1: Stoich Coeff & Input 2: Molar Mass
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = reactant.stoichCoeff,
                    onValueChange = { onUpdate { r -> r.copy(stoichCoeff = it) } },
                    label = { Text("Coeff (ν)") },
                    placeholder = { Text("1") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reactant_coeff_$index"),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                OutlinedTextField(
                    value = reactant.molarMass,
                    onValueChange = { onUpdate { r -> r.copy(molarMass = it) } },
                    label = { Text("Molar Mass (Mw)") },
                    placeholder = { Text("g/mol") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("reactant_mw_$index"),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    trailingIcon = { Text("g/mol", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(end = 8.dp)) }
                )
            }

            // Input 3: Quantity Input Type Selector Tabs
            PrimaryTabRow(
                selectedTabIndex = reactant.quantityType.ordinal,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                ReactantQuantityType.values().forEach { qType ->
                    Tab(
                        selected = reactant.quantityType == qType,
                        onClick = { onUpdate { it.copy(quantityType = qType) } },
                        text = {
                            Text(
                                qType.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (reactant.quantityType == qType) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag("tab_${qType.name}_$index")
                    )
                }
            }

            // Sub-Inputs depending on tab
            when (reactant.quantityType) {
                ReactantQuantityType.MASS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = reactant.massValue,
                            onValueChange = { onUpdate { r -> r.copy(massValue = it) } },
                            label = { Text("Weighed Mass") },
                            placeholder = { Text("e.g. 2.50") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("reactant_mass_input_$index"),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        // Mass Unit Selector
                        var unitExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = unitExpanded,
                            onExpandedChange = { unitExpanded = !unitExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = reactant.massUnit.label,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Unit") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                                modifier = Modifier.menuAnchor(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = unitExpanded,
                                onDismissRequest = { unitExpanded = false }
                            ) {
                                MassUnit.values().forEach { unit ->
                                    DropdownMenuItem(
                                        text = { Text(unit.label) },
                                        onClick = {
                                            onUpdate { r -> r.copy(massUnit = unit) }
                                            unitExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                ReactantQuantityType.VOLUME -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = reactant.volumeValue,
                                onValueChange = { onUpdate { r -> r.copy(volumeValue = it) } },
                                label = { Text("Volume (mL)") },
                                placeholder = { Text("e.g. 5.0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reactant_vol_input_$index"),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp)
                            )

                            OutlinedTextField(
                                value = reactant.densityValue,
                                onValueChange = { onUpdate { r -> r.copy(densityValue = it) } },
                                label = { Text("Density (ρ)") },
                                placeholder = { Text("1.00") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reactant_density_input_$index"),
                                trailingIcon = { Text("g/mL", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(end = 6.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp)
                            )
                        }

                        OutlinedTextField(
                            value = reactant.purityValue,
                            onValueChange = { onUpdate { r -> r.copy(purityValue = it) } },
                            label = { Text("Purity / Assay % (Optional)") },
                            placeholder = { Text("100.0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reactant_purity_input_$index"),
                            trailingIcon = { Text("%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(end = 8.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
                ReactantQuantityType.MOLES -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = reactant.molesValue,
                            onValueChange = { onUpdate { r -> r.copy(molesValue = it) } },
                            label = { Text("Moles Quantity") },
                            placeholder = { Text("e.g. 15.0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("reactant_moles_input_$index"),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )

                        var molesExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = molesExpanded,
                            onExpandedChange = { molesExpanded = !molesExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = reactant.molesUnit.label,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Unit") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = molesExpanded) },
                                modifier = Modifier.menuAnchor(),
                                shape = RoundedCornerShape(10.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = molesExpanded,
                                onDismissRequest = { molesExpanded = false }
                            ) {
                                MolesUnit.values().forEach { unit ->
                                    DropdownMenuItem(
                                        text = { Text(unit.label) },
                                        onClick = {
                                            onUpdate { r -> r.copy(molesUnit = unit) }
                                            molesExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Card Footer with Live Calculated Molar Amount
            if (calculatedMmol != null && calculatedGrams != null) {
                val coeff = reactant.stoichCoeff.toDoubleOrNull() ?: 1.0
                val eqMmol = if (coeff > 0) calculatedMmol / coeff else calculatedMmol

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Amount: ${String.format("%.2f", calculatedMmol)} mmol (${String.format("%.3f", calculatedGrams)} g)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Eq: ${String.format("%.2f", eqMmol)} mmol/coeff",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductCard(
    product: ProductItemState,
    onUpdate: ((ProductItemState) -> ProductItemState) -> Unit,
    theoreticalGrams: Double?,
    theoreticalMmol: Double?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.Science,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = product.name,
                    onValueChange = { newName -> onUpdate { it.copy(name = newName) } },
                    placeholder = { Text("Target Product Name") },
                    textStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_name_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.secondary
                    )
                )
            }

            // Input 1: Stoich Coeff & Input 2: Molecular Weight
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = product.stoichCoeff,
                    onValueChange = { onUpdate { p -> p.copy(stoichCoeff = it) } },
                    label = { Text("Coeff (ν_prod)") },
                    placeholder = { Text("1") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_coeff_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                OutlinedTextField(
                    value = product.molarMass,
                    onValueChange = { onUpdate { p -> p.copy(molarMass = it) } },
                    label = { Text("Product Mw") },
                    placeholder = { Text("g/mol") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("product_mw_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    trailingIcon = { Text("g/mol", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(end = 8.dp)) }
                )
            }

            // Input 3: Actual Isolated Yield
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = product.actualYieldValue,
                    onValueChange = { onUpdate { p -> p.copy(actualYieldValue = it) } },
                    label = { Text("Actual Isolated Yield") },
                    placeholder = { Text("e.g. 2.25") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("product_actual_yield_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )

                var unitExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = unitExpanded,
                    onExpandedChange = { unitExpanded = !unitExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = product.actualYieldUnit.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Unit") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                        modifier = Modifier.menuAnchor(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = unitExpanded,
                        onDismissRequest = { unitExpanded = false }
                    ) {
                        ActualYieldUnit.values().forEach { unit ->
                            DropdownMenuItem(
                                text = { Text(unit.label) },
                                onClick = {
                                    onUpdate { p -> p.copy(actualYieldUnit = unit) }
                                    unitExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Quick theoretical reference
            if (theoreticalGrams != null && theoreticalMmol != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Theoretical Ceiling (100%):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = "${String.format("%.3f", theoreticalGrams)} g (${String.format("%.2f", theoreticalMmol)} mmol)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PercentYieldHeroCard(result: ReactionYieldResult) {
    val (statusColor, statusBg, statusIcon, statusLabel) = when (result.yieldStatus) {
        YieldStatus.OPTIMAL -> Quad(
            Color(0xFF2E7D32),
            Color(0xFFE8F5E9),
            Icons.Default.CheckCircle,
            "OPTIMAL YIELD (75% – 100%)"
        )
        YieldStatus.ACCEPTABLE -> Quad(
            Color(0xFFEF6C00),
            Color(0xFFFFF3E0),
            Icons.Default.Info,
            "MODERATE YIELD (40% – 75%)"
        )
        YieldStatus.LOW -> Quad(
            Color(0xFF1565C0),
            Color(0xFFE3F2FD),
            Icons.Default.Warning,
            "LOW YIELD (< 40%)"
        )
        YieldStatus.EXCEEDS_100 -> Quad(
            Color(0xFFC62828),
            Color(0xFFFFEBEE),
            Icons.Default.Error,
            "WARNING: EXCEEDS 100%"
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_result_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = statusBg),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, statusColor)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = statusColor.copy(alpha = 0.15f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor
                    )
                }
            }

            // Big Prominent KPI
            Text(
                text = "${String.format("%.2f", result.percentYield)} %",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                color = statusColor,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.testTag("percent_yield_kpi")
            )

            Text(
                text = "PERCENT YIELD",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = statusColor.copy(alpha = 0.85f)
            )

            HorizontalDivider(color = statusColor.copy(alpha = 0.2f), thickness = 1.dp)

            Text(
                text = result.diagnosticTip,
                style = MaterialTheme.typography.bodySmall,
                color = statusColor,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TheoreticalBreakdownCard(result: ReactionYieldResult) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theoretical_breakdown_card"),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Balance,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Theoretical & Stoichiometric Baseline",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Limiting reagent highlight banner
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            "Limiting Reagent",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                        Text(
                            result.limitingReactantName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            "${String.format("%.3f", result.limitingStoichMmol)} mmol eq",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Grid of 2x2 stats
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Theoretical Mass (m_theo)",
                    value = "${String.format("%.3f", result.theoreticalYieldGrams)} g",
                    subValue = "${String.format("%.1f", result.theoreticalYieldGrams * 1000.0)} mg",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Theoretical Moles (n_theo)",
                    value = "${String.format("%.2f", result.theoreticalYieldMmol)} mmol",
                    subValue = "${String.format("%.5f", result.theoreticalYieldMmol / 1000.0)} mol",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Actual Isolated (m_actual)",
                    value = "${String.format("%.3f", result.actualYieldGrams)} g",
                    subValue = "${String.format("%.1f", result.actualYieldGrams * 1000.0)} mg",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Actual Moles (n_actual)",
                    value = "${String.format("%.2f", result.actualYieldMmol)} mmol",
                    subValue = "${String.format("%.5f", result.actualYieldMmol / 1000.0)} mol",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExcessReagentsCard(excessList: List<ExcessReagentAnalysis>) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("excess_reagents_card"),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.HourglassBottom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Reagent Consumption & Excess",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            excessList.forEach { analysis ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                analysis.reactantName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (analysis.isLimiting) {
                                Text(
                                    "100% Consumed",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        "+${String.format("%.1f", analysis.percentExcess)}% Excess",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Consumed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Text(
                                    "${String.format("%.2f", analysis.consumedMmol)} mmol (${String.format("%.3f", analysis.consumedGrams)} g)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Unreacted Remaining", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Text(
                                    if (analysis.isLimiting) "0.000 g" else "${String.format("%.2f", analysis.remainingMmol)} mmol (${String.format("%.3f", analysis.remainingGrams)} g)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (analysis.isLimiting) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GreenChemistryCard(
    result: ReactionYieldResult,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("green_chemistry_card"),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Eco,
                        contentDescription = null,
                        tint = Color(0xFF2E7D32),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Green Chemistry & Mass Efficiency",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            label = "Atom Economy (AE)",
                            value = "${String.format("%.1f", result.atomEconomyPercent)} %",
                            subValue = "Stoichiometric efficiency",
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Reaction Mass Eff. (RME)",
                            value = "${String.format("%.1f", result.reactionMassEfficiencyPercent)} %",
                            subValue = "Product mass / Reactants mass",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Environmental E-Factor", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Text(
                                    "${String.format("%.2f", result.eFactor)} kg waste / kg product",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Total Reactants Mass", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Text(
                                    "${String.format("%.3f", result.totalReactantMassGrams)} g",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    subValue: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text(subValue, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CalculationWorkingsContent(
    result: ReactionYieldResult,
    reactants: List<ReactantItemState>,
    product: ProductItemState,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Step-by-Step Stoichiometric Workings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close")
            }
        }

        HorizontalDivider()

        // Step 1: Calculate moles of each reactant
        Text("1. Reactant Molar Balance (mmol):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        reactants.forEachIndexed { i, r ->
            val ex = result.excessAnalysis.find { it.reactantId == r.id }
            val coeff = r.stoichCoeff.toDoubleOrNull() ?: 1.0
            val initMmol = ex?.initialMmol ?: 0.0
            val eqMmol = if (coeff > 0) initMmol / coeff else initMmol
            Text(
                text = "• ${r.name}: n = ${String.format("%.3f", initMmol)} mmol (Stoichiometric Eq = ${String.format("%.3f", initMmol)} / $coeff = ${String.format("%.3f", eqMmol)} mmol/ν)",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace
            )
        }

        // Step 2: Identify Limiting Reagent
        Text("2. Limiting Reagent Determination:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            text = "Smallest stoichiometric equivalence S_min = ${String.format("%.3f", result.limitingStoichMmol)} mmol.\nTherefore, '${result.limitingReactantName}' is the Limiting Reagent.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )

        // Step 3: Theoretical Yield
        Text("3. Theoretical Product Yield:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            text = "n_theo = S_min × ν_product = ${String.format("%.3f", result.limitingStoichMmol)} × ${product.stoichCoeff} = ${String.format("%.3f", result.theoreticalYieldMmol)} mmol\n" +
                    "m_theo = (n_theo × Mw_product) / 1000 = (${String.format("%.3f", result.theoreticalYieldMmol)} × ${product.molarMass}) / 1000 = ${String.format("%.4f", result.theoreticalYieldGrams)} g",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace
        )

        // Step 4: Percent Yield Formula
        Text("4. Percent Yield (%):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            text = "% Yield = (m_actual / m_theo) × 100%\n" +
                    "= (${String.format("%.4f", result.actualYieldGrams)} g / ${String.format("%.4f", result.theoreticalYieldGrams)} g) × 100%\n" +
                    "= ${String.format("%.2f", result.percentYield)} %",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        // Step 5: Green Chemistry Formulas
        Text("5. Green Chemistry Metric Formulas:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            text = "• Atom Economy (AE) = [ (ν_p × Mw_p) / Σ (ν_i × Mw_i) ] × 100% = ${String.format("%.1f", result.atomEconomyPercent)}%\n" +
                    "• Reaction Mass Efficiency (RME) = [ m_actual / Σ m_reactants ] × 100% = ${String.format("%.1f", result.reactionMassEfficiencyPercent)}%\n" +
                    "• E-Factor = (m_reactants - m_actual) / m_actual = ${String.format("%.2f", result.eFactor)}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
