package com.example.ui.calculators.ph

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.ui.platform.testTag
import java.util.Locale
import kotlin.math.pow
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ShareAction
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor

private val AcidicRed = Color(0xFFDC2626)
private val NeutralGreen = Color(0xFF16A34A)
private val BasicPurple = Color(0xFF7C3AED)
private val BrandBlue = Color(0xFF2563EB)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PHCalculatorScreen(
    viewModel: PHViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activePH by viewModel.activePH.collectAsStateWithLifecycle()
    val activePOH by viewModel.activePOH.collectAsStateWithLifecycle()
    val activeHConc by viewModel.activeHConc.collectAsStateWithLifecycle()
    val activeOHConc by viewModel.activeOHConc.collectAsStateWithLifecycle()
    val activePKw by viewModel.activePKw.collectAsStateWithLifecycle()
    val temperatureC by viewModel.temperatureC.collectAsStateWithLifecycle()

    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("ph_h_ion")

    var isBreakdownExpanded by remember { mutableStateOf(false) }

    val neutralPH = activePKw / 2.0
    val (classification, classColorLong) = PHCalculatorEngine.classifyAcidity(activePH, neutralPH)
    val classificationColor = Color(classColorLong)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "pH & Hydrogen Ion Calculator",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            "pH, pOH, [H⁺], [OH⁻] & Autoionization",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val shareSummary = buildString {
                        appendLine("LabCalc Pro: pH & [H⁺] Calculator (${selectedTab.title})")
                        appendLine("Temperature: $temperatureC °C (pKw = ${String.format("%.3f", activePKw)})")
                        appendLine("pH: ${String.format("%.3f", activePH)} | pOH: ${String.format("%.3f", activePOH)}")
                        appendLine("[H⁺]: ${PHCalculatorEngine.formatScientific(activeHConc)} M")
                        appendLine("[OH⁻]: ${PHCalculatorEngine.formatScientific(activeOHConc)} M")
                        appendLine("Classification: $classification")
                    }
                    ShareAction(text = shareSummary)
                    IconButton(onClick = { dashboardViewModel.toggleFavorite("ph_h_ion") }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color(0xFFFFC107) else OutlineColor
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tab Selector
            item {
                SingleChoiceSegmentedControl(
                    selectedTab = selectedTab,
                    onTabSelected = { viewModel.selectTab(it) }
                )
            }

            // Universal Indicator Spectrum Bar + Needle
            item {
                UniversalIndicatorSpectrumCard(
                    activePH = activePH,
                    neutralPH = neutralPH,
                    classification = classification,
                    classificationColor = classificationColor,
                    activePKw = activePKw,
                    temperatureC = temperatureC,
                    onTempChange = { viewModel.onTemperatureChanged(it) }
                )
            }

            // Reference Benchmarks Quick-Select Bar
            item {
                ReferenceBenchmarksRow(
                    onSelectBenchmark = { benchmark ->
                        viewModel.applyBenchmark(benchmark)
                        Toast.makeText(context, "Loaded ${benchmark.label} (pH ${benchmark.pH})", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // Mode Content
            item {
                when (selectedTab) {
                    PHTab.DIRECT_CONVERTER -> DirectConverterTab(viewModel = viewModel, activePH = activePH)
                    PHTab.STRONG_SPECIES -> StrongSpeciesTab(viewModel = viewModel)
                    PHTab.WEAK_SPECIES -> WeakSpeciesTab(viewModel = viewModel)
                }
            }

            // Master 4-Parameter Output Card
            item {
                MasterOutputCard(
                    pH = activePH,
                    pOH = activePOH,
                    hConc = activeHConc,
                    ohConc = activeOHConc,
                    pKw = activePKw,
                    classification = classification,
                    classColor = classificationColor,
                    onCopyAll = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val summary = "pH = ${String.format("%.3f", activePH)}, pOH = ${String.format("%.3f", activePOH)}, [H+] = ${PHCalculatorEngine.formatScientific(activeHConc)} M, [OH-] = ${PHCalculatorEngine.formatScientific(activeOHConc)} M"
                        val clip = ClipData.newPlainText("pH Results", summary)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Copied pH parameters to clipboard", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // Step-by-Step Breakdown Accordion
            item {
                StepByStepBreakdownCard(
                    isExpanded = isBreakdownExpanded,
                    onToggle = { isBreakdownExpanded = !isBreakdownExpanded },
                    pH = activePH,
                    pOH = activePOH,
                    hConc = activeHConc,
                    ohConc = activeOHConc,
                    pKw = activePKw,
                    tempC = temperatureC.toDoubleOrNull() ?: 25.0,
                    selectedTab = selectedTab
                )
            }
        }
    }
}

@Composable
private fun SingleChoiceSegmentedControl(
    selectedTab: PHTab,
    onTabSelected: (PHTab) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PHTab.values().forEach { tab ->
                val isSelected = selectedTab == tab
                Surface(
                    onClick = { onTabSelected(tab) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) BrandBlue else Color.Transparent,
                    contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.title,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UniversalIndicatorSpectrumCard(
    activePH: Double,
    neutralPH: Double,
    classification: String,
    classificationColor: Color,
    activePKw: Double,
    temperatureC: String,
    onTempChange: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = classificationColor.copy(alpha = 0.12f),
                    contentColor = classificationColor
                ) {
                    Text(
                        text = classification,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Configurable Temperature Pill
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Thermostat,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Temp:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    OutlinedTextField(
                        value = temperatureC,
                        onValueChange = onTempChange,
                        modifier = Modifier.width(68.dp),
                        shape = RoundedCornerShape(8.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Text("°C", fontSize = 12.sp, modifier = Modifier.padding(start = 2.dp))
                }
            }

            Spacer(Modifier.height(14.dp))

            // Canvas: Multi-color gradient spectrum bar + indicator needle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val barHeight = 24.dp.toPx()
                    val barTop = 20.dp.toPx()
                    val barWidth = size.width

                    // 1. Draw rounded spectrum bar
                    val spectrumBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFDC2626), // 0 Red
                            Color(0xFFEA580C), // 3-4 Orange
                            Color(0xFFEAB308), // 5-6 Yellow
                            Color(0xFF16A34A), // 7 Green
                            Color(0xFF06B6D4), // 8-9 Cyan
                            Color(0xFF2563EB), // 10-11 Blue
                            Color(0xFF7C3AED)  // 13-14 Violet
                        )
                    )
                    drawRoundRect(
                        brush = spectrumBrush,
                        topLeft = Offset(0f, barTop),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    )

                    // 2. Draw neutral marker line
                    val neutralFraction = (neutralPH / 14.0).coerceIn(0.0, 1.0).toFloat()
                    val neutralX = neutralFraction * barWidth
                    drawLine(
                        color = Color.White.copy(alpha = 0.8f),
                        start = Offset(neutralX, barTop),
                        end = Offset(neutralX, barTop + barHeight),
                        strokeWidth = 2.dp.toPx()
                    )

                    // 3. Draw needle indicator pointing down to active pH
                    val clampedPH = activePH.coerceIn(0.0, 14.0)
                    val needleFraction = (clampedPH / 14.0).toFloat()
                    val needleX = needleFraction * barWidth

                    val trianglePath = Path().apply {
                        moveTo(needleX, barTop - 2.dp.toPx())
                        lineTo(needleX - 7.dp.toPx(), barTop - 12.dp.toPx())
                        lineTo(needleX + 7.dp.toPx(), barTop - 12.dp.toPx())
                        close()
                    }
                    drawPath(path = trianglePath, color = Color.Black)
                    drawCircle(
                        color = Color.White,
                        radius = 2.5.dp.toPx(),
                        center = Offset(needleX, barTop - 8.dp.toPx())
                    )
                }
            }

            // Labels along scale
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("pH 0", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("3", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("pH ${String.format("%.1f", neutralPH)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeutralGreen)
                Text("11", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("pH 14", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ReferenceBenchmarksRow(
    onSelectBenchmark: (PHBenchmark) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Common Reference Benchmarks",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(PH_BENCHMARKS) { benchmark ->
                Surface(
                    onClick = { onSelectBenchmark(benchmark) },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = benchmark.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BrandBlue.copy(alpha = 0.15f),
                            contentColor = BrandBlue
                        ) {
                            Text(
                                text = "${benchmark.pH}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectConverterTab(viewModel: PHViewModel, activePH: Double) {
    val phInput by viewModel.phInput.collectAsStateWithLifecycle()
    val pohInput by viewModel.pohInput.collectAsStateWithLifecycle()
    val hConcInput by viewModel.hConcInput.collectAsStateWithLifecycle()
    val ohConcInput by viewModel.ohConcInput.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // pH Slider for tactile feedback
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live pH Slider (0 – 14):", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text(
                    String.format(Locale.US, "%.2f", activePH.coerceIn(0.0, 14.0)),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlue
                )
            }
            Slider(
                value = activePH.coerceIn(0.0, 14.0).toFloat(),
                onValueChange = { viewModel.onSliderPHChanged(it.toDouble()) },
                valueRange = 0f..14f,
                modifier = Modifier.fillMaxWidth().testTag("ph_slider")
            )
        }

        // 4 Synced Numeric Fields
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = phInput,
                onValueChange = { viewModel.onPHChanged(it) },
                label = { Text("pH") },
                placeholder = { Text("7.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = pohInput,
                onValueChange = { viewModel.onPOHChanged(it) },
                label = { Text("pOH") },
                placeholder = { Text("7.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = hConcInput,
                onValueChange = { viewModel.onHConcChanged(it) },
                label = { Text("[H⁺] (mol/L)") },
                placeholder = { Text("1.0e-7") },
                supportingText = { Text("Accepts scientific: 1e-7") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = ohConcInput,
                onValueChange = { viewModel.onOHConcChanged(it) },
                label = { Text("[OH⁻] (mol/L)") },
                placeholder = { Text("1.0e-7") },
                supportingText = { Text("Accepts scientific: 1e-7") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StrongSpeciesTab(viewModel: PHViewModel) {
    val strongType by viewModel.strongType.collectAsStateWithLifecycle()
    val proticity by viewModel.strongProticity.collectAsStateWithLifecycle()
    val concInput by viewModel.strongConcInput.collectAsStateWithLifecycle()
    val concUnit by viewModel.strongConcUnit.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Acid / Base Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = strongType == StrongType.ACID,
                onClick = {
                    viewModel.strongType.value = StrongType.ACID
                    viewModel.calculateStrong()
                },
                label = { Text("Strong Acid (HCl, HNO₃, H₂SO₄)") },
                leadingIcon = {
                    Icon(Icons.Default.Science, contentDescription = null, tint = AcidicRed)
                },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = strongType == StrongType.BASE,
                onClick = {
                    viewModel.strongType.value = StrongType.BASE
                    viewModel.calculateStrong()
                },
                label = { Text("Strong Base (NaOH, Ca(OH)₂)") },
                leadingIcon = {
                    Icon(Icons.Default.Science, contentDescription = null, tint = BasicPurple)
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Species Proticity / Basicity selector (n = 1, 2, 3)
        Text(
            text = if (strongType == StrongType.ACID) "Acid Proticity (Protons donated per formula unit):" else "Base Basicity (OH⁻ ions per formula unit):",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                1 to if (strongType == StrongType.ACID) "Monoprotic (n=1)" else "Monoacidic (n=1)",
                2 to if (strongType == StrongType.ACID) "Diprotic (n=2, H₂SO₄)" else "Diacidic (n=2, Ca(OH)₂)",
                3 to if (strongType == StrongType.ACID) "Triprotic (n=3)" else "Triacidic (n=3, Al(OH)₃)"
            ).forEach { (nVal, label) ->
                val isSelected = proticity == nVal
                Surface(
                    onClick = {
                        viewModel.strongProticity.value = nVal
                        viewModel.calculateStrong()
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) BrandBlue else Color.White,
                    contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, if (isSelected) BrandBlue else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Concentration Input + Unit
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = concInput,
                onValueChange = {
                    viewModel.strongConcInput.value = it
                    viewModel.calculateStrong()
                },
                label = { Text("Initial Concentration (C)") },
                placeholder = { Text("e.g. 0.01") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )

            var unitMenuExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = unitMenuExpanded,
                onExpandedChange = { unitMenuExpanded = it },
                modifier = Modifier.width(90.dp)
            ) {
                OutlinedTextField(
                    value = concUnit.label,
                    onValueChange = {},
                    readOnly = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitMenuExpanded) },
                    modifier = Modifier.menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = unitMenuExpanded,
                    onDismissRequest = { unitMenuExpanded = false }
                ) {
                    ConcentrationUnit.values().forEach { unit ->
                        DropdownMenuItem(
                            text = { Text(unit.label) },
                            onClick = {
                                viewModel.strongConcUnit.value = unit
                                viewModel.calculateStrong()
                                unitMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Embedded Tool: Adjust to Target pH
        StrongTargetPhAdjusterCard(viewModel = viewModel)
    }
}

@Composable
private fun StrongTargetPhAdjusterCard(viewModel: PHViewModel) {
    val strongType by viewModel.strongType.collectAsStateWithLifecycle()
    val targetPh by viewModel.strongTargetPhInput.collectAsStateWithLifecycle()
    val targetVol by viewModel.strongTargetVolumeInput.collectAsStateWithLifecycle()
    val stockM by viewModel.strongStockMolarityInput.collectAsStateWithLifecycle()
    val proticity by viewModel.strongProticity.collectAsStateWithLifecycle()

    val isDark = isSystemInDarkTheme()
    val greenContainer = if (isDark) Color(0xFF1B4323) else Color(0xFFE8F5E9)
    val greenContent = if (isDark) Color(0xFFA5D6A7) else Color(0xFF1B5E20)
    val greenBorder = if (isDark) Color(0xFF2E7D32) else Color(0xFFA5D6A7)

    val result = remember(targetPh, targetVol, stockM, proticity, strongType) {
        viewModel.calculateStrongTargetAdjustment()
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("strong_target_ph_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = BrandBlue,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Adjust to Target pH",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Calculate volume of strong ${if (strongType == StrongType.ACID) "acid" else "base"} stock needed for target volume",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Inputs: Target pH & Target Volume (mL)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = targetPh,
                    onValueChange = { viewModel.strongTargetPhInput.value = it },
                    label = { Text("Target pH") },
                    placeholder = { Text(if (strongType == StrongType.ACID) "3.00" else "11.00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("strong_target_ph_input")
                )
                OutlinedTextField(
                    value = targetVol,
                    onValueChange = { viewModel.strongTargetVolumeInput.value = it },
                    label = { Text("Target Volume (mL)") },
                    placeholder = { Text("1000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("strong_target_vol_input")
                )
            }

            // Input: Stock Solution Molarity (M)
            OutlinedTextField(
                value = stockM,
                onValueChange = { viewModel.strongStockMolarityInput.value = it },
                label = { Text("Stock Solution Molarity (M)") },
                placeholder = { Text("1.0") },
                supportingText = {
                    Text(
                        "Stock strength delivering $proticity ${if (strongType == StrongType.ACID) "H⁺" else "OH⁻"} per formula unit"
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strong_stock_molarity_input")
            )

            // Result Display
            if (result != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("strong_adjuster_result_card"),
                    colors = CardDefaults.cardColors(containerColor = greenContainer),
                    border = BorderStroke(1.5.dp, greenBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = greenContent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "To reach pH ${String.format(Locale.US, "%.2f", result.targetPh)}:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = greenContent
                            )
                        }

                        Text(
                            text = "Add ${String.format(Locale.US, "%.2f", result.stockVolumeMl)} mL of ${if (result.isAcid) "Stock Acid" else "Stock Base"}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = greenContent,
                            modifier = Modifier.testTag("strong_adjuster_result_text")
                        )

                        Text(
                            text = "Top up with purified water to ${String.format(Locale.US, "%.1f", result.targetVolumeMl)} mL.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = greenContent
                        )

                        Text(
                            text = "Water volume: ~${String.format(Locale.US, "%.1f", result.waterVolumeMl)} mL",
                            style = MaterialTheme.typography.bodySmall,
                            color = greenContent.copy(alpha = 0.85f)
                        )
                    }
                }

                if (result.warningMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = result.warningMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeakSpeciesTab(viewModel: PHViewModel) {
    val weakType by viewModel.weakType.collectAsStateWithLifecycle()
    val selectedPreset by viewModel.selectedPreset.collectAsStateWithLifecycle()
    val weakConcInput by viewModel.weakConcInput.collectAsStateWithLifecycle()
    val weakConcUnit by viewModel.weakConcUnit.collectAsStateWithLifecycle()
    val isUsingPK by viewModel.isUsingPK.collectAsStateWithLifecycle()
    val constantInput by viewModel.constantInput.collectAsStateWithLifecycle()
    val ionizationPercent by viewModel.ionizationPercent.collectAsStateWithLifecycle()

    var showPresetMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Acid / Base Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = weakType == WeakType.ACID,
                onClick = {
                    viewModel.weakType.value = WeakType.ACID
                    val defaultAcid = COMMON_WEAK_PRESETS.first { it.isAcid }
                    viewModel.selectWeakPreset(defaultAcid)
                },
                label = { Text("Weak Acid (Ka / pKa)") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = weakType == WeakType.BASE,
                onClick = {
                    viewModel.weakType.value = WeakType.BASE
                    val defaultBase = COMMON_WEAK_PRESETS.first { !it.isAcid }
                    viewModel.selectWeakPreset(defaultBase)
                },
                label = { Text("Weak Base (Kb / pKb)") },
                modifier = Modifier.weight(1f)
            )
        }

        // Preset Dropdown Selector
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPresetMenu = true }
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        selectedPreset?.name ?: "Select Standard Compound",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    selectedPreset?.let {
                        Text(
                            "${it.formula} • ${if (it.isAcid) "pKa" else "pKb"} = ${it.pKVal} (K = ${PHCalculatorEngine.formatScientific(it.constantVal)})",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
            }
        }

        if (showPresetMenu) {
            val filteredPresets = COMMON_WEAK_PRESETS.filter {
                if (weakType == WeakType.ACID) it.isAcid else !it.isAcid
            }
            ModalBottomSheet(
                onDismissRequest = { showPresetMenu = false }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .padding(bottom = 24.dp)
                ) {
                    Text(
                        "Select Standard Weak ${if (weakType == WeakType.ACID) "Acid" else "Base"}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredPresets) { preset ->
                            Card(
                                onClick = {
                                    viewModel.selectWeakPreset(preset)
                                    showPresetMenu = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(preset.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(preset.formula, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        "${if (preset.isAcid) "pKa" else "pKb"} = ${preset.pKVal}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = BrandBlue
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dissociation Constant Input (Switchable between pK and K)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = constantInput,
                onValueChange = {
                    viewModel.constantInput.value = it
                    viewModel.calculateWeak()
                },
                label = {
                    Text(
                        if (isUsingPK) {
                            if (weakType == WeakType.ACID) "pKa" else "pKb"
                        } else {
                            if (weakType == WeakType.ACID) "Ka (mol/L)" else "Kb (mol/L)"
                        }
                    )
                },
                placeholder = { Text(if (isUsingPK) "4.76" else "1.75e-5") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )

            // Switch between pK and scientific K
            FilterChip(
                selected = isUsingPK,
                onClick = {
                    val currentVal = constantInput.toDoubleOrNull()
                    if (currentVal != null && currentVal > 0.0) {
                        if (isUsingPK) {
                            // Switch from pK to K => K = 10^-pK
                            val k = PHCalculatorEngine.pow10(-currentVal)
                            viewModel.constantInput.value = PHCalculatorEngine.formatScientific(k)
                        } else {
                            // Switch from K to pK => pK = -log10(K)
                            val pk = -kotlin.math.log10(currentVal)
                            viewModel.constantInput.value = String.format("%.3f", pk)
                        }
                    }
                    viewModel.isUsingPK.value = !isUsingPK
                    viewModel.calculateWeak()
                },
                label = { Text(if (isUsingPK) "pKa/b" else "Ka/b") }
            )
        }

        // Concentration Input
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = weakConcInput,
                onValueChange = {
                    viewModel.weakConcInput.value = it
                    viewModel.calculateWeak()
                },
                label = { Text("Initial Concentration (C)") },
                placeholder = { Text("0.1") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )

            var unitExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = unitExpanded,
                onExpandedChange = { unitExpanded = it },
                modifier = Modifier.width(90.dp)
            ) {
                OutlinedTextField(
                    value = weakConcUnit.label,
                    onValueChange = {},
                    readOnly = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                    modifier = Modifier.menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = unitExpanded,
                    onDismissRequest = { unitExpanded = false }
                ) {
                    ConcentrationUnit.values().forEach { unit ->
                        DropdownMenuItem(
                            text = { Text(unit.label) },
                            onClick = {
                                viewModel.weakConcUnit.value = unit
                                viewModel.calculateWeak()
                                unitExpanded = false
                            }
                        )
                    }
                }
            }
        }

        // Degree of Ionization output chip
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Degree of Dissociation (α):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "${String.format("%.3f", ionizationPercent)} %",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Embedded Tool: Buffer Builder (Target pH)
        BufferBuilderCard(viewModel = viewModel)
    }
}

@Composable
private fun BufferBuilderCard(viewModel: PHViewModel) {
    val targetPh by viewModel.bufferTargetPhInput.collectAsStateWithLifecycle()
    val targetVol by viewModel.bufferTargetVolumeInput.collectAsStateWithLifecycle()
    val bufferConc by viewModel.bufferConcentrationInput.collectAsStateWithLifecycle()
    val stockAcid by viewModel.bufferStockAcidMolarityInput.collectAsStateWithLifecycle()
    val stockBase by viewModel.bufferStockBaseMolarityInput.collectAsStateWithLifecycle()
    val constantInput by viewModel.constantInput.collectAsStateWithLifecycle()
    val isUsingPK by viewModel.isUsingPK.collectAsStateWithLifecycle()
    val weakType by viewModel.weakType.collectAsStateWithLifecycle()

    val isDark = isSystemInDarkTheme()
    val greenContainer = if (isDark) Color(0xFF1B4323) else Color(0xFFE8F5E9)
    val greenContent = if (isDark) Color(0xFFA5D6A7) else Color(0xFF1B5E20)
    val greenBorder = if (isDark) Color(0xFF2E7D32) else Color(0xFFA5D6A7)

    val effectivePKa = remember(constantInput, isUsingPK, weakType) {
        viewModel.getEffectivePKa()
    }

    val result = remember(targetPh, targetVol, bufferConc, stockAcid, stockBase, effectivePKa) {
        viewModel.calculateBufferBuilder()
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("buffer_builder_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoFixHigh,
                    contentDescription = null,
                    tint = BrandBlue,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Buffer Builder (Target pH)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Henderson-Hasselbalch equation: pH = pKa + log([Base]/[Acid])",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active pKa chip
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Buffer System pKa:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = String.format(Locale.US, "%.3f", effectivePKa),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlue
                    )
                }
            }

            // Inputs: Target pH & Total Target Volume (mL)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = targetPh,
                    onValueChange = { viewModel.bufferTargetPhInput.value = it },
                    label = { Text("Target pH") },
                    placeholder = { Text("5.00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("buffer_target_ph_input")
                )
                OutlinedTextField(
                    value = targetVol,
                    onValueChange = { viewModel.bufferTargetVolumeInput.value = it },
                    label = { Text("Total Target Volume (mL)") },
                    placeholder = { Text("1000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("buffer_target_volume_input")
                )
            }

            // Target Buffer Concentration (M)
            OutlinedTextField(
                value = bufferConc,
                onValueChange = { viewModel.bufferConcentrationInput.value = it },
                label = { Text("Target Buffer Concentration (M)") },
                placeholder = { Text("0.1") },
                supportingText = { Text("Total buffer molarity ([Acid] + [Base])") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("buffer_concentration_input")
            )

            // Stock Acid (M) & Stock Conjugate Base (M)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = stockAcid,
                    onValueChange = { viewModel.bufferStockAcidMolarityInput.value = it },
                    label = { Text("Stock Acid (M)") },
                    placeholder = { Text("1.0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("buffer_stock_acid_input")
                )
                OutlinedTextField(
                    value = stockBase,
                    onValueChange = { viewModel.bufferStockBaseMolarityInput.value = it },
                    label = { Text("Stock Conjugate Base (M)") },
                    placeholder = { Text("1.0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("buffer_stock_base_input")
                )
            }

            // Result Display
            if (result != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("buffer_builder_result_card"),
                    colors = CardDefaults.cardColors(containerColor = greenContainer),
                    border = BorderStroke(1.5.dp, greenBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = greenContent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "To reach pH ${String.format(Locale.US, "%.2f", result.targetPh)}:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = greenContent
                            )
                        }

                        Text(
                            text = "Add ${String.format(Locale.US, "%.2f", result.acidVolumeMl)} mL of Stock Acid",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = greenContent,
                            modifier = Modifier.testTag("buffer_builder_acid_result_text")
                        )

                        Text(
                            text = "Add ${String.format(Locale.US, "%.2f", result.baseVolumeMl)} mL of Stock Conjugate Base",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = greenContent,
                            modifier = Modifier.testTag("buffer_builder_base_result_text")
                        )

                        Text(
                            text = "Top up with purified water to ${String.format(Locale.US, "%.1f", result.targetVolumeMl)} mL.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = greenContent
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = greenBorder.copy(alpha = 0.5f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "[Base] / [Acid] Ratio: ${String.format(Locale.US, "%.3f", result.ratioBaseToAcid)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = greenContent
                            )
                            Text(
                                text = "Water to add: ~${String.format(Locale.US, "%.1f", result.waterVolumeMl)} mL",
                                style = MaterialTheme.typography.bodySmall,
                                color = greenContent
                            )
                        }
                    }
                }

                if (result.warningMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = result.warningMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MasterOutputCard(
    pH: Double,
    pOH: Double,
    hConc: Double,
    ohConc: Double,
    pKw: Double,
    classification: String,
    classColor: Color,
    onCopyAll: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Calculated Solution Equilibrium",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onCopyAll, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = "Copy all",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 4 Grid Parameters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResultMetricBox(
                    label = "pH",
                    value = String.format("%.3f", pH),
                    color = classColor,
                    modifier = Modifier.weight(1f)
                )
                ResultMetricBox(
                    label = "pOH",
                    value = String.format("%.3f", pOH),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResultMetricBox(
                    label = "[H⁺]",
                    value = "${PHCalculatorEngine.formatScientific(hConc)} M",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                ResultMetricBox(
                    label = "[OH⁻]",
                    value = "${PHCalculatorEngine.formatScientific(ohConc)} M",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ResultMetricBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.7f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun StepByStepBreakdownCard(
    isExpanded: Boolean,
    onToggle: () -> Unit,
    pH: Double,
    pOH: Double,
    hConc: Double,
    ohConc: Double,
    pKw: Double,
    tempC: Double,
    selectedTab: PHTab
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Calculate,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Mathematical Derivations & Formulas",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand"
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))

                    val breakdownText = buildString {
                        appendLine("1. Water Autoionization at ${String.format("%.1f", tempC)} °C (Harned & Owen):")
                        appendLine("   • Kw = 10^(-pKw) = ${String.format("%.4e", PHCalculatorEngine.pow10(-pKw))}")
                        appendLine("   • pKw = ${String.format("%.4f", pKw)} (Neutral pH = ${String.format("%.4f", pKw / 2.0)})")
                        appendLine("2. Logarithmic Relationships:")
                        appendLine("   • pH = -log₁₀[H⁺] = -log₁₀(${PHCalculatorEngine.formatScientific(hConc)}) = ${String.format("%.4f", pH)}")
                        appendLine("   • pOH = pKw - pH = ${String.format("%.4f", pKw)} - ${String.format("%.4f", pH)} = ${String.format("%.4f", pOH)}")
                        appendLine("3. Exponential Ion Concentrations:")
                        appendLine("   • [H⁺] = 10^(-pH) = 10^(-${String.format("%.2f", pH)}) = ${PHCalculatorEngine.formatScientific(hConc)} M")
                        appendLine("   • [OH⁻] = 10^(-pOH) = 10^(-${String.format("%.2f", pOH)}) = ${PHCalculatorEngine.formatScientific(ohConc)} M")
                        appendLine("4. Product Equilibrium Verification:")
                        appendLine("   • [H⁺] × [OH⁻] = ${String.format("%.4e", hConc * ohConc)} ≈ Kw (${String.format("%.4e", PHCalculatorEngine.pow10(-pKw))})")
                    }

                    Text(
                        text = breakdownText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}
