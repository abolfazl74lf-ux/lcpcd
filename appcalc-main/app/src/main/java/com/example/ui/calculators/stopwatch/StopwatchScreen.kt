package com.example.ui.calculators.stopwatch

import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.Share
import android.content.Intent
import androidx.compose.material.icons.outlined.StarBorder
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor
import androidx.compose.ui.graphics.Color

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopwatchScreen(
    viewModel: StopwatchViewModel,
    onBack: () -> Unit
) {
    val isRunning by viewModel.isRunning.collectAsStateWithLifecycle()
    val globalTickState = viewModel.globalTick.collectAsStateWithLifecycle()
    val subTimers by viewModel.subTimers.collectAsStateWithLifecycle()
    val mainElapsedTime by viewModel.mainElapsedTime.collectAsStateWithLifecycle()
    val context = LocalContext.current
    
    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("stopwatch")
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Multi-Step Lab Stopwatch") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val reportText = viewModel.generateStopwatchReport(mainElapsedTime, subTimers)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Lab Stopwatch - Sample Timing Report")
                            putExtra(Intent.EXTRA_TEXT, reportText)
                        }
                        val chooser = Intent.createChooser(sendIntent, "Export Sample Timers")
                        context.startActivity(chooser)
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share Timer Report")
                    }
                    IconButton(onClick = { dashboardViewModel.toggleFavorite("stopwatch") }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color(0xFFFFC107) else OutlineColor
                        )
                    }
                }
            )
        },
        containerColor = BackgroundLight
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Main Timer Display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .padding(vertical = 48.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                MainTimerDisplay(viewModel = viewModel)
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Play / Pause Button
                FloatingActionButton(
                    onClick = { if (isRunning) viewModel.pause() else viewModel.start() },
                    containerColor = PrimaryPurple,
                    contentColor = Color.White
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isRunning) "Pause" else "Start"
                    )
                }
                
                // Lap Button
                FilledTonalButton(
                    onClick = { viewModel.addLap() },
                    enabled = isRunning && subTimers.size < 45,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Lap / New Timer")
                }

                // Reset Button
                OutlinedIconButton(
                    onClick = { viewModel.reset() },
                ) {
                    Icon(Icons.Default.Stop, contentDescription = "Reset", tint = TextDark)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            
            if (subTimers.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Concurrent Timers",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = "${subTimers.size}/45",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextDark.copy(alpha = 0.7f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Laps / SubTimers List
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(subTimers, key = { it.id }) { subTimer ->
                    SubTimerRow(
                        subTimer = subTimer,
                        globalTickState = globalTickState,
                        formatTimeSeconds = viewModel::formatTimeSeconds,
                        onNameChange = { newName -> viewModel.updateSubTimerName(subTimer.id, newName) },
                        onToggle = { viewModel.toggleSubTimer(subTimer.id) },
                        onRemove = { viewModel.removeSubTimer(subTimer.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun MainTimerDisplay(viewModel: StopwatchViewModel) {
    val mainElapsedTime by viewModel.mainElapsedTime.collectAsStateWithLifecycle()
    Text(
        text = viewModel.formatTime(mainElapsedTime),
        fontSize = 64.sp,
        fontWeight = FontWeight.Light,
        fontFamily = FontFamily.Monospace,
        color = PrimaryPurple,
        textAlign = TextAlign.Center
    )
}

@Composable
fun SubTimerRow(
    subTimer: SubTimer,
    globalTickState: State<Long>,
    formatTimeSeconds: (Long) -> String,
    onNameChange: (String) -> Unit,
    onToggle: () -> Unit,
    onRemove: () -> Unit
) {
    val elapsedSeconds by remember(subTimer) {
        derivedStateOf {
            val currentTick = globalTickState.value
            val totalMillis = subTimer.accumulatedTime + if (subTimer.isRunning) {
                (currentTick - subTimer.lastStartTime).coerceAtLeast(0L)
            } else {
                0L
            }
            totalMillis / 1000
        }
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = subTimer.name,
                onValueChange = onNameChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = PrimaryPurple.copy(alpha = 0.5f),
                    unfocusedContainerColor = BackgroundLight,
                    focusedContainerColor = BackgroundLight
                ),
                shape = RoundedCornerShape(8.dp)
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Text(
                text = formatTimeSeconds(elapsedSeconds),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                color = PrimaryPurple
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (subTimer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (subTimer.isRunning) "Pause" else "Resume",
                    tint = PrimaryPurple
                )
            }

            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = Color.Red.copy(alpha = 0.8f)
                )
            }
        }
    }
}
