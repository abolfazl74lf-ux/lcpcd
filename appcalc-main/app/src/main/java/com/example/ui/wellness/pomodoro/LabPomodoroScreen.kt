package com.example.ui.wellness.pomodoro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val SagePrimary = Color(0xFF2E7D6E)
private val SageContainer = Color(0xFFE2EFE9)
private val CoralBreak = Color(0xFFE07A5F)
private val AlertAmber = Color(0xFFD97706)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabPomodoroScreen(
    viewModel: LabPomodoroViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showCustomIncubationDialog by remember { mutableStateOf(false) }
    var customMinutesInput by remember { mutableStateOf("45") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Lab Pomodoro & Incubation",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            "Sync Focus Sprints with Bench Protocols",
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
                    IconButton(onClick = { viewModel.resetPomodoro() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset Pomodoro")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Incubation Alert Banner (if completed)
            uiState.incubationAlertMessage?.let { alert ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AlertAmber)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Bench Incubation Alert",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF92400E)
                                )
                                Text(alert, fontSize = 13.sp, color = Color(0xFF78350F))
                            }
                            IconButton(onClick = { viewModel.dismissIncubationAlert() }) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = Color(0xFF92400E))
                            }
                        }
                    }
                }
            }

            // Mode Selector Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PomodoroMode.values().forEach { mode ->
                        val selected = uiState.currentMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) SagePrimary else Color.Transparent)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = { viewModel.selectMode(mode) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = mode.title,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Primary Pomodoro Display Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SageContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val minutes = uiState.totalSecondsRemaining / 60
                        val seconds = uiState.totalSecondsRemaining % 60
                        val timeFormatted = String.format("%02d:%02d", minutes, seconds)
                        val progress = if (uiState.initialTotalSeconds > 0) {
                            uiState.totalSecondsRemaining.toFloat() / uiState.initialTotalSeconds.toFloat()
                        } else 0f

                        Text(
                            text = uiState.currentMode.title.uppercase(),
                            letterSpacing = 1.5.sp,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SagePrimary
                        )

                        Spacer(Modifier.height(16.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(200.dp)
                        ) {
                            CircularProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxSize(),
                                color = if (uiState.currentMode == PomodoroMode.FOCUS) SagePrimary else CoralBreak,
                                trackColor = Color.White.copy(alpha = 0.6f),
                                strokeWidth = 10.dp
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = timeFormatted,
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1B4332)
                                )
                                Text(
                                    text = when (uiState.timerStatus) {
                                        TimerStatus.RUNNING -> "In Progress"
                                        TimerStatus.PAUSED -> "Paused"
                                        TimerStatus.COMPLETED -> "Session Complete!"
                                        TimerStatus.IDLE -> "Ready"
                                    },
                                    fontSize = 13.sp,
                                    color = Color(0xFF2D6A4F)
                                )
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        // Control Buttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.addFiveMinutes() },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+5m")
                            }

                            if (uiState.timerStatus == TimerStatus.RUNNING) {
                                FilledTonalButton(
                                    onClick = { viewModel.pausePomodoro() },
                                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = SagePrimary, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.Pause, contentDescription = "Pause")
                                    Spacer(Modifier.width(8.dp))
                                    Text("Pause", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.startPomodoro() },
                                    colors = ButtonDefaults.buttonColors(containerColor = SagePrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Start")
                                    Spacer(Modifier.width(8.dp))
                                    Text("Start Focus", fontWeight = FontWeight.Bold)
                                }
                            }

                            IconButton(
                                onClick = { viewModel.skipSession() },
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(Color.White.copy(alpha = 0.6f), CircleShape)
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Skip", tint = SagePrimary)
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Cycle tracker dots
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Daily Completed Cycles:",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            (1..4).forEach { index ->
                                val active = uiState.completedSessions % 4 >= index || (uiState.completedSessions > 0 && uiState.completedSessions % 4 == 0)
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (active) SagePrimary else Color.White)
                                )
                            }
                            Text(
                                "(${uiState.completedSessions} total)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SagePrimary
                            )
                        }
                    }
                }
            }

            // Section 2: Bench Incubation Sync (The Lab Component!)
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Science, contentDescription = null, tint = SagePrimary)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "Parallel Bench Incubation",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        "Track an active wet-lab protocol while in focus",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.incubationEnabled,
                                onCheckedChange = { viewModel.toggleIncubation(it) }
                            )
                        }

                        AnimatedVisibility(visible = uiState.incubationEnabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    "Select Incubation Protocol:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(INCUBATION_PRESETS) { preset ->
                                        val isSelected = uiState.selectedIncubationName == preset.name
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.setIncubationPreset(preset) },
                                            label = { Text("${preset.name} (${preset.durationMinutes}m)") }
                                        )
                                    }
                                    item {
                                        AssistChip(
                                            onClick = { showCustomIncubationDialog = true },
                                            label = { Text("+ Custom Min") },
                                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                    }
                                }

                                // Incubation active status display
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                uiState.selectedIncubationName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            val incMinutes = uiState.incubationSecondsRemaining / 60
                                            val incSeconds = uiState.incubationSecondsRemaining % 60
                                            Text(
                                                text = String.format("%02d:%02d remaining", incMinutes, incSeconds),
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (uiState.incubationStatus == TimerStatus.RUNNING) SagePrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (uiState.incubationStatus == TimerStatus.RUNNING) {
                                                IconButton(onClick = { viewModel.pauseIncubation() }) {
                                                    Icon(Icons.Default.Pause, contentDescription = "Pause", tint = SagePrimary)
                                                }
                                            } else {
                                                IconButton(onClick = { viewModel.startIncubation() }) {
                                                    Icon(Icons.Default.PlayArrow, contentDescription = "Start", tint = SagePrimary)
                                                }
                                            }
                                            IconButton(onClick = { viewModel.resetIncubation() }) {
                                                Icon(Icons.Default.Refresh, contentDescription = "Reset")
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

    if (showCustomIncubationDialog) {
        AlertDialog(
            onDismissRequest = { showCustomIncubationDialog = false },
            title = { Text("Set Custom Incubation") },
            text = {
                OutlinedTextField(
                    value = customMinutesInput,
                    onValueChange = { customMinutesInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Duration in Minutes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val min = customMinutesInput.toIntOrNull() ?: 30
                        viewModel.setCustomIncubationMinutes(min)
                        showCustomIncubationDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SagePrimary)
                ) {
                    Text("Set Timer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomIncubationDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
