package com.example.ui.wellness.labflow

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabFlowScreen(
    viewModel: LabFlowViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var showInfoDialog by remember { mutableStateOf(false) }

    val campaignLevels = remember { LabFlowEngine.getBuiltInLevels() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "LabFlow: Apparatus Architect",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF1F5F9)
                        )
                        Text(
                            text = when (uiState.gameMode) {
                                LabGameMode.CAMPAIGN -> "Campaign • Level ${uiState.selectedLevelIndex} of 6"
                                LabGameMode.DAILY -> "Daily Research Challenge"
                                LabGameMode.LAB_RUSH -> "Lab Rush • Speed Synthesis"
                                LabGameMode.SANDBOX -> "Free Apparatus Engineering"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("lab_flow_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFFF1F5F9)
                        )
                    }
                },
                actions = {
                    // Smart Hint Button
                    IconButton(
                        onClick = { viewModel.provideHint() },
                        modifier = Modifier.testTag("lab_hint_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = "Hint",
                            tint = if (uiState.hintHighlightedTile != null) Color(0xFF22D3EE) else Color(0xFFF59E0B)
                        )
                    }

                    // Alignment Guides Toggle
                    IconButton(
                        onClick = { viewModel.togglePortAlignmentHints() },
                        modifier = Modifier.testTag("toggle_alignment_btn")
                    ) {
                        Icon(
                            imageVector = if (uiState.showPortAlignmentHints) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Toggle Joint Alignment",
                            tint = if (uiState.showPortAlignmentHints) Color(0xFF10B981) else Color(0xFF64748B)
                        )
                    }

                    // Handbook / Encyclopedia
                    IconButton(
                        onClick = { viewModel.openHandbook(0) },
                        modifier = Modifier.testTag("handbook_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "Glassware Handbook",
                            tint = Color(0xFF38BDF8)
                        )
                    }

                    // Audio Toggle
                    IconButton(
                        onClick = { viewModel.toggleAudio() },
                        modifier = Modifier.testTag("toggle_sound_btn")
                    ) {
                        Icon(
                            imageVector = if (uiState.isAudioEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Toggle Audio",
                            tint = if (uiState.isAudioEnabled) Color(0xFF10B981) else Color(0xFF64748B)
                        )
                    }

                    // How to Play Info
                    IconButton(
                        onClick = { showInfoDialog = true },
                        modifier = Modifier.testTag("info_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Instructions",
                            tint = Color(0xFF94A3B8)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F172A)
                )
            )
        },
        containerColor = Color(0xFF0B1120)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Mode Selector Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E293B))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val modes = listOf(
                        Triple(LabGameMode.SANDBOX, "Architect", "🛠️"),
                        Triple(LabGameMode.CAMPAIGN, "Campaign", "🧪"),
                        Triple(LabGameMode.DAILY, "Daily", "📅"),
                        Triple(LabGameMode.LAB_RUSH, "Rush", "⚡")
                    )
                    modes.forEach { (mode, label, emoji) ->
                        val isSelected = uiState.gameMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0xFF0F766E) else Color.Transparent)
                                .clickable { viewModel.setGameMode(mode) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(emoji, fontSize = 12.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Mode Specific Header / Stats
            when (uiState.gameMode) {
                LabGameMode.LAB_RUSH -> {
                    item {
                        RushHeaderCard(
                            remainingSeconds = uiState.rushRemainingSeconds,
                            score = uiState.rushScore,
                            rounds = uiState.rushRoundsCleared
                        )
                    }
                }
                LabGameMode.SANDBOX -> {
                    item {
                        SandboxToolPalette(
                            selectedItem = uiState.selectedPaletteItem ?: ApparatusType.Pipe,
                            onSelectItem = { viewModel.selectPaletteItem(it) },
                            onClear = { viewModel.resetArchitectGrid() }
                        )
                    }
                }
                LabGameMode.DAILY -> {
                    item {
                        DailyStatsBar(
                            streakCount = uiState.streakCount,
                            isCompletedToday = uiState.isDailyCompletedToday,
                            elapsedSeconds = uiState.elapsedSeconds,
                            rotationCount = uiState.rotationCount
                        )
                    }
                }
                LabGameMode.CAMPAIGN -> {
                    item {
                        CampaignLevelSelector(
                            levels = campaignLevels,
                            selectedIndex = uiState.selectedLevelIndex,
                            levelStars = uiState.levelStars,
                            onSelect = { viewModel.loadLevel(it) }
                        )
                    }
                    item {
                        CampaignStatsBar(
                            elapsedSeconds = uiState.elapsedSeconds,
                            rotationCount = uiState.rotationCount,
                            parRotations = uiState.currentLevel?.parRotations ?: 8,
                            stars = uiState.levelStars[uiState.currentLevelId] ?: 0
                        )
                    }
                }
            }

            // 3. Goal & Chemistry Target Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Science,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = uiState.levelTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFFF1F5F9)
                                )
                            }
                            if (uiState.currentLevel?.chemicalTarget?.isNotEmpty() == true) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF0F766E).copy(alpha = 0.5f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${uiState.currentLevel?.chemicalTarget} (${uiState.currentLevel?.targetFormula})",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF5EEAD4)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.targetExplanation,
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8),
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // 4. Smart Hint Alert Banner (if requested)
            if (uiState.hintMessage != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF083344)),
                        shape = RoundedCornerShape(12.dp),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = Brush.horizontalGradient(listOf(Color(0xFF06B6D4), Color(0xFF0284C7)))
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Lightbulb,
                                contentDescription = "Hint",
                                tint = Color(0xFF22D3EE),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = uiState.hintMessage ?: "",
                                fontSize = 12.sp,
                                color = Color(0xFFE0F2FE),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 5. Leak Warning Banner (if detected)
            item {
                AnimatedVisibility(
                    visible = uiState.gameStatus == GameStatus.LEAK_DETECTED,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D).copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = Brush.horizontalGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C)))
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = "Leak",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "System Leak Detected!",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFFFCA5A5)
                                )
                                Text(
                                    text = uiState.leakReason,
                                    fontSize = 11.sp,
                                    color = Color(0xFFFEE2E2)
                                )
                            }
                        }
                    }
                }
            }

            // 6. Interactive Game Board (Grid)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0F172A))
                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val grid = uiState.grid
                        for (r in 0 until uiState.rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                for (c in 0 until uiState.cols) {
                                    val tile = grid.getOrNull(r)?.getOrNull(c)
                                    if (tile != null) {
                                        val isLeakTile = uiState.leakTilePos?.first == r && uiState.leakTilePos?.second == c
                                        val isHintTile = uiState.hintHighlightedTile?.first == r && uiState.hintHighlightedTile?.second == c
                                        val connectedPorts = computeConnectedPorts(r, c, grid, uiState.rows, uiState.cols)

                                        GridTileView(
                                            tile = tile,
                                            isHighlightedLeak = isLeakTile,
                                            onTileClick = { viewModel.onTileClick(r, c) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("grid_cell_${r}_${c}"),
                                            isHintTarget = isHintTile,
                                            showPortAlignmentHints = uiState.showPortAlignmentHints,
                                            adjacentConnectedPorts = connectedPorts
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Action Control Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Start Flow Primary Action
                    Button(
                        onClick = { viewModel.startFlowSimulation() },
                        enabled = uiState.gameStatus != GameStatus.FLOWING,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("start_flow_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF10B981),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF065F46)
                        )
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.gameStatus == GameStatus.FLOWING) "Simulating Flow..." else "Start Flow",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    // Reset / Clear Fluid Button
                    OutlinedButton(
                        onClick = { viewModel.resetApparatus() },
                        modifier = Modifier
                            .weight(0.7f)
                            .height(50.dp)
                            .testTag("reset_apparatus_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFF94A3B8)
                        )
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Drain",
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // 8. Legend & Guide Bar
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B).copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Stream Dynamics Legend",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8)
                            )
                            if (uiState.showPortAlignmentHints) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF10B981)))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sealed", fontSize = 10.sp, color = Color(0xFF10B981))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFF59E0B)))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Open", fontSize = 10.sp, color = Color(0xFFF59E0B))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LegendItem(color = Color(0xFF10B981), label = "Product Stream")
                            LegendItem(color = Color(0xFFF59E0B), label = "Organic Phase")
                            LegendItem(color = Color(0xFF38BDF8), label = "Aqueous Waste")
                        }
                    }
                }
            }
        }
    }

    // Victory Celebratory Modal
    if (uiState.gameStatus == GameStatus.SUCCESS && !uiState.rushGameOver) {
        AlertDialog(
            onDismissRequest = { /* Require explicit action */ },
            containerColor = Color(0xFF0F172A),
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Synthesis Complete!",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFFF1F5F9)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            for (s in 1..3) {
                                Icon(
                                    imageVector = if (s <= uiState.starsEarned) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = null,
                                    tint = if (s <= uiState.starsEarned) Color(0xFFFACC15) else Color(0xFF475569),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${uiState.starsEarned} Star Rating",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFACC15)
                            )
                        }
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Performance metrics
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E293B))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Bench Time", fontSize = 10.sp, color = Color(0xFF94A3B8))
                            Text("${uiState.elapsedSeconds}s", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFFF1F5F9))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Rotations", fontSize = 10.sp, color = Color(0xFF94A3B8))
                            Text("${uiState.rotationCount}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFFF1F5F9))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Yield", fontSize = 10.sp, color = Color(0xFF94A3B8))
                            Text("${String.format("%.1f", uiState.yieldPercent)}%", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF10B981))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Purity", fontSize = 10.sp, color = Color(0xFF94A3B8))
                            Text("${String.format("%.1f", uiState.purityPercent)}%", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF38BDF8))
                        }
                    }

                    // Molecule of the Day card (if daily)
                    val molecule = uiState.moleculeOfTheDay
                    if (uiState.gameMode == LabGameMode.DAILY && molecule != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                            shape = RoundedCornerShape(12.dp),
                            border = CardDefaults.outlinedCardBorder().copy(
                                brush = Brush.horizontalGradient(listOf(Color(0xFF0F766E), Color(0xFF38BDF8)))
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Molecule of the Day",
                                    fontSize = 11.sp,
                                    color = Color(0xFF38BDF8),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = molecule.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color(0xFFF1F5F9)
                                )
                                Text(
                                    text = "${molecule.formula} • ${molecule.molarMass}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF10B981)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = molecule.trivia,
                                    fontSize = 11.sp,
                                    color = Color(0xFFCBD5E1),
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (uiState.gameMode == LabGameMode.CAMPAIGN) {
                        Button(
                            onClick = { viewModel.loadNextLevel() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("next_level_btn")
                        ) {
                            Text("Next Level", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }

                    Button(
                        onClick = {
                            val shareText = "🧪 LabFlow Synthesis Completed!\n" +
                                    "Level: ${uiState.levelTitle}\n" +
                                    "⭐ Rating: ${uiState.starsEarned}/3 Stars\n" +
                                    "🔬 Yield: ${String.format("%.1f", uiState.yieldPercent)}% | Purity: ${String.format("%.1f", uiState.purityPercent)}%\n" +
                                    "⏱ Time: ${uiState.elapsedSeconds}s | Rotations: ${uiState.rotationCount}\n" +
                                    "#LabCalcPro #ApparatusArchitect"

                            clipboardManager.setText(AnnotatedString(shareText))
                            try {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, "Share LabFlow Result")
                                context.startActivity(shareIntent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Result copied to clipboard!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("share_streak_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.resetApparatus() }
                ) {
                    Text("Replay", color = Color(0xFF94A3B8))
                }
            }
        )
    }

    // Lab Rush Game Over Dialog
    if (uiState.rushGameOver) {
        AlertDialog(
            onDismissRequest = { /* Require action */ },
            containerColor = Color(0xFF0F172A),
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Lab Rush Complete!", fontWeight = FontWeight.Bold, color = Color(0xFFF1F5F9))
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Time is up! Your chemical synthesis speed trial results:",
                        fontSize = 13.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E293B))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Total Score", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text("${uiState.rushScore}", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color(0xFFFACC15))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Rounds Cleared", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text("${uiState.rushRoundsCleared}", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color(0xFF10B981))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.startLabRush() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Play Again", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.setGameMode(LabGameMode.CAMPAIGN) }
                ) {
                    Text("Exit to Campaign", color = Color(0xFF94A3B8))
                }
            }
        )
    }

    // Glassware Handbook & Encyclopedia Dialog
    if (uiState.showHandbookDialog) {
        HandbookDialog(
            initialTab = uiState.handbookTab,
            onDismiss = { viewModel.closeHandbook() }
        )
    }

    // Instructions Dialog
    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = Color(0xFF0F172A),
            shape = RoundedCornerShape(16.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Science, contentDescription = null, tint = Color(0xFF38BDF8))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("How to Play LabFlow", color = Color(0xFFF1F5F9), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Objective:", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 13.sp)
                    Text("Connect glassware conduits to safely guide chemical streams from source flasks into receiver flasks without leaks.", fontSize = 12.sp, color = Color(0xFFCBD5E1))

                    Text("2. Thermodynamics & Fluid Rules:", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 13.sp)
                    Text("• Heated vapors MUST rise upward through Vigreux columns or condensers.\n• Condensed liquids MUST drain downward by gravity.\n• Separatory funnels split heavy aqueous layers (bottom) from light organic layers (side).", fontSize = 12.sp, color = Color(0xFFCBD5E1))

                    Text("3. Modes:", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 13.sp)
                    Text("• Campaign: 6 progressive synthetic challenges.\n• Daily: Deterministic puzzle with Molecule of the Day trivia.\n• Lab Rush: 60-second speed synthesis with time bonuses.\n• Sandbox: Free-form apparatus construction.", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                }
            },
            confirmButton = {
                Button(
                    onClick = { showInfoDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Text("Got It")
                }
            }
        )
    }
}

private fun computeConnectedPorts(r: Int, c: Int, grid: List<List<GridTile>>, rows: Int, cols: Int): Set<Direction> {
    val currentTile = grid.getOrNull(r)?.getOrNull(c) ?: return emptySet()
    val myPorts = currentTile.activePorts()
    val connected = mutableSetOf<Direction>()
    for (dir in myPorts) {
        val (dr, dc) = dir.delta()
        val nr = r + dr
        val nc = c + dc
        if (nr in 0 until rows && nc in 0 until cols) {
            val neighbor = grid[nr][nc]
            if (neighbor.activePorts().contains(dir.opposite())) {
                connected.add(dir)
            }
        }
    }
    return connected
}

@Composable
private fun CampaignLevelSelector(
    levels: List<PuzzleLevel>,
    selectedIndex: Int,
    levelStars: Map<String, Int>,
    onSelect: (Int) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        itemsIndexed(levels) { idx, lvl ->
            val levelNumber = idx + 1
            val isSelected = selectedIndex == levelNumber
            val stars = levelStars[lvl.id] ?: 0

            FilterChip(
                selected = isSelected,
                onClick = { onSelect(levelNumber) },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "L$levelNumber: ${lvl.title.substringBefore('.')}",
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                        if (stars > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "★$stars",
                                fontSize = 10.sp,
                                color = Color(0xFFFACC15),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color(0xFF1E293B),
                    labelColor = Color(0xFF94A3B8),
                    selectedContainerColor = Color(0xFF0F766E),
                    selectedLabelColor = Color(0xFFF1F5F9)
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = Color(0xFF334155),
                    selectedBorderColor = Color(0xFF14B8A6)
                )
            )
        }
    }
}

@Composable
private fun CampaignStatsBar(
    elapsedSeconds: Int,
    rotationCount: Int,
    parRotations: Int,
    stars: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Bench Time
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    val mins = elapsedSeconds / 60
                    val secs = elapsedSeconds % 60
                    Text(
                        text = String.format("%02d:%02d", mins, secs),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFFF1F5F9)
                    )
                    Text(text = "Bench Time", fontSize = 10.sp, color = Color(0xFF94A3B8))
                }
            }
        }

        // Rotations vs Par
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.RotateRight, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "$rotationCount / $parRotations par",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (rotationCount <= parRotations) Color(0xFF10B981) else Color(0xFFF59E0B)
                    )
                    Text(text = "Rotations", fontSize = 10.sp, color = Color(0xFF94A3B8))
                }
            }
        }

        // Star Rating
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = if (stars > 0) "$stars / 3" else "Unrated",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFFFACC15)
                    )
                    Text(text = "High Star", fontSize = 10.sp, color = Color(0xFF94A3B8))
                }
            }
        }
    }
}

@Composable
private fun DailyStatsBar(
    streakCount: Int,
    isCompletedToday: Boolean,
    elapsedSeconds: Int,
    rotationCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier.weight(1.2f),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🔥", fontSize = 18.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "$streakCount Day Streak",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFFF59E0B)
                    )
                    Text(
                        text = if (isCompletedToday) "Completed Today" else "Daily Unsolved",
                        fontSize = 10.sp,
                        color = if (isCompletedToday) Color(0xFF10B981) else Color(0xFF94A3B8)
                    )
                }
            }
        }

        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    val mins = elapsedSeconds / 60
                    val secs = elapsedSeconds % 60
                    Text(
                        text = String.format("%02d:%02d", mins, secs),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFFF1F5F9)
                    )
                    Text(text = "Bench Time", fontSize = 10.sp, color = Color(0xFF94A3B8))
                }
            }
        }

        Card(
            modifier = Modifier.weight(0.9f),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.RotateRight, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(text = "$rotationCount", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFF1F5F9))
                    Text(text = "Rotations", fontSize = 10.sp, color = Color(0xFF94A3B8))
                }
            }
        }
    }
}

@Composable
private fun RushHeaderCard(
    remainingSeconds: Int,
    score: Int,
    rounds: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lab Rush 60s", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFFF1F5F9))
                }
                Text(
                    text = "${remainingSeconds}s remaining",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (remainingSeconds <= 15) Color(0xFFEF4444) else Color(0xFFF59E0B)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (remainingSeconds / 60f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (remainingSeconds <= 15) Color(0xFFEF4444) else Color(0xFF10B981),
                trackColor = Color(0xFF334155)
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Score: $score pts", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFFACC15))
                Text(text = "Rounds Cleared: $rounds", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = Color(0xFF38BDF8))
            }
        }
    }
}

@Composable
private fun SandboxToolPalette(
    selectedItem: ApparatusType?,
    onSelectItem: (ApparatusType) -> Unit,
    onClear: () -> Unit
) {
    val paletteItems = ApparatusType.values()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Science,
                        contentDescription = null,
                        tint = Color(0xFF14B8A6),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Apparatus Palette (Select piece, tap grid to place)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
                TextButton(
                    onClick = onClear,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("clear_apparatus_btn")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Clear", tint = Color(0xFFEF4444), modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear Grid", color = Color(0xFFEF4444), fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(paletteItems) { item ->
                    val isSelected = selectedItem == item
                    val glyph = when (item) {
                        ApparatusType.Pipe -> "━"
                        ApparatusType.Corner -> "┏"
                        ApparatusType.TSplit -> "┳"
                        ApparatusType.HeatFlask -> "🔥"
                        ApparatusType.Vigreux -> "⚡"
                        ApparatusType.Condenser -> "💧"
                        ApparatusType.Receiver -> "🧪"
                    }
                    Box(
                        modifier = Modifier
                            .testTag("palette_item_${item.name}")
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) Color(0xFF0F766E) else Color(0xFF0F172A))
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) Color(0xFF14B8A6) else Color(0xFF334155),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectItem(item) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(glyph, fontSize = 12.sp, color = if (isSelected) Color(0xFF5EEAD4) else Color(0xFF94A3B8))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = item.displayName,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color.White else Color(0xFFCBD5E1)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HandbookDialog(
    initialTab: Int,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    val encyclopedia = remember { LabFlowEngine.getGlasswareEncyclopedia() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.MenuBook, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Apparatus Handbook", fontWeight = FontWeight.Bold, color = Color(0xFFF1F5F9))
            }
        },
        text = {
            Column(modifier = Modifier.height(420.dp)) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color(0xFF1E293B),
                    contentColor = Color(0xFFF1F5F9),
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = Color(0xFF14B8A6)
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Principles", fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Glassware (${encyclopedia.size})", fontSize = 12.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (selectedTab == 0) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            HandbookCard(
                                title = "1. Vapor Rise & Rectification",
                                formula = "Clausius-Clapeyron: ln(P2/P1) = -ΔHvap/R (1/T2 - 1/T1)",
                                text = "Vapors generated from heating round-bottom flasks possess buoyancy and must travel upwards. Vigreux columns provide dense indentations that generate multiple theoretical distillation plates, boosting product purity."
                            )
                        }
                        item {
                            HandbookCard(
                                title = "2. Gravity Condensation",
                                formula = "Q = m • C • ΔT",
                                text = "Water-jacketed condensers chill vapor back to liquid phase. Once liquefied, fluid must drain downward following gravity into receiver flasks."
                            )
                        }
                        item {
                            HandbookCard(
                                title = "3. Liquid-Liquid Extraction",
                                formula = "Partition coefficient: KD = [organic] / [aqueous]",
                                text = "Separatory funnels partition mixed fluids into dense aqueous waste (bottom stopcock) and lighter organic synthesis product (side outlet)."
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(encyclopedia) { item ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = item.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF38BDF8))
                                        Text(text = item.jointSize, fontSize = 10.sp, color = Color(0xFF10B981), fontWeight = FontWeight.SemiBold)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(text = item.laboratoryUsage, fontSize = 11.sp, color = Color(0xFFCBD5E1), lineHeight = 15.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(text = "Tolerance: ${item.maxTemp}", fontSize = 9.sp, color = Color(0xFF94A3B8))
                                        Text(text = "Role: ${item.chemistryRole}", fontSize = 9.sp, color = Color(0xFFF59E0B))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun HandbookCard(
    title: String,
    formula: String,
    text: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF38BDF8))
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0F172A))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(text = formula, fontSize = 10.sp, color = Color(0xFFFACC15), fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = text, fontSize = 11.sp, color = Color(0xFFCBD5E1), lineHeight = 15.sp)
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, fontSize = 10.sp, color = Color(0xFFCBD5E1))
    }
}
