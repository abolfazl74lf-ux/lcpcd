cat << 'INNER_EOF' > app/src/main/java/com/example/ui/safety/sds/OfflineSdsScreen.kt
package com.example.ui.safety.sds

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineSdsScreen(
    onBack: () -> Unit,
    viewModel: OfflineSdsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var selectedPdfFile by remember { mutableStateOf<File?>(null) }
    var fileToRename by remember { mutableStateOf<File?>(null) }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let { viewModel.importPdf(it) }
        }
    )

    BackHandler(enabled = selectedPdfFile != null) {
        selectedPdfFile = null
    }

    if (fileToRename != null) {
        RenamePdfDialog(
            currentName = fileToRename!!.name,
            onDismiss = { fileToRename = null },
            onConfirm = { newName ->
                val success = viewModel.renamePdf(fileToRename!!, newName)
                if (!success) {
                    Toast.makeText(context, "Rename failed or file exists", Toast.LENGTH_SHORT).show()
                }
                fileToRename = null
            }
        )
    }

    if (selectedPdfFile != null) {
        PdfViewerScreen(
            file = selectedPdfFile!!,
            onBack = { selectedPdfFile = null }
        )
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (uiState.isOnlineSearchMode) "Online SDS Search" else "Saved SDS PDFs") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            },
            floatingActionButton = {
                if (!uiState.isOnlineSearchMode) {
                    FloatingActionButton(onClick = {
                        documentLauncher.launch(arrayOf("application/pdf"))
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Import PDF")
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                TabRow(selectedTabIndex = if (uiState.isOnlineSearchMode) 0 else 1) {
                    Tab(
                        selected = uiState.isOnlineSearchMode,
                        onClick = { viewModel.setOnlineSearchMode(true) },
                        text = { Text("Search Online") }
                    )
                    Tab(
                        selected = !uiState.isOnlineSearchMode,
                        onClick = { viewModel.setOnlineSearchMode(false) },
                        text = { Text("Saved Offline") }
                    )
                }

                Crossfade(targetState = uiState.isOnlineSearchMode, label = "TabSwitch") { isOnline ->
                    if (isOnline) {
                        OnlineSearchTab(
                            query = uiState.query,
                            onQueryChanged = viewModel::onQueryChanged,
                            onSearch = { url ->
                                try {
                                    val customTabsIntent = CustomTabsIntent.Builder()
                                        .setShowTitle(true)
                                        .build()
                                    customTabsIntent.launchUrl(context, Uri.parse(url))
                                } catch (e: Exception) {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    context.startActivity(intent)
                                }
                            }
                        )
                    } else {
                        SavedOfflineTab(
                            savedFiles = uiState.savedFiles,
                            isImporting = uiState.isImporting,
                            onFileClick = { sdsFile ->
                                selectedPdfFile = sdsFile.file
                            },
                            onDeleteClick = { sdsFile ->
                                viewModel.deletePdf(sdsFile.file)
                            },
                            onRenameClick = { sdsFile ->
                                fileToRename = sdsFile.file
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OnlineSearchTab(
    query: String,
    onQueryChanged: (String) -> Unit,
    onSearch: (String) -> Unit
) {
    val context = LocalContext.current

    val handleSearch = { urlTemplate: (String) -> String ->
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) {
            Toast.makeText(context, "Please enter a chemical name or CAS number", Toast.LENGTH_SHORT).show()
        } else {
            val encodedQuery = URLEncoder.encode(trimmedQuery, "UTF-8")
            onSearch(urlTemplate(encodedQuery))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChanged,
                label = { Text("Chemical Name or CAS") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Tip",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Tip: The Direct PDF Search will directly return manufacturer .pdf files for instant download.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text("Search External Databases", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    handleSearch { encodedQuery ->
                        "https://www.google.com/search?q=${encodedQuery}+Safety+Data+Sheet+SDS+filetype:pdf"
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
                    Text("Direct SDS PDF Search (Google Docs)")
                    Text(
                        text = "Direct 1-click PDF download from major manufacturers",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = {
                    handleSearch { encodedQuery ->
                        "https://www.fishersci.com/us/en/catalog/search/sds?keyword=${encodedQuery}"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Search Fisher Scientific SDS")
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            FilledTonalButton(
                onClick = {
                    handleSearch { encodedQuery ->
                        "https://pubchem.ncbi.nlm.nih.gov/#query=${encodedQuery}"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Search PubChem (NIH)")
            }

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = {
                    handleSearch { encodedQuery ->
                        "https://www.sigmaaldrich.com/US/en/search/${encodedQuery}?focus=documents"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Search Sigma-Aldrich Documents")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedOfflineTab(
    savedFiles: List<SdsFile>,
    isImporting: Boolean,
    onFileClick: (SdsFile) -> Unit,
    onDeleteClick: (SdsFile) -> Unit,
    onRenameClick: (SdsFile) -> Unit
) {
    if (isImporting) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (savedFiles.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("No offline SDS PDFs saved.")
                Text("Tap the + button to import a downloaded PDF.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(savedFiles, key = { it.name }) { sdsFile ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = {
                        if (it == SwipeToDismissBoxValue.EndToStart || it == SwipeToDismissBoxValue.StartToEnd) {
                            onDeleteClick(sdsFile)
                            true
                        } else {
                            false
                        }
                    }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {
                        val color by animateColorAsState(
                            targetValue = if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                Color.Transparent
                            }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(color, shape = MaterialTheme.shapes.medium)
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    },
                    content = {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onFileClick(sdsFile) }
                        ) {
                            var expanded by remember { mutableStateOf(false) }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sdsFile.name, 
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = sdsFile.sizeFormatted, 
                                        style = MaterialTheme.typography.bodySmall, 
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box {
                                    IconButton(onClick = { expanded = true }) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "More Options")
                                    }
                                    DropdownMenu(
                                        expanded = expanded,
                                        onDismissRequest = { expanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Rename") },
                                            onClick = {
                                                expanded = false
                                                onRenameClick(sdsFile)
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.Edit, contentDescription = "Rename")
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                expanded = false
                                                onDeleteClick(sdsFile)
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}
INNER_EOF
