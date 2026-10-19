package com.example.ui.calculators.ir

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ir.CalibrationAnchor
import com.example.data.ir.CalibrationPinType
import com.example.data.ir.FtIrPeak
import com.example.data.ir.IrFunctionalGroup
import com.example.data.ir.IrPeakMatch
import com.example.ui.calculators.ir.digitizer.CalibrationFineTuningBar
import com.example.ui.calculators.ir.digitizer.IrSpectrumCanvas
import com.example.ui.calculators.ir.digitizer.PeakFineTuningBar
import com.example.ui.components.ShareAction
import com.example.ui.components.IrTheoryContent
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IrLookupScreen(
    viewModel: IrLookupViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("ir_lookup")

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val spectrumBitmap by viewModel.spectrumBitmap.collectAsStateWithLifecycle()
    val calibration by viewModel.calibration.collectAsStateWithLifecycle()
    val digitizerUiState by viewModel.digitizerUiState.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val libraryGroups by viewModel.libraryGroups.collectAsStateWithLifecycle()

    var showTheorySheet by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                try {
                    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                    } else {
                        @Suppress("DEPRECATION")
                        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    }
                    val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
                    viewModel.setBitmap(mutableBitmap)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    )

    if (showTheorySheet) {
        ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            IrTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "FT-IR Spectrum Suite",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (selectedTab == 0) "Interactive Digitizer & Peak Analyzer" else "Frequency & Group Database",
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
                    val shareContent = if (selectedTab == 0) {
                        viewModel.generateReportText()
                    } else {
                        "FT-IR Frequency Lookup\nQuery: $searchQuery\nCategory: $selectedCategory\n\n" +
                                libraryGroups.joinToString("\n\n") {
                                    "${it.name} (${it.assignment})\nRange: ${it.minWavenumber.toInt()}-${it.maxWavenumber.toInt()} cm⁻¹\nIntensity: ${it.intensity}"
                                }
                    }
                    ShareAction(text = shareContent)
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "IR Theory Guide")
                    }
                    IconButton(onClick = { dashboardViewModel.toggleFavorite("ir_lookup") }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Header
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { viewModel.setTab(0) },
                    text = { Text("Spectrum Digitizer") },
                    icon = { Icon(Icons.Default.Timeline, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { viewModel.setTab(1) },
                    text = { Text("Frequency Library") },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null) }
                )
            }

            if (selectedTab == 0) {
                // --- SPECTRUM DIGITIZER TAB ---
                IrDigitizerTabContent(
                    spectrumBitmap = spectrumBitmap,
                    calibration = calibration,
                    digitizerUiState = digitizerUiState,
                    onLoadSample = { viewModel.loadSampleSpectrum() },
                    onUploadImage = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onTogglePiecewise = {
                        val current = calibration
                        if (current.midAnchor == null) {
                            val midX = (current.startAnchor.normalizedX + current.endAnchor.normalizedX) / 2f
                            viewModel.updateCalibration(
                                current.copy(midAnchor = CalibrationAnchor(normalizedX = midX, wavenumber = 2000f))
                            )
                        } else {
                            viewModel.updateCalibration(current.copy(midAnchor = null))
                        }
                    },
                    onClearImage = { viewModel.clearImage() },
                    onClearPins = { viewModel.clearAllMarkers() },
                    onToleranceChange = { viewModel.setTolerance(it) },
                    onCalibrationChanged = { viewModel.updateCalibration(it) },
                    onMarkerAdded = { viewModel.addMarker(it) },
                    onMarkerMoved = { id, x -> viewModel.onMarkerDrag(id, x) },
                    onMarkerSelected = { viewModel.selectMarker(it) },
                    onClearSelection = { viewModel.selectMarker(null) },
                    onMarkerDeleted = { viewModel.deleteMarker(it) },
                    onNudgeMarker = { id, delta -> viewModel.nudgeMarkerWavenumber(id, delta) },
                    onAnalyzeSpectrum = { viewModel.analyzeIdentifiedPeaks() },
                    onSelectCalibrationPin = { viewModel.selectCalibrationPin(it) },
                    onNudgeCalibrationPin = { pin, step -> viewModel.nudgeCalibrationPin(pin, step) }
                )
            } else {
                // --- FREQUENCY LIBRARY TAB ---
                IrLibraryTabContent(
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    categories = viewModel.categories,
                    groups = libraryGroups,
                    onSearchChange = { viewModel.searchQuery.value = it },
                    onCategorySelect = { viewModel.selectedCategory.value = it },
                    onPinToDigitizer = { wavenumber ->
                        viewModel.addMarkerAtWavenumber(wavenumber)
                    }
                )
            }
        }
    }
}

@Composable
fun IrDigitizerTabContent(
    spectrumBitmap: Bitmap?,
    calibration: com.example.data.ir.IrCalibrationAxis,
    digitizerUiState: IrDigitizerUiState,
    onLoadSample: () -> Unit,
    onUploadImage: () -> Unit,
    onTogglePiecewise: () -> Unit,
    onClearImage: () -> Unit,
    onClearPins: () -> Unit,
    onToleranceChange: (Float) -> Unit,
    onCalibrationChanged: (com.example.data.ir.IrCalibrationAxis) -> Unit,
    onMarkerAdded: (com.example.data.ir.NormalizedPoint) -> Unit,
    onMarkerMoved: (String, Float) -> Unit,
    onMarkerSelected: (String) -> Unit,
    onClearSelection: () -> Unit = { onMarkerSelected("") },
    onMarkerDeleted: (String) -> Unit,
    onNudgeMarker: (String, Float) -> Unit = { _, _ -> },
    onAnalyzeSpectrum: () -> Unit = {},
    onSelectCalibrationPin: (CalibrationPinType?) -> Unit = {},
    onNudgeCalibrationPin: (CalibrationPinType, Int) -> Unit = { _, _ -> }
) {
    val markers = digitizerUiState.markers
    val matches = digitizerUiState.peakMatches
    val toleranceCm = digitizerUiState.toleranceCm
    val hasUnanalyzedChanges = digitizerUiState.hasUnanalyzedChanges

    var leftWavenumber by remember(calibration.startAnchor.wavenumber) {
        mutableFloatStateOf(calibration.startAnchor.wavenumber)
    }
    var splitWavenumber by remember(calibration.midAnchor?.wavenumber) {
        mutableFloatStateOf(calibration.midAnchor?.wavenumber ?: 2000f)
    }
    var rightWavenumber by remember(calibration.endAnchor.wavenumber) {
        mutableFloatStateOf(calibration.endAnchor.wavenumber)
    }
    var editingPinType by remember { mutableStateOf<CalibrationPinType?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Toolbar: Image actions & calibration mode
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onUploadImage,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Chart", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = onLoadSample,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sample Chart", style = MaterialTheme.typography.labelMedium)
                        }

                        FilterChip(
                            selected = calibration.midAnchor != null,
                            onClick = onTogglePiecewise,
                            label = {
                                Text(
                                    if (calibration.midAnchor != null) "Piecewise (Split)" else "Linear (2-Pt)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )

                        if (markers.isNotEmpty()) {
                            IconButton(
                                onClick = onClearPins,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Clear All Pins",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        if (spectrumBitmap != null) {
                            IconButton(
                                onClick = onClearImage,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Clear Image",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Editable Calibration Anchors Quick Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Anchors:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Left Calibration Chip
                        InputChip(
                            selected = digitizerUiState.selectedCalibrationPin == CalibrationPinType.START,
                            onClick = {
                                onClearSelection()
                                onSelectCalibrationPin(CalibrationPinType.START)
                                editingPinType = CalibrationPinType.START
                            },
                            label = { Text("Left: ${leftWavenumber.roundToInt()} cm⁻¹") },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Edit Left Anchor",
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            modifier = Modifier.testTag("left_anchor_chip")
                        )

                        // Split Calibration Chip (if piecewise active)
                        if (calibration.midAnchor != null) {
                            InputChip(
                                selected = digitizerUiState.selectedCalibrationPin == CalibrationPinType.MID,
                                onClick = {
                                    onClearSelection()
                                    onSelectCalibrationPin(CalibrationPinType.MID)
                                    editingPinType = CalibrationPinType.MID
                                },
                                label = { Text("Split: ${splitWavenumber.roundToInt()} cm⁻¹") },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Edit Split Anchor",
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                modifier = Modifier.testTag("split_anchor_chip")
                            )
                        }

                        // Right Calibration Chip
                        InputChip(
                            selected = digitizerUiState.selectedCalibrationPin == CalibrationPinType.END,
                            onClick = {
                                onClearSelection()
                                onSelectCalibrationPin(CalibrationPinType.END)
                                editingPinType = CalibrationPinType.END
                            },
                            label = { Text("Right: ${rightWavenumber.roundToInt()} cm⁻¹") },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Edit Right Anchor",
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            modifier = Modifier.testTag("right_anchor_chip")
                        )
                    }

                    // Tolerance adjustment row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Search Window: ±${toleranceCm.roundToInt()} cm⁻¹",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = toleranceCm,
                            onValueChange = onToleranceChange,
                            valueRange = 5f..80f,
                            steps = 14,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }

        // 2. Interactive Spectrum Canvas Viewport
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(310.dp)
                    ) {
                        IrSpectrumCanvas(
                            calibration = calibration,
                            markers = markers,
                            onCalibrationChanged = onCalibrationChanged,
                            onMarkerAdded = onMarkerAdded,
                            onMarkerMoved = onMarkerMoved,
                            onMarkerSelected = { markerId ->
                                onSelectCalibrationPin(null)
                                onMarkerSelected(markerId)
                            },
                            onMarkerDeleted = onMarkerDeleted,
                            modifier = Modifier.fillMaxSize(),
                            bitmap = spectrumBitmap,
                            selectedPeakId = digitizerUiState.selectedPeakId ?: digitizerUiState.selectedMarkerId,
                            selectedCalibrationPin = digitizerUiState.selectedCalibrationPin,
                            onCalibrationPinSelected = { pin ->
                                onClearSelection()
                                onSelectCalibrationPin(pin)
                            },
                            onEditCalibrationPin = { pin ->
                                onClearSelection()
                                onSelectCalibrationPin(pin)
                                editingPinType = pin
                            }
                        )

                        // Overlay guide banner if no image is loaded
                        if (spectrumBitmap == null) {
                            Card(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "Interactive Spectrum Canvas",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Tap 'Sample Chart' above or import an FTIR image to digitize peak wavenumbers.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Button(onClick = onLoadSample) {
                                        Text("Load Acetophenone Model")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2.5 Fine-Tuning Nudge Controller (Micro-Adjuster Bar) for Calibration Pin or Selected Peak
        item {
            if (digitizerUiState.selectedCalibrationPin != null) {
                CalibrationFineTuningBar(
                    selectedPin = digitizerUiState.selectedCalibrationPin,
                    calibration = calibration,
                    onNudge = { delta ->
                        digitizerUiState.selectedCalibrationPin?.let { pin ->
                            onNudgeCalibrationPin(pin, delta)
                        }
                    },
                    onDeleteSplitPin = {
                        onTogglePiecewise()
                        onSelectCalibrationPin(null)
                    },
                    onEditWavenumber = {
                        editingPinType = digitizerUiState.selectedCalibrationPin
                    },
                    onClose = { onSelectCalibrationPin(null) }
                )
            } else {
                val activeSelectedId = digitizerUiState.selectedPeakId ?: digitizerUiState.selectedMarkerId
                val selectedMarker = markers.firstOrNull { it.id == activeSelectedId }
                val selectedPeak = selectedMarker?.let {
                    FtIrPeak(id = it.id, wavenumber = it.wavenumber, transmission = it.transmission)
                }
                PeakFineTuningBar(
                    selectedPeak = selectedPeak,
                    onNudge = { delta ->
                        selectedPeak?.let { onNudgeMarker(it.id, delta.toFloat()) }
                    },
                    onDelete = {
                        selectedPeak?.let { onMarkerDeleted(it.id) }
                    },
                    onClose = onClearSelection
                )
            }
        }

        // 3. Prominent Action Button: Analyze Spectrum
        item {
            val count = markers.size
            val buttonText = if (count > 0) {
                "Analyze Spectrum ($count ${if (count == 1) "Peak" else "Peaks"})"
            } else {
                "Analyze Spectrum (Drop Pins Above)"
            }

            Button(
                onClick = onAnalyzeSpectrum,
                enabled = markers.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("analyze_spectrum_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasUnanalyzedChanges) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (hasUnanalyzedChanges) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = if (hasUnanalyzedChanges) 4.dp else 1.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                if (hasUnanalyzedChanges) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(8.dp)
                    ) {}
                }
            }
        }

        // Instruction Pill
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "💡 Tap canvas to drop a peak pin • Drag top circular handles horizontally to adjust • Tap handle to select & fine-tune",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Peaks & Assignments Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Identified Functional Groups (${matches.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (matches.isNotEmpty()) {
                    Text(
                        text = "Sorted by Wavenumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (matches.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (markers.isEmpty()) {
                            "No peak pins placed yet. Tap any absorption band on the canvas above!"
                        } else {
                            "Markers placed. Tap 'Analyze Spectrum (${markers.size} Peaks)' to identify functional groups."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(matches) { match ->
                IrPeakMatchCard(
                    match = match,
                    onDelete = { onMarkerDeleted(match.marker.id) },
                    onSelect = { onMarkerSelected(match.marker.id) }
                )
            }
        }
    }

    if (editingPinType != null) {
        val currentWn = when (editingPinType) {
            CalibrationPinType.START -> leftWavenumber
            CalibrationPinType.MID -> splitWavenumber
            CalibrationPinType.END -> rightWavenumber
            null -> 0f
        }
        EditCalibrationDialog(
            pinType = editingPinType!!,
            currentWavenumber = currentWn,
            onConfirm = { newWn ->
                when (editingPinType) {
                    CalibrationPinType.START -> {
                        leftWavenumber = newWn
                        onCalibrationChanged(calibration.copy(startAnchor = calibration.startAnchor.copy(wavenumber = newWn)))
                    }
                    CalibrationPinType.MID -> {
                        splitWavenumber = newWn
                        val currentMid = calibration.midAnchor ?: CalibrationAnchor(
                            normalizedX = (calibration.startAnchor.normalizedX + calibration.endAnchor.normalizedX) / 2f,
                            wavenumber = newWn
                        )
                        onCalibrationChanged(calibration.copy(midAnchor = currentMid.copy(wavenumber = newWn)))
                    }
                    CalibrationPinType.END -> {
                        rightWavenumber = newWn
                        onCalibrationChanged(calibration.copy(endAnchor = calibration.endAnchor.copy(wavenumber = newWn)))
                    }
                    null -> {}
                }
                editingPinType = null
            },
            onDismiss = { editingPinType = null }
        )
    }
}

// Backwards-compatible overload for IrDigitizerTabContent
@Composable
fun IrDigitizerTabContent(
    spectrumBitmap: Bitmap?,
    calibration: com.example.data.ir.IrCalibrationAxis,
    markers: List<com.example.data.ir.IrMarker>,
    toleranceCm: Float,
    matches: List<IrPeakMatch>,
    onLoadSample: () -> Unit,
    onUploadImage: () -> Unit,
    onTogglePiecewise: () -> Unit,
    onClearImage: () -> Unit,
    onClearPins: () -> Unit,
    onToleranceChange: (Float) -> Unit,
    onCalibrationChanged: (com.example.data.ir.IrCalibrationAxis) -> Unit,
    onMarkerAdded: (com.example.data.ir.NormalizedPoint) -> Unit,
    onMarkerMoved: (String, Float) -> Unit,
    onMarkerSelected: (String) -> Unit,
    onMarkerDeleted: (String) -> Unit
) {
    IrDigitizerTabContent(
        spectrumBitmap = spectrumBitmap,
        calibration = calibration,
        digitizerUiState = IrDigitizerUiState(
            markers = markers,
            peakMatches = matches,
            toleranceCm = toleranceCm
        ),
        onLoadSample = onLoadSample,
        onUploadImage = onUploadImage,
        onTogglePiecewise = onTogglePiecewise,
        onClearImage = onClearImage,
        onClearPins = onClearPins,
        onToleranceChange = onToleranceChange,
        onCalibrationChanged = onCalibrationChanged,
        onMarkerAdded = onMarkerAdded,
        onMarkerMoved = onMarkerMoved,
        onMarkerSelected = onMarkerSelected,
        onMarkerDeleted = onMarkerDeleted,
        onNudgeMarker = { _, _ -> },
        onAnalyzeSpectrum = {}
    )
}

@Composable
private fun IrPeakMatchCard(
    match: IrPeakMatch,
    onDelete: () -> Unit,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .border(
                width = if (match.marker.isSelected) 2.dp else 0.dp,
                color = if (match.marker.isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (match.marker.isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Marker Header: Wavenumber & Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = if (match.marker.isSelected) Color(0xFFFF4081) else Color(0xFF00E5FF),
                        modifier = Modifier.size(10.dp)
                    ) {}
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${match.marker.wavenumber.roundToInt()} cm⁻¹",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.padding(2.dp)
                    ) {
                        Text(
                            text = if (match.matchedGroups.isEmpty()) "Unassigned" else "${match.matchedGroups.size} candidates",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            color = if (match.matchedGroups.isEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete marker",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Matched Functional Groups List
            if (match.matchedGroups.isEmpty()) {
                Text(
                    text = "No characteristic functional groups registered in current tolerance. Likely in skeletal fingerprint or complex combination band range.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                match.matchedGroups.forEachIndexed { index, group ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = when (group.intensity.lowercase()) {
                                    "strong", "very strong" -> MaterialTheme.colorScheme.errorContainer
                                    "medium" -> MaterialTheme.colorScheme.tertiaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Text(
                                    text = group.intensity,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Text(
                            text = group.assignment,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = "Reference Interval: ${group.minWavenumber.toInt()} – ${group.maxWavenumber.toInt()} cm⁻¹",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditCalibrationDialog(
    pinType: CalibrationPinType,
    currentWavenumber: Float,
    onConfirm: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var textValue by remember(currentWavenumber) {
        mutableStateOf(currentWavenumber.roundToInt().toString())
    }
    val parsedValue = textValue.toFloatOrNull()
    val isValid = parsedValue != null && parsedValue > 0f

    val title = when (pinType) {
        CalibrationPinType.START -> "Edit Left Calibration Anchor"
        CalibrationPinType.MID -> "Edit Split Point Anchor"
        CalibrationPinType.END -> "Edit Right Calibration Anchor"
    }

    val presets = when (pinType) {
        CalibrationPinType.START -> listOf(4000, 3800, 3600, 3400)
        CalibrationPinType.MID -> listOf(2200, 2000, 1800, 1600)
        CalibrationPinType.END -> listOf(650, 600, 500, 400)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Assign an exact wavenumber (cm⁻¹) to calibrate this reference tick mark against the chart axis:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it.filter { char -> char.isDigit() || char == '.' } },
                    label = { Text("Reference Wavenumber (cm⁻¹)") },
                    singleLine = true,
                    isError = !isValid && textValue.isNotEmpty(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calibration_wavenumber_input")
                )

                // Quick Presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        AssistChip(
                            onClick = { textValue = preset.toString() },
                            label = { Text("$preset") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    parsedValue?.let { onConfirm(it) }
                },
                enabled = isValid,
                modifier = Modifier.testTag("save_calibration_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun IrLibraryTabContent(
    searchQuery: String,
    selectedCategory: String,
    categories: List<String>,
    groups: List<IrFunctionalGroup>,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onPinToDigitizer: (Float) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ir_search_input"),
                placeholder = { Text("Search by group (e.g., Ketone, O-H) or cm⁻¹ (e.g., 1715)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Category filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { onCategorySelect(category) },
                        label = { Text(category, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        // Group Results Count
        item {
            Text(
                text = "Library Entries (${groups.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (groups.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No functional groups matched '$searchQuery'",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(groups) { group ->
                IrFunctionalGroupLibraryCard(
                    group = group,
                    onPin = {
                        val centerWn = (group.minWavenumber + group.maxWavenumber) / 2f
                        onPinToDigitizer(centerWn)
                    }
                )
            }
        }
    }
}

@Composable
private fun IrFunctionalGroupLibraryCard(
    group: IrFunctionalGroup,
    onPin: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = when (group.intensity.lowercase()) {
                        "strong", "very strong" -> MaterialTheme.colorScheme.errorContainer
                        "medium" -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = group.intensity,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = group.assignment,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${group.minWavenumber.toInt()} – ${group.maxWavenumber.toInt()} cm⁻¹",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                TextButton(
                    onClick = onPin,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Pin to Canvas", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
