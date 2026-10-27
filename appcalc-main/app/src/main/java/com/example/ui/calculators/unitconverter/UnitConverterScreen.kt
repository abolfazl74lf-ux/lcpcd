package com.example.ui.calculators.unitconverter

import androidx.compose.material.icons.outlined.Info
import com.example.ui.components.*
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import com.example.ui.components.ShareAction

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitConverterScreen(
    viewModel: UnitConverterViewModel,
    onBack: () -> Unit,
    dashboardViewModel: DashboardViewModel = LocalDashboardViewModel.current
) {
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val fromUnit by viewModel.fromUnit.collectAsStateWithLifecycle()
    val toUnit by viewModel.toUnit.collectAsStateWithLifecycle()
    val inputValue by viewModel.inputValue.collectAsStateWithLifecycle()
    val convertedResult by viewModel.convertedResult.collectAsStateWithLifecycle()
    val baseUnitFormula by viewModel.baseUnitFormula.collectAsStateWithLifecycle()

    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("unit_converter")

        var showTheorySheet by remember { mutableStateOf(false) }

    if (showTheorySheet) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            UnitConverterTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scientific Unit Converter", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("unit_converter_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val shareText = "Unit Converter (${selectedCategory.categoryName})\n\n${inputValue} ${fromUnit.symbol} = ${convertedResult} ${toUnit.symbol}\n\nFormula used: ${baseUnitFormula}"
                    ShareAction(text = shareText)
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.Info, contentDescription = "Theory")
                    }

                    IconButton(
                        onClick = { dashboardViewModel.toggleFavorite("unit_converter") },
                        modifier = Modifier.testTag("unit_converter_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (isFavorite) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = BackgroundLight
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Category Selector: Horizontally scrollable tab row / filter chips
            ScrollableTabRow(
                selectedTabIndex = viewModel.categories.indexOf(selectedCategory).coerceAtLeast(0),
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = PrimaryPurple,
                divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)) }
            ) {
                viewModel.categories.forEachIndexed { index, category ->
                    val isSelected = selectedCategory == category
                    Tab(
                        selected = isSelected,
                        onClick = { viewModel.selectCategory(category) },
                        text = {
                            Text(
                                text = category.categoryName,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier.testTag("category_tab_${category.categoryName.lowercase().replace(" ", "_")}")
                    )
                }
            }

            // Main Content Area
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Block 1: "From" (Input Value + Unit Dropdown)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("from_unit_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "From",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = inputValue,
                                onValueChange = { viewModel.setInputValue(it) },
                                label = { Text("Value") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_value_field"),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            UnitDropdownSelector(
                                selectedUnit = fromUnit,
                                availableUnits = selectedCategory.units,
                                onUnitSelected = { viewModel.setFromUnit(it) },
                                modifier = Modifier.weight(1f),
                                testTag = "from_unit_dropdown"
                            )
                        }
                    }
                }

                // Swap IconButton (Circular, centered between the two blocks)
                IconButton(
                    onClick = { viewModel.swapUnits() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(PrimaryPurple)
                        .testTag("swap_units_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = "Swap From and To units",
                        tint = Color.White
                    )
                }

                // Block 2: "To" (Read-only / Result + Unit Dropdown)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("to_unit_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "To (Result)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Read-only text / display block for converted result
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BackgroundLight)
                                    .testTag("converted_result_surface"),
                                color = BackgroundLight,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = convertedResult.ifEmpty { "0" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1
                                    )
                                }
                            }

                            UnitDropdownSelector(
                                selectedUnit = toUnit,
                                availableUnits = selectedCategory.units,
                                onUnitSelected = { viewModel.setToUnit(it) },
                                modifier = Modifier.weight(1f),
                                testTag = "to_unit_dropdown"
                            )
                        }
                    }
                }

                // Summary / Base unit conversion indicator card
                if (baseUnitFormula.isNotEmpty() && convertedResult.isNotEmpty() && convertedResult != "Invalid input") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Base Unit Reference",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryPurple
                            )
                            Text(
                                text = "$inputValue ${fromUnit.symbol} = $convertedResult ${toUnit.symbol}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Text(
                                text = baseUnitFormula,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitDropdownSelector(
    selectedUnit: ConversionUnit,
    availableUnits: List<ConversionUnit>,
    onUnitSelected: (ConversionUnit) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "unit_dropdown"
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedCard(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag(testTag),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = selectedUnit.symbol,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = selectedUnit.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Select unit",
                    tint = PrimaryPurple
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .widthIn(min = 200.dp, max = 280.dp)
                .testTag("${testTag}_menu")
        ) {
            availableUnits.forEach { unit ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = "${unit.name} (${unit.symbol})",
                                fontWeight = if (unit == selectedUnit) FontWeight.Bold else FontWeight.Normal,
                                color = if (unit == selectedUnit) PrimaryPurple else TextDark
                            )
                        }
                    },
                    onClick = {
                        onUnitSelected(unit)
                        expanded = false
                    },
                    modifier = Modifier.testTag("${testTag}_item_${unit.symbol}")
                )
            }
        }
    }

}
