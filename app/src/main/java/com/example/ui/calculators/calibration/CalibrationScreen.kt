package com.example.ui.calculators.calibration

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
fun CalibrationScreen(
    viewModel: CalibrationViewModel,
    onBack: () -> Unit,
    onNavigateToArchive: (() -> Unit)? = null,
    dashboardViewModel: DashboardViewModel = LocalDashboardViewModel.current
) {
    val standardPoints by viewModel.standardPoints.collectAsStateWithLifecycle()
    val unknownSamples by viewModel.unknownSamples.collectAsStateWithLifecycle()
    val regressionResult by viewModel.regressionResult.collectAsStateWithLifecycle()
    val fitType by viewModel.fitType.collectAsStateWithLifecycle()
    val transformX by viewModel.transformX.collectAsStateWithLifecycle()
    val transformY by viewModel.transformY.collectAsStateWithLifecycle()
    val savedSessions by viewModel.savedSessions.collectAsStateWithLifecycle()

    val inputPointX by viewModel.inputPointX.collectAsStateWithLifecycle()
    val inputPointY by viewModel.inputPointY.collectAsStateWithLifecycle()
    val inputUnknownY by viewModel.inputUnknownY.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val sessionNotice by viewModel.sessionNotice.collectAsStateWithLifecycle()

    var showTheorySheet by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showLoadDialog by remember { mutableStateOf(false) }
    var saveNameInput by remember { mutableStateOf("") }

    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("calibration_curve")

    val openArchive = {
        if (onNavigateToArchive != null) {
            onNavigateToArchive()
        } else {
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Calibration Curve", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("calibration_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Save Curve action
                    IconButton(
                        onClick = {
                            saveNameInput = ""
                            showSaveDialog = true
                        },
                        modifier = Modifier.testTag("action_save_curve")
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save Curve")
                    }
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "Theory")
                    }
                    IconButton(
                        onClick = { dashboardViewModel.toggleFavorite("calibration_curve") },
                        modifier = Modifier.testTag("calibration_favorite_button")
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Notice banner if any
            if (sessionNotice != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sessionNotice ?: "",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.clearSessionNotice() },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss notice",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Error banner if any
            if (errorMessage != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // -------------------------------------------------------------
            // Section 1: Standard Points Input
            // -------------------------------------------------------------
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_standard_points"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Title and Example / Clear buttons wrapped in a Row with weight(1f) on title
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Science,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Standard Calibration Points",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryPurple,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { viewModel.loadExampleData() },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("button_load_example")
                            ) {
                                Text("Example", fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                            if (standardPoints.isNotEmpty()) {
                                TextButton(
                                    onClick = { viewModel.clearStandardPoints() },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("button_clear_standards")
                                ) {
                                    Text(
                                        text = "Clear",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        // Save & Load Calibration Sessions Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    saveNameInput = ""
                                    showSaveDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("button_open_save_dialog"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Curve", fontSize = 13.sp)
                            }

                            OutlinedButton(
                                onClick = openArchive,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("button_open_load_dialog"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bookmarks,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (savedSessions.isEmpty()) "Saved Curves" else "Saved (${savedSessions.size})",
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Text(
                            text = "Add known standards with known concentration (X) and instrument response (Y).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Input Row: Concentration (X), Response (Y), Add Point Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = inputPointX,
                                onValueChange = { viewModel.setInputPointX(it) },
                                label = { Text("Conc. (X)") },
                                placeholder = { Text("e.g. 20.0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_point_x"),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = inputPointY,
                                onValueChange = { viewModel.setInputPointY(it) },
                                label = { Text("Resp. (Y)") },
                                placeholder = { Text("e.g. 0.225") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_point_y"),
                                shape = RoundedCornerShape(12.dp)
                            )

                            IconButton(
                                onClick = { viewModel.addPointFromInput() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(PrimaryPurple, shape = RoundedCornerShape(12.dp))
                                    .testTag("add_point_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Point",
                                    tint = Color.White
                                )
                            }
                        }

                        // Added Points Table/List
                        if (standardPoints.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Text(
                                text = "Standard Points (${standardPoints.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )

                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                standardPoints.forEachIndexed { index, point ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = BackgroundLight,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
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
                                                        text = "S${index + 1}",
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = PrimaryPurple
                                                    )
                                                }
                                                Text(
                                                    text = "X: ${CalibrationViewModel.formatNumber(point.x, 4)}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = TextDark
                                                )
                                                Text(
                                                    text = "Y: ${CalibrationViewModel.formatNumber(point.y, 4)}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = TextDark
                                                )
                                            }
                                            IconButton(
                                                onClick = { viewModel.removeStandardPoint(point.id) },
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .testTag("delete_point_${point.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete point",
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

            // -------------------------------------------------------------
            // Section 2: Regression Results & Plot
            // -------------------------------------------------------------
            val minPointsNeeded = if (fitType == FitType.QUADRATIC) 3 else 2
            if (standardPoints.size >= minPointsNeeded && regressionResult != null) {
                val regression = regressionResult!!
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("section_regression_results"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoGraph,
                                    contentDescription = null,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Regression Model & Curve Fit",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryPurple
                                )
                            }

                            // FitType Dropdown (Linear, Quadratic 2nd Order, Exponential)
                            FitTypeDropdown(
                                selectedType = fitType,
                                onTypeSelected = { viewModel.setFitType(it) }
                            )

                            // Axis Transformations Toggle Switches above the plot: Log10(X) and Log10(Y)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BackgroundLight,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Axis Transforms:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextDark
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Log10(X) Toggle
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Switch(
                                                checked = transformX,
                                                onCheckedChange = { viewModel.setTransformX(it) },
                                                modifier = Modifier
                                                    .scale(0.85f)
                                                    .testTag("switch_log_x")
                                            )
                                            Text(
                                                text = "Log10(X)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (transformX) FontWeight.Bold else FontWeight.Normal,
                                                color = if (transformX) PrimaryPurple else TextDark
                                            )
                                        }

                                        // Log10(Y) Toggle
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Switch(
                                                checked = transformY,
                                                onCheckedChange = { viewModel.setTransformY(it) },
                                                modifier = Modifier
                                                    .scale(0.85f)
                                                    .testTag("switch_log_y")
                                            )
                                            Text(
                                                text = "Log10(Y)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (transformY) FontWeight.Bold else FontWeight.Normal,
                                                color = if (transformY) PrimaryPurple else TextDark
                                            )
                                        }
                                    }
                                }
                            }

                            // Regression Equation & R² Cards
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Equation Card
                                Surface(
                                    modifier = Modifier.weight(1.2f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = BackgroundLight
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Best-Fit Equation (${regression.fitType.displayName})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = regression.equationString,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = PrimaryPurple
                                        )

                                        when (regression.fitType) {
                                            FitType.LINEAR -> {
                                                Text(
                                                    text = "Slope (m): ${CalibrationViewModel.formatNumber(regression.slope, 4)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextDark
                                                )
                                                Text(
                                                    text = "Intercept (b): ${CalibrationViewModel.formatNumber(regression.intercept, 4)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextDark
                                                )
                                            }
                                            FitType.QUADRATIC -> {
                                                Text(
                                                    text = "a (x²): ${CalibrationViewModel.formatNumber(regression.quadraticA, 4)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextDark
                                                )
                                                Text(
                                                    text = "b (x): ${CalibrationViewModel.formatNumber(regression.slope, 4)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextDark
                                                )
                                                Text(
                                                    text = "c: ${CalibrationViewModel.formatNumber(regression.intercept, 4)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextDark
                                                )
                                            }
                                            FitType.EXPONENTIAL -> {
                                                Text(
                                                    text = "a (Pre-exp): ${CalibrationViewModel.formatNumber(regression.intercept, 4)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextDark
                                                )
                                                Text(
                                                    text = "b (Rate): ${CalibrationViewModel.formatNumber(regression.slope, 4)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextDark
                                                )
                                            }
                                        }
                                    }
                                }

                                // R² Card with color coding
                                val r2 = regression.rSquared
                                val r2Color = when {
                                    r2 >= 0.99 -> Color(0xFF2E7D32) // Green: Excellent linearity
                                    r2 >= 0.95 -> Color(0xFFE65100) // Amber: Moderate
                                    else -> Color(0xFFC62828)       // Red: Poor fit (< 0.95)
                                }
                                val r2Status = when {
                                    r2 >= 0.995 -> "Excellent"
                                    r2 >= 0.99 -> "Good"
                                    r2 >= 0.95 -> "Moderate"
                                    else -> "Poor Fit"
                                }

                                Surface(
                                    modifier = Modifier.weight(0.8f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = r2Color.copy(alpha = 0.08f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Coefficient (R²)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.4f", r2),
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = FontFamily.Monospace,
                                            color = r2Color
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = r2Color.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = r2Status,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = r2Color,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Native Compose 2D Scatter Plot Canvas Graph (smooth curve drawing)
                            CalibrationCurveGraph(
                                points = standardPoints,
                                regression = regression,
                                unknowns = unknownSamples,
                                transformX = transformX,
                                transformY = transformY
                            )
                        }
                    }
                }
            } else {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Regression and plot require at least $minPointsNeeded standard points for ${fitType.displayName}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { viewModel.loadExampleData() }) {
                                Text("Load Example Curve")
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // Section 3: Unknown Samples Calculator
            // -------------------------------------------------------------
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_unknown_samples"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Unknown Samples Calculator",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryPurple
                            )
                            if (unknownSamples.isNotEmpty()) {
                                TextButton(
                                    onClick = { viewModel.clearUnknownSamples() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Clear", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        Text(
                            text = "Calculate unknown concentration X from measured response Y using the fitted ${fitType.displayName} model inverse.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = inputUnknownY,
                                onValueChange = { viewModel.setInputUnknownY(it) },
                                label = { Text("Response (Y)") },
                                placeholder = { Text("e.g. 0.450") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_unknown_y"),
                                shape = RoundedCornerShape(12.dp)
                            )

                            Button(
                                onClick = { viewModel.addUnknownSampleFromInput() },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                modifier = Modifier
                                    .height(56.dp)
                                    .testTag("add_unknown_button")
                            ) {
                                Text("Add Sample", fontWeight = FontWeight.Bold)
                            }
                        }

                        // Unknown Samples List
                        if (unknownSamples.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                unknownSamples.forEachIndexed { index, sample ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = BackgroundLight,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Surface(
                                                        color = Color(0xFFE65100).copy(alpha = 0.15f),
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "Unknown #${index + 1}",
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFFE65100)
                                                        )
                                                    }
                                                    Text(
                                                        text = "Input Y = ${CalibrationViewModel.formatNumber(sample.responseY, 4)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextDark.copy(alpha = 0.8f)
                                                    )
                                                }

                                                val calculatedX = sample.calculatedX
                                                if (calculatedX != null) {
                                                    Text(
                                                        text = "Conc. X = ${CalibrationViewModel.formatNumber(calculatedX, 4)}",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = PrimaryPurple
                                                    )
                                                } else {
                                                    Text(
                                                        text = "Awaiting valid regression curve fit",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = { viewModel.removeUnknownSample(sample.id) },
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .testTag("delete_unknown_${sample.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete unknown sample",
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

    // -------------------------------------------------------------
    // Save Calibration Curve Dialog
    // -------------------------------------------------------------
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Calibration Curve", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Save your current standard calibration curve (${standardPoints.size} points, ${fitType.displayName}) to easily load it in future sessions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = saveNameInput,
                        onValueChange = { saveNameInput = it },
                        label = { Text("Curve Name") },
                        placeholder = { Text("e.g. BSA Bradford 595nm Assay") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_save_curve_name")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (saveNameInput.isNotBlank()) {
                            val success = viewModel.saveCurrentSession(saveNameInput.trim())
                            if (success) {
                                showSaveDialog = false
                            }
                        }
                    },
                    enabled = saveNameInput.isNotBlank() && standardPoints.isNotEmpty(),
                    modifier = Modifier.testTag("button_confirm_save_curve")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSaveDialog = false },
                    modifier = Modifier.testTag("button_cancel_save_curve")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // -------------------------------------------------------------
    // Load / Delete Saved Calibration Curves Dialog
    // -------------------------------------------------------------
    if (showLoadDialog) {
        AlertDialog(
            onDismissRequest = { showLoadDialog = false },
            title = {
                Text(
                    text = "Saved Curves (${savedSessions.size})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (savedSessions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No saved calibration curves found.\nSave your current standard curve to access it here anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(savedSessions, key = { it.id }) { session ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BackgroundLight,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark
                                        )
                                        val transformInfo = buildString {
                                            if (session.transformX) append(" • Log(X)")
                                            if (session.transformY) append(" • Log(Y)")
                                        }
                                        Text(
                                            text = "${session.points.size} pts • ${session.fitType.displayName}$transformInfo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                viewModel.loadSession(session)
                                                showLoadDialog = false
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("button_load_session_${session.id}")
                                        ) {
                                            Text("Load", fontSize = 12.sp)
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteSession(session.id) },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("button_delete_session_${session.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete saved curve",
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
            },
            confirmButton = {
                TextButton(
                    onClick = { showLoadDialog = false },
                    modifier = Modifier.testTag("button_close_load_dialog")
                ) {
                    Text("Close")
                }
            }
        )
    }

    // -------------------------------------------------------------
    // Theory Bottom Sheet
    // -------------------------------------------------------------
    if (showTheorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showTheorySheet = false }
        ) {
            LazyColumn(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(
                        text = "The Science Behind Calibration Curves",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                item {
                    Text(
                        text = "Principle & Analytical Chemistry",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "A calibration curve (or standard curve) is a quantitative method in analytical chemistry used to determine the concentration of unknown chemical or biological samples by comparing them to a series of known standards. Common applications include UV-Vis spectrophotometry (Beer-Lambert law), HPLC, GC-MS, ELISA, and Bradford/BCA protein assays.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                item {
                    Text(
                        text = "Regression Models & Formulas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = """1. Linear Regression:
y = mx + b
• m = Slope (Analytical sensitivity)
• b = y-intercept (Reagent blank)

2. Quadratic (2nd Order Polynomial):
y = ax² + bx + c
• Accounts for detector saturation or non-ideal chemical equilibria at high analyte concentrations.

3. Exponential Model:
y = a · e^(bx)
• Models enzyme kinetics, bacterial growth, or logarithmic optical attenuation.

4. Logarithmic Transformations (Log10):
• Used for orders-of-magnitude dynamic range or power-law responses.""",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    )
                }
                item {
                    Text(
                        text = "Practical Lab Guidelines",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Always blank the instrument against the solvent/matrix. Target an R² ≥ 0.99 for quantitative bioassays. Ensure unknown responses fall within the lower and upper limits of the standard curve (avoid dangerous extrapolation outside the calibrated dynamic range).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                item { Spacer(modifier = Modifier.height(32.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FitTypeDropdown(
    selectedType: FitType,
    onTypeSelected: (FitType) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = "${selectedType.displayName} (${selectedType.formulaTemplate})",
            onValueChange = {},
            readOnly = true,
            label = { Text("Regression Model (Fit Type)") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
                .testTag("dropdown_fit_type")
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            FitType.entries.forEach { fit ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(text = fit.displayName, fontWeight = FontWeight.Bold)
                            Text(
                                text = fit.formulaTemplate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        onTypeSelected(fit)
                        expanded = false
                    },
                    modifier = Modifier.testTag("fit_type_option_${fit.name.lowercase()}")
                )
            }
        }
    }
}
