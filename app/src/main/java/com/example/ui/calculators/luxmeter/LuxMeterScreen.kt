package com.example.ui.calculators.luxmeter

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.LuxMeasurementEntity
import com.example.ui.calculators.luxmeter.export.LuxExporter
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LuxMeterScreen(
    onBack: () -> Unit,
    viewModel: LuxMeterViewModel = viewModel()
) {
    val measurements by viewModel.savedMeasurements.collectAsStateWithLifecycle()
    val luxValue by viewModel.lux.collectAsStateWithLifecycle()
    val footCandle by viewModel.footCandle.collectAsStateWithLifecycle()
    val ev by viewModel.ev.collectAsStateWithLifecycle()
    val category by viewModel.category.collectAsStateWithLifecycle()
    val hasSensor by viewModel.hasSensor.collectAsStateWithLifecycle()

    // Continuous Logger ForegroundService states
    val isLogging by LuxLoggerService.isLogging.collectAsStateWithLifecycle()
    val recordedPoints by LuxLoggerService.recordedPoints.collectAsStateWithLifecycle()
    val elapsedSeconds by LuxLoggerService.elapsedSeconds.collectAsStateWithLifecycle()
    val completedCsvReport by LuxLoggerService.completedCsvReport.collectAsStateWithLifecycle()

    // Dual Tab state: 0 = "Spot Check", 1 = "Continuous Logger"
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Spot Check", "Continuous Logger")

    // Continuous Logger configuration states (Long seconds for full custom precision)
    var selectedIntervalSec by remember { mutableLongStateOf(5L) }
    var selectedDurationSec by remember { mutableLongStateOf(0L) } // 0L = Manual Stop
    var lastExportedCsv by remember { mutableStateOf<String?>(null) }

    var showSaveDialog by remember { mutableStateOf(false) }
    var sampleTitle by remember { mutableStateOf("") }

    var editingMeasurement by remember { mutableStateOf<LuxMeasurementEntity?>(null) }
    var tempRenameTitle by remember { mutableStateOf("") }

    val context = LocalContext.current
    var csvContentToExport by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        uri?.let { targetUri ->
            try {
                context.contentResolver.openOutputStream(targetUri)?.use { outputStream ->
                    outputStream.write(csvContentToExport.toByteArray())
                }
                Toast.makeText(context, "CSV Exported Successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export Failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Optional notification permission for Android 13+ foreground status bar */ }

    // Automatically trigger CSV save dialog upon session completion
    LaunchedEffect(completedCsvReport) {
        val report = completedCsvReport
        if (!report.isNullOrEmpty()) {
            lastExportedCsv = report
            csvContentToExport = report
            LuxLoggerService.clearCompletedCsvReport()
            exportLauncher.launch("Lux_Log_Report.csv")
        }
    }

    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        view.keepScreenOn = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.startListening()
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.stopListening()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            view.keepScreenOn = false
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopListening()
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Measurement") },
            text = {
                OutlinedTextField(
                    value = sampleTitle,
                    onValueChange = { sampleTitle = it },
                    label = { Text("Sample Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveCurrentReading(sampleTitle)
                        sampleTitle = ""
                        showSaveDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (editingMeasurement != null) {
        AlertDialog(
            onDismissRequest = { editingMeasurement = null },
            title = { Text("Rename Measurement") },
            text = {
                OutlinedTextField(
                    value = tempRenameTitle,
                    onValueChange = { tempRenameTitle = it },
                    label = { Text("Sample Title") },
                    placeholder = { Text("Enter sample title...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val currentItem = editingMeasurement
                        if (currentItem != null && tempRenameTitle.isNotBlank()) {
                            viewModel.updateMeasurementTitle(currentItem.id, tempRenameTitle)
                        }
                        editingMeasurement = null
                    },
                    enabled = tempRenameTitle.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMeasurement = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lux Meter") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (measurements.isNotEmpty() && selectedTabIndex == 0) {
                        var expanded by remember { mutableStateOf(false) }

                        Box {
                            IconButton(onClick = { expanded = true }) {
                                Icon(Icons.Default.Share, contentDescription = "Export")
                            }
                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Share as Text") },
                                    onClick = {
                                        expanded = false
                                        val text = LuxExporter.formatAsText(measurements)
                                        LuxExporter.shareText(context, text)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export CSV") },
                                    onClick = {
                                        expanded = false
                                        val csvContent = LuxExporter.generateCsvString(measurements)
                                        csvContentToExport = csvContent
                                        exportLauncher.launch("LuxMeter_Export_${System.currentTimeMillis()}.csv")
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Dual-Mode TabRow at the top of the screen
            TabRow(
                selectedTabIndex = selectedTabIndex,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lux_meter_tab_row")
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("lux_tab_$index")
                    )
                }
            }

            if (!hasSensor) {
                Text(
                    text = "No Light Sensor detected on this device.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 64.dp, start = 16.dp, end = 16.dp)
                )
            } else if (selectedTabIndex == 0) {
                // TAB 0: Spot Check Mode
                SpotCheckTabContent(
                    luxValue = luxValue,
                    footCandle = footCandle,
                    ev = ev,
                    category = category,
                    measurements = measurements,
                    onSaveClick = { showSaveDialog = true },
                    onRenameClick = { measurement ->
                        editingMeasurement = measurement
                        tempRenameTitle = measurement.title
                    },
                    onDeleteClick = { id -> viewModel.deleteMeasurement(id) }
                )
            } else {
                // TAB 1: Continuous Time-Lapse Data Logger Mode
                ContinuousLoggerTabContent(
                    luxValue = luxValue,
                    footCandle = footCandle,
                    ev = ev,
                    category = category,
                    isLogging = isLogging,
                    recordedPoints = recordedPoints,
                    elapsedSeconds = elapsedSeconds,
                    selectedIntervalSec = selectedIntervalSec,
                    onIntervalSelected = { selectedIntervalSec = it },
                    selectedDurationSec = selectedDurationSec,
                    onDurationSelected = { selectedDurationSec = it },
                    lastExportedCsv = lastExportedCsv,
                    onStartLogging = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        LuxLoggerService.startLogging(
                            context = context,
                            intervalSeconds = selectedIntervalSec,
                            durationSeconds = selectedDurationSec
                        )
                    },
                    onStopLogging = {
                        LuxLoggerService.stopLogging(context)
                    },
                    onSaveCsvReport = { csv ->
                        csvContentToExport = csv
                        exportLauncher.launch("Lux_Log_Report.csv")
                    },
                    onShareCsvReport = { csv ->
                        try {
                            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
                            val file = File(exportsDir, "Lux_Log_Report.csv")
                            FileWriter(file).use { it.write(csv) }
                            LuxExporter.shareFile(context, file)
                        } catch (e: Exception) {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_SUBJECT, "Lux_Log_Report.csv")
                                putExtra(Intent.EXTRA_TEXT, csv)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Lux Log CSV"))
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SpotCheckTabContent(
    luxValue: Float,
    footCandle: Float,
    ev: Float,
    category: String,
    measurements: List<LuxMeasurementEntity>,
    onSaveClick: () -> Unit,
    onRenameClick: (LuxMeasurementEntity) -> Unit,
    onDeleteClick: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
    ) {
        item {
            Text(
                text = String.format(Locale.US, "%.1f lx", luxValue),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = category,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Foot-candle (fc)", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            String.format(Locale.US, "%.2f", footCandle),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Exposure Value (EV)", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            String.format(Locale.US, "%.2f", ev),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onSaveClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_measurement_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Measurement")
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        if (measurements.isNotEmpty()) {
            item {
                Text(
                    text = "Saved Measurements",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )
            }

            items(measurements, key = { it.id }) { measurement ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = measurement.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onRenameClick(measurement) }
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onRenameClick(measurement) }) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Rename",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteClick(measurement.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        Text(
                            text = String.format(Locale.US, "%.1f lx • %s", measurement.lux, measurement.category),
                            style = MaterialTheme.typography.bodyLarge
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "fc: ${String.format(Locale.US, "%.2f", measurement.footCandle)} | EV: ${String.format(Locale.US, "%.2f", measurement.exposureValue)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val formattedTime = remember(measurement.timestamp) {
                            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
                                .withZone(ZoneId.systemDefault())
                                .format(Instant.ofEpochMilli(measurement.timestamp))
                        }
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinuousLoggerTabContent(
    luxValue: Float,
    footCandle: Float,
    ev: Float,
    category: String,
    isLogging: Boolean,
    recordedPoints: List<LuxDataPoint>,
    elapsedSeconds: Long,
    selectedIntervalSec: Long,
    onIntervalSelected: (Long) -> Unit,
    selectedDurationSec: Long,
    onDurationSelected: (Long) -> Unit,
    lastExportedCsv: String?,
    onStartLogging: () -> Unit,
    onStopLogging: () -> Unit,
    onSaveCsvReport: (String) -> Unit,
    onShareCsvReport: (String) -> Unit
) {
    // Custom Time Dialog visibility states
    var showCustomIntervalDialog by remember { mutableStateOf(false) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }

    val intervalOptions = listOf(
        1L to "1s",
        5L to "5s",
        10L to "10s",
        30L to "30s",
        60L to "1m"
    )
    val isCustomInterval = selectedIntervalSec !in intervalOptions.map { it.first }

    val durationOptions = listOf(
        60L to "1m",
        600L to "10m",
        3600L to "1h",
        28800L to "8h",
        86400L to "24h",
        0L to "Manual Stop"
    )
    val isCustomDuration = selectedDurationSec !in durationOptions.map { it.first }

    if (showCustomIntervalDialog) {
        CustomTimeInputDialog(
            title = "Custom Capture Interval",
            subtitle = "Enter exact interval (Hours, Minutes, Seconds)",
            initialTotalSeconds = selectedIntervalSec,
            onDismiss = { showCustomIntervalDialog = false },
            onConfirm = { customSec ->
                onIntervalSelected(customSec.coerceAtLeast(1L))
                showCustomIntervalDialog = false
            }
        )
    }

    if (showCustomDurationDialog) {
        CustomTimeInputDialog(
            title = "Custom Session Duration",
            subtitle = "Enter exact session duration (Hours, Minutes, Seconds)",
            initialTotalSeconds = if (selectedDurationSec > 0L) selectedDurationSec else 300L,
            onDismiss = { showCustomDurationDialog = false },
            onConfirm = { customSec ->
                onDurationSelected(customSec.coerceAtLeast(1L))
                showCustomDurationDialog = false
            }
        )
    }

    val activeGreen = Color(0xFF10B981)
    val stopRed = Color(0xFFEF4444)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
    ) {
        // Live Sensor Readout Header Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f lx", luxValue),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$category • ${String.format(Locale.US, "%.2f fc • %.2f EV", footCandle, ev)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Active Session Live Counter Card (shown while logging)
        if (isLogging) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("active_lux_logging_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.5.dp, activeGreen)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(activeGreen)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "BACKGROUND WAKE-LOCK LOGGER ACTIVE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = activeGreen
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Recorded Data Points",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${recordedPoints.size}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("recorded_points_counter")
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Elapsed Time",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatElapsedDuration(elapsedSeconds),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("elapsed_time_counter")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Screen-off safe: PARTIAL_WAKE_LOCK keeps polling Sensor.TYPE_LIGHT in the background.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Logger Configuration Card (Capture Interval & Session Duration)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Continuous Logger Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Headless illuminance recording with automatic CSV export upon completion",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Capture Interval Selector
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val currentIntervalLabel = intervalOptions.firstOrNull { it.first == selectedIntervalSec }?.second
                            ?: "Custom ${formatCustomHms(selectedIntervalSec)}"
                        Text(
                            text = "Capture Interval (Current: $currentIntervalLabel)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        intervalOptions.forEach { (sec, label) ->
                            FilterChip(
                                selected = selectedIntervalSec == sec,
                                onClick = { if (!isLogging) onIntervalSelected(sec) },
                                enabled = !isLogging,
                                label = { Text(label) },
                                modifier = Modifier.testTag("lux_interval_$label")
                            )
                        }
                        // Custom Interval Button
                        FilterChip(
                            selected = isCustomInterval,
                            onClick = { if (!isLogging) showCustomIntervalDialog = true },
                            enabled = !isLogging,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    if (isCustomInterval) "Custom (${formatCustomHms(selectedIntervalSec)})"
                                    else "Custom"
                                )
                            },
                            modifier = Modifier.testTag("custom_lux_interval_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Session Duration Selector
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val currentDurationLabel = durationOptions.firstOrNull { it.first == selectedDurationSec }?.second
                            ?: "Custom ${formatCustomHms(selectedDurationSec)}"
                        Text(
                            text = "Session Duration (Current: $currentDurationLabel)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        durationOptions.forEach { (durSec, label) ->
                            FilterChip(
                                selected = selectedDurationSec == durSec,
                                onClick = { if (!isLogging) onDurationSelected(durSec) },
                                enabled = !isLogging,
                                label = { Text(label) },
                                modifier = Modifier.testTag("lux_duration_$label")
                            )
                        }
                        // Custom Duration Button
                        FilterChip(
                            selected = isCustomDuration,
                            onClick = { if (!isLogging) showCustomDurationDialog = true },
                            enabled = !isLogging,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    if (isCustomDuration) "Custom (${formatCustomHms(selectedDurationSec)})"
                                    else "Custom"
                                )
                            },
                            modifier = Modifier.testTag("custom_lux_duration_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Prominent START LOGGING / STOP LOGGING Button
                    Button(
                        onClick = {
                            if (isLogging) {
                                onStopLogging()
                            } else {
                                onStartLogging()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLogging) stopRed else MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("toggle_lux_logging_button")
                    ) {
                        Icon(
                            imageVector = if (isLogging) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isLogging) "STOP LOGGING" else "START LOGGING",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }

        // Completed Session CSV Report Card (if a report was just generated)
        if (!lastExportedCsv.isNullOrEmpty() && !isLogging) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Lux Log CSV Report Ready",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Recorded ${recordedPoints.size} data points (Timestamp, Date/Time, Lux, fc, EV).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSaveCsvReport(lastExportedCsv) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save CSV")
                            }
                            OutlinedButton(
                                onClick = { onShareCsvReport(lastExportedCsv) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share CSV")
                            }
                        }
                    }
                }
            }
        }

        // Recent Logged Data Points Stream Preview
        if (recordedPoints.isNotEmpty()) {
            item {
                Text(
                    text = "Logged Data Points (${recordedPoints.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            val recentPoints = recordedPoints.takeLast(15).reversed()
            items(recentPoints, key = { it.timestamp }) { point ->
                val timeStr = remember(point.timestamp) {
                    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(point.timestamp))
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = timeStr,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f lx", point.lux),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = String.format(Locale.US, "%.2f fc • %.2f EV", point.fc, point.ev),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * AlertDialog allowing the user to manually enter custom Hours, Minutes, and Seconds
 * for either Capture Interval or Session Duration.
 */
@Composable
private fun CustomTimeInputDialog(
    title: String,
    subtitle: String,
    initialTotalSeconds: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initHours = (initialTotalSeconds / 3600L).toInt()
    val initMinutes = ((initialTotalSeconds % 3600L) / 60L).toInt()
    val initSeconds = (initialTotalSeconds % 60L).toInt()

    var hoursInput by remember { mutableStateOf(if (initHours > 0) initHours.toString() else "0") }
    var minutesInput by remember { mutableStateOf(if (initMinutes > 0) initMinutes.toString() else "0") }
    var secondsInput by remember { mutableStateOf(if (initSeconds > 0) initSeconds.toString() else "0") }

    val parsedHours = hoursInput.toLongOrNull()?.coerceIn(0L, 99L) ?: 0L
    val parsedMinutes = minutesInput.toLongOrNull()?.coerceIn(0L, 59L) ?: 0L
    val parsedSeconds = secondsInput.toLongOrNull()?.coerceIn(0L, 59L) ?: 0L
    val totalCalculatedSeconds = (parsedHours * 3600L) + (parsedMinutes * 60L) + parsedSeconds

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = hoursInput,
                        onValueChange = { value ->
                            if (value.all { it.isDigit() } && value.length <= 2) {
                                hoursInput = value
                            }
                        },
                        label = { Text("Hours") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_hours_input")
                    )

                    OutlinedTextField(
                        value = minutesInput,
                        onValueChange = { value ->
                            if (value.all { it.isDigit() } && value.length <= 2) {
                                minutesInput = value
                            }
                        },
                        label = { Text("Min") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_minutes_input")
                    )

                    OutlinedTextField(
                        value = secondsInput,
                        onValueChange = { value ->
                            if (value.all { it.isDigit() } && value.length <= 2) {
                                secondsInput = value
                            }
                        },
                        label = { Text("Sec") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_seconds_input")
                    )
                }

                Text(
                    text = "Preview: Custom ${formatCustomHms(totalCalculatedSeconds.coerceAtLeast(1L))}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(totalCalculatedSeconds.coerceAtLeast(1L)) },
                enabled = totalCalculatedSeconds >= 1L,
                modifier = Modifier.testTag("confirm_custom_time_button")
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
