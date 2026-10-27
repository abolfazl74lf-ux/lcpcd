package com.example.ui.audiologger

import android.app.Application
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.db.VoicePairLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

enum class VoiceType { LABEL, DATA }
data class ActiveState(val logId: Long, val type: VoiceType)

class DualVoiceLoggerViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = DatabaseProvider.getDatabase(application).voicePairLogDao()
    
    val logs: StateFlow<List<VoicePairLogEntity>> = dao.getAllLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    
    private val _activeRecording = MutableStateFlow<ActiveState?>(null)
    val activeRecording: StateFlow<ActiveState?> = _activeRecording.asStateFlow()

    private val _activePlaying = MutableStateFlow<ActiveState?>(null)
    val activePlaying: StateFlow<ActiveState?> = _activePlaying.asStateFlow()

    private var currentRecordingPath: String? = null
    private var recordingStartTimeMs: Long = 0L

    // Dictation Mode State
    private val _dictationStatus = MutableStateFlow(DictationStatus())
    val dictationStatus: StateFlow<DictationStatus> = _dictationStatus.asStateFlow()
    
    private var dictationJob: Job? = null
    
    private var isDictationPaused = false
    private var resumeSignal: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    fun addNewEmptyPair() {
        viewModelScope.launch {
            dao.insert(VoicePairLogEntity())
        }
    }

    fun startRecording(logId: Long, type: VoiceType) {
        if (dictationStatus.value.state != DictationState.IDLE) stopDictation()
        
        val context = getApplication<Application>()
        val fileName = "log_${logId}_${type.name.lowercase()}_${System.currentTimeMillis()}.m4a"
        val logsDir = File(context.filesDir, "dual_voice_logs")
        if (!logsDir.exists()) logsDir.mkdirs()
        
        val file = File(logsDir, fileName)
        currentRecordingPath = file.absolutePath
        
        mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(currentRecordingPath)
            try {
                prepare()
                start()
                _activeRecording.value = ActiveState(logId, type)
                recordingStartTimeMs = System.currentTimeMillis()
            } catch (e: Exception) {
                Log.e("DualVoiceLogger", "Recording failed", e)
                release()
                mediaRecorder = null
            }
        }
    }

    fun stopRecording(logId: Long, type: VoiceType) {
        val active = _activeRecording.value
        if (active?.logId != logId || active.type != type) return
        
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e("DualVoiceLogger", "Stop recording failed", e)
        } finally {
            mediaRecorder = null
            val duration = if (recordingStartTimeMs > 0) System.currentTimeMillis() - recordingStartTimeMs else 0L
            val pathToSave = currentRecordingPath
            
            viewModelScope.launch {
                val log = logs.value.find { it.id == logId }
                if (log != null && pathToSave != null) {
                    val oldPath = if (type == VoiceType.LABEL) log.labelAudioPath else log.dataAudioPath
                    oldPath?.let { old ->
                        val oldFile = File(old)
                        if (oldFile.exists()) oldFile.delete()
                    }
                    
                    val updatedLog = if (type == VoiceType.LABEL) {
                        log.copy(labelAudioPath = pathToSave, labelDurationMs = duration)
                    } else {
                        log.copy(dataAudioPath = pathToSave, dataDurationMs = duration)
                    }
                    dao.update(updatedLog)
                }
                currentRecordingPath = null
                _activeRecording.value = null
                recordingStartTimeMs = 0L
            }
        }
    }

    fun startPlaying(filePath: String, logId: Long, type: VoiceType) {
        if (dictationStatus.value.state != DictationState.IDLE) stopDictation()
        playAudioInternal(filePath, logId, type)
    }

    private fun playAudioInternal(filePath: String, logId: Long, type: VoiceType, speed: Float = 1.0f, onComplete: (() -> Unit)? = null) {
        stopPlaying()
        mediaPlayer = MediaPlayer().apply {
            try {
                setDataSource(filePath)
                prepare()
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    playbackParams = playbackParams.setSpeed(speed)
                }
                
                setOnCompletionListener {
                    stopPlaying()
                    onComplete?.invoke()
                }
                start()
                _activePlaying.value = ActiveState(logId, type)
            } catch (e: Exception) {
                Log.e("DualVoiceLogger", "Playback failed", e)
                release()
                mediaPlayer = null
                onComplete?.invoke() // Proceed even if failed
            }
        }
    }

    fun stopPlaying() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
            }
        } catch (e: Exception) {
            Log.e("DualVoiceLogger", "Stop playback failed", e)
        } finally {
            mediaPlayer = null
            if (_activePlaying.value != null) {
               _activePlaying.value = null
            }
        }
    }

    fun deletePair(log: VoicePairLogEntity) {
        viewModelScope.launch {
            if (_activeRecording.value?.logId == log.id) {
                _activeRecording.value?.let { stopRecording(it.logId, it.type) }
            }
            if (_activePlaying.value?.logId == log.id) stopPlaying()
            
            if (dictationStatus.value.currentLogId == log.id) {
                stopDictation()
            }
            
            log.labelAudioPath?.let { path ->
                val file = File(path)
                if (file.exists()) file.delete()
            }
            log.dataAudioPath?.let { path ->
                val file = File(path)
                if (file.exists()) file.delete()
            }
            dao.delete(log)
        }
    }

    // --- Dictation Mode Engine ---

    fun setPlaybackSpeed(speed: Float) {
        _dictationStatus.value = _dictationStatus.value.copy(playbackSpeed = speed)
    }

    fun setInterRowDelay(seconds: Int) {
        _dictationStatus.value = _dictationStatus.value.copy(interRowDelayMs = seconds * 1000L)
    }

    fun startDictation(startIndex: Int = 0) {
        stopPlaying()
        if (logs.value.isEmpty()) return
        
        dictationJob?.cancel()
        isDictationPaused = false
        resumeSignal = null
        
        val actualStartIndex = startIndex.coerceIn(0, logs.value.size - 1)
        
        dictationJob = viewModelScope.launch {
            runDictationLoop(actualStartIndex)
        }
    }

    fun pauseDictation() {
        if (_dictationStatus.value.state != DictationState.IDLE) {
            isDictationPaused = true
            resumeSignal = kotlinx.coroutines.CompletableDeferred()
            
            val currentState = _dictationStatus.value.state
            if (currentState == DictationState.PLAYING_LABEL || currentState == DictationState.PLAYING_DATA) {
                 mediaPlayer?.pause()
            }
            
            _dictationStatus.value = _dictationStatus.value.copy(state = DictationState.PAUSED)
        }
    }

    fun resumeDictation() {
        if (isDictationPaused && resumeSignal != null) {
            isDictationPaused = false
            mediaPlayer?.start()
            
            // Revert state back (this is a simplified approach, actual state restoration would need more tracking if paused during gaps)
            // For now, we will just let the loop continue and it will update the state
            val prevPlaying = _activePlaying.value
            val newState = if (prevPlaying != null) {
                if (prevPlaying.type == VoiceType.LABEL) DictationState.PLAYING_LABEL else DictationState.PLAYING_DATA
            } else {
                DictationState.PAUSE_BETWEEN // Approximate fallback
            }
             _dictationStatus.value = _dictationStatus.value.copy(state = newState)
            resumeSignal?.complete(Unit)
            resumeSignal = null
        }
    }
    
    private suspend fun checkPause() {
        if (isDictationPaused) {
            resumeSignal?.await()
        }
    }

    fun skipToNext() {
        val nextIdx = _dictationStatus.value.currentIndex + 1
        if (nextIdx < logs.value.size) {
            startDictation(nextIdx)
        } else {
            stopDictation()
        }
    }

    fun skipToPrevious() {
        val prevIdx = _dictationStatus.value.currentIndex - 1
        if (prevIdx >= 0) {
            startDictation(prevIdx)
        }
    }

    fun replayCurrentRow() {
        startDictation(_dictationStatus.value.currentIndex)
    }

    fun stopDictation() {
        dictationJob?.cancel()
        dictationJob = null
        stopPlaying()
        _dictationStatus.value = DictationStatus(state = DictationState.IDLE)
        isDictationPaused = false
        resumeSignal = null
    }

    private suspend fun runDictationLoop(startIndex: Int) {
        val currentLogs = logs.value
        if (currentLogs.isEmpty()) return

        for (i in startIndex until currentLogs.size) {
            val log = currentLogs[i]
            val status = _dictationStatus.value
            
            _dictationStatus.value = status.copy(currentIndex = i, currentLogId = log.id)
            
            // 1. Play Label
            if (log.labelAudioPath != null && File(log.labelAudioPath).exists()) {
                checkPause()
                _dictationStatus.value = _dictationStatus.value.copy(state = DictationState.PLAYING_LABEL)
                playAndWait(log.labelAudioPath, log.id, VoiceType.LABEL, _dictationStatus.value.playbackSpeed)
            }
            
            checkPause()
            
            // 2. Pause between Label and Data
            if (log.labelAudioPath != null && log.dataAudioPath != null) {
                _dictationStatus.value = _dictationStatus.value.copy(state = DictationState.PAUSE_BETWEEN)
                delayWithPause(_dictationStatus.value.interStepDelayMs)
            }

            checkPause()

            // 3. Play Data
            if (log.dataAudioPath != null && File(log.dataAudioPath).exists()) {
                _dictationStatus.value = _dictationStatus.value.copy(state = DictationState.PLAYING_DATA)
                playAndWait(log.dataAudioPath, log.id, VoiceType.DATA, _dictationStatus.value.playbackSpeed)
            }
            
            checkPause()

            // 4. Pause after row (if not the last row)
            if (i < currentLogs.size - 1) {
                _dictationStatus.value = _dictationStatus.value.copy(state = DictationState.PAUSE_AFTER_ROW)
                delayWithCountdown(_dictationStatus.value.interRowDelayMs)
            }
            
            checkPause()
        }
        
        stopDictation()
    }
    
    private suspend fun delayWithPause(durationMs: Long) {
        val steps = (durationMs / 100).toInt()
        for (i in 0 until steps) {
            checkPause()
            delay(100)
        }
    }
    
    private suspend fun delayWithCountdown(durationMs: Long) {
        val steps = (durationMs / 1000).toInt()
        for (i in steps downTo 1) {
            checkPause()
            _dictationStatus.value = _dictationStatus.value.copy(countdownMs = i * 1000L)
            delay(1000)
        }
        _dictationStatus.value = _dictationStatus.value.copy(countdownMs = 0L)
    }

    private suspend fun playAndWait(filePath: String, logId: Long, type: VoiceType, speed: Float) {
        suspendCoroutine<Unit> { cont ->
            playAudioInternal(filePath, logId, type, speed) {
                cont.resume(Unit)
            }
        }
    }


    fun exportAllAsZip(uri: Uri) {
        val currentEntries = logs.value
        if (currentEntries.isEmpty()) return
        
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    ZipOutputStream(os).use { zos ->
                        val indexBuilder = StringBuilder()
                        indexBuilder.append("ID,LabelDurationMs,DataDurationMs,Timestamp\n")
                        
                        for (entry in currentEntries) {
                            var labelExported = false
                            var dataExported = false
                            
                            entry.labelAudioPath?.let { path ->
                                val file = File(path)
                                if (file.exists()) {
                                    val zipEntryName = "log_${entry.id}_label.m4a"
                                    zos.putNextEntry(ZipEntry(zipEntryName))
                                    FileInputStream(file).use { fis -> fis.copyTo(zos) }
                                    zos.closeEntry()
                                    labelExported = true
                                }
                            }
                            
                            entry.dataAudioPath?.let { path ->
                                val file = File(path)
                                if (file.exists()) {
                                    val zipEntryName = "log_${entry.id}_data.m4a"
                                    zos.putNextEntry(ZipEntry(zipEntryName))
                                    FileInputStream(file).use { fis -> fis.copyTo(zos) }
                                    zos.closeEntry()
                                    dataExported = true
                                }
                            }
                            
                            if (labelExported || dataExported) {
                                indexBuilder.append("${entry.id},${entry.labelDurationMs},${entry.dataDurationMs},${entry.createdAt}\n")
                            }
                        }
                        
                        zos.putNextEntry(ZipEntry("manifest.csv"))
                        zos.write(indexBuilder.toString().toByteArray())
                        zos.closeEntry()
                    }
                }
            } catch (e: Exception) {
                Log.e("DualVoiceLogger", "Export failed", e)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        dictationJob?.cancel()
        try { mediaRecorder?.release() } catch (e: Exception) {}
        try { mediaPlayer?.release() } catch (e: Exception) {}
    }
}
