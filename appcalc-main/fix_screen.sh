cat << 'INNER_EOF' > Screen_fixed.txt
package com.example.ui.safety.sds

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineSdsScreen(
    onBack: () -> Unit,
    viewModel: OfflineSdsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let { viewModel.importPdf(it) }
        }
    )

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
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            context.startActivity(intent)
                        }
                    )
                } else {
                    SavedOfflineTab(
                        savedFiles = uiState.savedFiles,
                        isImporting = uiState.isImporting,
                        onFileClick = { sdsFile ->
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.provider",
                                sdsFile.file
                            )
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, "application/pdf")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(intent)
                        },
                        onDeleteClick = { sdsFile ->
                            viewModel.deletePdf(sdsFile.file)
                        }
                    )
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChanged,
            label = { Text("Chemical Name or CAS") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text("Search External Databases", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Your browser will open to download the SDS.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val encodedQuery = Uri.encode(query)
                onSearch("https://www.sigmaaldrich.com/search/$encodedQuery")
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = query.isNotBlank()
        ) {
            Text("Search Sigma-Aldrich")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                val encodedQuery = Uri.encode(query)
                onSearch("https://sds.chemicalsafety.com/search?q=$encodedQuery")
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = query.isNotBlank()
        ) {
            Text("Search Chemical Safety")
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Button(
            onClick = {
                val encodedQuery = Uri.encode(query)
                onSearch("https://echa.europa.eu/search-for-chemicals?term=$encodedQuery")
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = query.isNotBlank()
        ) {
            Text("Search ECHA")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedOfflineTab(
    savedFiles: List<SdsFile>,
    isImporting: Boolean,
    onFileClick: (SdsFile) -> Unit,
    onDeleteClick: (SdsFile) -> Unit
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
                                    Text(sdsFile.name, style = MaterialTheme.typography.titleMedium)
                                    Text(sdsFile.sizeFormatted, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteClick(sdsFile) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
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
cp Screen_fixed.txt app/src/main/java/com/example/ui/safety/sds/OfflineSdsScreen.kt
