package com.example.ui.calculators.sheet

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabCalcSheetScreen(
    viewModel: LabCalcSheetViewModel = viewModel(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedCells by viewModel.selectedCells.collectAsStateWithLifecycle()
    val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
    val savedSheets by viewModel.savedSheets.collectAsStateWithLifecycle()
    val currentSheetName by viewModel.currentSheetName.collectAsStateWithLifecycle()

    var activeCellId by remember { mutableStateOf("A1") }
    var showClearDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showLoadDialog by remember { mutableStateOf(false) }
    var saveSheetNameInput by remember { mutableStateOf("") }
    var sheetToDelete by remember { mutableStateOf<LabSheetSession?>(null) }

    val horizontalScrollState = rememberScrollState()
    val verticalListState = rememberLazyListState()

    val rowHeaderWidth = 44.dp
    val cellWidth = 96.dp
    val cellHeight = 44.dp

    val dateFormat = remember {
        SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault())
    }

    // Real-time quick stats for selected cells
    val quickStats by remember(selectedCells, viewModel.rawCells) {
        derivedStateOf { viewModel.calculateQuickStats() }
    }

    // CSV Export Activity Result Launcher
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        val csvContent = viewModel.exportToCsvString()
                        stream.write(csvContent.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                    snackbarHostState.showSnackbar("Spreadsheet successfully exported to CSV!")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Export failed: ${e.localizedMessage}")
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lab Calc Sheet",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentSheetName ?: "Mobile Laboratory Spreadsheet",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryPurple,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("sheet_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    var showOverflowMenu by remember { mutableStateOf(false) }

                    // 1. Save Sheet (Visible Action Icon)
                    IconButton(
                        onClick = {
                            saveSheetNameInput = currentSheetName ?: "Lab Session ${savedSheets.size + 1}"
                            showSaveDialog = true
                        },
                        modifier = Modifier.testTag("action_save_sheet")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = "Save Sheet"
                        )
                    }

                    // 2. Export CSV (Visible Action Icon)
                    IconButton(
                        onClick = {
                            val defaultName = "${(currentSheetName ?: "LabData").replace(" ", "_")}.csv"
                            exportCsvLauncher.launch(defaultName)
                        },
                        modifier = Modifier.testTag("action_export_csv")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = "Export CSV",
                            tint = PrimaryPurple
                        )
                    }

                    // 3. Overflow 3-dot Menu (DropdownMenu)
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("action_sheet_overflow_menu")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options"
                            )
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            // Selection Mode toggle
                            DropdownMenuItem(
                                text = {
                                    Text(if (isSelectionMode) "Disable Selection Mode" else "Enable Selection Mode")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.SelectAll,
                                        contentDescription = null,
                                        tint = if (isSelectionMode) PrimaryPurple else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.toggleSelectionMode()
                                },
                                modifier = Modifier.testTag("menu_toggle_selection_mode")
                            )

                            // Clear / Delete Sheet
                            DropdownMenuItem(
                                text = {
                                    Text("Clear All Cells", color = MaterialTheme.colorScheme.error)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.DeleteSweep,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showClearDialog = true
                                },
                                modifier = Modifier.testTag("menu_clear_sheet")
                            )

                            // Formula Reference / Info
                            DropdownMenuItem(
                                text = { Text("Formula Reference") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showHelpDialog = true
                                },
                                modifier = Modifier.testTag("menu_sheet_info")
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            // -----------------------------------------------------------------
            // 2. Quick Stats Bar (Bottom Bar)
            // -----------------------------------------------------------------
            AnimatedVisibility(
                visible = selectedCells.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Count stat
                            StatBadge(label = "Count", value = quickStats?.selectedCount?.toString() ?: "0")

                            // Sum stat
                            if (quickStats?.sum != null) {
                                StatBadge(label = "Sum", value = LabCalcSheetViewModel.formatNumber(quickStats!!.sum!!))
                            }

                            // Avg stat
                            if (quickStats?.average != null) {
                                StatBadge(label = "Avg", value = LabCalcSheetViewModel.formatNumber(quickStats!!.average!!))
                            }
                        }

                        // Dismiss / Clear Selection Button
                        IconButton(
                            onClick = { viewModel.clearSelection() },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("button_clear_selection")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Selection",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = BackgroundLight
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // -----------------------------------------------------------------
            // Formula & Active Cell Bar
            // -----------------------------------------------------------------
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Active Cell Indicator Box (e.g. "B2")
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PrimaryPurple.copy(alpha = 0.12f),
                            modifier = Modifier
                                .width(56.dp)
                                .height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = activeCellId,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryPurple
                                )
                            }
                        }

                        // Formula "fx" icon indicator
                        Text(
                            text = "fx",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            color = PrimaryPurple
                        )

                        // Formula Input Field for the Active Cell
                        val activeRawValue = viewModel.getRawValue(activeCellId)
                        OutlinedTextField(
                            value = activeRawValue,
                            onValueChange = { newVal ->
                                viewModel.updateCell(activeCellId, newVal)
                            },
                            placeholder = { Text("Enter value or =SUM(A1:A5)") },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TextDark
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("formula_input_field")
                        )
                    }

                    // Selection Mode hint & Quick formula shortcuts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSelectionMode) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PrimaryPurple.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "Selection Mode Active (Tap or Drag cells)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryPurple,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val shortcuts = listOf("=", "SUM(", "AVERAGE(", "+", "-", "*", "/", "(", ")", ":")
                        shortcuts.forEach { token ->
                            AssistChip(
                                onClick = {
                                    val current = viewModel.getRawValue(activeCellId)
                                    viewModel.updateCell(activeCellId, current + token)
                                },
                                label = {
                                    Text(
                                        text = token,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(30.dp)
                            )
                        }
                    }
                }
            }

            // -----------------------------------------------------------------
            // Spreadsheet Grid with Frozen Headers & Drag-To-Select
            // -----------------------------------------------------------------
            var dragStartCell by remember { mutableStateOf<String?>(null) }

            val rowHeaderWidthPx = with(density) { rowHeaderWidth.toPx() }
            val cellWidthPx = with(density) { cellWidth.toPx() }
            val cellHeightPx = with(density) { cellHeight.toPx() }

            fun getCellAtOffset(x: Float, y: Float): String? {
                val scrollXPx = horizontalScrollState.value.toFloat()
                val xInContent = x - rowHeaderWidthPx + scrollXPx
                if (xInContent < 0) return null
                val colIndex = (xInContent / cellWidthPx).toInt()
                if (colIndex !in 0 until LabCalcSheetViewModel.COLUMNS.size) return null

                val firstIndex = verticalListState.firstVisibleItemIndex
                val firstOffset = verticalListState.firstVisibleItemScrollOffset
                val totalY = y + (firstIndex * cellHeightPx + firstOffset)
                val rowIndex = (totalY / cellHeightPx).toInt()
                if (rowIndex !in 0 until LabCalcSheetViewModel.TOTAL_ROWS) return null

                val col = LabCalcSheetViewModel.COLUMNS[colIndex]
                val row = rowIndex + 1
                return "$col$row"
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFE0E0E0))
            ) {
                // FROZEN TOP ROW: Column Letters (A, B, C, D, E, F)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF0F0F0))
                ) {
                    // Frozen Top-Left Intersection Box
                    Box(
                        modifier = Modifier
                            .width(rowHeaderWidth)
                            .height(cellHeight)
                            .background(Color(0xFFE8E8E8))
                            .border(width = 0.5.dp, color = Color(0xFFCCCCCC)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Functions,
                            contentDescription = null,
                            tint = PrimaryPurple.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Scrollable Column Letters (synced with horizontalScrollState)
                    Row(
                        modifier = Modifier.horizontalScroll(horizontalScrollState)
                    ) {
                        LabCalcSheetViewModel.COLUMNS.forEach { col ->
                            Box(
                                modifier = Modifier
                                    .width(cellWidth)
                                    .height(cellHeight)
                                    .background(Color(0xFFF4F4F6))
                                    .border(width = 0.5.dp, color = Color(0xFFD0D0D0)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = col.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF424242)
                                )
                            }
                        }
                    }
                }

                // VERTICAL SCROLLABLE ROWS: Row number (frozen) + Data cells
                LazyColumn(
                    state = verticalListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .pointerInput(isSelectionMode) {
                            if (isSelectionMode) {
                                // In Selection Mode: immediate drag selects range
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val cell = getCellAtOffset(offset.x, offset.y)
                                        if (cell != null) {
                                            dragStartCell = cell
                                            viewModel.selectSingleCell(cell)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val currentCell = getCellAtOffset(change.position.x, change.position.y)
                                        if (currentCell != null && dragStartCell != null) {
                                            viewModel.selectRange(dragStartCell!!, currentCell)
                                        }
                                    },
                                    onDragEnd = { dragStartCell = null },
                                    onDragCancel = { dragStartCell = null }
                                )
                            } else {
                                // When Selection Mode is OFF: Long-press to drag select
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { offset ->
                                        val cell = getCellAtOffset(offset.x, offset.y)
                                        if (cell != null) {
                                            dragStartCell = cell
                                            viewModel.selectSingleCell(cell)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val currentCell = getCellAtOffset(change.position.x, change.position.y)
                                        if (currentCell != null && dragStartCell != null) {
                                            viewModel.selectRange(dragStartCell!!, currentCell)
                                        }
                                    },
                                    onDragEnd = { dragStartCell = null },
                                    onDragCancel = { dragStartCell = null }
                                )
                            }
                        }
                ) {
                    items(count = LabCalcSheetViewModel.TOTAL_ROWS, key = { it + 1 }) { index ->
                        val rowNum = index + 1
                        Row(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Frozen Row Number Header on the left
                            Box(
                                modifier = Modifier
                                    .width(rowHeaderWidth)
                                    .height(cellHeight)
                                    .background(Color(0xFFF4F4F6))
                                    .border(width = 0.5.dp, color = Color(0xFFD0D0D0)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = rowNum.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF616161)
                                )
                            }

                            // Data Cells for this row (synced with horizontalScrollState)
                            Row(
                                modifier = Modifier.horizontalScroll(horizontalScrollState)
                            ) {
                                LabCalcSheetViewModel.COLUMNS.forEach { col ->
                                    val cellId = "$col$rowNum"
                                    val isFocused = activeCellId == cellId
                                    val isSelected = selectedCells.contains(cellId)
                                    val rawValue = viewModel.getRawValue(cellId)
                                    val evaluatedValue = viewModel.getEvaluatedValue(cellId)

                                    SpreadsheetCell(
                                        cellId = cellId,
                                        width = cellWidth,
                                        height = cellHeight,
                                        isFocused = isFocused,
                                        isSelected = isSelected,
                                        rawValue = rawValue,
                                        evaluatedValue = evaluatedValue,
                                        onSelect = {
                                            if (isSelectionMode) {
                                                viewModel.toggleCellSelection(cellId)
                                            } else {
                                                activeCellId = cellId
                                            }
                                        },
                                        onValueChange = { newVal -> viewModel.updateCell(cellId, newVal) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // -----------------------------------------------------------------
    // Save Sheet Dialog
    // -----------------------------------------------------------------
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Lab Sheet", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Save all 180 cells and active formulas to local storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = saveSheetNameInput,
                        onValueChange = { saveSheetNameInput = it },
                        label = { Text("Sheet Name") },
                        placeholder = { Text("e.g. BSA Calibration 595nm") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_save_sheet_name")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (saveSheetNameInput.isNotBlank()) {
                            viewModel.saveCurrentSheet(saveSheetNameInput.trim())
                            showSaveDialog = false
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Saved sheet \"${saveSheetNameInput.trim()}\"")
                            }
                        }
                    },
                    enabled = saveSheetNameInput.isNotBlank(),
                    modifier = Modifier.testTag("button_confirm_save_sheet")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // -----------------------------------------------------------------
    // Load / Manage Saved Sheets Dialog
    // -----------------------------------------------------------------
    if (showLoadDialog) {
        AlertDialog(
            onDismissRequest = { showLoadDialog = false },
            title = {
                Text(
                    text = "Saved Lab Sheets (${savedSheets.size})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (savedSheets.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No saved sheets found.\nTap the Save icon in the top bar to save your current sheet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(savedSheets, key = { it.id }) { sheet ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BackgroundLight,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sheet.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${sheet.cellsData.size} cells · ${dateFormat.format(Date(sheet.lastModified))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                viewModel.loadSheet(sheet)
                                                showLoadDialog = false
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar("Loaded \"${sheet.name}\"")
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("button_load_sheet_${sheet.id}")
                                        ) {
                                            Text("Load", fontSize = 12.sp)
                                        }

                                        IconButton(
                                            onClick = { sheetToDelete = sheet },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("button_delete_sheet_${sheet.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete Sheet",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLoadDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Delete confirmation dialog
    if (sheetToDelete != null) {
        val target = sheetToDelete!!
        AlertDialog(
            onDismissRequest = { sheetToDelete = null },
            title = { Text("Delete Sheet?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete \"${target.name}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSheet(target.id)
                        sheetToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { sheetToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // -----------------------------------------------------------------
    // Clear All Confirmation Dialog
    // -----------------------------------------------------------------
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Entire Spreadsheet?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "This will erase all entries and formulas from all 180 cells (A1 to F30). This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAll()
                        activeCellId = "A1"
                        showClearDialog = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Spreadsheet cleared.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_clear_sheet_button")
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // -----------------------------------------------------------------
    // Formula Reference Dialog
    // -----------------------------------------------------------------
    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Formula & Syntax Reference", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Start any formula with an equals sign (=). Formulas recalculate automatically when referenced cells change.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Supported Functions:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryPurple
                            )
                            Text(
                                text = "• =SUM(A1:A5)\n  Calculates sum of numbers in the range.\n• =AVERAGE(B2:D2)\n  Computes arithmetic mean of the range.",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Arithmetic Operators:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryPurple
                            )
                            Text(
                                text = "• Cell Math: =A1 + B1\n• Subtraction: =B2 - A2\n• Multiply/Divide: =A1 * 2 / 5\n• Parentheses: =(A1 + A2) * 1.5",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Text(
                        text = "Tap the Selection Mode icon in the top bar to toggle or drag across cells to view real-time Count, Sum, and Average.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Got It")
                }
            }
        )
    }
}

@Composable
private fun StatBadge(label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = PrimaryPurple
        )
    }
}

/**
 * Individual Excel-like spreadsheet cell.
 * Shows raw formula input when focused, and evaluated result when unfocused.
 * Highlights with primaryContainer color when included in selectedCells.
 */
@Composable
private fun SpreadsheetCell(
    cellId: String,
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    isFocused: Boolean,
    isSelected: Boolean,
    rawValue: String,
    evaluatedValue: String,
    onSelect: () -> Unit,
    onValueChange: (String) -> Unit
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            focusRequester.requestFocus()
        }
    }

    val isError = evaluatedValue.startsWith("#")
    val isFormula = rawValue.startsWith("=")

    val backgroundColor = when {
        isFocused -> Color(0xFFE8DEF8) // active cell focus tint
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f) // distinct selection highlight
        isError -> Color(0xFFFFEBEE)   // soft red error background
        isFormula -> Color(0xFFFAFAFE) // subtle formula cell tint
        else -> Color.White
    }

    val borderColor = when {
        isFocused -> PrimaryPurple
        isSelected -> PrimaryPurple.copy(alpha = 0.85f)
        else -> Color(0xFFD6D6D6)
    }
    val borderWidth = if (isFocused || isSelected) 2.dp else 0.5.dp

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(backgroundColor)
            .border(width = borderWidth, color = borderColor)
            .clickable { onSelect() }
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("cell_$cellId"),
        contentAlignment = Alignment.CenterStart
    ) {
        if (isFocused) {
            // Edit Mode: Show and edit the raw input directly inside the cell
            BasicTextField(
                value = rawValue,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    color = TextDark
                ),
                cursorBrush = SolidColor(PrimaryPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        } else {
            // Display Mode: Show the evaluated formula result
            val isNumeric = evaluatedValue.toDoubleOrNull() != null
            val textColor = when {
                isError -> MaterialTheme.colorScheme.error
                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                isNumeric -> Color(0xFF0D47A1) // Deep blue for numbers
                else -> TextDark
            }

            Text(
                text = evaluatedValue,
                style = TextStyle(
                    fontSize = 12.sp,
                    fontFamily = if (isNumeric || isError) FontFamily.Monospace else FontFamily.SansSerif,
                    fontWeight = if (isError || isSelected) FontWeight.Bold else FontWeight.Normal,
                    textAlign = if (isNumeric || isError) TextAlign.End else TextAlign.Start,
                    color = textColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
