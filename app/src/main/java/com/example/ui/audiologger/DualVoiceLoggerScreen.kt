package com.example.ui.audiologger

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val persistedSessions by viewModel.savedSessions.collectAsStateWithLifecycle()
    val currentSession by viewModel.currentSession.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val activeRecording by viewModel.activeRecording.collectAsStateWithLifecycle()
    val activePlaying by viewModel.activePlaying.collectAsStateWithLifecycle()
    val dictationStatus by viewModel.dictationStatus.collectAsStateWithLifecycle()

    // Local state list of saved sessions synced with ViewModel persistence
    val savedSessions = remember { mutableStateListOf<VoiceLogSession>() }

    LaunchedEffect(persistedSessions) {
        savedSessions.clear()
        savedSessions.addAll(persistedSessions)
    }

    var searchQuery by remember { mutableStateOf("") }
    var sessionToDelete by remember { mutableStateOf<VoiceLogSession?>(null) }
    var showSaveSessionDialog by remember { mutableStateOf(false) }
    var saveSessionTitleInput by remember { mutableStateOf("") }

    val dateFormat = remember {
        SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault())
    }

    // Two-screen state architecture:
    // Screen 1: Voice Logger Archive (when currentSession == null)
    // Screen 2: Active Dual Voice Data Logger Session Editor (when currentSession != null)
    if (currentSession == null) {
        VoiceLoggerArchiveScreen(
            savedSessions = savedSessions,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            dateFormat = dateFormat,
            onBack = onBack,
            onNewSession = {
                val defaultTitle = "Voice Log Session ${savedSessions.size + 1}"
                viewModel.startNewSession(defaultTitle)
            },
            onSelectSession = { session ->
                viewModel.loadSession(session)
            },
            onRequestDeleteSession = { session ->
                sessionToDelete = session
            }
        )

        if (sessionToDelete != null) {
            val target = sessionToDelete!!
            AlertDialog(
                onDismissRequest = { sessionToDelete = null },
                title = {
                    Text("Delete Voice Log?", fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(
                        text = "Are you sure you want to delete \"${target.title}\"? This action cannot be undone.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            savedSessions.removeAll { it.id == target.id }
                            viewModel.deleteSession(target.id)
                            sessionToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.testTag("confirm_delete_voice_session_button")
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { sessionToDelete = null },
                        modifier = Modifier.testTag("cancel_delete_voice_session_button")
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }
    } else {
        val activeSession = currentSession!!

        BackHandler {
            viewModel.closeCurrentSession()
        }

        ActiveVoiceLoggerSessionScreen(
            session = activeSession,
            logs = logs,
            activeRecording = activeRecording,
            activePlaying = activePlaying,
            dictationStatus = dictationStatus,
            viewModel = viewModel,
            onBackToArchive = {
                viewModel.closeCurrentSession()
            },
            onOpenSaveDialog = {
                saveSessionTitleInput = activeSession.title
                showSaveSessionDialog = true
            }
        )

        if (showSaveSessionDialog) {
            AlertDialog(
                onDismissRequest = { showSaveSessionDialog = false },
                title = {
                    Text("Save Voice Log Session", fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Enter a title to archive this voice logging session (${logs.size} audio pair${if (logs.size == 1) "" else "s"}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = saveSessionTitleInput,
                            onValueChange = { saveSessionTitleInput = it },
                            label = { Text("Session Title") },
                            placeholder = { Text("e.g. Titration Run #4") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_save_voice_session_title")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val finalTitle = saveSessionTitleInput.trim().ifBlank { "Untitled Voice Log" }
                            val saved = viewModel.saveCurrentSession(finalTitle)
                            if (saved != null) {
                                val existingIdx = savedSessions.indexOfFirst { it.id == saved.id }
                                if (existingIdx >= 0) {
                                    savedSessions[existingIdx] = saved
                                } else {
                                    savedSessions.add(0, saved)
                                }
                            }
                            showSaveSessionDialog = false
                            viewModel.closeCurrentSession()
                        },
                        enabled = saveSessionTitleInput.isNotBlank(),
                        modifier = Modifier.testTag("button_confirm_save_voice_session")
                    ) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSaveSessionDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

/**
 * Screen 1: Voice Logger Archive (Main Screen)
 * Visually matches the "Saved Lab Sheets" screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoiceLoggerArchiveScreen(
    savedSessions: List<VoiceLogSession>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    dateFormat: SimpleDateFormat,
    onBack: () -> Unit,
    onNewSession: () -> Unit,
    onSelectSession: (VoiceLogSession) -> Unit,
    onRequestDeleteSession: (VoiceLogSession) -> Unit
) {
    val filteredSessions = remember(savedSessions, searchQuery) {
        if (searchQuery.isBlank()) {
            savedSessions
        } else {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            savedSessions.filter { it.title.lowercase(Locale.getDefault()).contains(q) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Saved Voice Logs",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Voice Data Logger Archive",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryPurple
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("voice_archive_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewSession,
                containerColor = PrimaryPurple,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("voice_archive_fab_new_session")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New Voice Log",
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        containerColor = BackgroundLight
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_archive_search_bar"),
                placeholder = {
                    Text("Search saved voice logs by title...")
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(24.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            // Header counter
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Archive,
                    contentDescription = null,
                    tint = PrimaryPurple,
                    modifier = Modifier.size(16.dp)
                )
                val count = filteredSessions.size
                val totalCount = savedSessions.size
                val countText = if (searchQuery.isBlank()) {
                    "$count saved voice log${if (count == 1) "" else "s"}"
                } else {
                    "$count of $totalCount matching voice log${if (count == 1) "" else "s"}"
                }
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Empty State or Session List
            if (filteredSessions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 32.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = PrimaryPurple.copy(alpha = 0.08f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Text(
                            text = if (searchQuery.isBlank()) {
                                "No saved voice logs"
                            } else {
                                "No matching voice logs found"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = if (searchQuery.isBlank()) {
                                "Create a voice logging session and tap Save to archive it here."
                            } else {
                                "Try searching for a different keyword or session title."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (searchQuery.isBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            FilledTonalButton(
                                onClick = onNewSession,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("voice_archive_button_new_session")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Voice Log")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredSessions, key = { it.id }) { session ->
                        val formattedDate = remember(session.timestamp) {
                            dateFormat.format(Date(session.timestamp))
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSession(session) }
                                .testTag("voice_archive_card_${session.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = PrimaryPurple.copy(alpha = 0.12f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = null,
                                            tint = PrimaryPurple,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = formattedDate,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = PrimaryPurple.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = "${session.logs.size} pair${if (session.logs.size == 1) "" else "s"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryPurple,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { onRequestDeleteSession(session) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("delete_voice_archive_${session.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete voice log session",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                        modifier = Modifier.size(20.dp)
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

/**
 * Screen 2: Active Voice Logger Session Editor
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveVoiceLoggerSessionScreen(
    session: VoiceLogSession,
    logs: List<VoiceLog>,
    activeRecording: ActiveState?,
    activePlaying: ActiveState?,
    dictationStatus: DictationStatus,
    viewModel: DualVoiceLoggerViewModel,
    onBackToArchive: () -> Unit,
    onOpenSaveDialog: () -> Unit
) {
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

    var logToDelete by remember { mutableStateOf<VoiceLog?>(null) }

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
                title = {
                    Column {
                        Text(
                            text = "Dual Voice Data Logger",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryPurple,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackToArchive,
                        modifier = Modifier.testTag("voice_editor_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Archive")
                    }
                },
                actions = {
                    // Save Session Action
                    IconButton(
                        onClick = onOpenSaveDialog,
                        modifier = Modifier.testTag("action_save_voice_session")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = "Save Session"
                        )
                    }

                    // Sequential Review (Dictation Mode)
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

                    // Export as ZIP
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
                FloatingActionButton(
                    onClick = { viewModel.addNewEmptyPair() },
                    modifier = Modifier.testTag("voice_editor_fab_add_pair")
                ) {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Session Title & Quick Save Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = session.title,
                        onValueChange = { viewModel.updateCurrentSessionTitle(it) },
                        label = { Text("Session Title") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_editor_title_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    FilledTonalButton(
                        onClick = onOpenSaveDialog,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("voice_editor_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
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
                                    .background(
                                        if (isRowActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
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
                                isRecording = activeRecording?.logId == log.id && activeRecording.type == VoiceType.LABEL,
                                isPlaying = (activePlaying?.logId == log.id && activePlaying.type == VoiceType.LABEL) || isLabelPlayingDict,
                                isDictationActive = isDictationActive,
                                isDictationTarget = isLabelPlayingDict,
                                onRecordClick = {
                                    if (activeRecording?.logId == log.id && activeRecording.type == VoiceType.LABEL) {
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
                                    if (activePlaying?.logId == log.id && activePlaying.type == VoiceType.LABEL) {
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
                                isRecording = activeRecording?.logId == log.id && activeRecording.type == VoiceType.DATA,
                                isPlaying = (activePlaying?.logId == log.id && activePlaying.type == VoiceType.DATA) || isDataPlayingDict,
                                isDictationActive = isDictationActive,
                                isDictationTarget = isDataPlayingDict,
                                onRecordClick = {
                                    if (activeRecording?.logId == log.id && activeRecording.type == VoiceType.DATA) {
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
                                    if (activePlaying?.logId == log.id && activePlaying.type == VoiceType.DATA) {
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

                val statusText = when (status.state) {
                    DictationState.PLAYING_LABEL -> "Playing Tag 🔊"
                    DictationState.PLAYING_DATA -> "Playing Measurement 📊"
                    DictationState.PAUSE_BETWEEN -> "Processing..."
                    DictationState.PAUSE_AFTER_ROW -> "Waiting for typing ⏳ (${status.countdownMs / 1000}s)"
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
    return String.format(Locale.US, "%d:%02d", minutes, remainingSeconds)
}
