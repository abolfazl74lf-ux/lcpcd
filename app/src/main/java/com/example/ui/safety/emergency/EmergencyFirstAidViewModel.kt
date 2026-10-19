package com.example.ui.safety.emergency

import android.app.Application
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.emergency.EmergencyCategory
import com.example.data.emergency.EmergencyItem
import com.example.data.emergency.EmergencyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EmergencyUiState(
    val categories: List<EmergencyCategory> = emptyList(),
    val items: List<EmergencyItem> = emptyList(),
    val selectedCategory: EmergencyCategory? = null,
    val selectedItem: EmergencyItem? = null,
    val searchQuery: String = "",
    val searchResults: List<EmergencyItem> = emptyList(),
    
    // Timer State
    val isTimerRunning: Boolean = false,
    val timerRemainingSeconds: Int = 0,
    val timerInitialSeconds: Int = 0
)

class EmergencyFirstAidViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = EmergencyRepository(application)
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    private val _uiState = MutableStateFlow(EmergencyUiState())
    val uiState: StateFlow<EmergencyUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        loadCategories()
    }

    private fun loadCategories() {
        viewModelScope.launch {
            val cats = repository.getCategories()
            _uiState.update { it.copy(categories = cats) }
        }
    }

    fun selectCategory(category: EmergencyCategory?) {
        viewModelScope.launch {
            if (category == null) {
                _uiState.update { it.copy(selectedCategory = null, items = emptyList()) }
            } else {
                val categoryItems = repository.getItemsByCategory(category.id)
                _uiState.update { it.copy(selectedCategory = category, items = categoryItems) }
            }
        }
    }

    fun selectItem(item: EmergencyItem?) {
        stopTimer() // reset timer on item change
        val initialTime = (item?.washTimerMinutes ?: 0) * 60
        
        _uiState.update { 
            it.copy(
                selectedItem = item,
                timerInitialSeconds = initialTime,
                timerRemainingSeconds = initialTime,
                isTimerRunning = false
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(searchQuery = query) }
            if (query.isBlank()) {
                _uiState.update { it.copy(searchResults = emptyList()) }
            } else {
                val results = repository.searchItems(query)
                _uiState.update { it.copy(searchResults = results) }
            }
        }
    }

    fun toggleTimer() {
        val currentState = _uiState.value
        if (currentState.isTimerRunning) {
            stopTimer()
        } else {
            startTimer()
        }
    }
    
    fun resetTimer() {
        stopTimer()
        _uiState.update { it.copy(timerRemainingSeconds = it.timerInitialSeconds, isTimerRunning = false) }
    }

    private fun startTimer() {
        if (_uiState.value.timerRemainingSeconds <= 0) return
        
        _uiState.update { it.copy(isTimerRunning = true) }
        timerJob = viewModelScope.launch {
            while (_uiState.value.timerRemainingSeconds > 0 && _uiState.value.isTimerRunning) {
                delay(1000)
                _uiState.update { it.copy(timerRemainingSeconds = it.timerRemainingSeconds - 1) }
            }
            if (_uiState.value.timerRemainingSeconds == 0) {
                _uiState.update { it.copy(isTimerRunning = false) }
                triggerCompletionVibration()
            }
        }
    }

    private fun stopTimer() {
        _uiState.update { it.copy(isTimerRunning = false) }
        timerJob?.cancel()
    }

    private fun triggerCompletionVibration() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0, 500, 200, 500, 200, 1000),
                -1
            )
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(longArrayOf(0, 500, 200, 500, 200, 1000), -1)
        }
    }
}
