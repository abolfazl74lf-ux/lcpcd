package com.example.ui.wellness.soundscapes

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val SagePrimary = Color(0xFF065F46) // Emerald-800
private val SageContainer = Color(0xFFE2EFE9)
private val SageActiveBg = Color(0xFFD1FAE5) // Emerald-100
private val TealWave = Color(0xFF059669) // Emerald-600

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundscapesScreen(
    viewModel: SoundscapesViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.setContext(context)
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopAudio()
        }
    }

    // Audio File Picker Launcher
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            var fileName = "Local Audio"
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIndex) ?: "Local Audio"
                    }
                }
            } catch (e: Exception) {
                // Fallback to last path segment or default
                fileName = uri.lastPathSegment ?: "Local Audio"
            }
            viewModel.addCustomTrack(uri, fileName, context)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Ambient Soundscapes & Focus",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            "Binaural Beats & Fume Hood Acoustic Masking",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.stopAudio()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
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
            // Player Control Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SageContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            uiState.selectedTrack.title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B4332),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            uiState.selectedTrack.subtitle,
                            fontSize = 13.sp,
                            color = SagePrimary,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(Modifier.height(16.dp))

                        // Animated Visualizer Bars
                        val infiniteTransition = rememberInfiniteTransition(label = "audioWave")
                        val phase by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 2f * Math.PI.toFloat(),
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "phase"
                        )

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.5f))
                        ) {
                            val barCount = 28
                            val barWidth = size.width / (barCount * 1.5f)
                            val spacing = barWidth * 0.5f

                            for (i in 0 until barCount) {
                                val x = i * (barWidth + spacing) + spacing
                                val waveFactor = if (uiState.isPlaying) {
                                    kotlin.math.sin(phase + i * 0.4f) * 0.4f + 0.6f
                                } else {
                                    0.15f
                                }
                                val barHeight = size.height * waveFactor * uiState.volume
                                val y = (size.height - barHeight) / 2f

                                drawRoundRect(
                                    color = if (uiState.isPlaying) TealWave else Color.LightGray,
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Main Play/Pause Button
                        FilledIconButton(
                            onClick = { viewModel.togglePlay() },
                            modifier = Modifier.size(64.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = SagePrimary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Timer status
                        if (uiState.timerDurationMinutes > 0) {
                            val remMin = uiState.timerSecondsRemaining / 60
                            val remSec = uiState.timerSecondsRemaining % 60
                            Text(
                                "Auto-off: ${String.format("%02d:%02d", remMin, remSec)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                "Continuous Play (∞ Infinite)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        // Volume Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.VolumeDown, contentDescription = null, tint = SagePrimary)
                            Slider(
                                value = uiState.volume,
                                onValueChange = { viewModel.setVolume(it) },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = SagePrimary,
                                    activeTrackColor = SagePrimary
                                )
                            )
                            Icon(Icons.Default.VolumeUp, contentDescription = null, tint = SagePrimary)
                        }
                    }
                }
            }

            // Sleep / Auto-Stop Timer Selection (Fixed 4 balanced options in equal grid)
            item {
                Text(
                    "Auto-Stop Timer:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val timerPresets = listOf(
                        15 to "15 min",
                        30 to "30 min",
                        60 to "60 min",
                        0 to "∞ Infinite"
                    )
                    timerPresets.forEach { (minutes, label) ->
                        val selected = uiState.timerDurationMinutes == minutes
                        Surface(
                            onClick = { viewModel.setTimerDuration(minutes) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) SagePrimary else Color.White,
                            contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) SagePrimary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Sound Library Header & Import Local Audio Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Soundscape Library",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { audioPickerLauncher.launch("audio/*") },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = SagePrimary
                        ),
                        border = BorderStroke(1.dp, SagePrimary)
                    ) {
                        Icon(
                            Icons.Default.FileUpload,
                            contentDescription = "Upload",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Import Local Audio",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Custom Imported Audio Tracks Section (if any)
            if (uiState.customTracks.isNotEmpty()) {
                items(uiState.customTracks, key = { it.id }) { track ->
                    val isSelected = uiState.selectedTrack.id == track.id
                    TrackCard(
                        track = track,
                        isSelected = isSelected,
                        isPlaying = isSelected && uiState.isPlaying,
                        onClick = { viewModel.selectTrack(track, context) }
                    )
                }
            }

            // Default Preset Soundscapes
            items(SoundType.values()) { sound ->
                val presetTrack = remember(sound) { SoundscapeTrack.fromPreset(sound) }
                val isSelected = uiState.selectedTrack.id == presetTrack.id
                TrackCard(
                    track = presetTrack,
                    isSelected = isSelected,
                    isPlaying = isSelected && uiState.isPlaying,
                    onClick = { viewModel.selectTrack(presetTrack, context) }
                )
            }
        }
    }
}

@Composable
private fun TrackCard(
    track: SoundscapeTrack,
    isSelected: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) SageActiveBg else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (isSelected) SagePrimary else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 2.dp else 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) SagePrimary else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        track.isCustom -> Icons.Default.AudioFile
                        track.soundType?.name?.contains("BINAURAL") == true -> Icons.Default.GraphicEq
                        else -> Icons.Default.Headphones
                    },
                    contentDescription = null,
                    tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        track.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (track.isCustom) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = SagePrimary.copy(alpha = 0.15f),
                            contentColor = SagePrimary
                        ) {
                            Text(
                                "Custom Track",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isPlaying) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = SagePrimary,
                            contentColor = Color.White
                        ) {
                            Text(
                                "PLAYING",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    track.subtitle,
                    fontSize = 12.sp,
                    color = SagePrimary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    track.description,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
