package com.example

import android.app.Application
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.example.ui.ai.spectra.SpectraVisionState
import com.example.ui.ai.spectra.SpectraVisionViewModel
import com.example.ui.ai.spectra.SpectrumTechnique
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SpectraVisionViewModelTest {

    private lateinit var app: Application
    private lateinit var viewModel: SpectraVisionViewModel

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        viewModel = SpectraVisionViewModel(app)
    }

    @Test
    fun testInitialStateIsIdle() {
        assertTrue(viewModel.uiState.value is SpectraVisionState.Idle)
        assertEquals(SpectrumTechnique.AUTO_DETECT, viewModel.selectedTechnique.value)
    }

    @Test
    fun testResizeAndEncodeBitmap() {
        val largeBitmap = Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888)
        val (resized, base64) = viewModel.resizeAndEncodeBitmap(largeBitmap, maxDimension = 1024)

        assertNotNull(resized)
        assertTrue(resized.width <= 1024)
        assertTrue(resized.height <= 1024)
        assertTrue("Base64 string must not be empty", base64.isNotBlank())
    }

    @Test
    fun testCameraCaptureUpdatesStateToImageSelected() = runTest {
        val testBitmap = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        viewModel.onImageCapturedFromCamera(testBitmap)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("State should be ImageSelected", state is SpectraVisionState.ImageSelected)
        val selectedState = state as SpectraVisionState.ImageSelected
        assertNotNull(selectedState.imageBitmap)
        assertTrue(selectedState.base64Data.isNotBlank())
    }

    @Test
    fun testLoadSampleSpectrum() = runTest {
        viewModel.loadSampleSpectrum(SpectrumTechnique.FT_IR)
        advanceUntilIdle()

        assertEquals(SpectrumTechnique.FT_IR, viewModel.selectedTechnique.value)
        val state = viewModel.uiState.value
        assertTrue("State should be ImageSelected after loading sample", state is SpectraVisionState.ImageSelected)
        val selectedState = state as SpectraVisionState.ImageSelected
        assertNotNull(selectedState.imageBitmap)
        assertTrue(selectedState.base64Data.isNotBlank())
    }

    @Test
    fun testResetToIdle() = runTest {
        val testBitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        viewModel.onImageCapturedFromCamera(testBitmap)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is SpectraVisionState.ImageSelected)

        viewModel.resetToIdle()
        assertTrue(viewModel.uiState.value is SpectraVisionState.Idle)
    }
}
