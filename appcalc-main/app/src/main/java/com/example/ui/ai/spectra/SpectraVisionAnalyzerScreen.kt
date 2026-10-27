package com.example.ui.ai.spectra

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.ui.ai.AiKeyVaultDialog
import com.example.ui.ai.CopilotMarkdownContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpectraVisionAnalyzerScreen(
    onBack: () -> Unit,
    viewModel: SpectraVisionViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTechnique by viewModel.selectedTechnique.collectAsStateWithLifecycle()
    val userNotes by viewModel.userNotesPrompt.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val visionEndpoint by viewModel.visionApiEndpoint.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var showVaultDialog by remember { mutableStateOf(false) }
    var showEndpointDialog by remember { mutableStateOf(false) }

    // Toast alerts
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    // 1. Image Selection Launchers
    // Gallery picker
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onImageSelectedFromGallery(uri)
        }
    }

    // Camera capture
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            viewModel.onImageCapturedFromCamera(bitmap)
        }
    }

    // Camera permission check launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            cameraLauncher.launch(null)
        } else {
            Toast.makeText(context, "Camera permission is required to capture spectra", Toast.LENGTH_SHORT).show()
        }
    }

    val launchCameraWithPermission = {
        val hasCamPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCamPermission) {
            cameraLauncher.launch(null)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "Spectra Auto-Interpreter",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    "Vision AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            "Multimodal Spectral Analysis & Peak Assignment",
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
                    // API Endpoint configuration
                    IconButton(onClick = { showEndpointDialog = true }) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "API Endpoint",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    // AI Key Vault
                    IconButton(onClick = { showVaultDialog = true }) {
                        Icon(
                            Icons.Default.Key,
                            contentDescription = "API Keys",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Intro Card when Idle
            if (state is SpectraVisionState.Idle) {
                SpectraIntroCard()
            }

            // Technique Selection Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Target Technique",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(SpectrumTechnique.entries) { technique ->
                        FilterChip(
                            selected = selectedTechnique == technique,
                            onClick = { viewModel.setTechnique(technique) },
                            label = { Text(technique.label, fontSize = 12.sp) },
                            leadingIcon = if (selectedTechnique == technique) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            // Image Selection Action Bar
            ImageSourceButtonsRow(
                onPickGallery = { galleryLauncher.launch("image/*") },
                onLaunchCamera = launchCameraWithPermission,
                onLoadSample = { viewModel.loadSampleSpectrum(selectedTechnique) }
            )

            // Current Image Preview & Laser Scan Animation
            val currentImageModel = when (val s = state) {
                is SpectraVisionState.ImageSelected -> s.imageUri ?: s.imageBitmap
                is SpectraVisionState.Analyzing -> s.imageUri ?: s.imageBitmap
                is SpectraVisionState.Success -> s.imageUri ?: s.imageBitmap
                is SpectraVisionState.Error -> s.imageUri ?: s.imageBitmap
                else -> null
            }

            if (currentImageModel != null) {
                SpectraImageDisplayCard(
                    imageModel = currentImageModel,
                    isAnalyzing = state is SpectraVisionState.Analyzing,
                    onRetake = { viewModel.resetToIdle() }
                )
            }

            // Context / Hints Input Field
            OutlinedTextField(
                value = userNotes,
                onValueChange = { viewModel.setUserNotes(it) },
                label = { Text("Known context / suspected molecule (optional)") },
                placeholder = { Text("e.g. Synthesized ester from ethanol and acetic acid, MW=88") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("spectra_context_input"),
                shape = RoundedCornerShape(12.dp),
                maxLines = 2,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )

            // Primary Analyze Button
            val canAnalyze = state is SpectraVisionState.ImageSelected ||
                    state is SpectraVisionState.Error ||
                    state is SpectraVisionState.Success

            Button(
                onClick = { viewModel.analyzeSpectrum() },
                enabled = canAnalyze && state !is SpectraVisionState.Analyzing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("analyze_spectrum_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (state is SpectraVisionState.Analyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Interpreting Spectrum...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (state is SpectraVisionState.Success) "Re-Analyze Spectrum" else "Analyze Spectrum (Vision AI)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }

            // Results Section
            when (val s = state) {
                is SpectraVisionState.Analyzing -> {
                    SpectraAnalyzingCard(progressStage = s.progressStage)
                }

                is SpectraVisionState.Success -> {
                    SpectraSuccessCard(
                        analysisMarkdown = s.analysisMarkdown,
                        technique = s.techniqueDetected,
                        onCopyToClipboard = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Spectra Analysis", s.analysisMarkdown))
                            Toast.makeText(context, "Analysis copied to clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        onSaveToNotebook = {
                            viewModel.saveAnalysisToNotebook(s.analysisMarkdown)
                        }
                    )
                }

                is SpectraVisionState.Error -> {
                    SpectraErrorCard(
                        errorMessage = s.errorMessage,
                        onRetry = { viewModel.analyzeSpectrum() },
                        onOpenSettings = { showVaultDialog = true }
                    )
                }

                else -> {}
            }
        }
    }

    // AI Providers & Key Vault Dialog Modal
    AiKeyVaultDialog(
        isOpen = showVaultDialog,
        onDismiss = { showVaultDialog = false }
    )

    // Vision API Endpoint Configuration Dialog
    if (showEndpointDialog) {
        VisionEndpointDialog(
            currentEndpoint = visionEndpoint,
            onSave = { newUrl ->
                viewModel.setVisionApiEndpoint(newUrl)
                showEndpointDialog = false
            },
            onDismiss = { showEndpointDialog = false }
        )
    }
}

/**
 * Top introduction card explaining supported spectroscopic modalities.
 */
@Composable
private fun SpectraIntroCard() {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Science,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Instant Spectroscopic Interpretation",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                "Upload or capture a photo of your laboratory spectrum (NMR, FT-IR, Mass Spec, or TLC/HPLC plate). " +
                "The multimodal AI will detect peak positions, identify functional groups, estimate chemical shifts, and propose chemical structures.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Image selection row with Camera, Gallery, and quick Sample Spectrum buttons.
 */
@Composable
private fun ImageSourceButtonsRow(
    onPickGallery: () -> Unit,
    onLaunchCamera: () -> Unit,
    onLoadSample: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Gallery Button
        OutlinedButton(
            onClick = onPickGallery,
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .testTag("gallery_pick_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Gallery", fontSize = 13.sp)
        }

        // Camera Button
        OutlinedButton(
            onClick = onLaunchCamera,
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .testTag("camera_capture_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Camera", fontSize = 13.sp)
        }

        // Test Sample Button
        FilledTonalButton(
            onClick = onLoadSample,
            modifier = Modifier
                .weight(1.1f)
                .height(46.dp)
                .testTag("sample_spectrum_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Demo Sample", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Image display card featuring Coil's AsyncImage and glowing animated laser scanner when analyzing.
 */
@Composable
private fun SpectraImageDisplayCard(
    imageModel: Any,
    isAnalyzing: Boolean,
    onRetake: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "laser_scan")
    val laserOffsetY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserOffsetY"
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
        border = BorderStroke(
            1.5.dp,
            if (isAnalyzing) MaterialTheme.colorScheme.primary else Color(0xFF334155)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Render the image gracefully using Coil AsyncImage
            AsyncImage(
                model = imageModel,
                contentDescription = "Selected Spectrum",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
            )

            // Scanning laser overlay animation while 'Analyzing'
            if (isAnalyzing) {
                // Subtle dark tint
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                )

                // Laser Beam
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val beamY = maxHeight * laserOffsetY
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .offset(y = beamY)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0xFF38BDF8),
                                        Color(0xFF10B981),
                                        Color(0xFF38BDF8),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    // Laser Glow Aura
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .offset(y = beamY - 11.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0x3310B981),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                // Scanning HUD Badge
                Surface(
                    color = Color.Black.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF10B981)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF10B981)
                        )
                        Text(
                            "AI Vision Scanning Spectral Peaks...",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Retake / Clear button
            IconButton(
                onClick = onRetake,
                enabled = !isAnalyzing,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                    .size(36.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Clear Image",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Visual feedback while multimodal vision analysis is in progress.
 */
@Composable
private fun SpectraAnalyzingCard(progressStage: String) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Column {
                Text(
                    "Analyzing Spectrum with Vision LLM...",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    progressStage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Formatted analytical chemistry results card displaying markdown content,
 * peak assignments, and notebook/clipboard actions.
 */
@Composable
private fun SpectraSuccessCard(
    analysisMarkdown: String,
    technique: String,
    onCopyToClipboard: () -> Unit,
    onSaveToNotebook: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF10B981)
                    )
                    Text(
                        "AI Interpretation Result",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        technique,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider()

            // Scrollable / Rendered Markdown Content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp)
            ) {
                CopilotMarkdownContent(
                    content = analysisMarkdown,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Quick Actions: Copy and Save to Lab Notebook
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCopyToClipboard,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Report", fontSize = 13.sp)
                }

                Button(
                    onClick = onSaveToNotebook,
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save to Notebook 📓", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Error feedback card with retry and configuration buttons.
 */
@Composable
private fun SpectraErrorCard(
    errorMessage: String,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    "Analysis Failed",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Text(
                errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("API Keys")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Retry", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Modal to configure custom Vision API URL (OpenAI compatible or proxy).
 */
@Composable
private fun VisionEndpointDialog(
    currentEndpoint: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var textValue by remember { mutableStateOf(currentEndpoint) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Vision API Endpoint", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Specify the REST API endpoint used for multimodal visual interpretation (e.g. OpenAI Vision or compatible gateway):",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    label = { Text("Vision Endpoint URL") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                TextButton(
                    onClick = { textValue = SpectraVisionViewModel.DEFAULT_OPENAI_VISION_URL },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Reset to Default", fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(textValue) },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save Endpoint")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
