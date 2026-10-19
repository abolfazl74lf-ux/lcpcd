package com.example.ui.calculators.labtape

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.calctape.CalcTapeEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// High-contrast Scientific Dark Theme Colors matching SmartTape
private val ArchiveBgDark = Color(0xFF121820)
private val ArchiveSurfaceDark = Color(0xFF17202B)
private val ArchiveCardBgDark = Color(0xFF1E2632)
private val ArchiveAccentCyan = Color(0xFF00D2D3)
private val ArchiveTextPrimary = Color(0xFFF8FAFC)
private val ArchiveTextSecondary = Color(0xFFCBD5E1)
private val ArchiveTextMuted = Color(0xFF8395A7)
private val ArchiveDangerColor = Color(0xFFFF6B6B)

/**
 * Standalone CalcArchiveScreen: Main project-based landing screen for the Smart Lab Tape tool.
 * Provides a dedicated archive of saved calculation sessions with real-time search,
 * step count summaries, item deletion, and a Floating Action Button (FAB) to launch
 * a new calculation tape.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalcArchiveScreen(
    onBack: () -> Unit,
    onNewTape: () -> Unit,
    onOpenTape: (String) -> Unit,
    viewModel: SmartTapeViewModel = viewModel(
        factory = SmartTapeViewModel.Factory(
            LocalContext.current.applicationContext as Application
        )
    )
) {
    val savedTapes by viewModel.savedTapes.collectAsStateWithLifecycle()
    val searchQuery by viewModel.savedTapesSearchQuery.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var tapeToDelete by remember { mutableStateOf<CalcTapeEntity?>(null) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ArchiveBgDark)
            .testTag("calc_archive_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Saved Lab Calculations",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ArchiveTextPrimary
                        )
                        Text(
                            text = "Smart Lab Tape Sessions Archive",
                            style = MaterialTheme.typography.bodySmall,
                            color = ArchiveAccentCyan
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("calc_archive_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = ArchiveTextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ArchiveSurfaceDark
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewTape,
                containerColor = ArchiveAccentCyan,
                contentColor = ArchiveBgDark,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier.testTag("calc_archive_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New Calculation Tape",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ArchiveBgDark)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // 1. Search Bar at the top to filter saved calculator sessions
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.searchSavedTapes(it) },
                placeholder = {
                    Text(
                        text = "Search saved calculations by title...",
                        color = ArchiveTextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = ArchiveAccentCyan
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.searchSavedTapes("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search",
                                tint = ArchiveTextSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = ArchiveTextPrimary,
                    unfocusedTextColor = ArchiveTextPrimary,
                    focusedBorderColor = ArchiveAccentCyan,
                    unfocusedBorderColor = ArchiveTextSecondary.copy(alpha = 0.35f),
                    focusedContainerColor = ArchiveSurfaceDark,
                    unfocusedContainerColor = ArchiveSurfaceDark
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calc_archive_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Archive status & session count badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = null,
                        tint = ArchiveAccentCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (searchQuery.isBlank()) {
                            "${savedTapes.size} archived calculation session(s)"
                        } else {
                            "${savedTapes.size} result(s) found"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ArchiveTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 2. LazyColumn of saved tapes or Empty State
            if (savedTapes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ArchiveSurfaceDark,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = ArchiveAccentCyan,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "No matching calculations found"
                            } else {
                                "No saved calculation tapes yet"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ArchiveTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "Try searching with different keywords."
                            } else {
                                "Tap the \"+\" button below to start a new Smart Lab Tape calculation session."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ArchiveTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        if (searchQuery.isNotBlank()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedButton(
                                onClick = { viewModel.searchSavedTapes("") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ArchiveAccentCyan),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Clear Search")
                            }
                        } else {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onNewTape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ArchiveAccentCyan,
                                    contentColor = ArchiveBgDark
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start New Calculation", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("calc_archive_list")
                ) {
                    items(savedTapes, key = { it.id }) { tape ->
                        CalcArchiveItemCard(
                            tape = tape,
                            onOpen = { onOpenTape(tape.id) },
                            onDelete = { tapeToDelete = tape }
                        )
                    }
                }
            }
        }
    }

    // Confirmation dialog before deleting a tape
    tapeToDelete?.let { tape ->
        AlertDialog(
            onDismissRequest = { tapeToDelete = null },
            title = {
                Text(
                    text = "Delete Saved Calculation?",
                    color = ArchiveTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete \"${tape.title}\" from the archive?",
                    color = ArchiveTextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSavedTape(tape.id)
                        tapeToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ArchiveDangerColor)
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tapeToDelete = null }) {
                    Text("Cancel", color = ArchiveTextSecondary)
                }
            },
            containerColor = ArchiveSurfaceDark
        )
    }
}

/**
 * Individual saved calculation tape card displayed in [CalcArchiveScreen].
 */
@Composable
fun CalcArchiveItemCard(
    tape: CalcTapeEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val formattedDate = remember(tape.timestamp) {
        val sdf = SimpleDateFormat("yyyy/MM/dd · HH:mm", Locale.getDefault())
        sdf.format(Date(tape.timestamp))
    }

    ElevatedCard(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = ArchiveCardBgDark
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onOpen() }
            .testTag("calc_archive_item_${tape.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Icon indicator
            Surface(
                shape = CircleShape,
                color = ArchiveSurfaceDark,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = null,
                        tint = ArchiveAccentCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Title
                Text(
                    text = tape.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ArchiveTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Metadata Row: Formatted Timestamp and Step Count
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArchiveTextMuted
                    )

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ArchiveAccentCyan.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "${tape.steps.size} step${if (tape.steps.size > 1) "s" else ""}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = ArchiveAccentCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Delete action button
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("delete_tape_${tape.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete calculation",
                    tint = ArchiveDangerColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * SavedLabCalculationsArchiveScreen provides the exact composable referenced in specifications.
 */
@Composable
fun SavedLabCalculationsArchiveScreen(
    onBack: () -> Unit,
    onNewTape: () -> Unit,
    onOpenTape: (String) -> Unit,
    viewModel: SmartTapeViewModel = viewModel(
        factory = SmartTapeViewModel.Factory(
            LocalContext.current.applicationContext as Application
        )
    )
) {
    CalcArchiveScreen(
        onBack = onBack,
        onNewTape = onNewTape,
        onOpenTape = onOpenTape,
        viewModel = viewModel
    )
}

