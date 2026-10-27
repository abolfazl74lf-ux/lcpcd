package com.example

import com.example.ui.calculators.nmr.Multiplicity
import com.example.ui.calculators.nmr.NmrAnalyzerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NmrAnalyzerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialStateAndSampleSpectrumLoading() = runTest {
        val viewModel = NmrAnalyzerViewModel()
        advanceUntilIdle()

        // Tab should start on NMR Digitizer (0)
        assertEquals(0, viewModel.selectedTab.value)

        // Calibration defaults to 12.0 ppm -> 0.0 ppm
        val cal = viewModel.calibration.value
        assertEquals(12.0, cal.startAnchor.ppm, 0.01)
        assertEquals(0.0, cal.endAnchor.ppm, 0.01)
        assertNull(cal.midAnchor)

        // Digitizer state should have sample peaks initialized (TMS singlet, Triplet, Quartet, Multiplet)
        val state = viewModel.digitizerUiState.value
        assertTrue(state.peaks.isNotEmpty())
        assertEquals(4, state.peaks.size)

        // Should include a triplet and a quartet
        val hasTriplet = state.peaks.any { it.multiplicity == Multiplicity.TRIPLET }
        val hasQuartet = state.peaks.any { it.multiplicity == Multiplicity.QUARTET }
        assertTrue(hasTriplet)
        assertTrue(hasQuartet)

        // Analysis should have run
        assertTrue(state.peakMatches.isNotEmpty())
    }

    @Test
    fun testMultiplicityAssignment() = runTest {
        val viewModel = NmrAnalyzerViewModel()
        advanceUntilIdle()

        val initialPeak = viewModel.digitizerUiState.value.peaks.first()
        viewModel.setPeakMultiplicity(initialPeak.id, Multiplicity.DOUBLET_OF_DOUBLETS)

        val updatedPeak = viewModel.digitizerUiState.value.peaks.first { it.id == initialPeak.id }
        assertEquals(Multiplicity.DOUBLET_OF_DOUBLETS, updatedPeak.multiplicity)
        assertEquals("dd", updatedPeak.multiplicity.code)
    }

    @Test
    fun testMicroNudgePpm() = runTest {
        val viewModel = NmrAnalyzerViewModel()
        advanceUntilIdle()

        val peak = viewModel.digitizerUiState.value.peaks.first()
        viewModel.selectPeak(peak.id)
        val originalPpm = peak.ppm

        // Nudge +0.10 ppm
        viewModel.nudgePeakPpm(+0.10)
        val nudgedPeak1 = viewModel.digitizerUiState.value.peaks.first { it.id == peak.id }
        assertEquals(originalPpm + 0.10, nudgedPeak1.ppm, 0.01)

        // Nudge -0.01 ppm
        viewModel.nudgePeakPpm(-0.01)
        val nudgedPeak2 = viewModel.digitizerUiState.value.peaks.first { it.id == peak.id }
        assertEquals(originalPpm + 0.09, nudgedPeak2.ppm, 0.01)
    }

    @Test
    fun testSearchInLibraryFromDigitizer() = runTest {
        val viewModel = NmrAnalyzerViewModel()
        advanceUntilIdle()

        // Jump to library with aromatic shift 7.25 ppm
        viewModel.searchInLibraryForPeak(7.25)
        advanceUntilIdle()

        // Should switch to tab 1 (Library)
        assertEquals(1, viewModel.selectedTab.value)
        assertEquals("7.25", viewModel.inputShift.value)

        // Search results should include Aromatic Ar-H
        val results = viewModel.searchResults.value
        assertTrue(results.isNotEmpty())
        assertTrue(results.any { it.protonEnvironment.contains("Ar-H") })
    }

    @Test
    fun testLibraryCategoryFiltering() = runTest {
        val viewModel = NmrAnalyzerViewModel()
        advanceUntilIdle()

        // Filter by Alkyl
        viewModel.setCategory("Alkyl")
        val alkylResults = viewModel.searchResults.value
        assertTrue(alkylResults.all { it.functionalGroup.contains("Alkyl") })

        // Filter by Exchangeable
        viewModel.setCategory("Exchangeable (OH/NH)")
        val exchangeableResults = viewModel.searchResults.value
        assertTrue(exchangeableResults.any { it.functionalGroup.contains("Alcohol") })
    }

    @Test
    fun testPinToDigitizerFromLibrary() = runTest {
        val viewModel = NmrAnalyzerViewModel()
        advanceUntilIdle()

        val initialCount = viewModel.digitizerUiState.value.peaks.size

        // Pin 9.5 ppm (Aldehyde)
        viewModel.pinToDigitizer(9.5, Multiplicity.SINGLET)

        assertEquals(0, viewModel.selectedTab.value) // Switched to Digitizer tab
        val newPeaks = viewModel.digitizerUiState.value.peaks
        assertEquals(initialCount + 1, newPeaks.size)
        assertTrue(newPeaks.any { it.ppm == 9.5 && it.multiplicity == Multiplicity.SINGLET })
    }

    @Test
    fun testReportGeneration() = runTest {
        val viewModel = NmrAnalyzerViewModel()
        advanceUntilIdle()

        val report = viewModel.generateReport()
        assertTrue(report.contains("=== 1H-NMR SPECTRUM ANALYSIS REPORT ==="))
        assertTrue(report.contains("Scale Range: 12.0 ppm to 0.0 ppm"))
        assertTrue(report.contains("δ"))
    }
}
