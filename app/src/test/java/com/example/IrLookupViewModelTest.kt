package com.example

import com.example.data.ir.NormalizedPoint
import com.example.ui.calculators.ir.IrLookupViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class IrLookupViewModelTest {

    private lateinit var viewModel: IrLookupViewModel

    @Before
    fun setUp() {
        viewModel = IrLookupViewModel()
    }

    @Test
    fun testTwoStageInteractionDecouplesMarkerDragFromDatabaseSearch() {
        // 1. Initial State: No markers, no matches
        val initialUiState = viewModel.digitizerUiState.value
        assertTrue(initialUiState.markers.isEmpty())
        assertTrue(initialUiState.peakMatches.isEmpty())
        assertFalse(initialUiState.hasUnanalyzedChanges)

        // 2. Add a marker (e.g. at normalized point representing ~1715 cm⁻¹)
        viewModel.addMarker(NormalizedPoint(0.57f, 0.86f))
        val stateAfterAdd = viewModel.digitizerUiState.value
        assertEquals(1, stateAfterAdd.markers.size)
        assertTrue("hasUnanalyzedChanges should be true after adding marker", stateAfterAdd.hasUnanalyzedChanges)
        assertTrue("Matches should remain empty before running analyze", stateAfterAdd.peakMatches.isEmpty())

        // 3. Drag marker (touch interaction at 60/120fps)
        val markerId = stateAfterAdd.markers.first().id
        viewModel.onMarkerDrag(markerId, 0.60f)

        val stateAfterDrag = viewModel.digitizerUiState.value
        assertEquals(1, stateAfterDrag.markers.size)
        assertEquals(0.60f, stateAfterDrag.markers.first().normalizedX, 0.0001f)
        assertTrue("Dragging should flag unanalyzed changes without running search", stateAfterDrag.hasUnanalyzedChanges)
        assertTrue("Database matches should still not be auto-computed on drag", stateAfterDrag.peakMatches.isEmpty())

        // 4. Trigger Analyze Spectrum
        viewModel.analyzeIdentifiedPeaks()
        val stateAfterAnalysis = viewModel.digitizerUiState.value
        assertFalse("hasUnanalyzedChanges should be false after analysis", stateAfterAnalysis.hasUnanalyzedChanges)
        assertEquals(1, stateAfterAnalysis.peakMatches.size)
        assertEquals(markerId, stateAfterAnalysis.peakMatches.first().marker.id)

        // 5. Drag again
        viewModel.onMarkerDrag(markerId, 0.40f)
        val stateAfterSecondDrag = viewModel.digitizerUiState.value
        assertTrue("Dragging after analysis flags unanalyzed changes", stateAfterSecondDrag.hasUnanalyzedChanges)
        // Existing matches remain until re-analyzed
        assertEquals(1, stateAfterSecondDrag.peakMatches.size)
    }

    @Test
    fun testAnalyzeSortsMatchesDescendingByWavenumber() {
        // Add markers at different positions: low wavenumber (~600), high wavenumber (~3000), mid (~1700)
        viewModel.addMarker(NormalizedPoint(0.20f, 0.86f)) // near 3500 cm⁻¹
        viewModel.addMarker(NormalizedPoint(0.55f, 0.86f)) // near 1700 cm⁻¹
        viewModel.addMarker(NormalizedPoint(0.85f, 0.86f)) // near 800 cm⁻¹

        viewModel.analyzeIdentifiedPeaks()
        val matches = viewModel.digitizerUiState.value.peakMatches
        assertEquals(3, matches.size)

        for (i in 0 until matches.size - 1) {
            assertTrue(
                "Peak matches must be sorted descending by wavenumber: ${matches[i].marker.wavenumber} >= ${matches[i + 1].marker.wavenumber}",
                matches[i].marker.wavenumber >= matches[i + 1].marker.wavenumber
            )
        }
    }

    @Test
    fun testPeakModelAndStatePrecisionManipulation() {
        // 1. Add markers and verify peak model properties: id, wavenumber, transmission
        viewModel.addMarker(NormalizedPoint(0.50f, 0.86f))
        val initialUiState = viewModel.digitizerUiState.value
        assertEquals(1, initialUiState.peaks.size)
        val peak = initialUiState.peaks.first()
        assertTrue(peak.id.isNotEmpty())
        assertTrue(peak.wavenumber in 400f..4000f)
        assertEquals(100f, peak.transmission, 0.01f)

        val peakId = peak.id
        assertEquals(peakId, initialUiState.selectedPeakId)

        // 2. Test selectPeak
        viewModel.selectPeak(null)
        org.junit.Assert.assertNull(viewModel.digitizerUiState.value.selectedPeakId)

        viewModel.selectPeak(peakId)
        assertEquals(peakId, viewModel.digitizerUiState.value.selectedPeakId)

        // 3. Test nudgeSelectedPeak: e.g. +10, -1, clamped
        val initialWn = viewModel.digitizerUiState.value.markers.first().wavenumber
        viewModel.nudgeSelectedPeak(10)
        assertEquals(initialWn + 10f, viewModel.digitizerUiState.value.markers.first().wavenumber, 0.01f)

        viewModel.nudgeSelectedPeak(-1)
        assertEquals(initialWn + 9f, viewModel.digitizerUiState.value.markers.first().wavenumber, 0.01f)

        // Test clamping upper bound (4000f)
        viewModel.updatePeakPosition(peakId, 3995f)
        assertEquals(3995f, viewModel.digitizerUiState.value.markers.first().wavenumber, 0.01f)
        viewModel.nudgeSelectedPeak(20)
        assertEquals(4000f, viewModel.digitizerUiState.value.markers.first().wavenumber, 0.01f)

        // Test clamping lower bound (400f)
        viewModel.updatePeakPosition(peakId, 405f)
        viewModel.nudgeSelectedPeak(-15)
        assertEquals(400f, viewModel.digitizerUiState.value.markers.first().wavenumber, 0.01f)

        // 4. Test updatePeakPosition directly
        viewModel.updatePeakPosition(peakId, 1715.45f)
        val updatedWn = viewModel.digitizerUiState.value.markers.first().wavenumber
        assertEquals(1715.45f, updatedWn, 0.01f)

        // 5. Test removeSelectedPeak
        viewModel.removeSelectedPeak()
        assertTrue(viewModel.digitizerUiState.value.markers.isEmpty())
        assertTrue(viewModel.digitizerUiState.value.peaks.isEmpty())
        org.junit.Assert.assertNull(viewModel.digitizerUiState.value.selectedPeakId)
    }
}
