package com.example.ui.calculators.raman

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.filled.Timeline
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
import com.example.data.ir.CalibrationAnchor
import com.example.data.ir.CalibrationPinType
import com.example.data.ir.FtIrPeak
import com.example.data.ir.IrCalibrationAxis
import com.example.ui.calculators.ir.digitizer.CalibrationFineTuningBar
import com.example.ui.calculators.ir.digitizer.IrSpectrumCanvas
import com.example.ui.calculators.ir.digitizer.PeakFineTuningBar
import com.example.ui.components.RamanTheoryContent
import com.example.ui.components.ShareAction
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamanAnalyzerScreen(
    viewModel: RamanAnalyzerViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val spectrumBitmap by viewModel.spectrumBitmap.collectAsStateWithLifecycle()
    val calibration by viewModel.calibration.collectAsStateWithLifecycle()
    val digitizerUiState by viewModel.digitizerUiState.collectAsStateWithLifecycle()

    val inputWavenumber by viewModel.inputWavenumber.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()

    var showTheorySheet by remember { mutableStateOf(false) }

    // Photo picker launcher for importing custom Raman spectra
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                try {
                    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val source = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                            decoder.isMutableRequired = true
                        }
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
            RamanTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Raman Peak Analyzer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (selectedTab == 0) "Interactive Digitizer & Peak Analyzer" else "Searchable Raman Shifts Library",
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
                        "Raman Shifts Lookup\nQuery: $inputWavenumber\nCategory: $selectedCategory\n\n" +
                                searchResults.joinToString("\n\n") {
                                    "${it.bond} (${it.functionalGroup})\nRange: ${it.minWavenumber}-${it.maxWavenumber} cm⁻¹\nIntensity: ${it.intensity}"
                                }
                    }
                    ShareAction(text = shareContent)
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "Raman Theory Guide")
                    }
                }
            )
        },
        containerColor = BackgroundLight
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Header (PrimaryTabRow Segmented Control)
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { viewModel.setTab(0) },
                    text = { Text("Raman Digitizer") },
                    icon = { Icon(Icons.Default.Timeline, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { viewModel.setTab(1) },
                    text = { Text("Raman Library") },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null) }
                )
            }

            if (selectedTab == 0) {
                // --- RAMAN DIGITIZER TAB ---
                RamanDigitizerTabContent(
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
                                current.copy(midAnchor = CalibrationAnchor(normalizedX = midX, wavenumber = 1800f))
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
                    onNudgeCalibrationPin = { pin, step -> viewModel.nudgeCalibrationPin(pin, step) },
                    onSearchInLibrary = { wn -> viewModel.searchInLibrary(wn) }
                )
            } else {
                // --- RAMAN LIBRARY TAB ---
                RamanLibraryTabContent(
                    searchQuery = inputWavenumber,
                    selectedCategory = selectedCategory,
                    categories = viewModel.categories,
                    searchResults = searchResults,
                    onSearchChange = { viewModel.updateInput(it) },
                    onCategorySelect = { viewModel.selectCategory(it) },
                    onPinToDigitizer = { wn -> viewModel.pinToDigitizer(wn) }
                )
            }
        }
    }
}

@Composable
fun RamanDigitizerTabContent(
    spectrumBitmap: Bitmap?,
    calibration: IrCalibrationAxis,
    digitizerUiState: RamanDigitizerUiState,
    onLoadSample: () -> Unit,
    onUploadImage: () -> Unit,
    onTogglePiecewise: () -> Unit,
    onClearImage: () -> Unit,
    onClearPins: () -> Unit,
    onToleranceChange: (Float) -> Unit,
    onCalibrationChanged: (IrCalibrationAxis) -> Unit,
    onMarkerAdded: (com.example.data.ir.NormalizedPoint) -> Unit,
    onMarkerMoved: (String, Float) -> Unit,
    onMarkerSelected: (String) -> Unit,
    onClearSelection: () -> Unit,
    onMarkerDeleted: (String) -> Unit,
    onNudgeMarker: (String, Float) -> Unit,
    onAnalyzeSpectrum: () -> Unit,
    onSelectCalibrationPin: (CalibrationPinType?) -> Unit,
    onNudgeCalibrationPin: (CalibrationPinType, Int) -> Unit,
    onSearchInLibrary: (Float) -> Unit
) {
    val markers = digitizerUiState.markers
    val matches = digitizerUiState.peakMatches
    val toleranceCm = digitizerUiState.toleranceCm
    val hasUnanalyzedChanges = digitizerUiState.hasUnanalyzedChanges

    var leftWavenumber by remember(calibration.startAnchor.wavenumber) {
        mutableFloatStateOf(calibration.startAnchor.wavenumber)
    }
    var rightWavenumber by remember(calibration.endAnchor.wavenumber) {
        mutableFloatStateOf(calibration.endAnchor.wavenumber)
    }
    var splitWavenumber by remember(calibration.midAnchor?.wavenumber) {
        mutableFloatStateOf(calibration.midAnchor?.wavenumber ?: 1800f)
    }

    var editingPinType by remember { mutableStateOf<CalibrationPinType?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Digitizer Controls Card
        item {
            Card(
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
                    // Top Control Row: Mode Selector (Left) & Actions (Right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = calibration.midAnchor != null,
                            onClick = onTogglePiecewise,
                            label = {
                                Text(
                                    if (calibration.midAnchor != null) "Split (3-Pt)" else "2-Point Linear",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Timeline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            shape = RoundedCornerShape(10.dp)
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = onLoadSample,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("raman_sample_button")
                            ) {
                                Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Sample",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Button(
                                onClick = onUploadImage,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("raman_upload_button")
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Import",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Secondary Tools Row (Clear Pins / Reset Image if available)
                    if (markers.isNotEmpty() || spectrumBitmap != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (markers.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onClearPins,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "Clear Pins (${markers.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            if (spectrumBitmap != null) {
                                OutlinedButton(
                                    onClick = onClearImage,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "Reset Image",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Calibration Anchors Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Left Calibration Chip (Defaults to 0 cm⁻¹)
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
                            modifier = Modifier.testTag("raman_left_anchor_chip")
                        )

                        // Split Calibration Chip (if active)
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
                                modifier = Modifier.testTag("raman_split_anchor_chip")
                            )
                        }

                        // Right Calibration Chip (Defaults to 3500 cm⁻¹)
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
                            modifier = Modifier.testTag("raman_right_anchor_chip")
                        )
                    }

                    // Tolerance adjustment row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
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

        // 2. Interactive Raman Spectrum Canvas Viewport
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
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "Interactive Raman Digitizer Canvas",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryPurple
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Tap 'Sample' above or import a Raman spectrum image to digitize peak Raman shifts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Button(onClick = onLoadSample) {
                                        Text("Load Standard Raman Model")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2.5 Fine-Tuning Nudge Controller for Calibration Pin or Selected Peak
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
                "Analyze Raman Spectrum ($count ${if (count == 1) "Peak" else "Peaks"})"
            } else {
                "Analyze Spectrum (Drop Pins Above)"
            }

            Button(
                onClick = onAnalyzeSpectrum,
                enabled = markers.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("analyze_raman_button"),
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

        // 4. Instructions Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "💡 Tap canvas to drop a peak pin • Drag top circular handles horizontally to adjust • Tap handle to select & fine-tune",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 5. Peaks & Assignments Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Identified Raman Bands (${matches.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryPurple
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
                            "No peak pins placed yet. Tap any Raman emission band on the canvas above!"
                        } else {
                            "Markers placed. Tap 'Analyze Raman Spectrum (${markers.size} Peaks)' to query matching bonds."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(matches) { match ->
                RamanPeakMatchCard(
                    match = match,
                    onDelete = { onMarkerDeleted(match.marker.id) },
                    onSelect = { onMarkerSelected(match.marker.id) },
                    onSearchInLibrary = { onSearchInLibrary(match.marker.wavenumber) }
                )
            }
        }
    }

    // Edit Calibration Dialog
    if (editingPinType != null) {
        val currentWn = when (editingPinType) {
            CalibrationPinType.START -> leftWavenumber
            CalibrationPinType.MID -> splitWavenumber
            CalibrationPinType.END -> rightWavenumber
            null -> 0f
        }
        EditRamanCalibrationDialog(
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

@Composable
fun RamanPeakMatchCard(
    match: RamanPeakMatch,
    onDelete: () -> Unit,
    onSelect: () -> Unit,
    onSearchInLibrary: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (match.marker.isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Wavenumber badge, count, and actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = if (match.marker.isSelected) Color(0xFFFFB300) else PrimaryPurple,
                        modifier = Modifier.size(10.dp)
                    ) {}
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${match.marker.wavenumber.roundToInt()} cm⁻¹",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.padding(2.dp)
                    ) {
                        Text(
                            text = if (match.matchedPeaks.isEmpty()) "Unassigned" else "${match.matchedPeaks.size} candidates",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            color = if (match.matchedPeaks.isEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSearchInLibrary,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search in Library",
                            modifier = Modifier.size(18.dp),
                            tint = PrimaryPurple
                        )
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
            }

            Spacer(Modifier.height(8.dp))

            if (match.matchedPeaks.isEmpty()) {
                Text(
                    text = "No standard Raman peak registered within tolerance window. May correspond to complex lattice modes, low-intensity combination bands, or baseline background.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                match.matchedPeaks.forEachIndexed { index, peak ->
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
                                text = peak.bond,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = when (peak.intensity.lowercase()) {
                                    "very strong", "strong" -> MaterialTheme.colorScheme.errorContainer
                                    "medium", "medium-strong" -> MaterialTheme.colorScheme.tertiaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Text(
                                    text = peak.intensity,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Text(
                            text = peak.functionalGroup,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = "Reference Interval: ${peak.minWavenumber} – ${peak.maxWavenumber} cm⁻¹",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = PrimaryPurple
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RamanLibraryTabContent(
    searchQuery: String,
    selectedCategory: String,
    categories: List<String>,
    searchResults: List<RamanPeak>,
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
                    .testTag("raman_search_input"),
                placeholder = { Text("Search by bond (e.g. C=C) or cm⁻¹ (e.g. 1580)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = PrimaryPurple) },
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

        // Header Count
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (searchQuery.isBlank()) "Common Raman Shifts (${searchResults.size})" else "Matching Results (${searchResults.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryPurple
                )
            }
        }

        if (searchResults.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching Raman shifts found. Try a different wavenumber or keyword.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(searchResults) { peak ->
                RamanLibraryCard(
                    peak = peak,
                    onPin = {
                        val centerWn = (peak.minWavenumber + peak.maxWavenumber) / 2f
                        onPinToDigitizer(centerWn)
                    }
                )
            }
        }
    }
}

@Composable
fun RamanLibraryCard(
    peak: RamanPeak,
    onPin: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                Text(
                    text = peak.bond,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryPurple
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = when (peak.intensity.lowercase()) {
                        "very strong", "strong" -> MaterialTheme.colorScheme.errorContainer
                        "medium", "medium-strong" -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = peak.intensity,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontWeight = FontWeight.Medium
                    )
                }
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${peak.minWavenumber} – ${peak.maxWavenumber} cm⁻¹",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryPurple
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

@Composable
private fun EditRamanCalibrationDialog(
    pinType: CalibrationPinType,
    currentWavenumber: Float,
    onConfirm: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var textValue by remember(currentWavenumber) {
        mutableStateOf(currentWavenumber.roundToInt().toString())
    }
    val parsedValue = textValue.toFloatOrNull()
    val isValid = parsedValue != null && parsedValue >= 0f

    val title = when (pinType) {
        CalibrationPinType.START -> "Edit Left Calibration Anchor"
        CalibrationPinType.MID -> "Edit Split Point Anchor"
        CalibrationPinType.END -> "Edit Right Calibration Anchor"
    }

    val presets = when (pinType) {
        CalibrationPinType.START -> listOf(0, 100, 200, 400)
        CalibrationPinType.MID -> listOf(1800, 2000, 2200, 2400)
        CalibrationPinType.END -> listOf(3000, 3200, 3500, 4000)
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
                    text = "Assign an exact wavenumber (cm⁻¹) to calibrate this reference tick mark against the Raman chart axis:",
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
                        .testTag("raman_calibration_wavenumber_input")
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
                modifier = Modifier.testTag("save_raman_calibration_button")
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
