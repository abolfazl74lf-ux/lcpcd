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
            onAdd = { title, duration ->
                viewModel.addTimer(title, duration)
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
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    val displayMs = if (timer.state == TimerState.RUNNING && timer.targetEndTimeMs != null) {
        max(0L, timer.targetEndTimeMs - currentTimeMs)
    } else {
        timer.remainingDurationMs
    }

    val progress = if (timer.totalDurationMs > 0) {
        displayMs.toFloat() / timer.totalDurationMs.toFloat()
    } else 0f

    val color = when (timer.state) {
        TimerState.RUNNING -> MaterialTheme.colorScheme.primary
        TimerState.FINISHED, TimerState.IDLE -> if (displayMs == 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        TimerState.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusText = when (timer.state) {
        TimerState.RUNNING -> "Running"
        TimerState.PAUSED -> "Paused"
        TimerState.FINISHED, TimerState.IDLE -> if (displayMs == 0L) "Completed" else "Idle"
    }

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Column
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = timer.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = color
                    )
                }

                // Center Column
                Text(
                    text = formatTime(displayMs),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                // Right Actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (timer.state == TimerState.RUNNING) {
                        FilledTonalIconButton(onClick = onPause, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause", modifier = Modifier.size(20.dp))
                        }
                    } else {
                        FilledTonalIconButton(onClick = onStart, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Start", modifier = Modifier.size(20.dp))
                        }
                    }

                    OutlinedIconButton(onClick = onReset, enabled = timer.state != TimerState.IDLE, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset", modifier = Modifier.size(20.dp))
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun AddTimerDialog(
    userPresets: SnapshotStateList<Long>,
    onPresetsChanged: () -> Unit = {},
    onDismiss: () -> Unit,
    onAdd: (String, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("") }
    var seconds by remember { mutableStateOf("") }
    var presetToDelete by remember { mutableStateOf<Long?>(null) }

    val currentInputTotalSeconds = remember(hours, minutes, seconds) {
        val h = hours.toLongOrNull() ?: 0L
        val m = minutes.toLongOrNull() ?: 0L
        val s = seconds.toLongOrNull() ?: 0L
        h * 3600 + m * 60 + s
    }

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
                                            val h = presetSeconds / 3600
                                            val m = (presetSeconds % 3600) / 60
                                            val s = presetSeconds % 60
                                            hours = if (h > 0) h.toString() else ""
                                            minutes = if (m > 0) m.toString() else ""
                                            seconds = if (s > 0) s.toString() else ""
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

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = hours,
                        onValueChange = { if (it.length <= 2) hours = it },
                        label = { Text("Hr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minutes,
                        onValueChange = { if (it.length <= 2) minutes = it },
                        label = { Text("Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = seconds,
                        onValueChange = { if (it.length <= 2) seconds = it },
                        label = { Text("Sec") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        val h = hours.toLongOrNull() ?: 0L
                        val m = minutes.toLongOrNull() ?: 0L
                        val s = seconds.toLongOrNull() ?: 0L
                        val totalSeconds = h * 3600 + m * 60 + s
                        if (totalSeconds > 0L && !userPresets.contains(totalSeconds)) {
                            userPresets.add(totalSeconds)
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
                    val h = hours.toLongOrNull() ?: 0L
                    val m = minutes.toLongOrNull() ?: 0L
                    val s = seconds.toLongOrNull() ?: 0L
                    val totalMs = (h * 3600 + m * 60 + s) * 1000
                    if (totalMs > 0) {
                        onAdd(if (title.isBlank()) "Timer" else title, totalMs)
                    }
                },
                enabled = currentInputTotalSeconds > 0L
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

fun formatTime(ms: Long): String {
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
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
        val statusText = when (timer.state) {
            TimerState.RUNNING -> "Running"
            TimerState.PAUSED -> "Paused"
            TimerState.FINISHED, TimerState.IDLE -> if (displayMs == 0L) "Completed" else "Idle"
        }
        sb.append("- ${timer.title}: $statusText - ${formatTime(displayMs)} / ${formatTime(timer.totalDurationMs)}\n")
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Lab Timers Summary")
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(intent, "Share All Timers"))
}
