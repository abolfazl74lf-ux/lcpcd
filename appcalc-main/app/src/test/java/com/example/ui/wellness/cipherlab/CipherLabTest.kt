package com.example.ui.wellness.cipherlab

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class CipherLabTest {

    private lateinit var application: Application

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        val prefs = application.getSharedPreferences("cipher_lab_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
    }

    @Test
    fun testLevelsIntegrityAndTargetWordConsistency() {
        val levels = CipherLabLevels.LEVELS
        assertTrue("Levels catalog should have at least 2 levels", levels.size >= 2)

        levels.forEach { level ->
            assertNotNull(level.title)
            assertNotNull(level.verifiedSentence)
            assertNotNull(level.scientificExplanation)
            assertNotNull(level.formulaOrPrinciple)
            assertTrue("Level ${level.id} clues should not be empty", level.clues.isNotEmpty())

            val targetWords = level.clues.map { it.targetWord.uppercase() }.toSet()
            val slotWords = level.sentenceTokens.filterIsInstance<FactToken.Slot>().map { it.expectedWord.uppercase() }.toSet()

            assertEquals(
                "In level ${level.id}, clues target words must match sentence slots",
                targetWords,
                slotWords
            )
        }
    }

    @Test
    fun testLevel1SpectroscopyCluesAndTokens() {
        val level1 = CipherLabLevels.LEVELS.first { it.id == "level_1_spectroscopy" }
        assertEquals(2, level1.clues.size)
        assertEquals("INFRARED", level1.clues[0].targetWord)
        assertEquals("VIBRATION", level1.clues[1].targetWord)

        val slots = level1.sentenceTokens.filterIsInstance<FactToken.Slot>()
        assertEquals(2, slots.size)
        assertEquals("INFRARED", slots[0].expectedWord)
        assertEquals("VIBRATION", slots[1].expectedWord)
    }

    @Test
    fun testLevel2BuffersCluesAndTokens() {
        val level2 = CipherLabLevels.LEVELS.first { it.id == "level_2_buffers" }
        assertEquals(2, level2.clues.size)
        assertEquals("BUFFER", level2.clues[0].targetWord)
        assertEquals("CONJUGATE", level2.clues[1].targetWord)

        val slots = level2.sentenceTokens.filterIsInstance<FactToken.Slot>()
        assertEquals(2, slots.size)
        assertEquals("BUFFER", slots[0].expectedWord)
        assertEquals("CONJUGATE", slots[1].expectedWord)
    }

    @Test
    fun testStage1WordSolvingAndTransitionToStage2() {
        val viewModel = CipherLabViewModel(application)
        viewModel.loadLevel(0) // Level 1

        assertEquals(CipherStage.WORD_HUNT, viewModel.uiState.value.currentStage)
        assertEquals(0, viewModel.uiState.value.solvedWords.size)

        // Type first word: INFRARED
        val word1 = "INFRARED"
        word1.forEach { char ->
            viewModel.onLetterInput(char)
        }

        // Word 1 should be solved
        assertTrue(viewModel.uiState.value.solvedWords.contains("INFRARED"))
        // Clue should advance to second clue (VIBRATION)
        assertEquals(1, viewModel.uiState.value.currentClueIndex)
        assertEquals(CipherStage.WORD_HUNT, viewModel.uiState.value.currentStage)

        // Type second word: VIBRATION
        val word2 = "VIBRATION"
        word2.forEach { char ->
            viewModel.onLetterInput(char)
        }

        // Both words solved -> should transition to FACT_RECONSTRUCTION!
        assertTrue(viewModel.uiState.value.solvedWords.contains("VIBRATION"))
        assertEquals(CipherStage.FACT_RECONSTRUCTION, viewModel.uiState.value.currentStage)
    }

    @Test
    fun testInputBackspaceAndClear() {
        val viewModel = CipherLabViewModel(application)
        viewModel.loadLevel(0)

        viewModel.onLetterInput('I')
        viewModel.onLetterInput('N')
        viewModel.onLetterInput('F')
        assertEquals("INF", viewModel.uiState.value.currentWordInput)

        viewModel.onBackspace()
        assertEquals("IN", viewModel.uiState.value.currentWordInput)

        viewModel.onClearInput()
        assertEquals("", viewModel.uiState.value.currentWordInput)
    }

    @Test
    fun testHintRevealsLetter() {
        val viewModel = CipherLabViewModel(application)
        viewModel.loadLevel(0)

        viewModel.revealHint()
        assertEquals("I", viewModel.uiState.value.currentWordInput)
        assertTrue(viewModel.uiState.value.isHintRevealed)

        viewModel.revealHint()
        assertEquals("IN", viewModel.uiState.value.currentWordInput)
    }

    @Test
    fun testStage2FactSlottingAndVerification() {
        val viewModel = CipherLabViewModel(application)
        viewModel.loadLevel(0)

        // Solve words
        "INFRARED".forEach { viewModel.onLetterInput(it) }
        "VIBRATION".forEach { viewModel.onLetterInput(it) }

        assertEquals(CipherStage.FACT_RECONSTRUCTION, viewModel.uiState.value.currentStage)

        // Slot words into sentence
        // Select INFRARED and slot at 0
        viewModel.selectTrayWord("INFRARED")
        viewModel.slotWordAt(0)
        assertEquals("INFRARED", viewModel.uiState.value.slottedWords[0])

        // Select VIBRATION and slot at 1
        viewModel.selectTrayWord("VIBRATION")
        viewModel.slotWordAt(1)
        assertEquals("VIBRATION", viewModel.uiState.value.slottedWords[1])

        // All slots filled correctly -> should trigger FACT_VERIFIED!
        assertEquals(CipherStage.FACT_VERIFIED, viewModel.uiState.value.currentStage)
        assertTrue(viewModel.uiState.value.showExplanationDialog)
        assertTrue(viewModel.uiState.value.completedLevels.contains("level_1_spectroscopy"))
    }
}
