package com.example.ui.calculators.calibration

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CalibrationNavigationFlowTest {

    @Test
    fun testInitWithNewSessionId_startsEmpty() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val handle = SavedStateHandle(mapOf("sessionId" to "new"))

        val viewModel = CalibrationViewModel(app, handle)

        assertTrue(viewModel.standardPoints.value.isEmpty())
        assertTrue(viewModel.unknownSamples.value.isEmpty())
        assertEquals(FitType.LINEAR, viewModel.fitType.value)
    }

    @Test
    fun testInitWithNullSessionId_startsEmpty() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val handle = SavedStateHandle()

        val viewModel = CalibrationViewModel(app, handle)

        assertTrue(viewModel.standardPoints.value.isEmpty())
    }

    @Test
    fun testInitWithValidSessionId_loadsSessionInstantly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        // 1. Create a VM to save a session
        val setupVm = CalibrationViewModel(app, SavedStateHandle(mapOf("sessionId" to "new")))
        setupVm.addStandardPoint(5.0, 0.10)
        setupVm.addStandardPoint(10.0, 0.22)
        setupVm.addStandardPoint(20.0, 0.45)
        setupVm.setFitType(FitType.LINEAR)
        setupVm.saveCurrentSession("Enzyme Assay Standard")

        val savedList = setupVm.savedSessions.value
        val savedSession = savedList.firstOrNull { it.name == "Enzyme Assay Standard" }
        assertNotNull(savedSession)
        val targetSessionId = savedSession!!.id

        // 2. Instantiate a new ViewModel as would happen when navigating to calibration_detail/{sessionId}
        val detailHandle = SavedStateHandle(mapOf("sessionId" to targetSessionId))
        val detailVm = CalibrationViewModel(app, detailHandle)

        // 3. Verify that standard points and fit settings were populated on init
        assertEquals(3, detailVm.standardPoints.value.size)
        assertEquals(5.0, detailVm.standardPoints.value[0].x, 0.001)
        assertEquals(10.0, detailVm.standardPoints.value[1].x, 0.001)
        assertEquals(20.0, detailVm.standardPoints.value[2].x, 0.001)
        assertEquals(FitType.LINEAR, detailVm.fitType.value)
        assertNotNull(detailVm.regressionResult.value)
    }

    @Test
    fun testClearAll_resetsEverything() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = CalibrationViewModel(app, SavedStateHandle())

        viewModel.addStandardPoint(1.0, 2.0)
        viewModel.addStandardPoint(3.0, 4.0)
        viewModel.setInputPointX("5.0")
        viewModel.setInputPointY("6.0")
        viewModel.setInputUnknownY("2.5")

        viewModel.clearAll()

        assertTrue(viewModel.standardPoints.value.isEmpty())
        assertTrue(viewModel.unknownSamples.value.isEmpty())
        assertEquals("", viewModel.inputPointX.value)
        assertEquals("", viewModel.inputPointY.value)
        assertEquals("", viewModel.inputUnknownY.value)
    }
}
