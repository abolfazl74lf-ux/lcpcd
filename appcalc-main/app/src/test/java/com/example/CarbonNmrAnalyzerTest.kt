package com.example

import com.example.ui.calculators.carbonnmr.Carbon13Peak
import com.example.ui.calculators.carbonnmr.CarbonNmrAnalyzerViewModel
import com.example.ui.calculators.carbonnmr.CarbonNmrCalibrationAxis
import com.example.ui.calculators.carbonnmr.CarbonNmrCalibrationEngine
import com.example.ui.calculators.carbonnmr.CarbonNmrCalibrationPinType
import com.example.ui.calculators.carbonnmr.CarbonType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CarbonNmrAnalyzerTest {

    private lateinit var viewModel: CarbonNmrAnalyzerViewModel

    @Before
    fun setup() {
        viewModel = CarbonNmrAnalyzerViewModel()
    }

    @Test
    fun testDefault13CCalibrationDescendingScale() {
        val cal = viewModel.calibration.value
        assertEquals(220.0, cal.startAnchor.ppm, 0.01)
        assertEquals(0.0, cal.endAnchor.ppm, 0.01)

        // Left anchor (downfield) -> ~220.0 ppm
        val ppmStart = CarbonNmrCalibrationEngine.calculatePpm(cal.startAnchor.normalizedX, cal)
        assertEquals(220.0, ppmStart, 0.1)

        // Right anchor (upfield TMS) -> 0.0 ppm
        val ppmEnd = CarbonNmrCalibrationEngine.calculatePpm(cal.endAnchor.normalizedX, cal)
        assertEquals(0.0, ppmEnd, 0.1)

        // Midpoint should be approximately 110.0 ppm
        val midX = (cal.startAnchor.normalizedX + cal.endAnchor.normalizedX) / 2f
        val ppmMid = CarbonNmrCalibrationEngine.calculatePpm(midX, cal)
        assertEquals(110.0, ppmMid, 1.0)
    }

    @Test
    fun testCarbonTypeAndDeptClassification() {
        // Clear existing and add a new carbonyl peak at ~172.5 ppm
        viewModel.clearAllPeaks()
        val cal = viewModel.calibration.value
        val normX = CarbonNmrCalibrationEngine.calculateNormalizedX(172.5, cal)
        viewModel.addPeak(normX, CarbonType.CARBONYL)

        val state = viewModel.digitizerState.value
        assertEquals(1, state.peaks.size)
        val peak = state.peaks.first()
        assertEquals(172.5, peak.ppm, 0.2)
        assertEquals(CarbonType.CARBONYL, peak.carbonType)
        assertEquals("C=O", peak.carbonType.code)

        // Switch to Methylene CH2 (DEPT-135 negative)
        viewModel.setPeakCarbonType(peak.id, CarbonType.METHYLENE)
        val updatedPeak = viewModel.digitizerState.value.peaks.first()
        assertEquals(CarbonType.METHYLENE, updatedPeak.carbonType)
        assertEquals("CH₂", updatedPeak.carbonType.code)
        assertTrue(updatedPeak.carbonType.deptHint.contains("DEPT-135 (-)"))

        // Switch to Quaternary (No DEPT)
        viewModel.setPeakCarbonType(peak.id, CarbonType.QUATERNARY)
        val quatPeak = viewModel.digitizerState.value.peaks.first()
        assertEquals(CarbonType.QUATERNARY, quatPeak.carbonType)
        assertEquals("C (Quat)", quatPeak.carbonType.code)
    }

    @Test
    fun testTailored13CNudgeStepButtons() {
        viewModel.clearAllPeaks()
        val cal = viewModel.calibration.value
        val normX = CarbonNmrCalibrationEngine.calculateNormalizedX(100.0, cal)
        viewModel.addPeak(normX, CarbonType.AROMATIC_OLEFINIC)

        val initialPpm = viewModel.digitizerState.value.peaks.first().ppm

        // Nudge +10.0 ppm
        viewModel.nudgePeakPpm(+10.0)
        var currentPpm = viewModel.digitizerState.value.peaks.first().ppm
        assertEquals(initialPpm + 10.0, currentPpm, 0.2)

        // Nudge -1.0 ppm
        viewModel.nudgePeakPpm(-1.0)
        currentPpm = viewModel.digitizerState.value.peaks.first().ppm
        assertEquals(initialPpm + 9.0, currentPpm, 0.2)

        // Nudge +0.1 ppm
        viewModel.nudgePeakPpm(+0.1)
        currentPpm = viewModel.digitizerState.value.peaks.first().ppm
        assertEquals(initialPpm + 9.1, currentPpm, 0.2)
    }

    @Test
    fun testLookupInLibraryCrossReference() {
        viewModel.clearAllPeaks()
        val cal = viewModel.calibration.value
        val normX = CarbonNmrCalibrationEngine.calculateNormalizedX(171.2, cal)
        viewModel.addPeak(normX, CarbonType.CARBONYL)

        val peak = viewModel.digitizerState.value.peaks.first()
        // Trigger lookup in library
        viewModel.searchInLibraryForPeak(peak.ppm)

        // Should switch to tab 1 (Chemical Shift Library)
        assertEquals(1, viewModel.selectedTab.value)
        assertEquals("171.2", viewModel.inputShift.value)

        // Search results should contain carbonyl entries (Ester, Carboxylic Acid, etc.)
        val results = viewModel.searchResults.value
        assertTrue("Expected matching results around 171.2 ppm", results.isNotEmpty())
        assertTrue(results.any { it.category == "Carbonyl (C=O)" })
    }

    @Test
    fun testPinToDigitizerFromLibrary() {
        // Select Library tab
        viewModel.setSelectedTab(1)
        assertEquals(1, viewModel.selectedTab.value)

        // Pin an aromatic entry at 128.4 ppm
        viewModel.pinToDigitizer(128.4, CarbonType.AROMATIC_OLEFINIC)

        // Should switch to Digitizer tab (tab 0)
        assertEquals(0, viewModel.selectedTab.value)

        val peaks = viewModel.digitizerState.value.peaks
        assertTrue(peaks.any { it.ppm == 128.4 && it.carbonType == CarbonType.AROMATIC_OLEFINIC })
    }

    @Test
    fun testSpectralAnalysisAndReportGeneration() {
        viewModel.loadSampleSpectrum()
        val state = viewModel.digitizerState.value
        assertTrue("Expected sample peaks to be loaded", state.peaks.isNotEmpty())

        viewModel.analyzeSpectrum()
        val analyzedMatches = viewModel.digitizerState.value.peakMatches
        assertTrue(analyzedMatches.isNotEmpty())

        val report = viewModel.generateReport()
        assertNotNull(report)
        assertTrue(report.contains("13C-NMR SPECTRAL DIGITIZER REPORT"))
        assertTrue(report.contains("Calibration Range"))
    }
}
