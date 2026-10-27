package com.example.ui.calculators.multitimer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabTimerScreen(
    onBack: () -> Unit,
    viewModel: LabTimerViewModel = viewModel()
) {
    val timers by viewModel.timers.collectAsStateWithLifecycle()
    val currentTimeMs by viewModel.currentTimeMs.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Custom presets state (in seconds), backed by SharedPreferences for persistence across restarts
    val prefs = remember { context.getSharedPreferences("lab_multi_timer_prefs", Context.MODE_PRIVATE) }
    val userPresets = remember {
        mutableStateListOf(60L, 300L, 900L, 1800L).apply {
            val saved = prefs.getString("user_presets", null)
            if (saved != null) {
                val parsed = saved.split(",").mapNotNull { it.trim().toLongOrNull() }
                clear()
                addAll(parsed)
            }
        }
    }

    fun persistPresets() {
        prefs.edit().putString("user_presets", userPresets.joinToString(",")).apply()
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) {}
        LaunchedEffect(Unit) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Multi-Timer") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { shareAllTimers(context, timers, currentTimeMs) },
                        enabled = timers.isNotEmpty()
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share All Timers")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Timer")
            }
        }
    ) { padding ->
        if (timers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No active timers.\nTap + to add one.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(timers, key = { it.id }) { timer ->
                    TimerRowItem(
                        timer = timer,
                        currentTimeMs = currentTimeMs,
                        onStart = { viewModel.startTimer(timer) },
                        onPause = { viewModel.pauseTimer(timer) },
                        onDismissAlarm = { viewModel.dismissAlarm(timer) },
                        onReset = { viewModel.resetTimer(timer) },
                        onDelete = { viewModel.deleteTimer(timer) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddTimerDialog(
            userPresets = userPresets,
            onPresetsChanged = { persistPresets() },
            onDismiss = { showAddDialog = false },
            onAdd = { title, durationMs, displayUnit ->
                viewModel.addTimer(title, durationMs, displayUnit)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun TimerRowItem(
    timer: TimerEntity,
    currentTimeMs: Long,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onDismissAlarm: () -> Unit = {},
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    val activelyRinging = timer.isRinging || timer.state == TimerState.RINGING

    val displayMs = when {
        activelyRinging -> 0L
        timer.state == TimerState.RUNNING && timer.targetEndTimeMs != null ->
            max(0L, timer.targetEndTimeMs - currentTimeMs)
        else -> timer.remainingDurationMs
    }

    val progress = if (timer.totalDurationMs > 0) {
        displayMs.toFloat() / timer.totalDurationMs.toFloat()
    } else 0f

    val color = when {
        activelyRinging -> MaterialTheme.colorScheme.error
        timer.state == TimerState.RUNNING -> MaterialTheme.colorScheme.primary
        timer.state == TimerState.FINISHED -> MaterialTheme.colorScheme.onSurfaceVariant
        timer.state == TimerState.IDLE -> if (displayMs == 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        timer.state == TimerState.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusText = when {
        activelyRinging -> "Ringing! — Time's Up"
        timer.state == TimerState.RUNNING -> "Running (${timer.displayUnit.label})"
        timer.state == TimerState.PAUSED -> "Paused (${timer.displayUnit.label})"
        timer.state == TimerState.FINISHED -> "Completed"
        else -> if (displayMs == 0L) "Completed" else "Idle (${timer.displayUnit.label})"
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = if (activelyRinging) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.error)
        } else {
            CardDefaults.outlinedCardBorder()
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Top Section: Full-Width Header & Status
                Text(
                    text = timer.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (activelyRinging) FontWeight.Bold else FontWeight.Normal,
                    color = color,
                    modifier = Modifier.fillMaxWidth()
                )

                // Bottom Section: Timer Countdown (Left) & Controls (Right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatCountdownByUnit(displayMs, timer.displayUnit),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )

                    if (activelyRinging) {
                        Button(
                            onClick = onDismissAlarm,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            modifier = Modifier.padding(start = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsOff,
                                contentDescription = "Stop Alarm",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Stop Alarm",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (timer.state == TimerState.RUNNING) {
                                FilledTonalIconButton(
                                    onClick = onPause,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Pause,
                                        contentDescription = "Pause",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                FilledTonalIconButton(
                                    onClick = onStart,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Start",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            OutlinedIconButton(
                                onClick = onReset,
                                enabled = timer.state != TimerState.IDLE,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Progress Bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = color,
                trackColor = color.copy(alpha = 0.2f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddTimerDialog(
    userPresets: SnapshotStateList<Long>,
    onPresetsChanged: () -> Unit = {},
    onDismiss: () -> Unit,
    onAdd: (String, Long, TimerDisplayUnit) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var durationInput by remember { mutableStateOf("") }
    var selectedUnit by remember { mutableStateOf(TimerDisplayUnit.MINUTES) }
    var presetToDelete by remember { mutableStateOf<Long?>(null) }

    val totalDurationMs = remember(durationInput, selectedUnit) {
        val value = durationInput.toDoubleOrNull() ?: 0.0
        if (value > 0.0) {
            kotlin.math.round(value * selectedUnit.toMillisFactor).toLong()
        } else {
            0L
        }
    }

    val currentInputTotalSeconds = totalDurationMs / 1000L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "New Timer",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Timer Name (e.g. Sample A)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Quick Presets (long-press to delete)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (userPresets.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(userPresets, key = { it }) { presetSeconds ->
                            val isSelected = currentInputTotalSeconds == presetSeconds && presetSeconds > 0L
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .combinedClickable(
                                        onClick = {
                                            when {
                                                presetSeconds >= 3600L && presetSeconds % 1800L == 0L -> {
                                                    selectedUnit = TimerDisplayUnit.HOURS
                                                    val hVal = presetSeconds / 3600.0
                                                    durationInput = if (hVal % 1.0 == 0.0) {
                                                        hVal.toLong().toString()
                                                    } else {
                                                        String.format(Locale.US, "%.2f", hVal).trimEnd('0').trimEnd('.')
                                                    }
                                                }
                                                presetSeconds >= 60L && presetSeconds % 30L == 0L -> {
                                                    selectedUnit = TimerDisplayUnit.MINUTES
                                                    val mVal = presetSeconds / 60.0
                                                    durationInput = if (mVal % 1.0 == 0.0) {
                                                        mVal.toLong().toString()
                                                    } else {
                                                        String.format(Locale.US, "%.1f", mVal)
                                                    }
                                                }
                                                else -> {
                                                    selectedUnit = TimerDisplayUnit.SECONDS
                                                    durationInput = presetSeconds.toString()
                                                }
                                            }
                                        },
                                        onLongClick = {
                                            presetToDelete = presetSeconds
                                        }
                                    )
                            ) {
                                Text(
                                    text = formatPresetLabel(presetSeconds),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No saved presets. Enter a duration below and tap '+ Save as Preset'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Single Duration Input Field (supports decimals like 1.5)
                OutlinedTextField(
                    value = durationInput,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                            durationInput = input
                        }
                    },
                    label = { Text("Duration") },
                    placeholder = {
                        Text(
                            when (selectedUnit) {
                                TimerDisplayUnit.HOURS -> "e.g., 1.5"
                                TimerDisplayUnit.MINUTES -> "e.g., 90.0"
                                TimerDisplayUnit.SECONDS -> "e.g., 5400"
                            }
                        )
                    },
                    trailingIcon = {
                        Text(
                            text = selectedUnit.suffix,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Display & Input Unit:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Unit Selector Row of 3 FilterChips: Hours (h), Minutes (m), Seconds (s)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimerDisplayUnit.entries.forEach { unit ->
                        val isSelected = selectedUnit == unit
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedUnit = unit },
                            label = {
                                Text(
                                    text = unit.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        if (currentInputTotalSeconds > 0L && !userPresets.contains(currentInputTotalSeconds)) {
                            userPresets.add(currentInputTotalSeconds)
                            onPresetsChanged()
                        }
                    },
                    enabled = currentInputTotalSeconds > 0L && !userPresets.contains(currentInputTotalSeconds),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ Save as Preset")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (totalDurationMs > 0L) {
                        onAdd(
                            title.ifBlank { "Timer" },
                            totalDurationMs,
                            selectedUnit
                        )
                    }
                },
                enabled = totalDurationMs > 0L
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    // Confirmation dialog for long-press preset deletion
    presetToDelete?.let { targetPreset ->
        AlertDialog(
            onDismissRequest = { presetToDelete = null },
            title = { Text("Delete Preset") },
            text = {
                Text("Remove the \"${formatPresetLabel(targetPreset)}\" preset from your saved list?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        userPresets.remove(targetPreset)
                        onPresetsChanged()
                        presetToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { presetToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

fun formatPresetLabel(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    val parts = mutableListOf<String>()
    if (h > 0) parts.add("${h}h")
    if (m > 0) parts.add("${m}m")
    if (s > 0 || parts.isEmpty()) parts.add("${s}s")
    return parts.joinToString(" ")
}

/**
 * Formats the remaining milliseconds mathematically based on the timer's saved [TimerDisplayUnit].
 * Quantizes to whole seconds so the UI dynamically updates every second:
 * - SECONDS: integer with 's' suffix (e.g., "5400 s")
 * - MINUTES: decimal with 1 or 2 decimal places and 'm' suffix (e.g., "90.0 m" or "89.98 m")
 * - HOURS: decimal with 2 decimal places and 'h' suffix (e.g., "1.50 h")
 */
fun formatCountdownByUnit(ms: Long, displayUnit: TimerDisplayUnit): String {
    val remainingSeconds = if (ms <= 0L) 0L else kotlin.math.ceil(ms / 1000.0).toLong()
    return when (displayUnit) {
        TimerDisplayUnit.SECONDS -> "${remainingSeconds} s"
        TimerDisplayUnit.MINUTES -> {
            val minutes = remainingSeconds / 60.0
            if (remainingSeconds % 6L == 0L) {
                String.format(Locale.US, "%.1f m", minutes)
            } else {
                String.format(Locale.US, "%.2f m", minutes)
            }
        }
        TimerDisplayUnit.HOURS -> {
            val hours = remainingSeconds / 3600.0
            String.format(Locale.US, "%.2f h", hours)
        }
    }
}

private fun shareAllTimers(context: Context, timers: List<TimerEntity>, currentTimeMs: Long) {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    val dateStr = sdf.format(Date())

    val sb = StringBuilder()
    sb.append("# Lab Timers Summary\n")
    sb.append("Generated on: $dateStr\n\n")

    timers.forEach { timer ->
        val displayMs = if (timer.state == TimerState.RUNNING && timer.targetEndTimeMs != null) {
            max(0L, timer.targetEndTimeMs - currentTimeMs)
        } else {
            timer.remainingDurationMs
        }
        val statusText = when {
            timer.isRinging || timer.state == TimerState.RINGING -> "Ringing"
            timer.state == TimerState.RUNNING -> "Running"
            timer.state == TimerState.PAUSED -> "Paused"
            timer.state == TimerState.FINISHED -> "Completed"
            else -> if (displayMs == 0L) "Completed" else "Idle"
        }
        val currentFormatted = formatCountdownByUnit(displayMs, timer.displayUnit)
        val totalFormatted = formatCountdownByUnit(timer.totalDurationMs, timer.displayUnit)
        sb.append("- ${timer.title}: $statusText - $currentFormatted / $totalFormatted\n")
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Lab Timers Summary")
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(intent, "Share All Timers"))
}
