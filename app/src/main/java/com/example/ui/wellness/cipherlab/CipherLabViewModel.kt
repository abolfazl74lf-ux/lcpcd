package com.example.ui.wellness.cipherlab

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class CipherLabViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("cipher_lab_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(CipherLabUiState())
    val uiState: StateFlow<CipherLabUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var particleJob: Job? = null

    init {
        loadPersistedProgress()
        loadLevel(0)
        startTimer()
        startParticleTicker()
    }

    private fun loadPersistedProgress() {
        val completedSet = prefs.getStringSet("completed_levels", emptySet()) ?: emptySet()
        val starsMap = mutableMapOf<String, Int>()
        completedSet.forEach { lvlId ->
            val s = prefs.getInt("stars_$lvlId", 0)
            if (s > 0) starsMap[lvlId] = s
        }
        _uiState.update {
            it.copy(
                completedLevels = completedSet,
                levelStars = starsMap
            )
        }
    }

    fun loadLevel(levelIndex: Int) {
        val levels = CipherLabLevels.LEVELS
        val validIndex = levelIndex.coerceIn(0, levels.size - 1)
        _uiState.update {
            it.copy(
                currentLevelIndex = validIndex,
                currentStage = CipherStage.WORD_HUNT,
                currentClueIndex = 0,
                currentWordInput = "",
                solvedWords = emptySet(),
                slottedWords = emptyMap(),
                selectedTrayWord = null,
                isHintRevealed = false,
                elapsedSeconds = 0,
                showLevelSelector = false,
                showExplanationDialog = false,
                incorrectAttemptPulse = false,
                successCelebrationPulse = false
            )
        }
    }

    fun selectClue(index: Int) {
        val currentLevel = currentLevel() ?: return
        if (index in currentLevel.clues.indices) {
            _uiState.update {
                it.copy(
                    currentClueIndex = index,
                    currentWordInput = "",
                    isHintRevealed = false
                )
            }
        }
    }

    fun onLetterInput(char: Char) {
        val state = _uiState.value
        val currentLevel = currentLevel() ?: return
        val currentClue = currentLevel.clues.getOrNull(state.currentClueIndex) ?: return

        // If word is already solved, don't allow typing
        if (state.solvedWords.contains(currentClue.targetWord)) return

        val targetLength = currentClue.targetWord.length
        if (state.currentWordInput.length < targetLength) {
            val newInput = (state.currentWordInput + char).uppercase()
            _uiState.update { it.copy(currentWordInput = newInput, incorrectAttemptPulse = false) }

            // If filled target length, validate immediately
            if (newInput.length == targetLength) {
                validateCurrentWord(newInput, currentClue)
            }
        }
    }

    fun onBackspace() {
        _uiState.update {
            if (it.currentWordInput.isNotEmpty()) {
                it.copy(
                    currentWordInput = it.currentWordInput.dropLast(1),
                    incorrectAttemptPulse = false
                )
            } else {
                it
            }
        }
    }

    fun onClearInput() {
        _uiState.update { it.copy(currentWordInput = "", incorrectAttemptPulse = false) }
    }

    private fun validateCurrentWord(input: String, clue: CipherWordClue) {
        if (input.equals(clue.targetWord, ignoreCase = true)) {
            // Correct word!
            triggerHapticFeedback(isSuccess = true)
            spawnWordExplosionParticles()

            val currentLevel = currentLevel() ?: return
            val newSolvedWords = _uiState.value.solvedWords + clue.targetWord
            val allSolved = currentLevel.clues.all { newSolvedWords.contains(it.targetWord) }

            _uiState.update {
                it.copy(
                    solvedWords = newSolvedWords,
                    currentWordInput = "",
                    isHintRevealed = false,
                    currentStage = if (allSolved) CipherStage.FACT_RECONSTRUCTION else CipherStage.WORD_HUNT,
                    currentClueIndex = if (!allSolved) {
                        // Advance to next unsolved clue
                        val nextIdx = currentLevel.clues.indexOfFirst { c -> !newSolvedWords.contains(c.targetWord) }
                        if (nextIdx != -1) nextIdx else it.currentClueIndex
                    } else {
                        it.currentClueIndex
                    }
                )
            }
        } else {
            // Incorrect word
            triggerHapticFeedback(isSuccess = false)
            _uiState.update { it.copy(incorrectAttemptPulse = true) }
            viewModelScope.launch {
                delay(600)
                _uiState.update {
                    if (it.incorrectAttemptPulse) it.copy(currentWordInput = "", incorrectAttemptPulse = false)
                    else it
                }
            }
        }
    }

    fun revealHint() {
        val state = _uiState.value
        val currentLevel = currentLevel() ?: return
        val currentClue = currentLevel.clues.getOrNull(state.currentClueIndex) ?: return

        if (state.solvedWords.contains(currentClue.targetWord)) return

        val target = currentClue.targetWord
        val currentLen = state.currentWordInput.length
        if (currentLen < target.length) {
            val nextChar = target[currentLen]
            onLetterInput(nextChar)
            _uiState.update { it.copy(isHintRevealed = true) }
        }
    }

    // Stage 2: Fact Reconstruction
    fun selectTrayWord(word: String) {
        _uiState.update {
            it.copy(selectedTrayWord = if (it.selectedTrayWord == word) null else word)
        }
    }

    fun slotWordAt(slotIndex: Int) {
        val state = _uiState.value
        val selected = state.selectedTrayWord

        if (selected != null) {
            // Place selected word into slot
            // If already in another slot, remove it from that slot first
            val newSlots = state.slottedWords.filterValues { it != selected }.toMutableMap()
            newSlots[slotIndex] = selected

            _uiState.update {
                it.copy(
                    slottedWords = newSlots,
                    selectedTrayWord = null
                )
            }
            checkSentenceCompletion()
        } else {
            // If slot already has a word and no tray word is selected, remove it back to tray
            if (state.slottedWords.containsKey(slotIndex)) {
                val newSlots = state.slottedWords.toMutableMap()
                newSlots.remove(slotIndex)
                _uiState.update { it.copy(slottedWords = newSlots) }
            }
        }
    }

    fun returnSlottedWordToTray(slotIndex: Int) {
        _uiState.update {
            val newSlots = it.slottedWords.toMutableMap()
            newSlots.remove(slotIndex)
            it.copy(slottedWords = newSlots)
        }
    }

    private fun checkSentenceCompletion() {
        val state = _uiState.value
        val currentLevel = currentLevel() ?: return

        val slots = currentLevel.sentenceTokens.filterIsInstance<FactToken.Slot>()
        if (state.slottedWords.size == slots.size) {
            val allCorrect = slots.all { slot ->
                state.slottedWords[slot.slotIndex].equals(slot.expectedWord, ignoreCase = true)
            }

            if (allCorrect) {
                // Victory! Fact Verified!
                triggerHapticFeedback(isSuccess = true)
                spawnVictoryCelebrationParticles()

                val stars = calculateStars(state.elapsedSeconds, currentLevel.parSeconds)
                val newCompleted = state.completedLevels + currentLevel.id
                val newStars = state.levelStars.toMutableMap()
                val oldStars = newStars[currentLevel.id] ?: 0
                if (stars > oldStars) {
                    newStars[currentLevel.id] = stars
                }

                // Persist in SharedPreferences
                prefs.edit()
                    .putStringSet("completed_levels", newCompleted)
                    .putInt("stars_${currentLevel.id}", newStars[currentLevel.id] ?: stars)
                    .apply()

                _uiState.update {
                    it.copy(
                        currentStage = CipherStage.FACT_VERIFIED,
                        completedLevels = newCompleted,
                        levelStars = newStars,
                        successCelebrationPulse = true,
                        showExplanationDialog = true
                    )
                }
            } else {
                // Incorrect arrangement
                triggerHapticFeedback(isSuccess = false)
                _uiState.update { it.copy(incorrectAttemptPulse = true) }
                viewModelScope.launch {
                    delay(800)
                    _uiState.update { it.copy(incorrectAttemptPulse = false) }
                }
            }
        }
    }

    private fun calculateStars(elapsed: Int, par: Int): Int {
        return when {
            elapsed <= par -> 3
            elapsed <= par * 1.5 -> 2
            else -> 1
        }
    }

    fun nextLevel() {
        val levels = CipherLabLevels.LEVELS
        val nextIdx = (_uiState.value.currentLevelIndex + 1) % levels.size
        loadLevel(nextIdx)
    }

    fun restartLevel() {
        loadLevel(_uiState.value.currentLevelIndex)
    }

    fun toggleLevelSelector(show: Boolean) {
        _uiState.update { it.copy(showLevelSelector = show) }
    }

    fun toggleExplanationDialog(show: Boolean) {
        _uiState.update { it.copy(showExplanationDialog = show) }
    }

    fun currentLevel(): CipherFactLevel? {
        val levels = CipherLabLevels.LEVELS
        return levels.getOrNull(_uiState.value.currentLevelIndex)
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                if (_uiState.value.isTimerRunning && _uiState.value.currentStage != CipherStage.FACT_VERIFIED) {
                    _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                }
            }
        }
    }

    private fun startParticleTicker() {
        particleJob?.cancel()
        particleJob = viewModelScope.launch {
            while (true) {
                delay(16) // ~60 fps
                val currentParticles = _uiState.value.particles
                if (currentParticles.isNotEmpty()) {
                    val updated = currentParticles.mapNotNull { p ->
                        val nextAge = p.age + 0.025f
                        if (nextAge >= p.maxAge) null
                        else p.copy(
                            x = p.x + p.vx,
                            y = p.y + p.vy,
                            alpha = (1f - (nextAge / p.maxAge)).coerceIn(0f, 1f),
                            age = nextAge
                        )
                    }
                    _uiState.update { it.copy(particles = updated) }
                }
            }
        }
    }

    private fun spawnWordExplosionParticles() {
        val random = Random.Default
        val colors = listOf(0xFF06B6D4, 0xFF10B981, 0xFF38BDF8, 0xFFFACC15)
        val newParticles = List(35) {
            val angle = random.nextDouble(0.0, Math.PI * 2)
            val speed = random.nextDouble(4.0, 12.0)
            Particle(
                x = 540f,
                y = 600f,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat(),
                colorHex = colors.random(),
                size = random.nextFloat() * 8f + 4f,
                maxAge = random.nextFloat() * 0.5f + 0.6f
            )
        }
        _uiState.update { it.copy(particles = it.particles + newParticles) }
    }

    private fun spawnVictoryCelebrationParticles() {
        val random = Random.Default
        val colors = listOf(0xFF10B981, 0xFF38BDF8, 0xFF8B5CF6, 0xFFF59E0B, 0xFFEC4899)
        val newParticles = List(60) {
            val angle = random.nextDouble(0.0, Math.PI * 2)
            val speed = random.nextDouble(5.0, 16.0)
            Particle(
                x = 540f,
                y = 800f,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat(),
                colorHex = colors.random(),
                size = random.nextFloat() * 10f + 5f,
                maxAge = random.nextFloat() * 0.6f + 0.8f
            )
        }
        _uiState.update { it.copy(particles = it.particles + newParticles) }
    }

    private fun triggerHapticFeedback(isSuccess: Boolean) {
        try {
            val context = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    if (isSuccess) {
                        vibrator.vibrate(
                            VibrationEffect.createWaveform(
                                longArrayOf(0, 40, 60, 80),
                                intArrayOf(0, 120, 0, 200),
                                -1
                            )
                        )
                    } else {
                        vibrator.vibrate(
                            VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE)
                        )
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(if (isSuccess) 80 else 100)
                }
            }
        } catch (_: Exception) {
            // Graceful fallback on devices without vibrator permissions or hardware
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        particleJob?.cancel()
    }
}
