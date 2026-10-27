package com.example.ui.calculators.phstrip

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.PhAnalyzerTheoryContent
import com.example.ui.components.ShareAction
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhStripScreen(
    viewModel: PhAnalyzerViewModel,
    onBack: () -> Unit,
    dashboardViewModel: DashboardViewModel = LocalDashboardViewModel.current
) {
    val context = LocalContext.current
    val profiles = viewModel.profiles
    val activeProfileId by viewModel.activeProfileId.collectAsStateWithLifecycle()
    val activeProfile = profiles.find { it.id == activeProfileId }

    val sampleColors by viewModel.sampleColors.collectAsStateWithLifecycle()
    val predictionResult by viewModel.predictionResult.collectAsStateWithLifecycle()
    val sampleBitmap by viewModel.sampleBitmap.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    // Screen 1 State: Profile Search & New Profile Dialog
    var searchQuery by remember { mutableStateOf("") }
    var showNewProfileDialog by remember { mutableStateOf(false) }
    var newProfileNameInput by remember { mutableStateOf("") }

    // Screen 2 State: Analyzer Tabs & Interactive Calibration Editor
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var demoMenuExpanded by remember { mutableStateOf(false) }
    var showInteractiveCalibration by remember { mutableStateOf(false) }
    var editingPhValue by remember { mutableStateOf<Float?>(null) }
    var showTheorySheet by remember { mutableStateOf(false) }

    var analysisMessage by remember { mutableStateOf<String?>(null) }
    val roiCenters = remember { mutableStateListOf<Offset>() }
    var selectedRoiSize by remember { mutableIntStateOf(100) }

    LaunchedEffect(sampleBitmap) {
        roiCenters.clear()
        analysisMessage = null
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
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
                viewModel.setSampleBitmap(bitmap)
            } catch (e: Exception) {
                // Handled via errorMessage
            }
        }
    }

    if (showTheorySheet) {
        ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            PhAnalyzerTheoryContent()
        }
    }

    // -------------------------------------------------------------------------
    // SCREEN 1: PROFILE SELECTION (LANDING PAGE)
    // -------------------------------------------------------------------------
    if (activeProfile == null) {
        val filteredProfiles = remember(profiles.toList(), searchQuery) {
            if (searchQuery.isBlank()) {
                profiles.toList()
            } else {
                profiles.filter { it.name.contains(searchQuery, ignoreCase = true) }
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "pH Strip Profiles",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("ph_profiles_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { showTheorySheet = true }) {
                            Icon(Icons.Outlined.Info, contentDescription = "Theory")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = {
                        newProfileNameInput = ""
                        showNewProfileDialog = true
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("+ New Empty Profile", fontWeight = FontWeight.Bold) },
                    containerColor = PrimaryPurple,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("new_empty_profile_fab")
                )
            },
            containerColor = BackgroundLight
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search pH strip profiles (e.g., Universal 0-14, 0-7)...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ph_profiles_search_bar")
                )

                if (filteredProfiles.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = PrimaryPurple.copy(alpha = 0.6f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "No matching pH strip profiles",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Button(
                                onClick = {
                                    newProfileNameInput = ""
                                    showNewProfileDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                            ) {
                                Text("+ New Empty Profile")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        items(filteredProfiles, key = { it.id }) { profile ->
                            PhStripProfileCard(
                                profile = profile,
                                onSelect = {
                                    selectedTabIndex = 0
                                    analysisMessage = null
                                    viewModel.selectProfile(profile)
                                },
                                onDelete = {
                                    viewModel.deleteProfile(profile.id)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showNewProfileDialog) {
            AlertDialog(
                onDismissRequest = { showNewProfileDialog = false },
                title = { Text("Create New Empty Profile", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Enter a name for your custom pH strip brand or range (e.g., \"Merck 4.0-7.0\" or \"Custom Strip 1-14\"):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = newProfileNameInput,
                            onValueChange = { newProfileNameInput = it },
                            label = { Text("Profile Name") },
                            placeholder = { Text("My Custom Brand 0-7") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_profile_name_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val created = viewModel.createEmptyProfile(newProfileNameInput)
                            showNewProfileDialog = false
                            selectedTabIndex = 1 // Open Calibration tab so user can add points immediately
                            viewModel.selectProfile(created)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                    ) {
                        Text("Create & Open")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNewProfileDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
        return
    }

    // -------------------------------------------------------------------------
    // INTERACTIVE ROI CALIBRATION EDITOR (FULL SCREEN MODAL)
    // -------------------------------------------------------------------------
    if (showInteractiveCalibration) {
        InteractiveCalibrationScreen(
            viewModel = viewModel,
            activeProfile = activeProfile,
            initialPhValue = editingPhValue,
            onSaveCalibrationPoint = { newPoint ->
                viewModel.upsertCalibrationPoint(activeProfile, newPoint)
            },
            onBack = {
                showInteractiveCalibration = false
                editingPhValue = null
            }
        )
        return
    }

    BackHandler {
        viewModel.selectProfile(null)
    }

    // -------------------------------------------------------------------------
    // SCREEN 2: ANALYZER TOOL (STICKY LAYOUT & CALIBRATION TAB)
    // -------------------------------------------------------------------------
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = activeProfile.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "4-Row pH Strip Analyzer • ${activeProfile.calibrationPoints.size} pts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.selectProfile(null) },
                        modifier = Modifier.testTag("ph_analyzer_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Profiles")
                    }
                },
                actions = {
                    val shareText = predictionResult?.let { res ->
                        "pH Strip Analysis Result (${activeProfile.name})\n\nEstimated pH: ${String.format(Locale.US, "%.2f", res.predictedPh)}\nSaved Measurements: ${activeProfile.savedMeasurements.joinToString(", ") { String.format(Locale.US, "%.2f", it) }}"
                    } ?: "No pH result calculated"
                    if (predictionResult != null) {
                        ShareAction(text = shareText)
                    }
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "Theory")
                    }
                    IconButton(
                        onClick = {
                            editingPhValue = null
                            showInteractiveCalibration = true
                        },
                        modifier = Modifier.testTag("ph_analyzer_calib_action_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CropFree,
                            contentDescription = "Interactive Calibration (ROI Editor)",
                            tint = PrimaryPurple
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
            // Top Mode Tabs (Measure Sample vs Calibration)
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Measure Sample", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_measure")
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = {
                        Text(
                            text = "Calibration (${activeProfile.calibrationPoints.size})",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    icon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_calibration")
                )
            }

            if (selectedTabIndex == 0) {
                // =============================================================
                // TAB 0: MEASURE SAMPLE (SCROLLABLE TOP + STICKY BOTTOM PANEL)
                // =============================================================
                Column(modifier = Modifier.fillMaxSize()) {
                    // 1. SCROLLABLE SAMPLE IMAGE & PAD ROIS AREA (weight(1f))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (errorMessage != null) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Sample Image & Pad ROIs Card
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Sample Image & Pad ROIs",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryPurple
                                    )
                                    Text(
                                        text = "${roiCenters.size}/4 ROIs Placed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (roiCenters.size == 4) Color(0xFF2E7D32) else Color(0xFFE65100),
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("load_sample_photo_button")
                                    ) {
                                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Photo", fontSize = 13.sp)
                                    }

                                    Box(modifier = Modifier.weight(1f)) {
                                        OutlinedButton(
                                            onClick = { demoMenuExpanded = true },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("load_demo_sample_button")
                                        ) {
                                            Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Demo Strip", fontSize = 13.sp)
                                        }

                                        DropdownMenu(
                                            expanded = demoMenuExpanded,
                                            onDismissRequest = { demoMenuExpanded = false }
                                        ) {
                                            listOf(
                                                "Acidic Demo (pH 3.0)" to 3.0,
                                                "Weak Acid Demo (pH 5.5)" to 5.5,
                                                "Neutral Demo (pH 7.4)" to 7.4,
                                                "Alkaline Demo (pH 8.8)" to 8.8,
                                                "Strong Base Demo (pH 11.0)" to 11.0
                                            ).forEach { (label, demoPh) ->
                                                DropdownMenuItem(
                                                    text = { Text(label) },
                                                    onClick = {
                                                        viewModel.loadDemoSample(demoPh)
                                                        demoMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            viewModel.resetSampleRois()
                                            roiCenters.clear()
                                            analysisMessage = null
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("reset_rois_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Reset ROIs", modifier = Modifier.size(16.dp))
                                    }
                                }

                                val instructionText = when (roiCenters.size) {
                                    0 -> "👆 Tap Row 0 (Red) on the image"
                                    1 -> "👆 Tap Row 1 (Green) on the image"
                                    2 -> "👆 Tap Row 2 (Blue) on the image"
                                    3 -> "👆 Tap Row 3 (Pink) on the image"
                                    else -> "✅ All 4 ROIs placed. Tap Analyze pH below."
                                }

                                Text(
                                    text = instructionText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (roiCenters.size == 4) Color(0xFF2E7D32) else PrimaryPurple
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("ROI Size: ", style = MaterialTheme.typography.labelMedium)
                                    listOf(60, 100, 150).forEach { size ->
                                        FilterChip(
                                            selected = selectedRoiSize == size,
                                            onClick = { selectedRoiSize = size },
                                            label = {
                                                Text(
                                                    when (size) {
                                                        60 -> "Small (60px)"
                                                        150 -> "Large (150px)"
                                                        else -> "Medium (100px)"
                                                    }
                                                )
                                            }
                                        )
                                    }
                                }

                                // Interactive ROI Canvas
                                PhStripRoiOverlay(
                                    bitmap = sampleBitmap,
                                    roiCenters = roiCenters,
                                    selectedRoiSize = selectedRoiSize,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp)
                                )

                                // Row Legend Indicators
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    ROW_NAMES.forEachIndexed { i, name ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(ROW_THEME_COLORS[i], CircleShape)
                                            )
                                            Text(text = name, fontSize = 11.sp, color = TextDark)
                                        }
                                    }
                                }
                            }
                        }

                        // Closest Calibration References Card (Strict Adjacent Neighbor Interpolation: Ref1 & Ref2)
                        val currentResult = predictionResult
                        if (currentResult != null && currentResult.ref1 != null) {
                            val ref1 = currentResult.ref1
                            val ref2 = currentResult.ref2
                            val ref1Point = activeProfile.calibrationPoints.find {
                                kotlin.math.abs(it.phValue.toDouble() - ref1.phValue) < 0.01
                            }
                            val ref2Point = ref2?.let { r2 ->
                                activeProfile.calibrationPoints.find {
                                    kotlin.math.abs(it.phValue.toDouble() - r2.phValue) < 0.01
                                }
                            }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("closest_calibration_references_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Closest Calibration References",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryPurple
                                            )
                                            Text(
                                                text = "Strict Adjacent Neighbor Interpolation (Bounded k=2 IDW)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = PrimaryPurple.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = "k=2 Bounded",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryPurple
                                            )
                                        }
                                    }

                                    // Ref1 Row (Absolute Closest Match)
                                    CalibrationRefMatchRow(
                                        label = "Ref1 (Closest Match)",
                                        phValue = ref1.phValue,
                                        deltaE = ref1.distance,
                                        weightPercent = currentResult.weight1 * 100.0,
                                        point = ref1Point,
                                        isPrimary = true
                                    )

                                    // Ref2 Row (Closest Strictly Adjacent Match)
                                    if (ref2 != null) {
                                        CalibrationRefMatchRow(
                                            label = "Ref2 (Closest Adjacent pH)",
                                            phValue = ref2.phValue,
                                            deltaE = ref2.distance,
                                            weightPercent = currentResult.weight2 * 100.0,
                                            point = ref2Point,
                                            isPrimary = false
                                        )
                                    }

                                    // Bounded IDW Formula Breakdown
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = BackgroundLight,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val formulaText = if (ref2 != null && ref1.distance > 1e-9) {
                                            val w1 = 1.0 / ref1.distance
                                            val w2 = 1.0 / ref2.distance
                                            String.format(
                                                Locale.US,
                                                "IDW: w1=%.3f (pH %.1f), w2=%.3f (pH %.1f) → pH %.2f",
                                                w1,
                                                ref1.phValue,
                                                w2,
                                                ref2.phValue,
                                                currentResult.predictedPh
                                            )
                                        } else {
                                            String.format(
                                                Locale.US,
                                                "Exact/Single Match: Ref1 pH %.1f → pH %.2f",
                                                ref1.phValue,
                                                currentResult.predictedPh
                                            )
                                        }
                                        Text(
                                            text = formulaText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = TextDark,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Saved Measurements Log for Active Profile
                        if (activeProfile.savedMeasurements.isNotEmpty()) {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
                                        Text(
                                            text = "Saved Measurements (${activeProfile.savedMeasurements.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryPurple
                                        )
                                        TextButton(
                                            onClick = {
                                                activeProfile.savedMeasurements.clear()
                                                viewModel.saveProfilesToPrefs()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            Text("Clear", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(activeProfile.savedMeasurements.indices.toList()) { idx ->
                                            val savedVal = activeProfile.savedMeasurements[idx]
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = PrimaryPurple.copy(alpha = 0.1f),
                                                border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.3f))
                                            ) {
                                                Text(
                                                    text = "#${idx + 1}: pH ${String.format(Locale.US, "%.2f", savedVal)}",
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = PrimaryPurple
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. PINNED STICKY BOTTOM BAR: ANALYZE BUTTON + PREDICTED pH & SAVE MEASUREMENT
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 10.dp,
                        tonalElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sticky_bottom_measurement_dock")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Analyze pH Button (Pinned)
                            Button(
                                onClick = {
                                    if (activeProfile.calibrationPoints.isEmpty()) {
                                        analysisMessage = "Error: Profile has 0 calibration points. Add points in the Calibration tab!"
                                        Toast.makeText(context, analysisMessage, Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    val bmp = sampleBitmap ?: return@Button
                                    val screenWidth = context.resources.displayMetrics.widthPixels - (32 * context.resources.displayMetrics.density)
                                    val screenHeight = 300 * context.resources.displayMetrics.density
                                    val scale = minOf(screenWidth / bmp.width.toFloat(), screenHeight / bmp.height.toFloat()).coerceAtLeast(0.01f)
                                    val roiHalf = (selectedRoiSize / 2f / scale)

                                    try {
                                        val extractedColors = roiCenters.take(4).map { center ->
                                            val left = (center.x - roiHalf).roundToInt().coerceIn(0, bmp.width - 1)
                                            val top = (center.y - roiHalf).roundToInt().coerceIn(0, bmp.height - 1)
                                            val right = (center.x + roiHalf).roundToInt().coerceIn(0, bmp.width - 1)
                                            val bottom = (center.y + roiHalf).roundToInt().coerceIn(0, bmp.height - 1)
                                            val rect = Rect(left, top, right.coerceAtLeast(left + 1), bottom.coerceAtLeast(top + 1))
                                            PhColorMath.extractAverageRgb(bmp, rect) ?: throw IllegalArgumentException("ROI out of bounds")
                                        }

                                        val result = viewModel.predictForProfile(extractedColors, activeProfile)
                                        if (result != null) {
                                            analysisMessage = null
                                        } else {
                                            analysisMessage = "Error: Prediction failed."
                                        }
                                    } catch (e: Exception) {
                                        analysisMessage = "Error: ${e.message}"
                                    }
                                },
                                enabled = activeProfile.calibrationPoints.isNotEmpty() && roiCenters.size >= 4,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("analyze_ph_button")
                            ) {
                                Icon(Icons.Default.AutoGraph, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (activeProfile.calibrationPoints.isEmpty()) {
                                        "Calibrate Profile First (0 pts)"
                                    } else {
                                        "Analyze pH (Adjacent IDW)"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }

                            if (analysisMessage != null) {
                                Text(
                                    text = analysisMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Predicted pH Result / Save Result Card (Pinned at Bottom)
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = BackgroundLight
                                ),
                                border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("section_ph_results")
                            ) {
                                val result = predictionResult
                                if (result == null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Predicted pH Result",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryPurple
                                            )
                                            Text(
                                                text = "Place 4 pad ROIs and tap Analyze pH (Adjacent IDW)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "--.--",
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    val ph = result.predictedPh
                                    val phColor = when {
                                        ph <= 3.0 -> Color(0xFFD32F2F)
                                        ph <= 5.5 -> Color(0xFFF57C00)
                                        ph <= 7.5 -> Color(0xFF388E3C)
                                        ph <= 9.5 -> Color(0xFF0288D1)
                                        else -> Color(0xFF7B1FA2)
                                    }
                                    val classification = when {
                                        ph < 3.0 -> "Strongly Acidic"
                                        ph < 6.5 -> "Weakly Acidic"
                                        ph in 6.5..7.5 -> "Neutral"
                                        ph <= 9.0 -> "Mildly Alkaline"
                                        ph <= 11.5 -> "Moderately Alkaline"
                                        else -> "Strongly Alkaline"
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "pH = ${String.format(Locale.US, "%.2f", ph)}",
                                                fontSize = 26.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = FontFamily.Monospace,
                                                color = phColor
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = classification,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = phColor
                                                )
                                                if (sampleColors.size == 4) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        sampleColors.forEach { c ->
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(12.dp)
                                                                    .clip(RoundedCornerShape(3.dp))
                                                                    .background(c.toComposeColor())
                                                                    .border(0.5.dp, Color.Black.copy(alpha = 0.2f), RoundedCornerShape(3.dp))
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            val r1 = result.ref1
                                            val r2 = result.ref2
                                            if (r1 != null) {
                                                val refsSummary = if (r2 != null) {
                                                    String.format(
                                                        Locale.US,
                                                        "Ref1: pH %.1f (ΔE %.1f) • Ref2: pH %.1f (ΔE %.1f)",
                                                        r1.phValue,
                                                        r1.distance,
                                                        r2.phValue,
                                                        r2.distance
                                                    )
                                                } else {
                                                    String.format(
                                                        Locale.US,
                                                        "Ref1: pH %.1f (ΔE %.1f)",
                                                        r1.phValue,
                                                        r1.distance
                                                    )
                                                }
                                                Text(
                                                    text = refsSummary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                val phFloat = ph.toFloat()
                                                viewModel.saveMeasurementToProfile(activeProfile, phFloat)
                                                Toast.makeText(
                                                    context,
                                                    "Saved pH ${String.format(Locale.US, "%.2f", phFloat)} to ${activeProfile.name}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier.testTag("save_measurement_button")
                                        ) {
                                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Save Measurement", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // =============================================================
                // TAB 1: DYNAMIC PROFILE CALIBRATION LIST & + ADD REFERENCE POINT
                // =============================================================
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = PrimaryPurple.copy(alpha = 0.08f)),
                            border = BorderStroke(1.5.dp, PrimaryPurple.copy(alpha = 0.35f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.CropFree, contentDescription = null, tint = PrimaryPurple)
                                    Text(
                                        text = "Profile Calibration (${activeProfile.name})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryPurple
                                    )
                                }
                                Text(
                                    text = "Calibrate custom N-point indicator strips (e.g. 0–7, 1–14, or narrow-range strips). Extract 4 pad colors from a reference chart photo for any pH value.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        editingPhValue = null
                                        showInteractiveCalibration = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("add_reference_point_button")
                                ) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("+ Add Reference Point (Interactive ROI Editor)", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Calibrated Points (${activeProfile.calibrationPoints.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            if (activeProfile.calibrationPoints.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        activeProfile.calibrationPoints.clear()
                                        viewModel.syncEngineWithProfile(activeProfile)
                                        viewModel.saveProfilesToPrefs()
                                    }
                                ) {
                                    Text("Clear All", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    if (activeProfile.calibrationPoints.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "No calibration reference points in this profile",
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            editingPhValue = null
                                            showInteractiveCalibration = true
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                                    ) {
                                        Text("+ Add Reference Point")
                                    }
                                }
                            }
                        }
                    } else {
                        items(activeProfile.calibrationPoints, key = { it.phValue }) { point ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editingPhValue = point.phValue
                                        showInteractiveCalibration = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            color = PrimaryPurple.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "pH ${String.format(Locale.US, "%.1f", point.phValue)}",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryPurple,
                                                fontSize = 13.sp
                                            )
                                        }

                                        // Direct RGB Swatches from CalibrationPoint (r0, r1, r2, r3)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(point.r0, point.r1, point.r2, point.r3).forEach { swatchColor ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(swatchColor)
                                                        .border(0.5.dp, Color.Black.copy(alpha = 0.25f), RoundedCornerShape(5.dp))
                                                )
                                            }
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                editingPhValue = point.phValue
                                                showInteractiveCalibration = true
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit reference point",
                                                tint = PrimaryPurple,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.deleteCalibrationPoint(activeProfile, point.phValue)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete reference point",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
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

@Composable
private fun PhStripProfileCard(
    profile: PhStripProfile,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .testTag("profile_card_${profile.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    val minPh = profile.calibrationPoints.minOfOrNull { it.phValue }
                    val maxPh = profile.calibrationPoints.maxOfOrNull { it.phValue }
                    val rangeLabel = if (minPh != null && maxPh != null) {
                        "Range: pH ${String.format(Locale.US, "%.1f", minPh)} – ${String.format(Locale.US, "%.1f", maxPh)}"
                    } else {
                        "Empty Profile (Uncalibrated)"
                    }
                    Text(
                        text = "$rangeLabel • ${profile.calibrationPoints.size} calibration pts • ${profile.savedMeasurements.size} saved",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Profile",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (profile.calibrationPoints.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    profile.calibrationPoints.take(8).forEach { pt ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BackgroundLight
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${pt.phValue.toInt()}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryPurple
                                )
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(pt.r0)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(pt.r2)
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
private fun CalibrationRefMatchRow(
    label: String,
    phValue: Double,
    deltaE: Double,
    weightPercent: Double,
    point: CalibrationPoint?,
    isPrimary: Boolean
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isPrimary) PrimaryPurple.copy(alpha = 0.08f) else BackgroundLight,
        border = BorderStroke(
            width = if (isPrimary) 1.dp else 0.5.dp,
            color = if (isPrimary) PrimaryPurple.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isPrimary) PrimaryPurple else TextDark
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = PrimaryPurple.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "pH ${String.format(Locale.US, "%.1f", phValue)}",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )
                    }
                }
                if (point != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Pads:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(point.r0, point.r1, point.r2, point.r3).forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(swatch)
                                    .border(0.5.dp, Color.Black.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format(Locale.US, "ΔE = %.2f", deltaE),
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = String.format(Locale.US, "Weight: %.1f%%", weightPercent),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = PrimaryPurple
                )
            }
        }
    }
}

