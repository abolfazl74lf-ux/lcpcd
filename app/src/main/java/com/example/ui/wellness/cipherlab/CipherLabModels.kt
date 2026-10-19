package com.example.ui.wellness.cipherlab

enum class CipherStage {
    WORD_HUNT,          // Stage 1: Solve riddle clues to unlock scientific terms
    FACT_RECONSTRUCTION, // Stage 2: Slot unlocked words into the scrambled scientific fact
    FACT_VERIFIED       // Celebratory fact reveal with verified explanation & sharing
}

data class CipherWordClue(
    val id: String,
    val targetWord: String, // e.g. "INFRARED"
    val clueText: String,   // e.g. "Electromagnetic region beyond red visible light, resonant with molecular bond stretches"
    val category: String,   // e.g. "Analytical Spectroscopy"
    val iconEmoji: String = "🔬"
)

data class CipherFactLevel(
    val id: String,
    val levelNumber: Int,
    val title: String,            // e.g. "Level 1: Molecular Spectroscopy"
    val discipline: String,       // e.g. "Physical & Analytical Chemistry"
    val clues: List<CipherWordClue>,
    val sentenceTokens: List<FactToken>, // Tokenized sentence for reconstruction
    val verifiedSentence: String, // Complete fact sentence
    val scientificExplanation: String, // Deep scientific background
    val formulaOrPrinciple: String, // e.g. "E = hν = hc/λ"
    val parSeconds: Int = 90
)

sealed class FactToken {
    data class Text(val content: String) : FactToken()
    data class Slot(val slotIndex: Int, val expectedWord: String) : FactToken()
}

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val colorHex: Long,
    val alpha: Float = 1f,
    val size: Float = 6f,
    val age: Float = 0f,
    val maxAge: Float = 1f
)

data class CipherLabUiState(
    val currentLevelIndex: Int = 0, // 0-indexed
    val currentStage: CipherStage = CipherStage.WORD_HUNT,
    val currentClueIndex: Int = 0,
    val currentWordInput: String = "",
    val solvedWords: Set<String> = emptySet(), // words unlocked in Stage 1
    val slottedWords: Map<Int, String> = emptyMap(), // slotIndex -> word in Stage 2
    val selectedTrayWord: String? = null,
    val completedLevels: Set<String> = emptySet(),
    val levelStars: Map<String, Int> = emptyMap(),
    val isHintRevealed: Boolean = false,
    val elapsedSeconds: Int = 0,
    val isTimerRunning: Boolean = true,
    val particles: List<Particle> = emptyList(),
    val showLevelSelector: Boolean = false,
    val showExplanationDialog: Boolean = false,
    val incorrectAttemptPulse: Boolean = false,
    val successCelebrationPulse: Boolean = false
)
