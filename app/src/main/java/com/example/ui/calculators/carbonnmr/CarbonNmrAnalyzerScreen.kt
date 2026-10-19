package com.example.ui.calculators.carbonnmr

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.calculators.carbonnmr.digitizer.CarbonNmrCalibrationFineTuningBar
import com.example.ui.calculators.carbonnmr.digitizer.CarbonNmrPeakFineTuningBar
import com.example.ui.calculators.carbonnmr.digitizer.CarbonNmrSpectrumCanvas
import com.example.ui.components.CarbonNmrTheoryContent
import com.example.ui.components.ShareAction
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark

/**
 * 13C-NMR Spectrum Suite - Interactive Digitizer with Carbon/DEPT Types & Shift Library.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarbonNmrAnalyzerScreen(
    viewModel: CarbonNmrAnalyzerViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // Navigation & State
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val digitizerState by viewModel.digitizerState.collectAsStateWithLifecycle()
    val calibration by viewModel.calibration.collectAsStateWithLifecycle()
    val spectrumBitmap by viewModel.spectrumBitmap.collectAsStateWithLifecycle()

    val inputShift by viewModel.inputShift.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()

    var showTheorySheet by remember { mutableStateOf(false) }
    var peakToDirectEdit by remember { mutableStateOf<Carbon13Peak?>(null) }
    var pinToDirectEdit by remember { mutableStateOf<CarbonNmrCalibrationPinType?>(null) }

    // Image Picker for Spectrum Charts
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    if (bmp != null) {
                        viewModel.importBitmap(bmp)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    if (showTheorySheet) {
        ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            CarbonNmrTheoryContent()
        }
    }

    // Direct Peak PPM Edit Dialog
    if (peakToDirectEdit != null) {
        val peak = peakToDirectEdit!!
        var tempPpmText by remember { mutableStateOf(String.format("%.1f", peak.ppm)) }
        AlertDialog(
            onDismissRequest = { peakToDirectEdit = null },
            title = { Text("Set Chemical Shift (ppm)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter precise 13C shift in ppm (e.g. 172.5):",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = tempPpmText,
                        onValueChange = { tempPpmText = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("direct_peak_ppm_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = tempPpmText.toDoubleOrNull()
                        if (parsed != null) {
                            viewModel.setPeakPpm(peak.id, parsed)
                        }
                        peakToDirectEdit = null
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { peakToDirectEdit = null }) { Text("Cancel") }
            }
        )
    }

    // Direct Calibration Anchor PPM Edit Dialog
    if (pinToDirectEdit != null) {
        val pin = pinToDirectEdit!!
        val currentPpm = when (pin) {
            CarbonNmrCalibrationPinType.START -> calibration.startAnchor.ppm
            CarbonNmrCalibrationPinType.END -> calibration.endAnchor.ppm
            CarbonNmrCalibrationPinType.MID -> calibration.midAnchor?.ppm ?: 100.0
        }
        var tempPpmText by remember { mutableStateOf(String.format("%.1f", currentPpm)) }
        val pinName = when (pin) {
            CarbonNmrCalibrationPinType.START -> "Left Downfield Anchor"
            CarbonNmrCalibrationPinType.END -> "Right Upfield Anchor"
            CarbonNmrCalibrationPinType.MID -> "Split Anchor"
        }

        AlertDialog(
            onDismissRequest = { pinToDirectEdit = null },
            title = { Text("Calibrate $pinName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter reference shift in ppm for this calibration marker:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = tempPpmText,
                        onValueChange = { tempPpmText = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = tempPpmText.toDoubleOrNull()
                        if (parsed != null) {
                            viewModel.setAnchorPpm(pin, parsed)
                        }
                        pinToDirectEdit = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { pinToDirectEdit = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("13C-NMR Analyzer", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (selectedTab == 0 && digitizerState.peaks.isNotEmpty()) {
                        ShareAction(
                            text = viewModel.generateReport()
                        )
                    }
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "Theory")
                    }
                }
            )
        },
        containerColor = BackgroundLight
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 1. Module Structure & Top Navigation: Top Tab Bar (Segmented Control)
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = PrimaryPurple,
                modifier = Modifier.fillMaxWidth().testTag("carbon_nmr_tab_row")
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { viewModel.setSelectedTab(0) },
                    text = { Text("13C Digitizer", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.ShowChart, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.testTag("tab_13c_digitizer")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { viewModel.setSelectedTab(1) },
                    text = { Text("Chemical Shift Library", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    modifier = Modifier.testTag("tab_chemical_shift_library")
                )
            }

            // Tab Content
            when (selectedTab) {
                0 -> {
                    // TAB 0: 13C DIGITIZER
                    CarbonNmrDigitizerTabContent(
                        viewModel = viewModel,
                        digitizerState = digitizerState,
                        calibration = calibration,
                        spectrumBitmap = spectrumBitmap,
                        onDirectEditPeakPpm = { peakToDirectEdit = it },
                        onDirectEditPinPpm = { pinToDirectEdit = it },
                        onPickPhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
                1 -> {
                    // TAB 1: CHEMICAL SHIFT LIBRARY
                    CarbonNmrLibraryTabContent(
                        inputShift = inputShift,
                        selectedCategory = selectedCategory,
                        searchResults = searchResults,
                        onInputChange = { viewModel.updateInput(it) },
                        onCategorySelect = { viewModel.setCategory(it) },
                        onPinToDigitizer = { ppm, carbonType ->
                            viewModel.pinToDigitizer(ppm, carbonType)
                        }
                    )
                }
            }
        }
    }
}

// --- Digitizer Tab Content ---

@Composable
private fun CarbonNmrDigitizerTabContent(
    viewModel: CarbonNmrAnalyzerViewModel,
    digitizerState: CarbonNmrDigitizerUiState,
    calibration: CarbonNmrCalibrationAxis,
    spectrumBitmap: android.graphics.Bitmap?,
    onDirectEditPeakPpm: (Carbon13Peak) -> Unit,
    onDirectEditPinPpm: (CarbonNmrCalibrationPinType) -> Unit,
    onPickPhoto: () -> Unit
) {
    val selectedPeak = digitizerState.peaks.firstOrNull { it.id == digitizerState.selectedPeakId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("carbon_digitizer_container"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Toolbar: Spectrum Controls & Scale Options
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Insights, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(20.dp))
                            Text(
                                text = "13C Spectrum Canvas",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }

                        // Peaks count pill
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrimaryPurple.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "${digitizerState.peaks.size} Peaks",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryPurple,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = "Tap canvas to add a peak pin. Drag via the top handle. Select to set DEPT carbon type (Cq, CH, CH₂, CH₃, C=O, Arom).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Quick Action Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.loadSampleSpectrum() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp).testTag("load_sample_spectrum_button")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sample Chart", style = MaterialTheme.typography.labelSmall)
                        }

                        OutlinedButton(
                            onClick = onPickPhoto,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp).testTag("import_chart_button")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import Image", style = MaterialTheme.typography.labelSmall)
                        }

                        OutlinedButton(
                            onClick = { viewModel.toggleSplitAnchor() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp).testTag("toggle_split_pin_button")
                        ) {
                            Icon(Icons.Default.LinearScale, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (calibration.midAnchor == null) "+ Split Anchor" else "Remove Split",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        if (digitizerState.peaks.isNotEmpty()) {
                            TextButton(
                                onClick = { viewModel.clearAllPeaks() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp).testTag("clear_all_peaks_button")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Clear", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Spectrum Interactive Canvas
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    CarbonNmrSpectrumCanvas(
                        calibration = calibration,
                        peaks = digitizerState.peaks,
                        onCalibrationChanged = { viewModel.updateCalibration(it) },
                        onPeakAdded = { point ->
                            viewModel.addPeak(point.x)
                        },
                        onPeakMoved = { id, normX ->
                            viewModel.movePeak(id, normX)
                        },
                        onPeakSelected = { id ->
                            viewModel.selectPeak(id)
                        },
                        onPeakDeleted = { id ->
                            viewModel.deletePeak(id)
                        },
                        bitmap = spectrumBitmap,
                        selectedPeakId = digitizerState.selectedPeakId,
                        selectedCalibrationPin = digitizerState.selectedCalibrationPin,
                        onCalibrationPinSelected = { pinType ->
                            viewModel.selectCalibrationPin(pinType)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Fine-Tuning Floating Bars
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Peak Fine-Tuning Bar
                CarbonNmrPeakFineTuningBar(
                    selectedPeak = selectedPeak,
                    onNudge = { deltaPpm -> viewModel.nudgePeakPpm(deltaPpm) },
                    onCarbonTypeSelected = { carbonType ->
                        if (selectedPeak != null) {
                            viewModel.setPeakCarbonType(selectedPeak.id, carbonType)
                        }
                    },
                    onLookupInLibrary = {
                        if (selectedPeak != null) {
                            viewModel.searchInLibraryForPeak(selectedPeak.ppm)
                        }
                    },
                    onDelete = {
                        if (selectedPeak != null) {
                            viewModel.deletePeak(selectedPeak.id)
                        }
                    },
                    onClose = { viewModel.selectPeak(null) },
                    onDirectEditPpm = if (selectedPeak != null) {
                        { onDirectEditPeakPpm(selectedPeak) }
                    } else null
                )

                // Calibration Anchor Fine-Tuning Bar
                CarbonNmrCalibrationFineTuningBar(
                    selectedPin = digitizerState.selectedCalibrationPin,
                    calibration = calibration,
                    onNudge = { deltaPx ->
                        digitizerState.selectedCalibrationPin?.let { pin ->
                            viewModel.nudgeCalibrationPin(pin, deltaPx)
                        }
                    },
                    onDeleteSplitPin = { viewModel.toggleSplitAnchor() },
                    onEditPpm = digitizerState.selectedCalibrationPin?.let { pin ->
                        { onDirectEditPinPpm(pin) }
                    },
                    onClose = { viewModel.selectCalibrationPin(null) }
                )
            }
        }

        // Automated Analysis & Matches Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "13C Peak Identification",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )
                    Text(
                        text = "Tolerance: ±${digitizerState.tolerancePpm} ppm",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { viewModel.analyzeSpectrum() },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("analyze_peaks_button")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Analyze", fontWeight = FontWeight.Bold)
                }
            }
        }

        // List of Identified Peaks & Matching Functional Groups
        if (digitizerState.peaks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No peaks digitized yet. Tap the chart canvas or click 'Sample Chart' to add 13C peaks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextDark.copy(alpha = 0.7f),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(digitizerState.peakMatches) { match ->
                CarbonPeakMatchCard(
                    match = match,
                    tolerancePpm = digitizerState.tolerancePpm,
                    onSelect = { viewModel.selectPeak(match.peak.id) },
                    onLookup = { viewModel.searchInLibraryForPeak(match.peak.ppm) },
                    onDelete = { viewModel.deletePeak(match.peak.id) }
                )
            }
        }
    }
}

@Composable
private fun CarbonPeakMatchCard(
    match: Carbon13PeakMatch,
    tolerancePpm: Double,
    onSelect: () -> Unit,
    onLookup: () -> Unit,
    onDelete: () -> Unit
) {
    val peak = match.peak
    val isSelected = peak.isSelected

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("peak_match_card_${String.format("%.1f", peak.ppm).replace(".", "_")}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surface
        ),
        border = if (isSelected) BorderStroke(1.5.dp, PrimaryPurple) else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "δ ${String.format("%.1f", peak.ppm)} ppm",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = PrimaryPurple
                    )

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (peak.carbonType != CarbonType.UNASSIGNED) PrimaryPurple.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = peak.carbonType.code,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (peak.carbonType != CarbonType.UNASSIGNED) PrimaryPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onLookup, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Search, contentDescription = "Lookup", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (peak.carbonType != CarbonType.UNASSIGNED) {
                Text(
                    text = "DEPT Signature: ${peak.carbonType.deptHint}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            if (match.matchedShifts.isEmpty()) {
                Text(
                    text = "No reference shifts found within ±${tolerancePpm} ppm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Compatible Functional Environments (${match.matchedShifts.size}):",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryPurple
                )

                match.matchedShifts.take(3).forEach { ref ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ref.carbonEnvironment} (${ref.functionalGroup})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )
                            Text(
                                text = ref.notes,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "${ref.minPpm} - ${ref.maxPpm} ppm",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = PrimaryPurple
                        )
                    }
                }
                if (match.matchedShifts.size > 3) {
                    Text(
                        text = "+ ${match.matchedShifts.size - 3} more library matches",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryPurple,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onLookup)
                    )
                }
            }
        }
    }
}

// --- Library Tab Content ---

@Composable
private fun CarbonNmrLibraryTabContent(
    inputShift: String,
    selectedCategory: String,
    searchResults: List<CarbonNmrPeak>,
    onInputChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onPinToDigitizer: (ppm: Double, carbonType: CarbonType) -> Unit
) {
    val categories = listOf("All", "Aliphatic", "Heteroatom / Halogen", "Alkene & Alkyne", "Aromatic", "Carbonyl (C=O)", "Polymers")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        // Search Input Bar
        OutlinedTextField(
            value = inputShift,
            onValueChange = onInputChange,
            label = { Text("Chemical Shift (ppm)") },
            placeholder = { Text("e.g. 172.5") },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Search", tint = PrimaryPurple)
            },
            trailingIcon = {
                if (inputShift.isNotBlank()) {
                    IconButton(onClick = { onInputChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().testTag("13c_library_search_field"),
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                val isSelected = selectedCategory == cat
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelect(cat) },
                    label = { Text(cat, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrimaryPurple,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("category_chip_${cat.lowercase().replace(" ", "_")}")
                )
            }
        }

        // Search Results List
        if (searchResults.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching 13C-NMR shifts found within ±5.0 ppm.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextDark.copy(alpha = 0.7f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Text(
                        text = if (inputShift.isBlank()) "13C-NMR Chemical Shift Library (${searchResults.size})" else "Matching Results (${searchResults.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )
                }

                items(searchResults) { peak ->
                    CarbonNmrLibraryCard(
                        peak = peak,
                        onPinToDigitizer = {
                            val midPpm = (peak.minPpm + peak.maxPpm) / 2.0
                            val guessedType = when {
                                peak.carbonEnvironment.contains("CH3", ignoreCase = true) -> CarbonType.METHYL
                                peak.carbonEnvironment.contains("CH2", ignoreCase = true) -> CarbonType.METHYLENE
                                peak.carbonEnvironment.contains("CH", ignoreCase = true) -> CarbonType.METHINE
                                peak.carbonEnvironment.contains("R4-C", ignoreCase = true) -> CarbonType.QUATERNARY
                                peak.category.contains("Carbonyl", ignoreCase = true) -> CarbonType.CARBONYL
                                peak.category.contains("Aromatic", ignoreCase = true) -> CarbonType.AROMATIC_OLEFINIC
                                peak.category.contains("Alkene", ignoreCase = true) -> CarbonType.AROMATIC_OLEFINIC
                                else -> CarbonType.UNASSIGNED
                            }
                            onPinToDigitizer(midPpm, guessedType)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CarbonNmrLibraryCard(
    peak: CarbonNmrPeak,
    onPinToDigitizer: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("library_card_${peak.carbonEnvironment.replace(" ", "_")}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = peak.carbonEnvironment,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )
                    Text(
                        text = peak.functionalGroup,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${peak.minPpm} - ${peak.maxPpm} ppm",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = TextDark
                    )

                    FilledTonalButton(
                        onClick = onPinToDigitizer,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp).padding(top = 2.dp).testTag("pin_to_digitizer_button")
                    ) {
                        Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pin to Chart", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Category: ",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark
                )
                Text(
                    text = peak.category,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PrimaryPurple,
                    fontWeight = FontWeight.Medium
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Interpretation Notes: ",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark
                )
                Text(
                    text = peak.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextDark,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}
