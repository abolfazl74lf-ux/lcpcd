package com.example.ui.audiologger

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.VoicePairLogEntity

@Composable
fun KeepScreenOn(keepOn: Boolean) {
    val context = LocalContext.current
    DisposableEffect(keepOn) {
        val window = (context as? Activity)?.window
        if (keepOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DualVoiceLoggerScreen(
    onBack: () -> Unit,
    viewModel: DualVoiceLoggerViewModel = viewModel()
) {
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val activeRecording by viewModel.activeRecording.collectAsStateWithLifecycle()
    val activePlaying by viewModel.activePlaying.collectAsStateWithLifecycle()
    val dictationStatus by viewModel.dictationStatus.collectAsStateWithLifecycle()
    
    val listState = rememberLazyListState()
    
    val context = LocalContext.current
    var hasRecordPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasRecordPermission = isGranted
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportAllAsZip(uri)
        }
    }

    var logToDelete by remember { mutableStateOf<VoicePairLogEntity?>(null) }
    
    val isDictationActive = dictationStatus.state != DictationState.IDLE
    KeepScreenOn(keepOn = isDictationActive)

    LaunchedEffect(dictationStatus.currentIndex, dictationStatus.state) {
        if (isDictationActive && dictationStatus.state != DictationState.PAUSED) {
            if (logs.isNotEmpty() && dictationStatus.currentIndex < logs.size) {
                listState.animateScrollToItem(dictationStatus.currentIndex)
            }
        }
    }

    if (logToDelete != null) {
        AlertDialog(
            onDismissRequest = { logToDelete = null },
            title = { Text("Delete Pair") },
            text = { Text("Are you sure you want to delete this dual recording? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        logToDelete?.let { viewModel.deletePair(it) }
                        logToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { logToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dual Voice Data Logger") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (isDictationActive) {
                            viewModel.stopDictation()
                        } else {
                            viewModel.startDictation()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Headphones,
                            contentDescription = "Sequential Review",
                            tint = if (isDictationActive) MaterialTheme.colorScheme.primary else LocalContentColor.current
                        )
                    }
                    IconButton(onClick = { 
                        exportLauncher.launch("dual_voice_logs_${System.currentTimeMillis()}.zip") 
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Export")
                    }
                }
            )
        },
        floatingActionButton = {
            if (!isDictationActive) {
                FloatingActionButton(onClick = { viewModel.addNewEmptyPair() }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Pair")
                }
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = isDictationActive,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                DictationControllerBar(
                    status = dictationStatus,
                    totalLogs = logs.size,
                    onPauseResume = { 
                        if (dictationStatus.state == DictationState.PAUSED) viewModel.resumeDictation() 
                        else viewModel.pauseDictation() 
                    },
                    onSkipNext = { viewModel.skipToNext() },
                    onSkipPrev = { viewModel.skipToPrevious() },
                    onReplayRow = { viewModel.replayCurrentRow() },
                    onStop = { viewModel.stopDictation() },
                    onSpeedChange = { viewModel.setPlaybackSpeed(it) },
                    onDelayChange = { viewModel.setInterRowDelay(it) }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = if (isDictationActive) 100.dp else 80.dp)
        ) {
            itemsIndexed(logs, key = { _, it -> it.id }) { index, log ->
                val isRowActive = isDictationActive && dictationStatus.currentIndex == index
                
                val cardElevation by animateFloatAsState(if (isRowActive) 8f else 2f, label = "cardElevation")
                val borderColor by animateColorAsState(
                    targetValue = if (isRowActive) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = tween(500),
                    label = "borderColor"
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            BorderStroke(if (isRowActive) 2.dp else 0.dp, borderColor),
                            shape = CardDefaults.shape
                        ),
                    elevation = CardDefaults.cardElevation(defaultElevation = cardElevation.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isRowActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "#${index + 1} - Sample Log",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isRowActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!isDictationActive) {
                                IconButton(onClick = { logToDelete = log }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Pair",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        // Section 1: Label / ID
                        val isLabelPlayingDict = isRowActive && dictationStatus.state == DictationState.PLAYING_LABEL
                        VoiceControlRow(
                            title = "Tag / ID",
                            icon = Icons.Default.Info,
                            durationMs = log.labelDurationMs,
                            hasAudio = log.labelAudioPath != null,
                            isRecording = activeRecording?.logId == log.id && activeRecording?.type == VoiceType.LABEL,
                            isPlaying = (activePlaying?.logId == log.id && activePlaying?.type == VoiceType.LABEL) || isLabelPlayingDict,
                            isDictationActive = isDictationActive,
                            isDictationTarget = isLabelPlayingDict,
                            onRecordClick = {
                                if (activeRecording?.logId == log.id && activeRecording?.type == VoiceType.LABEL) {
                                    viewModel.stopRecording(log.id, VoiceType.LABEL)
                                } else {
                                    if (hasRecordPermission) {
                                        viewModel.startRecording(log.id, VoiceType.LABEL)
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            onPlayClick = {
                                if (activePlaying?.logId == log.id && activePlaying?.type == VoiceType.LABEL) {
                                    viewModel.stopPlaying()
                                } else if (log.labelAudioPath != null) {
                                    viewModel.startPlaying(log.labelAudioPath, log.id, VoiceType.LABEL)
                                }
                            }
                        )

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                        // Section 2: Measurement / Data
                        val isDataPlayingDict = isRowActive && dictationStatus.state == DictationState.PLAYING_DATA
                        VoiceControlRow(
                            title = "Measurement / Data",
                            icon = Icons.Default.LibraryMusic,
                            durationMs = log.dataDurationMs,
                            hasAudio = log.dataAudioPath != null,
                            isRecording = activeRecording?.logId == log.id && activeRecording?.type == VoiceType.DATA,
                            isPlaying = (activePlaying?.logId == log.id && activePlaying?.type == VoiceType.DATA) || isDataPlayingDict,
                            isDictationActive = isDictationActive,
                            isDictationTarget = isDataPlayingDict,
                            onRecordClick = {
                                if (activeRecording?.logId == log.id && activeRecording?.type == VoiceType.DATA) {
                                    viewModel.stopRecording(log.id, VoiceType.DATA)
                                } else {
                                    if (hasRecordPermission) {
                                        viewModel.startRecording(log.id, VoiceType.DATA)
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            onPlayClick = {
                                if (activePlaying?.logId == log.id && activePlaying?.type == VoiceType.DATA) {
                                    viewModel.stopPlaying()
                                } else if (log.dataAudioPath != null) {
                                    viewModel.startPlaying(log.dataAudioPath, log.id, VoiceType.DATA)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceControlRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    durationMs: Long,
    hasAudio: Boolean,
    isRecording: Boolean,
    isPlaying: Boolean,
    isDictationActive: Boolean,
    isDictationTarget: Boolean,
    onRecordClick: () -> Unit,
    onPlayClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icon & Label Badge
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            
            val scale by animateFloatAsState(
                targetValue = if (isDictationTarget) 1.2f else 1.0f,
                animationSpec = if (isDictationTarget) infiniteRepeatable(
                    animation = tween(800, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ) else tween(0),
                label = "iconScale"
            )
            
            val iconBgColor by animateColorAsState(
                targetValue = if (isDictationTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                label = "iconBg"
            )
            
            val iconColor by animateColorAsState(
                targetValue = if (isDictationTarget) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                label = "iconColor"
            )

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isDictationTarget) FontWeight.Bold else FontWeight.Medium,
                color = if (isDictationTarget) MaterialTheme.colorScheme.primary else Color.Unspecified
            )
        }

        // Duration Display
        Text(
            text = formatDuration(durationMs),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )

        // Actions
        val micTint by animateColorAsState(
            targetValue = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            animationSpec = if (isRecording) infiniteRepeatable(
                animation = tween(500, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ) else tween(0),
            label = "MicTint"
        )

        if (!isDictationActive) {
            IconButton(onClick = onRecordClick) {
                Icon(
                    imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = if (isRecording) "Stop Recording" else "Record Audio",
                    tint = micTint
                )
            }
    
            IconButton(
                onClick = onPlayClick,
                enabled = hasAudio || isPlaying
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Stop Playback" else "Play Audio",
                    tint = if (isPlaying) Color(0xFF4CAF50) else LocalContentColor.current
                )
            }
        } else if (isPlaying) {
             Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Playing",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Composable
fun DictationControllerBar(
    status: DictationStatus,
    totalLogs: Int,
    onPauseResume: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onReplayRow: () -> Unit,
    onStop: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onDelayChange: (Int) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 8.dp,
        shadowElevation = 16.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reviewing Sample ${status.currentIndex + 1} of $totalLogs",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                
                val statusText = when(status.state) {
                    DictationState.PLAYING_LABEL -> "Playing Tag 🔊"
                    DictationState.PLAYING_DATA -> "Playing Measurement 📊"
                    DictationState.PAUSE_BETWEEN -> "Processing..."
                    DictationState.PAUSE_AFTER_ROW -> "Waiting for typing ⏳ (${status.countdownMs/1000}s)"
                    DictationState.PAUSED -> "Paused ⏸️"
                    else -> "Ready"
                }
                
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onSkipPrev) {
                    Icon(Icons.Default.SkipPrevious, "Previous")
                }
                IconButton(onClick = onReplayRow) {
                    Icon(Icons.Default.Replay, "Replay Row")
                }
                
                FloatingActionButton(
                    onClick = onPauseResume,
                    modifier = Modifier.size(56.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = if (status.state == DictationState.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = "Pause/Resume"
                    )
                }
                
                IconButton(onClick = onSkipNext) {
                    Icon(Icons.Default.SkipNext, "Next")
                }
                IconButton(onClick = onStop) {
                    Icon(Icons.Default.Close, "Stop Review")
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Speed Selector
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    val speeds = listOf(0.8f, 1.0f, 1.25f, 1.5f)
                    val nextSpeed = speeds[(speeds.indexOf(status.playbackSpeed) + 1) % speeds.size]
                    TextButton(
                        onClick = { onSpeedChange(nextSpeed) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("${status.playbackSpeed}x")
                    }
                }
                
                // Delay Selector
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    val delays = listOf(2, 4, 6)
                    val currentDelayS = (status.interRowDelayMs / 1000).toInt()
                    val nextDelay = delays[(delays.indexOf(currentDelayS).coerceAtLeast(0) + 1) % delays.size]
                    TextButton(
                        onClick = { onDelayChange(nextDelay) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Gap: ${currentDelayS}s")
                    }
                }
            }
        }
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0) return "0:00"
    val seconds = (ms / 1000).toInt()
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return String.format(java.util.Locale.US, "%d:%02d", minutes, remainingSeconds)
}
