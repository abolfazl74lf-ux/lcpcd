cat << 'INNER_EOF' > new_file.kt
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
import androidx.compose.material.icons.filled.Info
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

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let { viewModel.importPdf(it) }
        }
    )

    BackHandler(enabled = selectedPdfFile != null) {
        selectedPdfFile = null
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
                            }
                        )
                    }
                }
            }
        }
    }
}
INNER_EOF

# Extract the rest of the file and append it
tail -n +100 app/src/main/java/com/example/ui/safety/sds/OfflineSdsScreen.kt > rest.kt
cat new_file.kt > app/src/main/java/com/example/ui/safety/sds/OfflineSdsScreen.kt
cat rest.kt >> app/src/main/java/com/example/ui/safety/sds/OfflineSdsScreen.kt
