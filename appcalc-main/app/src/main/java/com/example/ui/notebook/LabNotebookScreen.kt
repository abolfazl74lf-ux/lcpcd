package com.example.ui.notebook
import android.media.MediaPlayer
import androidx.compose.material.icons.filled.Pause
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import kotlinx.coroutines.delay

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import java.util.UUID
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AudioFile
import androidx.navigation.NavController
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.content.Intent
import android.widget.Toast
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.MoreVert
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.db.BlockType
import com.example.data.db.NoteBlock
import com.example.ui.theme.OutlineColor
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabNotebookScreen(
    noteId: Int = -1,
    viewModel: LabNotebookViewModel,
    onBack: () -> Unit,
    navController: NavController? = null,
    onNavigateToReferenceCenter: (() -> Unit)? = null
) {
    val context = LocalContext.current
    LaunchedEffect(noteId) { viewModel.loadNote(noteId) }

    // Observe savedStateHandle for citation result returned from Reference Center
    val selectedCitation by navController?.currentBackStackEntry
        ?.savedStateHandle
        ?.getStateFlow<String?>("selectedCitation", null)
        ?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }

    LaunchedEffect(selectedCitation) {
        val citation = selectedCitation ?: return@LaunchedEffect
        viewModel.insertCitation(citation)
        Toast.makeText(context, "Citation inserted: $citation", Toast.LENGTH_SHORT).show()
        navController?.currentBackStackEntry?.savedStateHandle?.remove<String>("selectedCitation")
    }

    val title by viewModel.title.collectAsStateWithLifecycle()
    val noteTimestamp by viewModel.noteTimestamp.collectAsStateWithLifecycle()
    val blocks by viewModel.blocks.collectAsStateWithLifecycle()
    val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()
    val recordingSeconds by viewModel.recordingSeconds.collectAsStateWithLifecycle()
    val isDirty by viewModel.isDirty.collectAsStateWithLifecycle()

    var showSaveConfirmDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = isDirty) {
        showSaveConfirmDialog = true
    }

    if (showSaveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showSaveConfirmDialog = false },
            title = { Text("Save changes?") },
            text = { Text("Do you want to save your note before exiting?") },
            confirmButton = {
                TextButton(onClick = {
                    showSaveConfirmDialog = false
                    viewModel.saveNote { onBack() }
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showSaveConfirmDialog = false
                    }) {
                        Text("Cancel")
                    }
                    TextButton(onClick = {
                        showSaveConfirmDialog = false
                        onBack()
                    }) {
                        Text("Discard")
                    }
                }
            }
        )
    }

    var tempCameraFile by remember { mutableStateOf<File?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success) {
                tempCameraFile?.let { viewModel.addImageGalleryBlock(listOf(Uri.fromFile(it).toString())) }
            }
        }
    )

    fun launchCameraInternal() {
        try {
            val file = File(context.filesDir, "camera_image_${System.currentTimeMillis()}.jpg")
            tempCameraFile = file
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "Unable to launch camera: ${e.localizedMessage ?: "Unknown error"}", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                launchCameraInternal()
            } else {
                Toast.makeText(context, "Camera permission is required to capture photos", Toast.LENGTH_SHORT).show()
            }
        }
    )

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                val copiedUris = uris.map { uri ->
                    try {
                        val inputStream = context.contentResolver.openInputStream(uri)
                        if (inputStream != null) {
                            val file = File(context.filesDir, "gallery_image_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
                            file.outputStream().use { output ->
                                inputStream.copyTo(output)
                            }
                            inputStream.close()
                            Uri.fromFile(file).toString()
                        } else {
                            uri.toString()
                        }
                    } catch (e: Exception) {
                        uri.toString()
                    }
                }
                viewModel.addImageGalleryBlock(copiedUris)
            }
        }
    )

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                viewModel.startRecording()
            } else {
                Toast.makeText(context, "Microphone permission is required to record audio", Toast.LENGTH_SHORT).show()
            }
        }
    )

    Scaffold(
        topBar = {
            var showExportMenu by remember { mutableStateOf(false) }
            val exportState by viewModel.exportState.collectAsStateWithLifecycle()

            LaunchedEffect(exportState) {
                if (exportState is ExportState.Success) {
                    val state = exportState as ExportState.Success
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = state.mimeType
                        putExtra(Intent.EXTRA_STREAM, state.uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Lab Notebook Export")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Export Notebook to..."))
                    viewModel.resetExportState()
                }
            }

            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text(if (noteId == -1) "New Note" else "Edit Note") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (isDirty) {
                            showSaveConfirmDialog = true
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (isDirty) {
                                showSaveConfirmDialog = true
                            } else {
                                if (navController != null) {
                                    navController.navigate("dashboard") {
                                        popUpTo("dashboard") { inclusive = false }
                                    }
                                } else {
                                    onBack()
                                }
                            }
                        },
                        modifier = Modifier.testTag("note_dashboard_quick_access")
                    ) {
                        Icon(Icons.Default.Home, contentDescription = "Main Dashboard", tint = PrimaryPurple)
                    }
                    IconButton(onClick = { viewModel.deleteCurrentNote { onBack() } }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Note", tint = Color.Red)
                    }
                    IconButton(onClick = { viewModel.saveNote { onBack() } }) {
                        Icon(Icons.Default.Save, contentDescription = "Save Note", tint = PrimaryPurple)
                    }
                    IconButton(onClick = { showExportMenu = true }) {
                        Icon(Icons.Default.Share, contentDescription = "Export")
                    }
                    DropdownMenu(
                        expanded = showExportMenu,
                        onDismissRequest = { showExportMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Export as Markdown (.md)") },
                            onClick = { 
                                showExportMenu = false
                                viewModel.exportNotebook(ExportFormat.MARKDOWN)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Export as HTML (.html)") },
                            onClick = { 
                                showExportMenu = false
                                viewModel.exportNotebook(ExportFormat.HTML)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Export as ZIP (.zip)") },
                            onClick = { 
                                showExportMenu = false
                                viewModel.exportNotebook(ExportFormat.ZIP)
                            }
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        val permission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                        if (permission == PackageManager.PERMISSION_GRANTED) {
                            launchCameraInternal()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Take Photo", tint = PrimaryPurple)
                    }
                    
                    IconButton(onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }) {
                        Icon(Icons.Default.Image, contentDescription = "Choose from Gallery", tint = PrimaryPurple)
                    }

                    // Insert Reference from Reference Center
                    IconButton(
                        onClick = {
                            if (onNavigateToReferenceCenter != null) {
                                onNavigateToReferenceCenter()
                            } else {
                                navController?.navigate("reference_center?selectionMode=true")
                            }
                        },
                        modifier = Modifier.testTag("btn_insert_reference")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Insert Reference",
                            tint = PrimaryPurple
                        )
                    }

                    if (recordingState == RecordingState.RECORDING) {
                        Button(
                            onClick = { viewModel.stopRecording() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop Recording")
                            Spacer(Modifier.width(8.dp))
                            Text(String.format("%02d:%02d", recordingSeconds / 60, recordingSeconds % 60))
                        }
                    } else {
                        IconButton(onClick = {
                            val permission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                            if (permission == PackageManager.PERMISSION_GRANTED) {
                                viewModel.startRecording()
                            } else {
                                recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }) {
                            Icon(Icons.Default.Mic, contentDescription = "Record Audio", tint = PrimaryPurple)
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 16.dp) // Provide some breathing room at the bottom
        ) {
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { viewModel.updateTitle(it) },
                    placeholder = { Text("Title", style = MaterialTheme.typography.headlineMedium) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    textStyle = MaterialTheme.typography.headlineMedium.copy(color = PrimaryPurple),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
                HorizontalDivider(color = OutlineColor)
                Spacer(modifier = Modifier.height(16.dp))
            }

            items(blocks, key = { it.id }) { block ->
                BlockItem(
                    block = block,
                    onTextChange = { newText -> viewModel.updateBlockText(block.id, newText) },
                    onRemove = { viewModel.removeBlock(block.id) },
                    onRemoveImage = { pageIndex -> viewModel.removeImageFromBlock(block.id, pageIndex) }
                )
            }
        }
    }
}

@Composable
fun BlockItem(
    block: NoteBlock,
    onTextChange: (String) -> Unit,
    onRemove: () -> Unit,
    onRemoveImage: (Int) -> Unit = {}
) {
    val timestampStr = formatTimestamp(block.timestamp)
    
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        if (timestampStr.isNotEmpty() && block.type != BlockType.TEXT) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp).align(Alignment.End)
            ) {
                Text(
                    text = timestampStr,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    when (block.type) {
        BlockType.TEXT -> {
            if (timestampStr.isNotEmpty() && block.textContent.isNotEmpty()) {
                Text(
                    text = timestampStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            BasicTextField(
                value = block.textContent,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    color = TextDark,
                    lineHeight = 24.sp
                ),
                decorationBox = { innerTextField ->
                    if (block.textContent.isEmpty()) {
                        Text(
                            text = "Type here...",
                            color = OutlineColor,
                            fontSize = 16.sp
                        )
                    }
                    innerTextField()
                }
            )
        }
        BlockType.IMAGE -> {
            val isDark = isSystemInDarkTheme()
            val containerBg = if (isDark) Color(0xFF0F172A).copy(alpha = 0.60f) else Color(0xFFF1F5F9)
            val containerBorder = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
            val maxViewportHeight = (LocalConfiguration.current.screenHeightDp * 0.65f).dp
            val images = remember(block.imageUris, block.mediaUri) { block.getAllImageUris() }
            val pagerState = rememberPagerState(pageCount = { images.size })

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = maxViewportHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .background(containerBg)
                        .border(BorderStroke(1.dp, containerBorder), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (images.isNotEmpty()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 220.dp, max = maxViewportHeight)
                        ) { page ->
                            val currentUri = images.getOrNull(page)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 220.dp, max = maxViewportHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = currentUri,
                                    contentDescription = "Note Image ${page + 1} of ${images.size}",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = maxViewportHeight),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }

                        // Modern Pager Indicator (dots + "dot 2 of 4") overlaying the bottom of the image
                        if (images.size > 1) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Black.copy(alpha = 0.65f),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    // Dots
                                    repeat(images.size) { index ->
                                        val isSelected = pagerState.currentPage == index
                                        Box(
                                            modifier = Modifier
                                                .size(if (isSelected) 8.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) Color.White else Color.White.copy(alpha = 0.45f)
                                                )
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(4.dp))

                                    Text(
                                        text = "${pagerState.currentPage + 1} of ${images.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Delete "X" button at top-right corner
                    IconButton(
                        onClick = {
                            if (images.isEmpty()) {
                                onRemove()
                            } else {
                                val activeIndex = pagerState.currentPage.coerceIn(0, images.size - 1)
                                onRemoveImage(activeIndex)
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove Image",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Caption text field below the pager block
                OutlinedTextField(
                    value = block.textContent,
                    onValueChange = onTextChange,
                    placeholder = { Text("Caption (optional)") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryPurple,
                        unfocusedBorderColor = OutlineColor
                    )
                )
            }
        }
        BlockType.AUDIO -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        AudioPlayerComponent(audioUri = block.mediaUri ?: "")
                    }
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Default.Close, contentDescription = "Remove Audio", tint = PrimaryPurple)
                    }
                }
                OutlinedTextField(
                    value = block.textContent,
                    onValueChange = onTextChange,
                    placeholder = { Text("Caption (optional)") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryPurple,
                        unfocusedBorderColor = OutlineColor
                    )
                )
            }
        }
    }
    }
}

@Composable
fun AudioPlayerComponent(audioUri: String) {
    val context = LocalContext.current
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableFloatStateOf(0f) }
    var totalDuration by remember { mutableFloatStateOf(0f) }

    DisposableEffect(audioUri) {
        val mp = try {
            MediaPlayer.create(context, Uri.parse(audioUri))
        } catch (e: Exception) {
            null
        }
        mediaPlayer = mp
        mp?.let {
            totalDuration = it.duration.toFloat()
            it.setOnCompletionListener { _ ->
                isPlaying = false
                currentPosition = totalDuration
            }
        }
        onDispose {
            mp?.release()
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            mediaPlayer?.let {
                currentPosition = it.currentPosition.toFloat()
            }
            delay(100)
        }
    }

    fun formatTime(ms: Float): String {
        val totalSeconds = (ms / 1000).toInt()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%02d:%02d".format(minutes, seconds)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E5F5))
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                mediaPlayer?.let {
                    if (it.isPlaying) {
                        it.pause()
                        isPlaying = false
                    } else {
                        it.start()
                        isPlaying = true
                    }
                }
            }) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = PrimaryPurple
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            
            Text(
                text = formatTime(currentPosition),
                style = MaterialTheme.typography.bodySmall,
                color = TextDark
            )
            
            Slider(
                value = currentPosition,
                onValueChange = { newPos ->
                    currentPosition = newPos
                    mediaPlayer?.seekTo(newPos.toInt())
                },
                valueRange = 0f..(if (totalDuration > 0f) totalDuration else 1f),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                colors = SliderDefaults.colors(
                    thumbColor = PrimaryPurple,
                    activeTrackColor = PrimaryPurple
                )
            )

            Text(
                text = formatTime(totalDuration),
                style = MaterialTheme.typography.bodySmall,
                color = TextDark
            )
        }
    }
}

@Composable
fun formatTimestamp(isoString: String?): String {
    if (isoString == null) return ""
    return try {
        val instant = Instant.parse(isoString)
        val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault())
        formatter.format(instant)
    } catch (e: Exception) {
        ""
    }
}

@Composable
fun NoteEditorScreen(
    noteId: Int = -1,
    viewModel: LabNotebookViewModel,
    onBack: () -> Unit,
    navController: NavController? = null,
    onNavigateToReferenceCenter: (() -> Unit)? = null
) {
    LabNotebookScreen(
        noteId = noteId,
        viewModel = viewModel,
        onBack = onBack,
        navController = navController,
        onNavigateToReferenceCenter = onNavigateToReferenceCenter
    )
}
