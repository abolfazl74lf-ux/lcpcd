package com.example.ui.references

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.navigation.NavController
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.references.FolderEntity
import com.example.data.references.PageSearchResult
import com.example.data.references.PaperEntity
import com.example.ui.safety.sds.PdfViewerScreen
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Mendeley-style Scientific Reference Center Jetpack Compose Screen.
 *
 * Page-Level Deep Search Features:
 * 1. Deep FTS4 search with multi-snippet page-level hits per paper.
 * 2. Visual "Page {N}" badge indicators linking directly to exact PDF pages.
 * 3. Grouped reference cards displaying all occurrences across different pages.
 * 4. Research folder horizontal chips with creation and filtering.
 * 5. SAF PDF document picker via ActivityResultContracts.OpenDocument.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScientificReferenceScreen(
    selectionMode: Boolean = false,
    navController: NavController? = null,
    onBack: () -> Unit = {},
    onNavigateToPublisherSearch: () -> Unit = {},
    onPaperSelected: ((PaperEntity) -> Unit)? = null,
    viewModel: ReferenceViewModel = viewModel(
        factory = ReferenceViewModel.Factory(
            LocalContext.current.applicationContext as Application
        )
    )
) {
    val context = LocalContext.current

    val handlePaperSelection: (PaperEntity) -> Unit = { paper ->
        val citationText = "[Ref: ${paper.title} - ${paper.author}]"
        navController?.previousBackStackEntry?.savedStateHandle?.set("selectedCitation", citationText)
        onPaperSelected?.invoke(paper)
        if (navController != null) {
            navController.popBackStack()
        } else {
            onBack()
        }
    }

    // Observe ViewModel States
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val selectedFolderId by viewModel.selectedFolderId.collectAsStateWithLifecycle()
    val currentFolderPapers by viewModel.currentFolderPapers.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()
    val isFetchingMetadata by viewModel.isFetchingMetadata.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    // Dialog & Interaction States
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var paperToMove by remember { mutableStateOf<PaperEntity?>(null) }
    var paperToDelete by remember { mutableStateOf<PaperEntity?>(null) }
    var viewingPaper by remember { mutableStateOf<PaperEntity?>(null) }
    var viewingInitialPage by remember { mutableIntStateOf(1) }

    // SAF PDF Picker Launcher (application/pdf)
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.importPdf(it, selectedFolderId)
        }
    }

    // Fullscreen In-App PDF Viewer (Opens to exact matched page!)
    viewingPaper?.let { paper ->
        val file = File(paper.uri)
        if (file.exists()) {
            PdfViewerScreen(
                file = file,
                displayTitle = paper.title,
                initialPage = viewingInitialPage,
                onBack = { viewingPaper = null }
            )
            return
        } else {
            Toast.makeText(context, "PDF file not found in local storage", Toast.LENGTH_SHORT).show()
            viewingPaper = null
        }
    }

    // Handle system back navigation (clears search first if active)
    BackHandler {
        if (searchQuery.isNotEmpty()) {
            viewModel.clearSearch()
        } else {
            onBack()
        }
    }

    // Feedback toasts
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (selectionMode) "Select Reference" else "Reference Center",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (selectionMode) "Tap a paper to cite in note" else "Page-Level Deep Full-Text Search",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ref_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (navController != null) {
                                navController.navigate("dashboard") {
                                    popUpTo("dashboard") { inclusive = false }
                                }
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("ref_dashboard_quick_access")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Main Dashboard",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onNavigateToPublisherSearch,
                        modifier = Modifier.testTag("ref_online_publisher_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = "Online Publisher Search",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    pdfPickerLauncher.launch(arrayOf("application/pdf"))
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null
                    )
                },
                text = { Text("Add Paper") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("ref_add_paper_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Background Extraction & Crossref Metadata Progress Banner
            AnimatedVisibility(
                visible = isImporting || isFetchingMetadata,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isFetchingMetadata) {
                                "Scanning DOI and fetching from Crossref..."
                            } else {
                                statusMessage ?: "Indexing PDF page-by-page..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            if (selectionMode) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("ref_selection_mode_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Citation Selection Active",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Tap any reference card to insert citation into your note.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            // =================================================================
            // 1. Search Bar (Triggers Deep Text Search)
            // =================================================================
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.searchPapers(it) },
                placeholder = {
                    Text("Search PDF body with page numbers (e.g., hydrogel)...")
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Icon",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.clearSearch() },
                            modifier = Modifier.testTag("ref_clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear Search"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("ref_search_bar")
            )

            // Deep Page-Level Search Active Badge
            if (searchQuery.isNotBlank()) {
                val totalPageMatches = searchResults.sumOf { it.pageMatches.size }
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TravelExplore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Found $totalPageMatches occurrence(s) across ${searchResults.size} paper(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // =================================================================
            // 2. Folder Navigation Section (Chips)
            // =================================================================
            Text(
                text = "Folders & Collections",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("ref_folder_chips_row")
            ) {
                // "All Papers" Chip
                item {
                    FilterChip(
                        selected = selectedFolderId == null,
                        onClick = { viewModel.selectFolder(null) },
                        label = { Text("All Papers (${currentFolderPapers.size})") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.FolderSpecial,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                // Dynamic Folders Chips
                items(folders, key = { it.id }) { folder ->
                    FilterChip(
                        selected = selectedFolderId == folder.id,
                        onClick = { viewModel.selectFolder(folder.id) },
                        label = { Text(folder.name) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { viewModel.deleteFolder(folder.id) },
                                modifier = Modifier.size(18.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete folder",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }

                // "+ New Folder" Action Chip
                item {
                    AssistChip(
                        onClick = { showCreateFolderDialog = true },
                        label = { Text("New Folder") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CreateNewFolder,
                                contentDescription = "Create Folder",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.testTag("ref_new_folder_chip")
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 1.dp
            )

            // =================================================================
            // 3. Main List: Reference Cards (with Page Snippets)
            // =================================================================
            val isSearchActive = searchQuery.isNotBlank()
            val hasItems = if (isSearchActive) searchResults.isNotEmpty() else currentFolderPapers.isNotEmpty()

            if (!hasItems) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSearchActive) Icons.Default.SearchOff else Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isSearchActive) "No body occurrences for \"$searchQuery\"" else "No papers in this folder",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isSearchActive) "Try another search term or remove filter." else "Tap '+ Add Paper' to import scientific PDFs and index full text.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ref_papers_list")
                ) {
                    if (isSearchActive) {
                        // Render Search Results with All Matched Page Snippets
                        items(searchResults, key = { it.paper.id }) { result ->
                            val folderName = folders.find { it.id == result.paper.folderId }?.name
                            ReferenceCard(
                                paper = result.paper,
                                folderName = folderName,
                                pageMatches = result.pageMatches,
                                selectionMode = selectionMode,
                                onSelectPaper = { handlePaperSelection(result.paper) },
                                onOpenPdf = { page ->
                                    if (selectionMode) {
                                        handlePaperSelection(result.paper)
                                    } else {
                                        viewingInitialPage = page
                                        viewingPaper = result.paper
                                    }
                                },
                                onMoveFolder = { paperToMove = result.paper },
                                onDelete = { paperToDelete = result.paper },
                                onFetchCrossref = {
                                    if (result.paper.doi.isNotBlank()) {
                                        viewModel.fetchCrossrefForPaper(result.paper.id, result.paper.doi)
                                    }
                                }
                            )
                        }
                    } else {
                        // Render Normal Paper Cards without Search Snippets
                        items(currentFolderPapers, key = { it.id }) { paper ->
                            val folderName = folders.find { it.id == paper.folderId }?.name
                            ReferenceCard(
                                paper = paper,
                                folderName = folderName,
                                pageMatches = emptyList(),
                                selectionMode = selectionMode,
                                onSelectPaper = { handlePaperSelection(paper) },
                                onOpenPdf = { page ->
                                    if (selectionMode) {
                                        handlePaperSelection(paper)
                                    } else {
                                        viewingInitialPage = page
                                        viewingPaper = paper
                                    }
                                },
                                onMoveFolder = { paperToMove = paper },
                                onDelete = { paperToDelete = paper },
                                onFetchCrossref = {
                                    if (paper.doi.isNotBlank()) {
                                        viewModel.fetchCrossrefForPaper(paper.id, paper.doi)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // =========================================================================
    // Dialogs: Create Folder, Move Paper, Delete Confirmation
    // =========================================================================

    // Create Folder Dialog
    if (showCreateFolderDialog) {
        var folderNameInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create Research Folder") },
            text = {
                OutlinedTextField(
                    value = folderNameInput,
                    onValueChange = { folderNameInput = it },
                    label = { Text("Folder Name") },
                    placeholder = { Text("e.g., Polymer Chemistry") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (folderNameInput.isNotBlank()) {
                            viewModel.createFolder(folderNameInput)
                            showCreateFolderDialog = false
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Move Paper to Folder Dialog
    paperToMove?.let { paper ->
        AlertDialog(
            onDismissRequest = { paperToMove = null },
            title = { Text("Move to Folder") },
            text = {
                Column {
                    Text(
                        text = paper.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Unfiled / Root Option
                    Surface(
                        color = if (paper.folderId == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.movePaperToFolder(paper.id, null)
                                paperToMove = null
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "Unfiled / All Papers",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    // Existing Folders
                    folders.forEach { folder ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = if (paper.folderId == folder.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.movePaperToFolder(paper.id, folder.id)
                                    paperToMove = null
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = folder.name,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { paperToMove = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Delete Paper Confirmation Dialog
    paperToDelete?.let { paper ->
        AlertDialog(
            onDismissRequest = { paperToDelete = null },
            title = { Text("Delete Reference?") },
            text = {
                Text("Are you sure you want to remove \"${paper.title}\" and delete its indexed full-text content?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePaper(paper.id)
                        paperToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { paperToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Individual Paper Reference Card displaying metadata, actions,
 * and a Column of all matched snippets with "Page {N}" tags.
 */
@Composable
fun ReferenceCard(
    paper: PaperEntity,
    folderName: String?,
    pageMatches: List<PageSearchResult>,
    selectionMode: Boolean = false,
    onSelectPaper: () -> Unit = {},
    onOpenPdf: (page: Int) -> Unit,
    onMoveFolder: () -> Unit,
    onDelete: () -> Unit,
    onFetchCrossref: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (selectionMode) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .testTag("ref_paper_card_${paper.id}")
            .then(
                if (selectionMode) {
                    Modifier
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onSelectPaper)
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Title, Authors, Citation
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Paper Title
                Text(
                    text = paper.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Authors Row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = paper.authors.ifBlank { "Unknown Author" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Journal & Citation details line (e.g. Biomaterials, Vol. 328, pp. 920-934)
                val citation = remember(paper.journal, paper.volume, paper.issue, paper.pagesRange, paper.year) {
                    buildString {
                        if (paper.journal.isNotBlank()) append(paper.journal)
                        if (paper.volume.isNotBlank()) append(", Vol. ").append(paper.volume)
                        if (paper.issue.isNotBlank()) append(" (${paper.issue})")
                        if (paper.pagesRange.isNotBlank()) append(", pp. ").append(paper.pagesRange)
                        if (paper.year.isNotBlank() && paper.journal.isNotBlank()) append(" (${paper.year})")
                    }
                }
                if (citation.isNotBlank()) {
                    Text(
                        text = citation,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Expandable Abstract Section
            var isAbstractExpanded by remember { mutableStateOf(false) }
            if (paper.abstractText.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isAbstractExpanded = !isAbstractExpanded }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Subject,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Abstract",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (isAbstractExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isAbstractExpanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = paper.abstractText,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (isAbstractExpanded) 30 else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Keywords Badges Row
            if (paper.keywords.isNotBlank()) {
                val keywordsList = remember(paper.keywords) {
                    paper.keywords.split(",", "·").map { it.trim() }.filter { it.isNotBlank() }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(keywordsList.take(6)) { kw ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = kw,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // =================================================================
            // Mendeley-Style Column of Page Matches with "Page {N}" / "Overview" Badges
            // =================================================================
            if (pageMatches.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FindInPage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${pageMatches.size} match${if (pageMatches.size > 1) "es" else ""} found in body:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    pageMatches.forEach { match ->
                        val isOverview = match.pageNumber == 0
                        Surface(
                            color = if (isOverview) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isOverview) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPdf(if (isOverview) 1 else match.pageNumber) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                // "Page {pageNumber}" / "Overview" Badge
                                Surface(
                                    color = if (isOverview) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.padding(top = 1.dp)
                                ) {
                                    Text(
                                        text = if (isOverview) "Overview" else "Page ${match.pageNumber}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isOverview) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Snippet Text with highlighted <b> tags
                                Text(
                                    text = parseSnippetHtml(match.matchSnippet, if (isOverview) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Badges Row: Year, Folder, and Document Format
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Year Badge
                if (paper.year.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = paper.year,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Folder Badge
                if (folderName != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = folderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // PDF Format Badge
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "PDF",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // DOI Badge
                if (paper.doi.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.clickable {
                            clipboardManager.setText(AnnotatedString(paper.doi))
                            Toast.makeText(context, "DOI copied: ${paper.doi}", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "DOI",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                // Publisher Badge
                if (paper.publisher.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = paper.publisher,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                val formattedDate = remember(paper.addedDate) {
                    val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                    sdf.format(Date(paper.addedDate))
                }
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // Card Action Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                // Move Folder Button
                TextButton(
                    onClick = onMoveFolder,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
                        contentDescription = "Move to folder",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Move", style = MaterialTheme.typography.labelMedium)
                }

                // Copy Citation Button
                IconButton(
                    onClick = {
                        val citation = "${paper.authors} (${paper.year}). ${paper.title}."
                        clipboardManager.setText(AnnotatedString(citation))
                        Toast.makeText(context, "Citation copied!", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Citation",
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Refresh / Re-query Crossref Button
                if (paper.doi.isNotBlank()) {
                    IconButton(onClick = onFetchCrossref) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Refresh from Crossref",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Delete Button
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Paper",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (selectionMode) {
                    Button(
                        onClick = onSelectPaper,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ref_select_citation_btn_${paper.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Select Citation",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    // Open & View PDF Button (Opens to Page 1 by default, or specific page if clicked from snippet)
                    Button(
                        onClick = { onOpenPdf(1) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Open PDF",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Parses SQLite FTS snippet HTML tags (<b>...</b>) into Compose AnnotatedString
 * with bold styling and custom highlight coloring.
 */
private fun parseSnippetHtml(snippetText: String, highlightColor: Color): AnnotatedString {
    val builder = AnnotatedString.Builder()
    val parts = snippetText.split("<b>")
    for (i in parts.indices) {
        if (i == 0) {
            builder.append(parts[0])
        } else {
            val subParts = parts[i].split("</b>", limit = 2)
            if (subParts.isNotEmpty()) {
                builder.pushStyle(
                    SpanStyle(
                        fontWeight = FontWeight.ExtraBold,
                        color = highlightColor
                    )
                )
                builder.append(subParts[0])
                builder.pop()
                if (subParts.size > 1) {
                    builder.append(subParts[1])
                }
            } else {
                builder.append(parts[i])
            }
        }
    }
    return builder.toAnnotatedString()
}
