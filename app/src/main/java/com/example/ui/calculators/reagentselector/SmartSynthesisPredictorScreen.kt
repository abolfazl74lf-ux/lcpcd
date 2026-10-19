package com.example.ui.calculators.reagentselector

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.reagents.Reagent

/**
 * Standard organic functional groups used to populate Reactant and Product dropdowns.
 */
val ALL_FUNCTIONAL_GROUPS = listOf(
    "Alcohol",
    "Aldehyde",
    "Ketone",
    "Alkene",
    "Alkyne",
    "Carboxylic Acid",
    "Ester",
    "Amide",
    "Amine",
    "Alkyl Halide",
    "Epoxide",
    "Arene",
    "Nitrile",
    "Diol",
    "Acyl Chloride",
    "Tosylate"
)

/**
 * SmartSynthesisPredictorScreen:
 * A Jetpack Compose screen implementing Smart Synthesis (Retrosynthesis)
 * using Bidirectional Cascading (Dependent) Dropdown Menus on top of the Reagent database.
 *
 * Selecting any value in one dropdown automatically filters the remaining dropdowns in real-time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartSynthesisPredictorScreen(
    reagents: List<Reagent>,
    onBack: (() -> Unit)? = null
) {
    // 1. Dropdown State Variables (initially empty)
    var selectedReactant by rememberSaveable { mutableStateOf("") }
    var selectedReagent by rememberSaveable { mutableStateOf("") }
    var selectedProduct by rememberSaveable { mutableStateOf("") }

    // 2. Real-Time Cascading Filtering Logic (Derived States)

    // availableReagents: Filter reagents based on selectedReactant and selectedProduct
    val availableReagents = remember(reagents, selectedReactant, selectedProduct) {
        reagents.filter { cand ->
            val matchesReactant = selectedReactant.isEmpty() || reagentReactsWith(cand, selectedReactant)
            val matchesProduct = selectedProduct.isEmpty() || reagentProduces(cand, selectedProduct)
            if (selectedReactant.isNotEmpty() && selectedProduct.isNotEmpty()) {
                reagentConverts(cand, selectedReactant, selectedProduct)
            } else {
                matchesReactant && matchesProduct
            }
        }
    }

    // availableReactants: Derived list of functional groups that can react to form selectedProduct
    // and are compatible with selectedReagent (if selected).
    val availableReactants = remember(reagents, ALL_FUNCTIONAL_GROUPS, selectedReagent, selectedProduct) {
        val candidateReagents = reagents.filter { cand ->
            val matchesReagent = selectedReagent.isEmpty() || cand.name.equals(selectedReagent, ignoreCase = true)
            val matchesProduct = selectedProduct.isEmpty() || reagentProduces(cand, selectedProduct)
            matchesReagent && matchesProduct
        }
        ALL_FUNCTIONAL_GROUPS.filter { group ->
            candidateReagents.any { cand ->
                if (selectedProduct.isNotEmpty()) {
                    reagentConverts(cand, group, selectedProduct)
                } else {
                    reagentReactsWith(cand, group)
                }
            }
        }
    }

    // availableProducts: Derived list of functional groups that can be formed from selectedReactant
    // and are compatible with selectedReagent (if selected).
    val availableProducts = remember(reagents, ALL_FUNCTIONAL_GROUPS, selectedReactant, selectedReagent) {
        val candidateReagents = reagents.filter { cand ->
            val matchesReactant = selectedReactant.isEmpty() || reagentReactsWith(cand, selectedReactant)
            val matchesReagent = selectedReagent.isEmpty() || cand.name.equals(selectedReagent, ignoreCase = true)
            matchesReactant && matchesReagent
        }
        ALL_FUNCTIONAL_GROUPS.filter { group ->
            candidateReagents.any { cand ->
                if (selectedReactant.isNotEmpty()) {
                    reagentConverts(cand, selectedReactant, group)
                } else {
                    reagentProduces(cand, group)
                }
            }
        }
    }

    // Auto-clear selections if an earlier selection change rendered them invalid
    LaunchedEffect(availableReactants) {
        if (selectedReactant.isNotEmpty() && !availableReactants.contains(selectedReactant)) {
            selectedReactant = ""
        }
    }
    LaunchedEffect(availableProducts) {
        if (selectedProduct.isNotEmpty() && !availableProducts.contains(selectedProduct)) {
            selectedProduct = ""
        }
    }
    LaunchedEffect(availableReagents) {
        if (selectedReagent.isNotEmpty() && availableReagents.none { it.name.equals(selectedReagent, ignoreCase = true) }) {
            selectedReagent = ""
        }
    }

    val selectedCount = listOf(selectedReactant, selectedReagent, selectedProduct).count { it.isNotEmpty() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Smart Synthesis Predictor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Real-Time Cascading Reaction Intelligence",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    if (selectedCount > 0) {
                        TextButton(
                            onClick = {
                                selectedReactant = ""
                                selectedReagent = ""
                                selectedProduct = ""
                            },
                            modifier = Modifier.testTag("top_bar_reset_button")
                        ) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset", color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                // Info banner explaining the cascading engine
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Cascading dropdowns dynamically eliminate irrelevant options in real time. Choose any TWO parameters to instantly reveal the third.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Quick Chemistry Presets
            item {
                Text(
                    text = "Quick Synthesis Presets",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    item {
                        SuggestionChip(
                            onClick = {
                                selectedReactant = "Alcohol"
                                selectedReagent = ""
                                selectedProduct = "Aldehyde"
                            },
                            label = { Text("Alcohol → Aldehyde") }
                        )
                    }
                    item {
                        SuggestionChip(
                            onClick = {
                                selectedReactant = "Ketone"
                                selectedReagent = ""
                                selectedProduct = "Alcohol"
                            },
                            label = { Text("Ketone → Alcohol") }
                        )
                    }
                    item {
                        SuggestionChip(
                            onClick = {
                                selectedReactant = "Alkene"
                                selectedReagent = ""
                                selectedProduct = "Diol"
                            },
                            label = { Text("Alkene → Diol") }
                        )
                    }
                    item {
                        SuggestionChip(
                            onClick = {
                                selectedReactant = "Alcohol"
                                val pccMatch = availableReagents.firstOrNull { 
                                    it.name.contains("PCC", ignoreCase = true) || it.name.contains("Pyridinium chlorochromate", ignoreCase = true) 
                                }?.name ?: "Pyridinium chlorochromate (PCC)"
                                selectedReagent = pccMatch
                                selectedProduct = ""
                            },
                            label = { Text("Alcohol + PCC") }
                        )
                    }
                    item {
                        SuggestionChip(
                            onClick = {
                                selectedReactant = ""
                                val pbr3Match = availableReagents.firstOrNull { 
                                    it.name.contains("PBr3", ignoreCase = true) || it.name.contains("tribromide", ignoreCase = true) 
                                }?.name ?: "Phosphorus tribromide"
                                selectedReagent = pbr3Match
                                selectedProduct = "Alkyl Halide"
                            },
                            label = { Text("PBr3 → Alkyl Halide") }
                        )
                    }
                    item {
                        SuggestionChip(
                            onClick = {
                                selectedReactant = "Alkene"
                                val ozoneMatch = availableReagents.firstOrNull { 
                                    it.name.equals("Ozone", ignoreCase = true) 
                                }?.name ?: "Ozone"
                                selectedReagent = ozoneMatch
                                selectedProduct = ""
                            },
                            label = { Text("Alkene + Ozone") }
                        )
                    }
                }
            }

            // Three Cascading Dropdowns: Reactant, Reagent, Product
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Cascading Reaction Parameters",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // 1. Reactant Dropdown (Cascading: populated strictly from availableReactants)
                        CascadingDropdownSelector(
                            label = "Reactant (Starting Material)",
                            selectedOption = selectedReactant,
                            options = availableReactants,
                            onOptionSelected = { selectedReactant = it },
                            placeholder = "Select Reactant (${availableReactants.size} available)",
                            leadingIcon = Icons.Default.Input,
                            leadingIconTint = MaterialTheme.colorScheme.primary,
                            testTag = "reactant_dropdown",
                            enableSearch = false
                        )

                        // 2. Reagent Dropdown (Cascading: populated strictly from availableReagents)
                        val reagentNames = remember(availableReagents) {
                            availableReagents.map { it.name }.distinct().sorted()
                        }
                        CascadingDropdownSelector(
                            label = "Reagent",
                            selectedOption = selectedReagent,
                            options = reagentNames,
                            onOptionSelected = { selectedReagent = it },
                            placeholder = "Select Reagent (${reagentNames.size} available)",
                            leadingIcon = Icons.Default.Science,
                            leadingIconTint = MaterialTheme.colorScheme.tertiary,
                            testTag = "reagent_dropdown",
                            enableSearch = true
                        )

                        // 3. Product Dropdown (Cascading: populated strictly from availableProducts)
                        CascadingDropdownSelector(
                            label = "Product (Target Molecule)",
                            selectedOption = selectedProduct,
                            options = availableProducts,
                            onOptionSelected = { selectedProduct = it },
                            placeholder = "Select Target Product (${availableProducts.size} available)",
                            leadingIcon = Icons.Default.CheckCircleOutline,
                            leadingIconTint = MaterialTheme.colorScheme.secondary,
                            testTag = "product_dropdown",
                            enableSearch = false
                        )

                        // Action Bar: Status & Reset
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (selectedCount) {
                                    0 -> "3 parameters open"
                                    1 -> "1 selected • Select 1 more to predict"
                                    2 -> "2 selected • Prediction ready"
                                    else -> "All 3 selected • Triad verified"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedCount == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )

                            OutlinedButton(
                                onClick = {
                                    selectedReactant = ""
                                    selectedReagent = ""
                                    selectedProduct = ""
                                },
                                enabled = selectedCount > 0,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("clear_fields_button")
                            ) {
                                Icon(
                                    Icons.Default.ClearAll,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear Fields")
                            }
                        }
                    }
                }
            }

            // Results Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Prediction Results",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    AssistChip(
                        onClick = {},
                        label = { Text("$selectedCount of 3 fields chosen") },
                        leadingIcon = {
                            Icon(
                                if (selectedCount == 2) Icons.Default.Check else Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (selectedCount == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        }
                    )
                }
            }

            // Dynamic Prediction Output:
            // When any TWO fields are selected, display the remaining valid options for the third field.
            when {
                // CASE 1: Reactant + Product selected -> Predict Reagents from availableReagents
                selectedReactant.isNotEmpty() && selectedProduct.isNotEmpty() && selectedReagent.isEmpty() -> {
                    item {
                        PredictionHeaderCard(
                            modeTitle = "Retrosynthesis: Suggested Reagents",
                            summary = "Valid reagents converting '$selectedReactant' into '$selectedProduct'",
                            matchCount = availableReagents.size
                        )
                    }

                    if (availableReagents.isEmpty()) {
                        item {
                            NoMatchCard(
                                title = "No Direct Reagent in Database",
                                message = "No single reagent in the current database directly transforms '$selectedReactant' into '$selectedProduct'."
                            )
                        }
                    } else {
                        items(availableReagents) { reagent ->
                            val matchedReaction = reagent.typicalReactions.firstOrNull {
                                isReactantInReaction(it, selectedReactant) && isProductInReaction(it, selectedProduct)
                            } ?: reagent.typicalReactions.firstOrNull {
                                isReactantInReaction(it, selectedReactant) || isProductInReaction(it, selectedProduct)
                            } ?: reagent.typicalReactions.firstOrNull() ?: reagent.description

                            ReagentPredictionCard(
                                reagent = reagent,
                                matchedReaction = matchedReaction
                            )
                        }
                    }
                }

                // CASE 2: Reactant + Reagent selected -> Predict Product options from availableProducts
                selectedReactant.isNotEmpty() && selectedReagent.isNotEmpty() && selectedProduct.isEmpty() -> {
                    val matchingReagent = reagents.firstOrNull { it.name.equals(selectedReagent, ignoreCase = true) }
                    item {
                        PredictionHeaderCard(
                            modeTitle = "Forward Reaction: Predicted Product(s)",
                            summary = "Possible functional outcomes reacting '$selectedReactant' with '$selectedReagent'",
                            matchCount = availableProducts.size
                        )
                    }

                    if (availableProducts.isEmpty()) {
                        item {
                            NoMatchCard(
                                title = "No Documented Products",
                                message = "No documented product transformations found for '$selectedReagent' acting on '$selectedReactant'."
                            )
                        }
                    } else {
                        items(availableProducts) { productGroup ->
                            val matchingRxn = matchingReagent?.typicalReactions?.firstOrNull {
                                isReactantInReaction(it, selectedReactant) && isProductInReaction(it, productGroup)
                            } ?: matchingReagent?.typicalReactions?.firstOrNull {
                                isReactantInReaction(it, selectedReactant) || isProductInReaction(it, productGroup)
                            } ?: "Yields $productGroup through ${matchingReagent?.name ?: selectedReagent}."

                            FunctionalGroupOutcomeCard(
                                title = "Predicted Product: $productGroup",
                                subtitle = "Via ${matchingReagent?.name ?: selectedReagent} (${matchingReagent?.formula ?: ""})",
                                reactionDescription = matchingRxn
                            )
                        }
                    }
                }

                // CASE 3: Reagent + Product selected -> Predict Reactant precursors from availableReactants
                selectedReagent.isNotEmpty() && selectedProduct.isNotEmpty() && selectedReactant.isEmpty() -> {
                    val matchingReagent = reagents.firstOrNull { it.name.equals(selectedReagent, ignoreCase = true) }
                    item {
                        PredictionHeaderCard(
                            modeTitle = "Retrosynthesis: Starting Material Precursor(s)",
                            summary = "Compatible starting materials yielding '$selectedProduct' using '$selectedReagent'",
                            matchCount = availableReactants.size
                        )
                    }

                    if (availableReactants.isEmpty()) {
                        item {
                            NoMatchCard(
                                title = "No Documented Precursors",
                                message = "No precursors found in database yielding '$selectedProduct' with '$selectedReagent'."
                            )
                        }
                    } else {
                        items(availableReactants) { reactantGroup ->
                            val matchingRxn = matchingReagent?.typicalReactions?.firstOrNull {
                                isReactantInReaction(it, reactantGroup) && isProductInReaction(it, selectedProduct)
                            } ?: matchingReagent?.typicalReactions?.firstOrNull {
                                isReactantInReaction(it, reactantGroup) || isProductInReaction(it, selectedProduct)
                            } ?: "Starts from $reactantGroup using ${matchingReagent?.name ?: selectedReagent}."

                            FunctionalGroupOutcomeCard(
                                title = "Suggested Reactant: $reactantGroup",
                                subtitle = "Using ${matchingReagent?.name ?: selectedReagent} (${matchingReagent?.formula ?: ""})",
                                reactionDescription = matchingRxn
                            )
                        }
                    }
                }

                // CASE 4: All 3 selected -> Triad Verification
                selectedCount == 3 -> {
                    val verifiedReagents = availableReagents.filter { it.name.equals(selectedReagent, ignoreCase = true) }
                    item {
                        PredictionHeaderCard(
                            modeTitle = "Triad Verification",
                            summary = "Reactant: '$selectedReactant' + Reagent: '$selectedReagent' ➔ Product: '$selectedProduct'",
                            matchCount = verifiedReagents.size
                        )
                    }

                    if (verifiedReagents.isNotEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Reaction Verified in Database!",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "This synthetic transformation is well-documented with '$selectedReagent'.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                        items(verifiedReagents) { reagent ->
                            val rxn = reagent.typicalReactions.firstOrNull {
                                isReactantInReaction(it, selectedReactant) && isProductInReaction(it, selectedProduct)
                            } ?: reagent.typicalReactions.firstOrNull() ?: reagent.description
                            ReagentPredictionCard(reagent = reagent, matchedReaction = rxn)
                        }
                    } else {
                        item {
                            NoMatchCard(
                                title = "Triad Not Directly Documented",
                                message = "The triad ('$selectedReactant' + '$selectedReagent' ➔ '$selectedProduct') is not directly listed together in the current database."
                            )
                        }
                    }
                }

                // CASE 5: Less than 2 selected -> Interactive guidance
                else -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = CardDefaults.outlinedCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prediction_result_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (selectedCount == 1) "1 of 2 Selected" else "Cascading Filter Ready",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (selectedCount == 1) {
                                        "You have selected one parameter. Notice that the other dropdowns have automatically narrowed their options. Select a second parameter to complete the prediction."
                                    } else {
                                        "Select any TWO dropdown parameters (Reactant, Reagent, or Product) to instantly view all valid candidates for the third component:\n\n• Reactant + Product ➔ Suggests Reagents (Retrosynthesis)\n• Reactant + Reagent ➔ Predicts Products (Forward Reaction)\n• Reagent + Product ➔ Suggests Reactants (Precursors)"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

/**
 * Reusable cascading selection component using Material 3 ExposedDropdownMenuBox.
 * Displays only options currently available based on dynamic filtering.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CascadingDropdownSelector(
    label: String,
    selectedOption: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String,
    leadingIcon: ImageVector,
    leadingIconTint: Color,
    testTag: String = "",
    enableSearch: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredOptions = remember(options, searchQuery, enableSearch) {
        if (!enableSearch || searchQuery.isBlank()) {
            options
        } else {
            options.filter { it.contains(searchQuery.trim(), ignoreCase = true) }
        }
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedOption,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            leadingIcon = {
                Icon(leadingIcon, contentDescription = null, tint = leadingIconTint)
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedOption.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onOptionSelected("")
                            }
                        ) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = "Clear $label",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
                .testTag(testTag)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
                searchQuery = ""
            },
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            // Optional Search bar for long lists (e.g. Reagents)
            if (enableSearch && options.size > 8) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search ${label.lowercase()}...") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                HorizontalDivider()
            }

            // "Clear/None" option at top to deselect a field
            DropdownMenuItem(
                text = {
                    Text(
                        text = "— Clear / None (Deselect) —",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                onClick = {
                    onOptionSelected("")
                    expanded = false
                    searchQuery = ""
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (selectedOption.isEmpty()) {
                    {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Currently Empty",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else null
            )

            HorizontalDivider()

            if (filteredOptions.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (searchQuery.isNotBlank()) "No options matching '$searchQuery'" else "No compatible options available",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    },
                    onClick = {},
                    enabled = false
                )
            } else {
                filteredOptions.forEach { option ->
                    val isSelected = option == selectedOption
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                            searchQuery = ""
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
private fun PredictionHeaderCard(
    modeTitle: String,
    summary: String,
    matchCount: Int
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = modeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text("$matchCount valid")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NoMatchCard(
    title: String,
    message: String
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("no_match_card")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Default.SearchOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
private fun ReagentPredictionCard(
    reagent: Reagent,
    matchedReaction: String
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Suggested Reagent: ${reagent.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = reagent.formula,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = reagent.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = matchedReaction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = reagent.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis
            )

            // Lab Conditions (if available)
            if (expanded && reagent.labConditions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Lab Handling & Conditions:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                reagent.labConditions.forEach { condition ->
                    Text(
                        text = "• $condition",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(if (expanded) "Show Less" else "More Details")
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun FunctionalGroupOutcomeCard(
    title: String,
    subtitle: String,
    reactionDescription: String
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = reactionDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/**
 * Checks if a reagent reacts with a reactant functional group.
 */
private fun reagentReactsWith(reagent: Reagent, reactantGroup: String): Boolean {
    return reagent.typicalReactions.any { isReactantInReaction(it, reactantGroup) } ||
            textContainsFunctionalGroup(reagent.description, reactantGroup) ||
            textContainsFunctionalGroup(reagent.category, reactantGroup)
}

/**
 * Checks if a reagent produces a target product functional group.
 */
private fun reagentProduces(reagent: Reagent, productGroup: String): Boolean {
    return reagent.typicalReactions.any { isProductInReaction(it, productGroup) } ||
            textContainsFunctionalGroup(reagent.description, productGroup) ||
            textContainsFunctionalGroup(reagent.category, productGroup)
}

/**
 * Checks if a reagent converts a specific reactant to a specific product.
 */
private fun reagentConverts(reagent: Reagent, reactantGroup: String, productGroup: String): Boolean {
    val directReactionMatch = reagent.typicalReactions.any {
        isReactantInReaction(it, reactantGroup) && isProductInReaction(it, productGroup)
    }
    if (directReactionMatch) return true

    val reacts = reagentReactsWith(reagent, reactantGroup)
    val produces = reagentProduces(reagent, productGroup)
    return reacts && produces
}

/**
 * Determines whether a functional group acts as a starting reactant in a reaction string.
 */
fun isReactantInReaction(reaction: String, group: String): Boolean {
    val rxnLower = reaction.lowercase()

    val toIndex = findProductTransitionIndex(rxnLower)
    if (toIndex != -1) {
        val reactantSegment = rxnLower.substring(0, toIndex)
        if (textContainsFunctionalGroup(reactantSegment, group)) return true
    }

    val fromIndex = rxnLower.indexOf(" from ")
    if (fromIndex != -1) {
        val reactantSegment = rxnLower.substring(fromIndex + 6)
        if (textContainsFunctionalGroup(reactantSegment, group)) return true
    }

    return textContainsFunctionalGroup(rxnLower, group)
}

/**
 * Determines whether a functional group is produced as a product in a reaction string.
 */
fun isProductInReaction(reaction: String, group: String): Boolean {
    val rxnLower = reaction.lowercase()

    val toIndex = findProductTransitionIndex(rxnLower)
    if (toIndex != -1) {
        val productSegment = rxnLower.substring(toIndex)
        if (textContainsFunctionalGroup(productSegment, group)) return true
    }

    val fromIndex = rxnLower.indexOf(" from ")
    if (fromIndex != -1) {
        val productSegment = rxnLower.substring(0, fromIndex)
        if (textContainsFunctionalGroup(productSegment, group)) return true
    }

    // Direct chemical transformation heuristics
    if (group.equals("Epoxide", ignoreCase = true) && rxnLower.contains("epoxid")) return true
    if (group.equals("Diol", ignoreCase = true) && (rxnLower.contains("dihydroxylat") || rxnLower.contains("glycol"))) return true
    if (group.equals("Alkyl Halide", ignoreCase = true) && (rxnLower.contains("halogenat") || rxnLower.contains("brominat") || rxnLower.contains("chlorinat"))) return true
    if (group.equals("Tosylate", ignoreCase = true) && rxnLower.contains("tosylat")) return true

    return textContainsFunctionalGroup(rxnLower, group)
}

private fun findProductTransitionIndex(rxnLower: String): Int {
    val triggers = listOf(" to form ", " to yield ", " to give ", " yielding ", " forming ", " to ", " into ")
    for (trigger in triggers) {
        val idx = rxnLower.indexOf(trigger)
        if (idx != -1) return idx + trigger.length
    }
    return -1
}

/**
 * Case-insensitive containment check with standard chemistry alias mapping.
 */
private fun textContainsFunctionalGroup(text: String, functionalGroup: String): Boolean {
    val textLower = text.lowercase()
    val fgLower = functionalGroup.lowercase()

    // Direct case-insensitive containment (handles "alcohol" matching "alcohols", "primary alcohol", etc.)
    if (textLower.contains(fgLower)) return true

    // Specific chemistry synonym matching
    return when (functionalGroup) {
        "Alkyl Halide" -> textLower.contains("halide") || textLower.contains("bromide") ||
                textLower.contains("chloride") || textLower.contains("iodide")
        "Acyl Chloride" -> textLower.contains("acid chloride") || textLower.contains("acyl halide")
        "Carboxylic Acid" -> textLower.contains("carboxylic") || textLower.contains("alkanoic acid")
        "Arene" -> textLower.contains("aromatic") || textLower.contains("benzene") || textLower.contains("arene")
        "Diol" -> textLower.contains("glycol") || textLower.contains("1,2-diol")
        "Epoxide" -> textLower.contains("oxirane")
        "Amine" -> textLower.contains("amino")
        "Tosylate" -> textLower.contains("tosyl") || textLower.contains("ots")
        else -> false
    }
}
