package com.example.ui.audiologger

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.db.VoicePairLogEntity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

typealias VoiceLog = VoicePairLogEntity

data class VoiceLogSession(
    val id: String = UUID.randomUUID().toString(),
    var title: String,
    val timestamp: Long = System.currentTimeMillis(),
    val logs: MutableList<VoiceLog> = mutableListOf()
)

enum class VoiceType { LABEL, DATA }
data class ActiveState(val logId: Long, val type: VoiceType)

class DualVoiceLoggerViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = DatabaseProvider.getDatabase(application).voicePairLogDao()
    private val gson = Gson()

    private val prefs: SharedPreferences? by lazy {
        try {
            getApplication<Application>().getSharedPreferences(
                "dual_voice_logger_sessions_prefs",
                Context.MODE_PRIVATE
            )
        } catch (_: Exception) {
            null
        }
    }

    // Saved Voice Log Sessions
    private val _savedSessions = MutableStateFlow<List<VoiceLogSession>>(emptyList())
    val savedSessions: StateFlow<List<VoiceLogSession>> = _savedSessions.asStateFlow()

    // Active Session being edited (null when on Archive screen)
    private val _currentSession = MutableStateFlow<VoiceLogSession?>(null)
    val currentSession: StateFlow<VoiceLogSession?> = _currentSession.asStateFlow()

    // Logs belonging to the currently active session
    private val _logs = MutableStateFlow<List<VoiceLog>>(emptyList())
    val logs: StateFlow<List<VoiceLog>> = _logs.asStateFlow()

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

    init {
        loadSavedSessionsFromDisk()
    }

    fun refreshSavedSessions() {
        loadSavedSessionsFromDisk()
    }

    private fun loadSavedSessionsFromDisk() {
        val json = prefs?.getString("saved_voice_log_sessions", null) ?: return
        runCatching {
            val type = object : TypeToken<List<VoiceLogSession>>() {}.type
            val loaded: List<VoiceLogSession>? = gson.fromJson(json, type)
            if (loaded != null) {
                _savedSessions.value = loaded
            }
        }.onFailure {
            Log.e("DualVoiceLogger", "Failed to load saved voice sessions", it)
        }
    }

    private fun persistSessionsToDisk(sessions: List<VoiceLogSession>) {
        prefs?.edit()?.putString("saved_voice_log_sessions", gson.toJson(sessions))?.apply()
    }

    // --- Session Management ---

    fun startNewSession(initialTitle: String = "") {
        stopDictation()
        stopPlaying()
        val initialLog = VoiceLog(
            id = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis()
        )
        val newSession = VoiceLogSession(
            id = UUID.randomUUID().toString(),
            title = initialTitle.ifBlank { "Voice Log Session ${_savedSessions.value.size + 1}" },
            timestamp = System.currentTimeMillis(),
            logs = mutableListOf(initialLog)
        )
        _currentSession.value = newSession
        _logs.value = newSession.logs.toList()
    }

    fun loadSession(session: VoiceLogSession) {
        stopDictation()
        stopPlaying()
        val sessionCopy = session.copy(
            logs = session.logs.toMutableList()
        )
        _currentSession.value = sessionCopy
        _logs.value = sessionCopy.logs.toList()
    }

    fun updateCurrentSessionTitle(newTitle: String) {
        val active = _currentSession.value ?: return
        active.title = newTitle
        _currentSession.value = active.copy(title = newTitle, logs = active.logs)
    }

    fun saveCurrentSession(title: String): VoiceLogSession? {
        val active = _currentSession.value ?: return null
        val cleanTitle = title.trim().ifBlank { "Untitled Voice Log" }
        val updatedSession = VoiceLogSession(
            id = active.id,
            title = cleanTitle,
            timestamp = System.currentTimeMillis(),
            logs = _logs.value.toMutableList()
        )
        _currentSession.value = updatedSession

        val updatedList = listOf(updatedSession) + _savedSessions.value.filter { it.id != updatedSession.id }
        _savedSessions.value = updatedList
        persistSessionsToDisk(updatedList)
        return updatedSession
    }

    fun deleteSession(sessionId: String) {
        val target = _savedSessions.value.find { it.id == sessionId }
        target?.logs?.forEach { log ->
            log.labelAudioPath?.let { path ->
                val f = File(path)
                if (f.exists()) f.delete()
            }
            log.dataAudioPath?.let { path ->
                val f = File(path)
                if (f.exists()) f.delete()
            }
        }
        val updatedList = _savedSessions.value.filter { it.id != sessionId }
        _savedSessions.value = updatedList
        persistSessionsToDisk(updatedList)
        if (_currentSession.value?.id == sessionId) {
            closeCurrentSession()
        }
    }

    fun syncExternalSessions(sessions: List<VoiceLogSession>) {
        _savedSessions.value = sessions.toList()
        persistSessionsToDisk(_savedSessions.value)
    }

    fun closeCurrentSession() {
        stopDictation()
        stopPlaying()
        _activeRecording.value?.let { stopRecording(it.logId, it.type) }
        _currentSession.value = null
        _logs.value = emptyList()
    }

    // --- Audio Pair Operations within Active Session ---

    fun addNewEmptyPair() {
        val currentList = _logs.value.toMutableList()
        val nextId = (currentList.maxOfOrNull { it.id } ?: System.currentTimeMillis()) + 1L
        val newPair = VoiceLog(
            id = nextId,
            createdAt = System.currentTimeMillis()
        )
        currentList.add(newPair)
        updateActiveLogs(currentList)
        viewModelScope.launch {
            runCatching { dao.insert(newPair) }
        }
    }

    private fun updateActiveLogs(updatedLogs: List<VoiceLog>) {
        _logs.value = updatedLogs
        val active = _currentSession.value
        if (active != null) {
            val updatedSession = active.copy(
                logs = updatedLogs.toMutableList()
            )
            _currentSession.value = updatedSession
            // If this session already exists in savedSessions, keep it synced in storage
            if (_savedSessions.value.any { it.id == updatedSession.id }) {
                val updatedList = _savedSessions.value.map {
                    if (it.id == updatedSession.id) updatedSession else it
                }
                _savedSessions.value = updatedList
                persistSessionsToDisk(updatedList)
            }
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
                val currentList = _logs.value.toMutableList()
                val index = currentList.indexOfFirst { it.id == logId }
                if (index != -1 && pathToSave != null) {
                    val log = currentList[index]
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
                    currentList[index] = updatedLog
                    updateActiveLogs(currentList)
                    runCatching { dao.update(updatedLog) }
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

    private fun playAudioInternal(
        filePath: String,
        logId: Long,
        type: VoiceType,
        speed: Float = 1.0f,
        onComplete: (() -> Unit)? = null
    ) {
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
                onComplete?.invoke()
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

    fun deletePair(log: VoiceLog) {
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
            val updatedList = _logs.value.filter { it.id != log.id }
            updateActiveLogs(updatedList)
            runCatching { dao.delete(log) }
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

            val prevPlaying = _activePlaying.value
            val newState = if (prevPlaying != null) {
                if (prevPlaying.type == VoiceType.LABEL) DictationState.PLAYING_LABEL else DictationState.PLAYING_DATA
            } else {
                DictationState.PAUSE_BETWEEN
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
                        val sessionTitle = _currentSession.value?.title ?: "VoiceLogSession"
                        indexBuilder.append("SessionTitle,ID,LabelDurationMs,DataDurationMs,Timestamp\n")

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
                                indexBuilder.append("\"$sessionTitle\",${entry.id},${entry.labelDurationMs},${entry.dataDurationMs},${entry.createdAt}\n")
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
        try {
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
    }
}
