package com.example.ui.wellness.timeline

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.util.UUID

class LabTimelineViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs: SharedPreferences =
        application.getSharedPreferences("labcalc_wellness", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(LabTimelineUiState())
    val uiState: StateFlow<LabTimelineUiState> = _uiState.asStateFlow()

    private var alertDismissJob: Job? = null

    // Track notified event keys: "${routineId}_start_${taskId}" and "${routineId}_end_${taskId}"
    private val notifiedEvents = mutableSetOf<String>()

    init {
        LabTimelineSessionManager.init(application)
        loadTimelines()
        restoreActiveSession()
        observeSessionManager()
    }

    private fun restoreActiveSession() {
        val active = LabTimelineSessionManager.activeSession.value
        if (active != null) {
            val matchingRoutine = _uiState.value.routines.find { it.id == active.routineId }
            val routineId = matchingRoutine?.id ?: _uiState.value.selectedRoutineId
            val elapsed = active.calculateElapsedSeconds()
            notifiedEvents.addAll(active.notifiedEventIds)

            val startTime = try {
                java.time.Instant.ofEpochMilli(active.startTimestamp)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalTime()
            } catch (_: Exception) {
                java.time.LocalTime.now()
            }

            _uiState.update {
                it.copy(
                    selectedRoutineId = routineId,
                    sessionStatus = if (active.isRunning) TimelineSessionStatus.RUNNING else TimelineSessionStatus.PAUSED,
                    sessionStartTime = startTime,
                    elapsedSeconds = elapsed
                )
            }
        }
    }

    private fun observeSessionManager() {
        viewModelScope.launch {
            LabTimelineSessionManager.elapsedSeconds.collect { sec ->
                _uiState.update { it.copy(elapsedSeconds = sec) }
                if (_uiState.value.sessionStatus == TimelineSessionStatus.RUNNING) {
                    checkTimelineEvents(sec)
                }
            }
        }

        viewModelScope.launch {
            LabTimelineSessionManager.activeSession.collect { session ->
                val status = when {
                    session == null -> TimelineSessionStatus.IDLE
                    session.isRunning -> TimelineSessionStatus.RUNNING
                    else -> TimelineSessionStatus.PAUSED
                }
                _uiState.update { it.copy(sessionStatus = status) }
            }
        }
    }

    private fun loadTimelines() {
        val jsonString = prefs.getString("labcalc_saved_timelines", null)
        val list = mutableListOf<LabTimelineRoutine>()

        if (!jsonString.isNullOrBlank()) {
            try {
                val jsonArr = JSONArray(jsonString)
                for (i in 0 until jsonArr.length()) {
                    val obj = jsonArr.optJSONObject(i)
                    if (obj != null) {
                        list.add(LabTimelineRoutine.fromJson(obj))
                    }
                }
            } catch (_: Exception) {
                // Ignore parse errors and fallback
            }
        }

        if (list.isEmpty()) {
            list.addAll(createDefaultRoutines())
            saveTimelines(list)
        }

        val firstId = list.firstOrNull()?.id ?: ""
        _uiState.update {
            it.copy(
                routines = list,
                selectedRoutineId = firstId
            )
        }
    }

    private fun saveTimelines(routines: List<LabTimelineRoutine>) {
        try {
            val jsonArr = JSONArray()
            routines.forEach { jsonArr.put(it.toJson()) }
            prefs.edit().putString("labcalc_saved_timelines", jsonArr.toString()).apply()
        } catch (_: Exception) {
            // Ignore storage write failure
        }
    }

    private fun createDefaultRoutines(): List<LabTimelineRoutine> {
        val routine1 = LabTimelineRoutine(
            id = "routine_synthesis_workup",
            name = "Organic Synthesis & Workup",
            description = "Concurrent reflux, ice bath quenching, rotovap stripping & TLC checking",
            createdAt = System.currentTimeMillis() - 86400000L * 2,
            tasks = listOf(
                TimelineTask(
                    id = "task_syn_1",
                    title = "Heated Reflux Reaction",
                    description = "110°C oil bath under continuous stirring",
                    startMinute = 0,
                    durationMinutes = 60,
                    track = TimelineTrack.TRACK_A.label,
                    color = "#10B981" // Emerald
                ),
                TimelineTask(
                    id = "task_syn_2",
                    title = "Fume Hood Safety & N2 Purge",
                    description = "Continuous positive argon/N2 inert blanket",
                    startMinute = 0,
                    durationMinutes = 80,
                    track = TimelineTrack.TRACK_C.label,
                    color = "#8B5CF6" // Purple
                ),
                TimelineTask(
                    id = "task_syn_3",
                    title = "Prepare Quench Ice Bath & TLC",
                    description = "Crushed ice, sat. NH4Cl & hexanes/EtOAc eluent",
                    startMinute = 20,
                    durationMinutes = 25,
                    track = TimelineTrack.TRACK_B.label,
                    color = "#3B82F6" // Royal Blue
                ),
                TimelineTask(
                    id = "task_syn_4",
                    title = "Reaction Quench & Extraction",
                    description = "Separatory funnel wash with brine & Na2SO4 dry",
                    startMinute = 60,
                    durationMinutes = 30,
                    track = TimelineTrack.TRACK_A.label,
                    color = "#10B981" // Emerald
                ),
                TimelineTask(
                    id = "task_syn_5",
                    title = "Rotary Evaporator Pre-warm",
                    description = "Set water bath to 40°C, test dry ice chiller",
                    startMinute = 70,
                    durationMinutes = 15,
                    track = TimelineTrack.TRACK_C.label,
                    color = "#8B5CF6" // Purple
                ),
                TimelineTask(
                    id = "task_syn_6",
                    title = "Rotovap Solvent Stripping",
                    description = "Reduce organic extract to viscous crude oil",
                    startMinute = 90,
                    durationMinutes = 20,
                    track = TimelineTrack.TRACK_B.label,
                    color = "#F59E0B" // Amber
                ),
                TimelineTask(
                    id = "task_syn_7",
                    title = "High-Vacuum Desiccator Drying",
                    description = "Constant mass determination on analytical balance",
                    startMinute = 110,
                    durationMinutes = 30,
                    track = TimelineTrack.TRACK_C.label,
                    color = "#06B6D4" // Cyan
                )
            )
        )

        val routine2 = LabTimelineRoutine(
            id = "routine_cell_culture",
            name = "Cell Culture & Transfection",
            description = "Sterile hood preparation, cell counting, lipofection & incubation",
            createdAt = System.currentTimeMillis() - 86400000L,
            tasks = listOf(
                TimelineTask(
                    id = "task_cell_1",
                    title = "Biosafety Cabinet UV & Media Warm",
                    description = "37°C water bath pre-warming of DMEM + 10% FBS",
                    startMinute = 0,
                    durationMinutes = 20,
                    track = TimelineTrack.TRACK_C.label,
                    color = "#8B5CF6"
                ),
                TimelineTask(
                    id = "task_cell_2",
                    title = "Cell Trypsinization & Counting",
                    description = "0.05% Trypsin-EDTA detachment & trypan blue count",
                    startMinute = 15,
                    durationMinutes = 20,
                    track = TimelineTrack.TRACK_A.label,
                    color = "#10B981"
                ),
                TimelineTask(
                    id = "task_cell_3",
                    title = "Lipofectamine Complex Formation",
                    description = "Opti-MEM diluted plasmid DNA + reagent incubation",
                    startMinute = 35,
                    durationMinutes = 20,
                    track = TimelineTrack.TRACK_B.label,
                    color = "#EC4899" // Pink
                ),
                TimelineTask(
                    id = "task_cell_4",
                    title = "Plate Seeding & Transfection Drop",
                    description = "Even dropwise distribution in 6-well culture plates",
                    startMinute = 55,
                    durationMinutes = 25,
                    track = TimelineTrack.TRACK_A.label,
                    color = "#10B981"
                ),
                TimelineTask(
                    id = "task_cell_5",
                    title = "37°C / 5% CO2 Incubation Stabilization",
                    description = "Monitor humidity pan & set incubator alarm",
                    startMinute = 80,
                    durationMinutes = 40,
                    track = TimelineTrack.TRACK_C.label,
                    color = "#06B6D4"
                )
            )
        )

        val routine3 = LabTimelineRoutine(
            id = "routine_hplc_analysis",
            name = "HPLC Batch Analysis & Sample Prep",
            description = "Degassing mobile phase, autosampler loading, calibration & sequence run",
            createdAt = System.currentTimeMillis(),
            tasks = listOf(
                TimelineTask(
                    id = "task_hplc_1",
                    title = "Mobile Phase Degas & Purge",
                    description = "Sonicate ACN/Water (0.1% TFA) for 15 min, purge pumps",
                    startMinute = 0,
                    durationMinutes = 25,
                    track = TimelineTrack.TRACK_C.label,
                    color = "#8B5CF6"
                ),
                TimelineTask(
                    id = "task_hplc_2",
                    title = "Vortex & Microcentrifuge Spin",
                    description = "13,000 RPM for 10 min to pellet insoluble particulates",
                    startMinute = 10,
                    durationMinutes = 15,
                    track = TimelineTrack.TRACK_A.label,
                    color = "#10B981"
                ),
                TimelineTask(
                    id = "task_hplc_3",
                    title = "0.22µm PTFE Syringe Filtration",
                    description = "Clarify supernatant directly into HPLC autosampler vials",
                    startMinute = 25,
                    durationMinutes = 20,
                    track = TimelineTrack.TRACK_A.label,
                    color = "#10B981"
                ),
                TimelineTask(
                    id = "task_hplc_4",
                    title = "C18 Column Equilibration",
                    description = "Run 95:5 isocratic flow at 1.0 mL/min until baseline is flat",
                    startMinute = 25,
                    durationMinutes = 30,
                    track = TimelineTrack.TRACK_C.label,
                    color = "#3B82F6"
                ),
                TimelineTask(
                    id = "task_hplc_5",
                    title = "Autosampler Tray Loading & Sequence Setup",
                    description = "Input sample queue, blank, calibration curves & injection vols",
                    startMinute = 45,
                    durationMinutes = 20,
                    track = TimelineTrack.TRACK_B.label,
                    color = "#F59E0B"
                ),
                TimelineTask(
                    id = "task_hplc_6",
                    title = "Automated Sequence Execution",
                    description = "Dual UV wavelength 254nm / 280nm monitoring",
                    startMinute = 65,
                    durationMinutes = 60,
                    track = TimelineTrack.TRACK_A.label,
                    color = "#10B981"
                )
            )
        )

        return listOf(routine1, routine2, routine3)
    }

    // ----------------------------------------------------
    // Session Timer Controls
    // ----------------------------------------------------

    fun startSession() {
        val routine = _uiState.value.currentRoutine
        val routineId = _uiState.value.selectedRoutineId
        val wasIdle = _uiState.value.sessionStatus == TimelineSessionStatus.IDLE
        if (wasIdle) {
            val nowTime = java.time.LocalTime.now()
            _uiState.update { it.copy(sessionStartTime = nowTime) }
        }
        LabTimelineSessionManager.startOrResume(routineId, getApplication())

        if (wasIdle && routine != null) {
            val context = getApplication<Application>().applicationContext
            TimelineNotificationHelper.notifySessionStarted(
                context = context,
                routineName = routine.name,
                scope = viewModelScope,
                soundEnabled = _uiState.value.soundEnabled,
                vibrationEnabled = _uiState.value.vibrationEnabled
            )
            triggerAlert(
                TimelineAlert(
                    type = TimelineAlertType.TASK_STARTED,
                    message = "🔬 Lab Session Started: ${routine.name}",
                    taskTitle = routine.name,
                    track = "Session"
                )
            )
        }
    }

    fun pauseSession() {
        LabTimelineSessionManager.pause(getApplication())
        val context = getApplication<Application>().applicationContext
        TimelineNotificationHelper.showToast(context, "⏸️ Session Paused", viewModelScope)
    }

    fun resumeSession() {
        val routineId = _uiState.value.selectedRoutineId
        LabTimelineSessionManager.startOrResume(routineId, getApplication())
        val context = getApplication<Application>().applicationContext
        TimelineNotificationHelper.showToast(context, "▶️ Session Resumed", viewModelScope)
    }

    fun resetSession() {
        LabTimelineSessionManager.reset(getApplication())
        notifiedEvents.clear()
        _uiState.update {
            it.copy(
                sessionStatus = TimelineSessionStatus.IDLE,
                sessionStartTime = java.time.LocalTime.now(),
                elapsedSeconds = 0,
                activeAlert = null
            )
        }
        val context = getApplication<Application>().applicationContext
        TimelineNotificationHelper.showToast(context, "⏹️ Lab Session Reset", viewModelScope)
    }

    fun jumpSeconds(deltaSeconds: Int) {
        LabTimelineSessionManager.jumpSeconds(deltaSeconds, getApplication())
    }

    fun setSessionMinute(minute: Int) {
        LabTimelineSessionManager.setMinute(minute, getApplication())
    }

    // ----------------------------------------------------
    // Alert & Event Triggers
    // ----------------------------------------------------

    private fun checkTimelineEvents(elapsedSeconds: Int) {
        val routine = _uiState.value.currentRoutine ?: return
        val routineId = routine.id
        val context = getApplication<Application>().applicationContext

        var allCompleted = routine.tasks.isNotEmpty()

        routine.tasks.forEach { task ->
            val startSec = task.startMinute * 60
            val endSec = task.endMinute * 60

            val startKey = "${routineId}_start_${task.id}"
            val endKey = "${routineId}_end_${task.id}"

            if (elapsedSeconds < endSec) {
                allCompleted = false
            }

            // Check if task started
            if (elapsedSeconds >= startSec && elapsedSeconds < endSec && !notifiedEvents.contains(startKey)) {
                notifiedEvents.add(startKey)
                LabTimelineSessionManager.markEventNotified(startKey, getApplication())
                TimelineNotificationHelper.notifyTaskStarted(
                    context = context,
                    taskTitle = task.title,
                    track = task.track,
                    routineName = routine.name,
                    scope = viewModelScope,
                    soundEnabled = _uiState.value.soundEnabled,
                    vibrationEnabled = _uiState.value.vibrationEnabled
                )
                triggerAlert(
                    TimelineAlert(
                        type = TimelineAlertType.TASK_STARTED,
                        message = "🚀 Task Started: ${task.title}",
                        taskTitle = task.title,
                        track = task.track
                    )
                )
            }

            // Check if task completed
            if (elapsedSeconds >= endSec && !notifiedEvents.contains(endKey)) {
                notifiedEvents.add(endKey)
                LabTimelineSessionManager.markEventNotified(endKey, getApplication())
                TimelineNotificationHelper.notifyTaskEnded(
                    context = context,
                    taskTitle = task.title,
                    track = task.track,
                    routineName = routine.name,
                    scope = viewModelScope,
                    soundEnabled = _uiState.value.soundEnabled,
                    vibrationEnabled = _uiState.value.vibrationEnabled
                )
                triggerAlert(
                    TimelineAlert(
                        type = TimelineAlertType.TASK_COMPLETED,
                        message = "✅ Task Completed: ${task.title}",
                        taskTitle = task.title,
                        track = task.track
                    )
                )
            }
        }

        // Check if all scheduled tasks in this routine completed
        val completionKey = "${routineId}_protocol_all_finished"
        if (allCompleted && !notifiedEvents.contains(completionKey)) {
            notifiedEvents.add(completionKey)
            LabTimelineSessionManager.markEventNotified(completionKey, getApplication())
            TimelineNotificationHelper.notifySessionEnded(
                context = context,
                routineName = routine.name,
                completedCount = routine.tasks.size,
                totalCount = routine.tasks.size,
                scope = viewModelScope,
                soundEnabled = _uiState.value.soundEnabled,
                vibrationEnabled = _uiState.value.vibrationEnabled
            )
            triggerAlert(
                TimelineAlert(
                    type = TimelineAlertType.TASK_COMPLETED,
                    message = "🎉 Protocol Completed: ${routine.name}",
                    taskTitle = routine.name,
                    track = "Routine"
                )
            )
        }
    }

    private fun triggerAlert(alert: TimelineAlert) {
        _uiState.update { it.copy(activeAlert = alert) }

        // Auto dismiss alert banner after 9 seconds
        alertDismissJob?.cancel()
        alertDismissJob = viewModelScope.launch {
            delay(9000L)
            _uiState.update { current ->
                if (current.activeAlert?.id == alert.id) current.copy(activeAlert = null) else current
            }
        }
    }

    fun dismissAlert() {
        alertDismissJob?.cancel()
        _uiState.update { it.copy(activeAlert = null) }
    }

    // ----------------------------------------------------
    // Routine Management
    // ----------------------------------------------------

    fun selectRoutine(routineId: String) {
        if (_uiState.value.selectedRoutineId == routineId) return
        val active = LabTimelineSessionManager.activeSession.value
        if (active != null && active.routineId != routineId) {
            LabTimelineSessionManager.pause(getApplication())
        }
        _uiState.update { it.copy(selectedRoutineId = routineId) }
    }

    fun openCreateRoutineDialog() {
        _uiState.update { it.copy(isCreatingRoutine = true) }
    }

    fun closeCreateRoutineDialog() {
        _uiState.update { it.copy(isCreatingRoutine = false) }
    }

    fun createRoutine(name: String, description: String?) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        val newRoutine = LabTimelineRoutine(
            id = "routine_${UUID.randomUUID()}",
            name = trimmedName,
            description = description?.trim()?.ifEmpty { null },
            createdAt = System.currentTimeMillis(),
            tasks = listOf(
                TimelineTask(
                    id = "task_${UUID.randomUUID()}",
                    title = "Initial Lab Setup",
                    description = "Prepare glassware, reagents & workspace",
                    startMinute = 0,
                    durationMinutes = 20,
                    track = TimelineTrack.TRACK_A.label,
                    color = "#10B981"
                )
            )
        )

        val updated = _uiState.value.routines + newRoutine
        saveTimelines(updated)
        _uiState.update {
            it.copy(
                routines = updated,
                selectedRoutineId = newRoutine.id,
                isCreatingRoutine = false
            )
        }
    }

    fun openEditRoutineDialog(routine: LabTimelineRoutine) {
        _uiState.update { it.copy(editingRoutine = routine) }
    }

    fun closeEditRoutineDialog() {
        _uiState.update { it.copy(editingRoutine = null) }
    }

    fun updateRoutine(id: String, name: String, description: String?) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return

        val updated = _uiState.value.routines.map { r ->
            if (r.id == id) {
                r.copy(name = trimmed, description = description?.trim()?.ifEmpty { null })
            } else r
        }
        saveTimelines(updated)
        _uiState.update { it.copy(routines = updated, editingRoutine = null) }
    }

    fun duplicateRoutine(routineId: String) {
        val source = _uiState.value.routines.find { it.id == routineId } ?: return
        val copiedTasks = source.tasks.map {
            it.copy(id = "task_${UUID.randomUUID()}")
        }
        val duplicated = LabTimelineRoutine(
            id = "routine_${UUID.randomUUID()}",
            name = "${source.name} (Copy)",
            description = source.description,
            createdAt = System.currentTimeMillis(),
            tasks = copiedTasks
        )

        val updated = _uiState.value.routines + duplicated
        saveTimelines(updated)
        _uiState.update {
            it.copy(
                routines = updated,
                selectedRoutineId = duplicated.id
            )
        }
    }

    fun deleteRoutine(routineId: String) {
        if (_uiState.value.routines.size <= 1) return // Keep at least one routine
        val updated = _uiState.value.routines.filterNot { it.id == routineId }
        val nextSelected = updated.firstOrNull()?.id ?: ""
        saveTimelines(updated)
        resetSession()
        _uiState.update {
            it.copy(
                routines = updated,
                selectedRoutineId = nextSelected
            )
        }
    }

    fun resetToDefaults() {
        resetSession()
        val defaults = createDefaultRoutines()
        saveTimelines(defaults)
        _uiState.update {
            it.copy(
                routines = defaults,
                selectedRoutineId = defaults.first().id
            )
        }
    }

    // ----------------------------------------------------
    // Task Management
    // ----------------------------------------------------

    fun openAddTaskDialog() {
        _uiState.update { it.copy(isAddingTask = true) }
    }

    fun closeAddTaskDialog() {
        _uiState.update { it.copy(isAddingTask = false) }
    }

    fun openEditTaskDialog(task: TimelineTask) {
        _uiState.update { it.copy(editingTask = task) }
    }

    fun closeEditTaskDialog() {
        _uiState.update { it.copy(editingTask = null) }
    }

    fun saveTask(task: TimelineTask, isEdit: Boolean) {
        val currentRoutine = _uiState.value.currentRoutine ?: return
        val updatedTasks = if (isEdit) {
            currentRoutine.tasks.map { if (it.id == task.id) task else it }
        } else {
            (currentRoutine.tasks + task).sortedBy { it.startMinute }
        }

        val updatedRoutine = currentRoutine.copy(tasks = updatedTasks)
        val updatedRoutines = _uiState.value.routines.map {
            if (it.id == updatedRoutine.id) updatedRoutine else it
        }

        saveTimelines(updatedRoutines)
        _uiState.update {
            it.copy(
                routines = updatedRoutines,
                isAddingTask = false,
                editingTask = null
            )
        }
    }

    fun deleteTask(taskId: String) {
        val currentRoutine = _uiState.value.currentRoutine ?: return
        val updatedTasks = currentRoutine.tasks.filterNot { it.id == taskId }
        val updatedRoutine = currentRoutine.copy(tasks = updatedTasks)
        val updatedRoutines = _uiState.value.routines.map {
            if (it.id == updatedRoutine.id) updatedRoutine else it
        }

        saveTimelines(updatedRoutines)
        _uiState.update {
            it.copy(
                routines = updatedRoutines,
                editingTask = null
            )
        }
    }

    // ----------------------------------------------------
    // View & Settings Toggles
    // ----------------------------------------------------

    fun setViewMode(mode: TimelineViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun setFilterTrack(track: String?) {
        _uiState.update { it.copy(filterTrack = track) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun toggleVibration() {
        _uiState.update { it.copy(vibrationEnabled = !it.vibrationEnabled) }
    }

    override fun onCleared() {
        super.onCleared()
        alertDismissJob?.cancel()
    }
}
