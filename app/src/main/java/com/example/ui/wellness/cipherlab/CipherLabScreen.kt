package com.example.ui.wellness.cipherlab

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CipherLabScreen(
    viewModel: CipherLabViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var showHowToPlayDialog by remember { mutableStateOf(false) }

    val currentLevel = viewModel.currentLevel()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "CipherLab: Fact Architect",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF1F5F9)
                        )
                        Text(
                            text = currentLevel?.let { "Level ${it.levelNumber}: ${it.title}" } ?: "Scientific Fact Puzzle",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("cipher_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFFF1F5F9)
                        )
                    }
                },
                actions = {
                    // Level Selector Sheet Button
                    IconButton(
                        onClick = { viewModel.toggleLevelSelector(true) },
                        modifier = Modifier.testTag("level_select_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = "Select Level",
                            tint = Color(0xFF38BDF8)
                        )
                    }

                    // Smart Hint Button (Stage 1)
                    if (uiState.currentStage == CipherStage.WORD_HUNT) {
                        IconButton(
                            onClick = { viewModel.revealHint() },
                            modifier = Modifier.testTag("hint_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = "Hint",
                                tint = if (uiState.isHintRevealed) Color(0xFF22D3EE) else Color(0xFFF59E0B)
                            )
                        }
                    }

                    // How to Play Info
                    IconButton(
                        onClick = { showHowToPlayDialog = true },
                        modifier = Modifier.testTag("info_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Instructions",
                            tint = Color(0xFF94A3B8)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0B0F19)
                )
            )
        },
        containerColor = Color(0xFF0B0F19)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Stage Progress Header
                item {
                    StageProgressBar(
                        currentStage = uiState.currentStage,
                        elapsedSeconds = uiState.elapsedSeconds,
                        parSeconds = currentLevel?.parSeconds ?: 90,
                        solvedCount = uiState.solvedWords.size,
                        totalClues = currentLevel?.clues?.size ?: 2
                    )
                }

                // 2. Stage Specific Content
                if (uiState.currentStage == CipherStage.WORD_HUNT) {
                    // Stage 1: Word Hunt
                    item {
                        currentLevel?.let { level ->
                            WordHuntStage(
                                level = level,
                                currentClueIndex = uiState.currentClueIndex,
                                currentWordInput = uiState.currentWordInput,
                                solvedWords = uiState.solvedWords,
                                incorrectPulse = uiState.incorrectAttemptPulse,
                                onSelectClue = { viewModel.selectClue(it) },
                                onLetterInput = { viewModel.onLetterInput(it) },
                                onBackspace = { viewModel.onBackspace() },
                                onClear = { viewModel.onClearInput() }
                            )
                        }
                    }
                } else {
                    // Stage 2: Fact Reconstruction & Verification
                    item {
                        currentLevel?.let { level ->
                            FactReconstructionStage(
                                level = level,
                                slottedWords = uiState.slottedWords,
                                selectedTrayWord = uiState.selectedTrayWord,
                                incorrectPulse = uiState.incorrectAttemptPulse,
                                onSlotClick = { viewModel.slotWordAt(it) },
                                onRemoveFromSlot = { viewModel.returnSlottedWordToTray(it) }
                            )
                        }
                    }
                }

                // 3. Fact Assembly Tray (Persistent at bottom)
                item {
                    FactAssemblyTray(
                        solvedWords = uiState.solvedWords,
                        slottedWords = uiState.slottedWords.values.toSet(),
                        selectedTrayWord = uiState.selectedTrayWord,
                        isStage2 = uiState.currentStage != CipherStage.WORD_HUNT,
                        onWordClick = { viewModel.selectTrayWord(it) }
                    )
                }

                // Extra spacer for scrolling comfort
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // Interactive Particle Overlay Canvas
            if (uiState.particles.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    uiState.particles.forEach { p ->
                        drawCircle(
                            color = Color(p.colorHex).copy(alpha = p.alpha),
                            radius = p.size,
                            center = Offset(p.x, p.y)
                        )
                    }
                }
            }
        }
    }

    // Level Selector Modal
    if (uiState.showLevelSelector) {
        LevelSelectorDialog(
            levels = CipherLabLevels.LEVELS,
            currentIndex = uiState.currentLevelIndex,
            completedLevels = uiState.completedLevels,
            levelStars = uiState.levelStars,
            onSelectLevel = {
                viewModel.loadLevel(it)
                viewModel.toggleLevelSelector(false)
            },
            onDismiss = { viewModel.toggleLevelSelector(false) }
        )
    }

    // Fact Verified Victory Celebration Modal
    if (uiState.showExplanationDialog && currentLevel != null) {
        FactVerifiedDialog(
            level = currentLevel,
            elapsedSeconds = uiState.elapsedSeconds,
            stars = uiState.levelStars[currentLevel.id] ?: 3,
            onNextLevel = { viewModel.nextLevel() },
            onReplay = { viewModel.restartLevel() },
            onShare = {
                val shareText = "🔬 CipherLab: Fact Architect Completed!\n" +
                        "Level: ${currentLevel.title}\n" +
                        "📜 Fact: \"${currentLevel.verifiedSentence}\"\n" +
                        "⭐ Rating: ${uiState.levelStars[currentLevel.id] ?: 3}/3 Stars in ${uiState.elapsedSeconds}s\n" +
                        "#LabCalcPro #CipherLab #SciencePuzzles"
                clipboardManager.setText(AnnotatedString(shareText))
                try {
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        type = "text/plain"
                    }
                    val shareIntent = Intent.createChooser(sendIntent, "Share Scientific Fact")
                    context.startActivity(shareIntent)
                } catch (_: Exception) {
                    Toast.makeText(context, "Fact copied to clipboard!", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { viewModel.toggleExplanationDialog(false) }
        )
    }

    // How to Play Dialog
    if (showHowToPlayDialog) {
        AlertDialog(
            onDismissRequest = { showHowToPlayDialog = false },
            containerColor = Color(0xFF1E293B),
            shape = RoundedCornerShape(16.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Science, contentDescription = null, tint = Color(0xFF06B6D4))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("How to Play CipherLab", color = Color(0xFFF1F5F9), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Stage 1 — Word Hunt:", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 13.sp)
                    Text("Read the scientific clues and type the target chemical/physical terms. Solved words are deposited into the Fact Assembly Tray.", fontSize = 12.sp, color = Color(0xFFCBD5E1))

                    Text("2. Stage 2 — Fact Reconstruction:", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 13.sp)
                    Text("Assemble the scrambled scientific fact by tapping unlocked words and slotting them into the matching blanks.", fontSize = 12.sp, color = Color(0xFFCBD5E1))

                    Text("3. Fact Verification:", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 13.sp)
                    Text("Unlock verified scientific explanations, core thermodynamic/spectroscopic formulas, and earn up to 3 stars based on bench speed.", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                }
            },
            confirmButton = {
                Button(
                    onClick = { showHowToPlayDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Text("Got It")
                }
            }
        )
    }
}

// -------------------------------------------------------------
// Stage Progress Header
// -------------------------------------------------------------
@Composable
private fun StageProgressBar(
    currentStage: CipherStage,
    elapsedSeconds: Int,
    parSeconds: Int,
    solvedCount: Int,
    totalClues: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(14.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(listOf(Color(0xFF06B6D4), Color(0xFF3B82F6)))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Stage Indicator Pills
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StagePill(
                    label = "1. Word Hunt ($solvedCount/$totalClues)",
                    isActive = currentStage == CipherStage.WORD_HUNT,
                    isDone = currentStage != CipherStage.WORD_HUNT
                )
                StagePill(
                    label = "2. Fact Reconstruction",
                    isActive = currentStage == CipherStage.FACT_RECONSTRUCTION,
                    isDone = currentStage == CipherStage.FACT_VERIFIED
                )
            }

            // Bench Timer vs Par
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Timer,
                    contentDescription = null,
                    tint = if (elapsedSeconds <= parSeconds) Color(0xFF38BDF8) else Color(0xFFF59E0B),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                val mins = elapsedSeconds / 60
                val secs = elapsedSeconds % 60
                Text(
                    text = String.format("%02d:%02d", mins, secs),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color(0xFFF1F5F9)
                )
            }
        }
    }
}

@Composable
private fun StagePill(
    label: String,
    isActive: Boolean,
    isDone: Boolean
) {
    val bgColor = when {
        isDone -> Color(0xFF0F766E)
        isActive -> Color(0xFF0284C7)
        else -> Color(0xFF0F172A)
    }
    val textColor = when {
        isDone || isActive -> Color.White
        else -> Color(0xFF64748B)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isDone) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = if (isActive || isDone) FontWeight.Bold else FontWeight.Normal,
                color = textColor
            )
        }
    }
}

// -------------------------------------------------------------
// STAGE 1: Word Hunt
// -------------------------------------------------------------
@Composable
private fun WordHuntStage(
    level: CipherFactLevel,
    currentClueIndex: Int,
    currentWordInput: String,
    solvedWords: Set<String>,
    incorrectPulse: Boolean,
    onSelectClue: (Int) -> Unit,
    onLetterInput: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    val activeClue = level.clues.getOrNull(currentClueIndex) ?: level.clues.first()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Clue selector row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(level.clues) { idx, clue ->
                val isSelected = idx == currentClueIndex
                val isSolved = solvedWords.contains(clue.targetWord)

                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectClue(idx) },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = clue.iconEmoji, fontSize = 12.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Term ${idx + 1} (${clue.targetWord.length}L)",
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.sp
                            )
                            if (isSolved) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Solved",
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(14.dp)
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

        // Active Riddle Clue Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("clue_card_${activeClue.id}"),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = Brush.horizontalGradient(listOf(Color(0xFF06B6D4), Color(0xFF3B82F6)))
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0284C7).copy(alpha = 0.3f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = activeClue.category,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8)
                        )
                    }
                    Text(
                        text = "${activeClue.targetWord.length} Letters",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = activeClue.clueText,
                    fontSize = 13.sp,
                    color = Color(0xFFF1F5F9),
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Word Slots (Dashed Border Glow Boxes)
        WordSlotsBox(
            targetWord = activeClue.targetWord,
            currentInput = currentWordInput,
            isSolved = solvedWords.contains(activeClue.targetWord),
            incorrectPulse = incorrectPulse
        )

        // Interactive Letter Bank / Keyboard
        LetterTileBank(
            targetWord = activeClue.targetWord,
            currentInput = currentWordInput,
            isSolved = solvedWords.contains(activeClue.targetWord),
            onLetterClick = onLetterInput,
            onBackspace = onBackspace,
            onClear = onClear
        )
    }
}

@Composable
private fun WordSlotsBox(
    targetWord: String,
    currentInput: String,
    isSolved: Boolean,
    incorrectPulse: Boolean
) {
    val borderColor = when {
        isSolved -> Color(0xFF10B981)
        incorrectPulse -> Color(0xFFEF4444)
        else -> Color(0xFF06B6D4)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        val wordLen = targetWord.length
        for (i in 0 until wordLen) {
            val char = when {
                isSolved -> targetWord[i].toString()
                i < currentInput.length -> currentInput[i].toString()
                else -> ""
            }

            DashedLetterBox(
                char = char,
                isFilled = char.isNotEmpty(),
                isSolved = isSolved,
                borderColor = borderColor
            )
            if (i < wordLen - 1) {
                Spacer(modifier = Modifier.width(6.dp))
            }
        }
    }
}

@Composable
private fun DashedLetterBox(
    char: String,
    isFilled: Boolean,
    isSolved: Boolean,
    borderColor: Color
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSolved) Color(0xFF0F766E).copy(alpha = 0.3f) else Color(0xFF1E293B)),
        contentAlignment = Alignment.Center
    ) {
        // Custom dashed stroke border
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(
                width = 2.dp.toPx(),
                pathEffect = if (isFilled || isSolved) null else PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
            drawRoundRect(
                color = borderColor,
                size = size,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                style = stroke
            )
        }

        Text(
            text = char,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSolved) Color(0xFF34D399) else Color(0xFFF1F5F9),
            fontFamily = FontFamily.Monospace
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LetterTileBank(
    targetWord: String,
    currentInput: String,
    isSolved: Boolean,
    onLetterClick: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    // Generate an anagram scrambled pool of the target word + a few distractor letters
    val pool = remember(targetWord) {
        val targetLetters = targetWord.toList()
        val distractors = listOf('E', 'A', 'R', 'T', 'O', 'I', 'S', 'N', 'L', 'C', 'P')
            .filter { !targetWord.contains(it) }
            .take(3)
        (targetLetters + distractors).shuffled(kotlin.random.Random(targetWord.hashCode()))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isSolved) "Term Unlocked!" else "Tap Letters to Solve",
                fontSize = 11.sp,
                color = if (isSolved) Color(0xFF10B981) else Color(0xFF94A3B8),
                fontWeight = FontWeight.SemiBold
            )

            // Letter Grid
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 6
            ) {
                pool.forEachIndexed { idx, char ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0F172A))
                            .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                            .clickable(enabled = !isSolved) { onLetterClick(char) }
                            .testTag("letter_tile_${char}_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char.toString(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF1F5F9)
                        )
                    }
                }
            }

            // Quick Control Actions: Clear & Backspace
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onClear,
                    enabled = !isSolved && currentInput.isNotEmpty(),
                    modifier = Modifier.testTag("clear_input_btn")
                ) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear", color = Color(0xFFEF4444), fontSize = 11.sp)
                }

                Button(
                    onClick = onBackspace,
                    enabled = !isSolved && currentInput.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("backspace_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete", fontSize = 11.sp)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// STAGE 2: Fact Reconstruction
// -------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FactReconstructionStage(
    level: CipherFactLevel,
    slottedWords: Map<Int, String>,
    selectedTrayWord: String?,
    incorrectPulse: Boolean,
    onSlotClick: (Int) -> Unit,
    onRemoveFromSlot: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(16.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(listOf(Color(0xFF10B981), Color(0xFF06B6D4)))
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stage 2: Scientific Fact Architecture",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFF10B981)
                )
                Text(
                    text = "Slot words below",
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Fact Sentence with Interactive Blanks/Slots
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalArrangement = Arrangement.Center
            ) {
                level.sentenceTokens.forEach { token ->
                    when (token) {
                        is FactToken.Text -> {
                            Text(
                                text = token.content,
                                fontSize = 14.sp,
                                color = Color(0xFFF1F5F9),
                                lineHeight = 28.sp,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                        is FactToken.Slot -> {
                            val slotted = slottedWords[token.slotIndex]
                            val isFilled = slotted != null

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isFilled) Color(0xFF0F766E).copy(alpha = 0.3f) else Color(0xFF0F172A))
                                    .border(
                                        width = if (selectedTrayWord != null && !isFilled) 1.5.dp else 1.dp,
                                        color = when {
                                            incorrectPulse -> Color(0xFFEF4444)
                                            isFilled -> Color(0xFF10B981)
                                            selectedTrayWord != null -> Color(0xFF38BDF8)
                                            else -> Color(0xFF475569)
                                        },
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onSlotClick(token.slotIndex) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("sentence_slot_${token.slotIndex}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = slotted ?: "[ Slot ${token.slotIndex + 1} ]",
                                        fontWeight = if (isFilled) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.sp,
                                        color = if (isFilled) Color(0xFF34D399) else Color(0xFF64748B),
                                        fontFamily = FontFamily.Monospace
                                    )
                                    if (isFilled) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            Icons.Default.Clear,
                                            contentDescription = "Remove",
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clickable { onRemoveFromSlot(token.slotIndex) }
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

// -------------------------------------------------------------
// FACT ASSEMBLY TRAY (Persistent at bottom)
// -------------------------------------------------------------
@Composable
private fun FactAssemblyTray(
    solvedWords: Set<String>,
    slottedWords: Set<String>,
    selectedTrayWord: String?,
    isStage2: Boolean,
    onWordClick: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(16.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(listOf(Color(0xFF0F766E), Color(0xFF38BDF8)))
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📦", fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Fact Assembly Tray",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFFF1F5F9)
                    )
                }
                Text(
                    text = if (isStage2) "Tap word, then tap blank slot" else "Unlocked terms deposit here",
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (solvedWords.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0F172A))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No terms unlocked yet. Solve the clues above!",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(solvedWords.toList()) { word ->
                        val isSlotted = slottedWords.contains(word)
                        val isSelected = selectedTrayWord == word

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isSelected -> Color(0xFF0284C7)
                                        isSlotted -> Color(0xFF1E293B).copy(alpha = 0.5f)
                                        else -> Color(0xFF0F766E)
                                    }
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) Color(0xFF38BDF8) else Color(0xFF14B8A6),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = isStage2 && !isSlotted) { onWordClick(word) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("word_tray_item_$word")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = word,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isSlotted) Color(0xFF64748B) else Color.White,
                                    fontFamily = FontFamily.Monospace
                                )
                                if (isSlotted) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("(Slotted)", fontSize = 9.sp, color = Color(0xFF64748B))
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
// FACT VERIFIED VICTORY DIALOG
// -------------------------------------------------------------
@Composable
private fun FactVerifiedDialog(
    level: CipherFactLevel,
    elapsedSeconds: Int,
    stars: Int,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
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
                        text = "Scientific Fact Verified!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color(0xFFF1F5F9)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = if (s <= stars) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = null,
                                tint = if (s <= stars) Color(0xFFFACC15) else Color(0xFF475569),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$stars Star Rating",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFACC15)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Verified Sentence Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(12.dp),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF10B981), Color(0xFF06B6D4)))
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Verified Fact:",
                            fontSize = 10.sp,
                            color = Color(0xFF10B981),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "\"${level.verifiedSentence}\"",
                            fontSize = 13.sp,
                            color = Color(0xFFF1F5F9),
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 17.sp
                        )
                    }
                }

                // Core Formula / Principle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0284C7).copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "📐 ${level.formulaOrPrinciple}",
                        fontSize = 11.sp,
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.Bold
                    )
                }

                // Deep Scientific Explanation
                Text(
                    text = level.scientificExplanation,
                    fontSize = 11.sp,
                    color = Color(0xFFCBD5E1),
                    lineHeight = 15.sp
                )

                // Bench Time Metric
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1E293B))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Bench Time: ${elapsedSeconds}s (Par: ${level.parSeconds}s)", fontSize = 11.sp, color = Color(0xFF94A3B8))
                    Text("Discipline: ${level.discipline}", fontSize = 10.sp, color = Color(0xFF5EEAD4))
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onNextLevel,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("next_level_btn")
                ) {
                    Text("Next Level", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }

                Button(
                    onClick = onShare,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("share_fact_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onReplay) {
                Text("Replay", color = Color(0xFF94A3B8))
            }
        }
    )
}

// -------------------------------------------------------------
// LEVEL SELECTOR DIALOG
// -------------------------------------------------------------
@Composable
private fun LevelSelectorDialog(
    levels: List<CipherFactLevel>,
    currentIndex: Int,
    completedLevels: Set<String>,
    levelStars: Map<String, Int>,
    onSelectLevel: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Science, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("CipherLab Level Catalog", fontWeight = FontWeight.Bold, color = Color(0xFFF1F5F9))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(levels) { idx, level ->
                        val isCurrent = idx == currentIndex
                        val isCompleted = completedLevels.contains(level.id)
                        val stars = levelStars[level.id] ?: 0

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectLevel(idx) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrent) Color(0xFF0F766E).copy(alpha = 0.4f) else Color(0xFF1E293B)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            border = if (isCurrent) CardDefaults.outlinedCardBorder().copy(
                                brush = Brush.horizontalGradient(listOf(Color(0xFF14B8A6), Color(0xFF0284C7)))
                            ) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Level ${level.levelNumber}: ${level.title}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFFF1F5F9)
                                    )
                                    Text(
                                        text = level.discipline,
                                        fontSize = 10.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (stars > 0) {
                                        for (s in 1..stars) {
                                            Icon(
                                                Icons.Default.Star,
                                                contentDescription = null,
                                                tint = Color(0xFFFACC15),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    } else if (isCompleted) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Text("Unplayed", fontSize = 10.sp, color = Color(0xFF64748B))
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
