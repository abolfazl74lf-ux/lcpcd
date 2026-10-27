package com.example.ui.notebook

import android.app.Application
import android.media.MediaRecorder
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.BlockType
import com.example.data.db.DatabaseProvider
import com.example.data.db.LabNote
import com.example.data.db.LabNoteRepository
import com.example.data.db.NoteBlock
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class RecordingState { IDLE, RECORDING }

sealed class ExportState {
    object Idle : ExportState()
    object Loading : ExportState()
    data class Success(val uri: Uri, val mimeType: String) : ExportState()
    data class Error(val message: String) : ExportState()
}

sealed class ImportState {
    object Idle : ImportState()
    object Loading : ImportState()
    data class Success(val message: String) : ImportState()
    data class Error(val message: String) : ImportState()
}

class LabNotebookViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LabNoteRepository
    private var mediaRecorder: MediaRecorder? = null
    private var timerJob: Job? = null
    private var currentOutputFile: File? = null
    
    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState.asStateFlow()
    
    fun resetImportState() {
        _importState.value = ImportState.Idle
    }

    fun importNotes(uri: Uri) {
        viewModelScope.launch {
            _importState.value = ImportState.Loading
            try {
                val context = getApplication<Application>()
                val count = repository.importNoteFromZip(context, uri)
                _importState.value = ImportState.Success("Note imported successfully")
            } catch (e: Exception) {
                _importState.value = ImportState.Error(e.localizedMessage ?: "Invalid file format")
            }
        }
    }

    init {
        val database = DatabaseProvider.getDatabase(application)
        repository = LabNoteRepository(database.labNoteDao())
    }

    val allNotes: StateFlow<List<LabNote>> = repository.allNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _currentNoteId = MutableStateFlow(-1)

    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _noteTimestamp = MutableStateFlow(System.currentTimeMillis())
    val noteTimestamp: StateFlow<Long> = _noteTimestamp.asStateFlow()

    private val _blocks = MutableStateFlow<List<NoteBlock>>(listOf(NoteBlock(type = BlockType.TEXT)))
    val blocks: StateFlow<List<NoteBlock>> = _blocks.asStateFlow()

    private val _recordingState = MutableStateFlow(RecordingState.IDLE)
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private val _isDirty = MutableStateFlow(false)
    val isDirty: StateFlow<Boolean> = _isDirty.asStateFlow()

    private val _activeBlockId = MutableStateFlow<String?>(null)
    val activeBlockId: StateFlow<String?> = _activeBlockId.asStateFlow()

    private var isNoteLoaded = false
    private var lastLoadedId: Int? = null

    fun setActiveBlock(blockId: String?) {
        _activeBlockId.value = blockId
    }

    fun loadNote(id: Int) {
        if (isNoteLoaded && lastLoadedId == id) {
            return
        }
        isNoteLoaded = true
        lastLoadedId = id
        _currentNoteId.value = id
        _activeBlockId.value = null
        if (id != -1) {
            viewModelScope.launch {
                val note = repository.getNoteById(id)
                note?.let {
                    _title.value = it.title
                    _noteTimestamp.value = it.timestamp
                    _blocks.value = if (it.blocks.isEmpty()) {
                        if (it.imageUris.isNotEmpty()) {
                            listOf(
                                NoteBlock(
                                    type = BlockType.IMAGE,
                                    imageUris = it.imageUris,
                                    mediaUri = it.imageUris.firstOrNull()
                                ),
                                NoteBlock(type = BlockType.TEXT)
                            )
                        } else {
                            listOf(NoteBlock(type = BlockType.TEXT))
                        }
                    } else {
                        it.blocks.map { b ->
                            if (b.type == BlockType.IMAGE && b.imageUris.isEmpty() && !b.mediaUri.isNullOrBlank()) {
                                b.copy(imageUris = listOf(b.mediaUri))
                            } else {
                                b
                            }
                        }
                    }
                    _isDirty.value = false
                }
            }
        } else {
            _title.value = ""
            _blocks.value = listOf(NoteBlock(type = BlockType.TEXT))
            _isDirty.value = false
        }
    }

    fun updateTitle(newTitle: String) {
        _title.value = newTitle
        _isDirty.value = true
    }

    fun updateBlockText(blockId: String, newText: String) {
        _activeBlockId.value = blockId
        _blocks.value = _blocks.value.map {
            if (it.id == blockId) it.copy(textContent = newText) else it
        }
        _isDirty.value = true
    }

    /**
     * Inserts a citation text into the note.
     * Appends to the active text block if available, or the last text block,
     * or creates a new text block.
     */
    fun insertCitation(citation: String, targetBlockId: String? = null) {
        val currentBlocks = _blocks.value
        val targetId = targetBlockId ?: _activeBlockId.value
        val targetBlock = (targetId?.let { id -> currentBlocks.find { it.id == id && it.type == BlockType.TEXT } })
            ?: currentBlocks.lastOrNull { it.type == BlockType.TEXT }

        if (targetBlock != null) {
            val updatedText = if (targetBlock.textContent.isBlank()) {
                citation
            } else {
                "${targetBlock.textContent}\n$citation"
            }
            _blocks.value = currentBlocks.map {
                if (it.id == targetBlock.id) it.copy(textContent = updatedText) else it
            }
        } else {
            _blocks.value = currentBlocks + NoteBlock(type = BlockType.TEXT, textContent = citation)
        }
        _isDirty.value = true
    }

    fun removeBlock(blockId: String) {
        _blocks.value = _blocks.value.filter { it.id != blockId }
        _isDirty.value = true
    }

    fun addMediaBlock(type: BlockType, mediaUri: String) {
        val newMediaBlock = if (type == BlockType.IMAGE) {
            NoteBlock(type = type, mediaUri = mediaUri, imageUris = listOf(mediaUri))
        } else {
            NoteBlock(type = type, mediaUri = mediaUri)
        }
        val newTextBlock = NoteBlock(type = BlockType.TEXT)
        _blocks.value = _blocks.value + newMediaBlock + newTextBlock
        _isDirty.value = true
    }

    fun addImageGalleryBlock(imageUris: List<String>) {
        if (imageUris.isEmpty()) return
        val newMediaBlock = NoteBlock(
            type = BlockType.IMAGE,
            mediaUri = imageUris.firstOrNull(),
            imageUris = imageUris
        )
        val newTextBlock = NoteBlock(type = BlockType.TEXT)
        _blocks.value = _blocks.value + newMediaBlock + newTextBlock
        _isDirty.value = true
    }

    fun removeImageFromBlock(blockId: String, imageIndex: Int) {
        _blocks.value = _blocks.value.mapNotNull { block ->
            if (block.id == blockId) {
                val currentImages = block.getAllImageUris().toMutableList()
                if (imageIndex in currentImages.indices) {
                    currentImages.removeAt(imageIndex)
                }
                if (currentImages.isEmpty()) {
                    null // If no images left in this block, remove block entirely
                } else {
                    block.copy(
                        imageUris = currentImages,
                        mediaUri = currentImages.firstOrNull()
                    )
                }
            } else {
                block
            }
        }
        _isDirty.value = true
    }

    fun startRecording() {
        try {
            val context = getApplication<Application>()
            val fileName = "lab_audio_${System.currentTimeMillis()}.m4a"
            val outputFile = File(context.filesDir, fileName)
            currentOutputFile = outputFile

            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }

            _recordingState.value = RecordingState.RECORDING
            _recordingSeconds.value = 0
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1000)
                    _recordingSeconds.value += 1
                }
            }
        } catch (e: Exception) {
            _recordingState.value = RecordingState.IDLE
            try {
                mediaRecorder?.release()
            } catch (_: Exception) {}
            mediaRecorder = null
            timerJob?.cancel()
            timerJob = null
        }
    }

    fun stopRecording() {
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (_: Exception) {
        }
        mediaRecorder = null
        timerJob?.cancel()
        timerJob = null
        _recordingState.value = RecordingState.IDLE
        
        currentOutputFile?.let {
            if (it.exists() && it.length() > 0) {
                addMediaBlock(BlockType.AUDIO, it.toURI().toString())
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        mediaRecorder?.release()
        mediaRecorder = null
    }

    
    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    fun resetExportState() {
        _exportState.value = ExportState.Idle
    }

    fun exportNotebook(format: ExportFormat) {
        val currentTitle = _title.value
        val currentBlocks = _blocks.value
        if (currentTitle.isBlank() && currentBlocks.isEmpty()) {
            _exportState.value = ExportState.Error("Nothing to export.")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _exportState.value = ExportState.Loading
            try {
                val allImageUris = currentBlocks
                    .filter { it.type == BlockType.IMAGE }
                    .flatMap { it.getAllImageUris() }

                val note = LabNote(
                    id = if (_currentNoteId.value != -1) _currentNoteId.value else 0,
                    title = currentTitle.ifBlank { "Untitled Note" },
                    blocks = currentBlocks,
                    timestamp = System.currentTimeMillis(),
                    imageUris = allImageUris
                )

                val uri = if (format == ExportFormat.ZIP) {
                    val zipExporter = ZipNoteExporter(getApplication())
                    zipExporter.exportToZip(note)
                } else {
                    val exporter = NoteExporter()
                    val content = when (format) {
                        ExportFormat.MARKDOWN -> exporter.generateMarkdown(note)
                        ExportFormat.HTML -> exporter.generateHtml(note)
                        else -> ""
                    }
                    val exportManager = ExportManager(getApplication())
                    exportManager.saveExportAndGetUri(content, format)
                }

                _exportState.value = ExportState.Success(uri, format.mimeType)
            } catch (e: Exception) {
                _exportState.value = ExportState.Error(e.localizedMessage ?: "Export failed")
            }
        }
    }

    fun deleteNoteById(id: Int) {
        viewModelScope.launch {
            repository.deleteNoteById(id)
        }
    }

    fun deleteCurrentNote(onDeleted: () -> Unit) {
        val currentId = _currentNoteId.value
        if (currentId != -1) {
            viewModelScope.launch {
                repository.deleteNoteById(currentId)
                
                // Reset form after deleting
                _title.value = ""
                _noteTimestamp.value = System.currentTimeMillis()
                _blocks.value = listOf(NoteBlock(type = BlockType.TEXT))
                _currentNoteId.value = -1
                isNoteLoaded = false
                lastLoadedId = null
                
                onDeleted()
            }
        } else {
            isNoteLoaded = false
            lastLoadedId = null
            onDeleted() // Just close if it was a new unsaved note
        }
    }

    fun saveNote(onSaved: () -> Unit) {
        val currentTitle = _title.value
        val currentBlocks = _blocks.value

        // Filter out empty text blocks that might have been added but never used
        val nonEmptyBlocks = currentBlocks.filter { it.type != BlockType.TEXT || it.textContent.isNotBlank() }

        if (currentTitle.isNotBlank() || nonEmptyBlocks.isNotEmpty()) {
            viewModelScope.launch {
                val allImageUris = currentBlocks
                    .filter { it.type == BlockType.IMAGE }
                    .flatMap { it.getAllImageUris() }

                val note = LabNote(
                    id = if (_currentNoteId.value != -1) _currentNoteId.value else 0,
                    title = currentTitle,
                    blocks = currentBlocks, // Save all blocks as they are currently in the UI
                    timestamp = if (_currentNoteId.value != -1) _noteTimestamp.value else System.currentTimeMillis(),
                    imageUris = allImageUris
                )
                repository.insertNote(note)
                
                // Reset form after saving
                _title.value = ""
                _noteTimestamp.value = System.currentTimeMillis()
                _blocks.value = listOf(NoteBlock(type = BlockType.TEXT))
                _currentNoteId.value = -1
                _isDirty.value = false
                isNoteLoaded = false
                lastLoadedId = null
                
                onSaved()
            }
        }
    }
}

