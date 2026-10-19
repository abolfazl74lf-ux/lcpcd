package com.example.ui.calculators.sheet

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
class LabCalcSheetNavigationTest {

    @Test
    fun testInitWithNewSheetId_startsEmpty() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val handle = SavedStateHandle(mapOf("sheetId" to "new"))

        val viewModel = LabCalcSheetViewModel(app, handle)

        assertTrue("Expected rawCells to be empty for new sheet", viewModel.rawCells.isEmpty())
        assertTrue("Expected selectedCells to be empty", viewModel.selectedCells.value.isEmpty())
    }

    @Test
    fun testInitWithNullSheetId_startsEmpty() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val handle = SavedStateHandle()

        val viewModel = LabCalcSheetViewModel(app, handle)

        assertTrue("Expected rawCells to be empty when no sheetId passed", viewModel.rawCells.isEmpty())
    }

    @Test
    fun testInitWithValidSheetId_loadsSheetDataInstantly() {
        val app = ApplicationProvider.getApplicationContext<Application>()

        // 1. Setup a VM and save a session
        val setupVm = LabCalcSheetViewModel(app, SavedStateHandle(mapOf("sheetId" to "new")))
        setupVm.updateCell("A1", "100")
        setupVm.updateCell("B1", "250")
        setupVm.updateCell("C1", "=SUM(A1:B1)")
        setupVm.saveCurrentSheet("Biochemistry Assay Oct 2026")

        val savedList = setupVm.savedSheets.value
        val savedSession = savedList.firstOrNull { it.name == "Biochemistry Assay Oct 2026" }
        assertNotNull(savedSession)
        val targetSheetId = savedSession!!.id

        // 2. Instantiate new ViewModel with that sheetId in SavedStateHandle
        val detailHandle = SavedStateHandle(mapOf("sheetId" to targetSheetId))
        val detailVm = LabCalcSheetViewModel(app, detailHandle)

        // 3. Verify cellsData is populated instantly
        assertEquals("100", detailVm.getRawValue("A1"))
        assertEquals("250", detailVm.getRawValue("B1"))
        assertEquals("=SUM(A1:B1)", detailVm.getRawValue("C1"))
        assertEquals("Biochemistry Assay Oct 2026", detailVm.currentSheetName.value)
    }

    @Test
    fun testClearAll_clearsGridAndSelection() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = LabCalcSheetViewModel(app, SavedStateHandle())

        viewModel.updateCell("A1", "Test")
        viewModel.updateCell("B2", "123")
        viewModel.clearAll()

        assertTrue(viewModel.rawCells.isEmpty())
        assertTrue(viewModel.selectedCells.value.isEmpty())
    }
}
