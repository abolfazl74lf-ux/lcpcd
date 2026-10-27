package com.example.ui.calculators.nmr

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.shape.CircleShape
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
import com.example.ui.calculators.nmr.digitizer.NmrCalibrationFineTuningBar
import com.example.ui.calculators.nmr.digitizer.NmrPeakFineTuningBar
import com.example.ui.calculators.nmr.digitizer.NmrSpectrumCanvas
import com.example.ui.components.ProtonNmrTheoryContent
import com.example.ui.components.ShareAction
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NmrAnalyzerScreen(
    viewModel: NmrAnalyzerViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // State flows
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val spectrumBitmap by viewModel.spectrumBitmap.collectAsStateWithLifecycle()
    val calibration by viewModel.calibration.collectAsStateWithLifecycle()
    val digitizerState by viewModel.digitizerUiState.collectAsStateWithLifecycle()

    val inputShift by viewModel.inputShift.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()

    var showTheorySheet by remember { mutableStateOf(false) }

    // Dialog state for editing calibration anchor PPM
    var editingAnchorType by remember { mutableStateOf<NmrCalibrationPinType?>(null) }
    var anchorInputText by remember { mutableStateOf("") }

    // Photo picker launcher for importing custom NMR charts
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, it))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, it)
                }
                viewModel.importBitmap(bitmap.copy(Bitmap.Config.ARGB_8888, true))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Theory Bottom Sheet
    if (showTheorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showTheorySheet = false }
        ) {
            ProtonNmrTheoryContent()
        }
    }

    // Anchor PPM Edit Dialog
    if (editingAnchorType != null) {
        AlertDialog(
            onDismissRequest = { editingAnchorType = null },
            title = {
                val title = when (editingAnchorType) {
                    NmrCalibrationPinType.START -> "Edit Left Anchor PPM (Downfield)"
                    NmrCalibrationPinType.END -> "Edit Right Anchor PPM (Upfield)"
                    NmrCalibrationPinType.MID -> "Edit Split Anchor PPM"
                    null -> ""
                }
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            },
            text = {
                OutlinedTextField(
                    value = anchorInputText,
                    onValueChange = { anchorInputText = it },
                    label = { Text("Chemical Shift (ppm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = anchorInputText.toDoubleOrNull()
                        if (parsed != null && editingAnchorType != null) {
                            viewModel.setAnchorPpm(editingAnchorType!!, parsed)
                        }
                        editingAnchorType = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingAnchorType = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("1H-NMR Peak Analyzer", fontWeight = FontWeight.Bold)
                        Text(
                            "Interactive Digitizer & Chemical Shift Suite",
                            style = MaterialTheme.typography.labelSmall,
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
                    ShareAction(text = viewModel.generateReport())
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "NMR Theory")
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
            // Segmented Tab Row: NMR Digitizer vs Chemical Shift Library
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = PrimaryPurple,
                modifier = Modifier.fillMaxWidth().testTag("nmr_primary_tab_row")
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { viewModel.setSelectedTab(0) },
                    text = { Text("NMR Digitizer", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Timeline, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_nmr_digitizer")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { viewModel.setSelectedTab(1) },
                    text = { Text("Chemical Shift Library", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_nmr_library")
                )
            }

            // Tab View Body
            when (selectedTab) {
                0 -> NmrDigitizerContent(
                    viewModel = viewModel,
                    calibration = calibration,
                    digitizerState = digitizerState,
                    spectrumBitmap = spectrumBitmap,
                    onOpenPhotoPicker = {
                        photoPickerLauncher.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    },
                    onEditAnchor = { pinType ->
                        editingAnchorType = pinType
                        val currentPpm = when (pinType) {
                            NmrCalibrationPinType.START -> calibration.startAnchor.ppm
                            NmrCalibrationPinType.END -> calibration.endAnchor.ppm
                            NmrCalibrationPinType.MID -> calibration.midAnchor?.ppm ?: 6.0
                        }
                        anchorInputText = String.format("%.2f", currentPpm)
                    }
                )

                1 -> NmrLibraryContent(
                    inputShift = inputShift,
                    selectedCategory = selectedCategory,
                    searchResults = searchResults,
                    onQueryChanged = { viewModel.updateInput(it) },
                    onCategorySelected = { viewModel.setCategory(it) },
                    onPinToDigitizer = { ppm ->
                        viewModel.pinToDigitizer(ppm)
                    }
                )
            }
        }
    }
}

// ==========================================
// 1. NMR DIGITIZER TAB CONTENT
// ==========================================

@Composable
private fun NmrDigitizerContent(
    viewModel: NmrAnalyzerViewModel,
    calibration: NmrCalibrationAxis,
    digitizerState: NmrDigitizerUiState,
    spectrumBitmap: Bitmap?,
    onOpenPhotoPicker: () -> Unit,
    onEditAnchor: (NmrCalibrationPinType) -> Unit
) {
    val selectedPeak = digitizerState.peaks.firstOrNull { it.id == digitizerState.selectedPeakId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("nmr_digitizer_scroll_column"),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- 1. Spectrum Controls Card ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Action Buttons Row: Import Chart, Sample Chart, Split Anchor Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenPhotoPicker,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("nmr_import_chart_button")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Chart", style = MaterialTheme.typography.labelMedium)
                        }

                        FilledTonalButton(
                            onClick = { viewModel.loadSampleSpectrum() },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("nmr_sample_chart_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sample Chart", style = MaterialTheme.typography.labelMedium)
                        }

                        val isSplitActive = calibration.midAnchor != null
                        FilterChip(
                            selected = isSplitActive,
                            onClick = { viewModel.toggleSplitAnchor() },
                            label = {
                                Text(if (isSplitActive) "Split Active (3-Pt)" else "Linear (2-Pt)")
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            modifier = Modifier.testTag("nmr_toggle_split_anchor")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Anchor Readouts & Customization
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Anchor
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFF9800).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clickable { onEditAnchor(NmrCalibrationPinType.START) }
                                .testTag("nmr_anchor_left")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "Left: ${String.format("%.1f", calibration.startAnchor.ppm)} ppm",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE65100)
                                )
                                Spacer(Modifier.width(3.dp))
                                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(11.dp), tint = Color(0xFFE65100))
                            }
                        }

                        // Split Anchor (if enabled)
                        if (calibration.midAnchor != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF9C27B0).copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color(0xFF9C27B0).copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clickable { onEditAnchor(NmrCalibrationPinType.MID) }
                                    .testTag("nmr_anchor_mid")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        "Split: ${String.format("%.1f", calibration.midAnchor.ppm)} ppm",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF6A1B9A)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(11.dp), tint = Color(0xFF6A1B9A))
                                }
                            }
                        }

                        // Right Anchor (TMS)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFF9800).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clickable { onEditAnchor(NmrCalibrationPinType.END) }
                                .testTag("nmr_anchor_right")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "Right: ${String.format("%.1f", calibration.endAnchor.ppm)} ppm",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE65100)
                                )
                                Spacer(Modifier.width(3.dp))
                                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(11.dp), tint = Color(0xFFE65100))
                            }
                        }
                    }

                    // Tolerance Window Slider
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Library Search Window",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "±${String.format("%.2f", digitizerState.tolerancePpm)} ppm",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryPurple
                            )
                        }
                        Slider(
                            value = digitizerState.tolerancePpm.toFloat(),
                            onValueChange = { viewModel.setTolerancePpm(it.toDouble()) },
                            valueRange = 0.05f..0.50f,
                            steps = 9,
                            modifier = Modifier.fillMaxWidth().height(24.dp).testTag("nmr_tolerance_slider")
                        )
                    }
                }
            }
        }

        // --- 2. Interactive Spectrum Canvas (Unobscured) ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    // Interactive Canvas
                    NmrSpectrumCanvas(
                        calibration = calibration,
                        peaks = digitizerState.peaks,
                        onCalibrationChanged = { viewModel.updateCalibration(it) },
                        onPeakAdded = { pt -> viewModel.addPeak(pt.x) },
                        onPeakMoved = { id, normX -> viewModel.movePeak(id, normX) },
                        onPeakSelected = { id -> viewModel.selectPeak(id) },
                        onPeakDeleted = { id -> viewModel.deletePeak(id) },
                        bitmap = spectrumBitmap,
                        selectedPeakId = digitizerState.selectedPeakId,
                        selectedCalibrationPin = digitizerState.selectedCalibrationPin,
                        onCalibrationPinSelected = { pinType -> viewModel.selectCalibrationPin(pinType) },
                        onEditCalibrationPin = { pinType -> onEditAnchor(pinType) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // --- 2B. Docked Peak Editor Control Panel (Positioned Below Chart, Above Action Bar) ---
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Docked Peak Fine-Tuning Bar
                NmrPeakFineTuningBar(
                    selectedPeak = selectedPeak,
                    onNudge = { delta -> viewModel.nudgePeakPpm(delta) },
                    onMultiplicitySelected = { mult ->
                        if (selectedPeak != null) {
                            viewModel.setPeakMultiplicity(selectedPeak.id, mult)
                        }
                    },
                    onSearchInLibrary = {
                        if (selectedPeak != null) {
                            viewModel.searchInLibraryForPeak(selectedPeak.ppm)
                        }
                    },
                    onDelete = {
                        if (selectedPeak != null) {
                            viewModel.deletePeak(selectedPeak.id)
                        }
                    },
                    onClose = { viewModel.clearPeakSelection() },
                    modifier = Modifier.fillMaxWidth()
                )

                // Docked Calibration Fine-Tuning Bar for Selected Calibration Pin
                NmrCalibrationFineTuningBar(
                    selectedPin = digitizerState.selectedCalibrationPin,
                    calibration = calibration,
                    onNudge = { delta ->
                        digitizerState.selectedCalibrationPin?.let {
                            viewModel.nudgeCalibrationPin(it, delta)
                        }
                    },
                    onDeleteSplitPin = { viewModel.toggleSplitAnchor() },
                    onEditPpm = {
                        digitizerState.selectedCalibrationPin?.let { onEditAnchor(it) }
                    },
                    onClose = { viewModel.clearCalibrationPinSelection() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // --- 3. Quick Action Buttons: Analyze Spectrum & Clear All ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { viewModel.analyzeSpectrum() },
                    enabled = digitizerState.peaks.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                    modifier = Modifier.weight(1f).testTag("nmr_analyze_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Analyze Spectrum (${digitizerState.peaks.size} Peaks)",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (digitizerState.peaks.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = { viewModel.clearAllPeaks() },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("nmr_clear_all_peaks_button")
                    ) {
                        Text("Clear All")
                    }
                }
            }
        }

        // --- 4. Spectrum Analysis Results Section ---
        if (digitizerState.peakMatches.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Identified 1H-NMR Shifts (${digitizerState.peakMatches.size} Peaks)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )
                }
            }

            items(digitizerState.peakMatches) { match ->
                val peak = match.peak
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("nmr_match_card_${match.peak.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Peak Header: Shift, Multiplicity & Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "δ ${String.format("%.2f", peak.ppm)} ppm",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = PrimaryPurple
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = PrimaryPurple.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "${peak.multiplicity.code} (${peak.multiplicity.label})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryPurple,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.searchInLibraryForPeak(peak.ppm) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = "Search in Library",
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deletePeak(peak.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete Peak",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Matching Candidates from Database
                        if (match.matchedShifts.isEmpty()) {
                            Text(
                                text = "No reference matches found within ±${String.format("%.2f", digitizerState.tolerancePpm)} ppm. Try widening the search window.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                match.matchedShifts.forEach { ref ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = ref.protonEnvironment,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PrimaryPurple
                                                )
                                                Text(
                                                    text = "${ref.minPpm} - ${ref.maxPpm} ppm",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextDark
                                                )
                                            }
                                            Text(
                                                text = "Group: ${ref.functionalGroup}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = TextDark
                                            )
                                            Text(
                                                text = "Notes: ${ref.notes}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextDark.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 2. CHEMICAL SHIFT LIBRARY TAB CONTENT
// ==========================================

@Composable
private fun NmrLibraryContent(
    inputShift: String,
    selectedCategory: String,
    searchResults: List<NmrReferenceShift>,
    onQueryChanged: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onPinToDigitizer: (Double) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        // Search Input Field
        OutlinedTextField(
            value = inputShift,
            onValueChange = onQueryChanged,
            label = { Text("Search Shift (ppm) or Functional Group") },
            placeholder = { Text("e.g. 7.26, Alkyl, Amide") },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Search", tint = PrimaryPurple)
            },
            trailingIcon = {
                if (inputShift.isNotEmpty()) {
                    IconButton(onClick = { onQueryChanged("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("nmr_library_search_input"),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        // Category Filter Chips
        val categories = listOf(
            "All",
            "Alkyl",
            "Allylic & Carbonyl",
            "Aromatic & Vinylic",
            "Heteroatoms & Halides",
            "Exchangeable (OH/NH)",
            "Polymers"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onCategorySelected(cat) },
                    label = { Text(cat, fontSize = 12.sp) },
                    modifier = Modifier.testTag("nmr_category_chip_${cat.replace(" ", "_")}")
                )
            }
        }

        // Search Results List
        if (searchResults.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 32.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = "No matching 1H-NMR shifts found within ±0.20 ppm.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextDark.copy(alpha = 0.7f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("nmr_library_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Text(
                        text = if (inputShift.isBlank() && selectedCategory == "All") "Common 1H-NMR Shifts (${searchResults.size})" else "Matching Results (${searchResults.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                items(searchResults) { peak ->
                    NmrReferenceCard(
                        peak = peak,
                        onPin = {
                            val midPpm = (peak.minPpm + peak.maxPpm) / 2.0
                            onPinToDigitizer(midPpm)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Clean card display for 1H-NMR Chemical Shift Library entries
 * matching Screenshot_20260920_124617_Lab Calculator.jpg.
 */
@Composable
fun NmrReferenceCard(
    peak: NmrReferenceShift,
    onPin: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("nmr_ref_card_${peak.protonEnvironment}"),
        shape = RoundedCornerShape(12.dp),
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
                Text(
                    text = peak.protonEnvironment,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryPurple
                )
                Text(
                    text = "${peak.minPpm} - ${peak.maxPpm} ppm",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Group: ",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark
                )
                Text(
                    text = peak.functionalGroup,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextDark
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Notes: ",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark
                )
                Text(
                    text = peak.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextDark,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onPin,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("pin_to_canvas_${peak.protonEnvironment}")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryPurple)
                    Spacer(Modifier.width(4.dp))
                    Text("Pin to Digitizer", style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
                }
            }
        }
    }
}
