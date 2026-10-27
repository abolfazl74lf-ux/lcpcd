package com.example

import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.BlockType
import com.example.data.references.PaperEntity
import com.example.ui.notebook.LabNotebookViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NoteReferenceCitationTest {

    @Test
    fun testPaperEntityAuthorProperty() {
        val paper = PaperEntity(
            title = "Intelligent Hydrogels in Diagnostics and Therapeutics",
            authors = "Anujit Ghosal",
            uri = ""
        )
        assertEquals("Anujit Ghosal", paper.author)

        val citationText = "[Ref: ${paper.title} - ${paper.author}]"
        assertEquals(
            "[Ref: Intelligent Hydrogels in Diagnostics and Therapeutics - Anujit Ghosal]",
            citationText
        )
    }

    @Test
    fun testInsertCitationIntoEmptyNote() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = LabNotebookViewModel(context)
        viewModel.loadNote(-1)

        val citation = "[Ref: Intelligent Hydrogels in Diagnostics and Therapeutics - Anujit Ghosal]"
        viewModel.insertCitation(citation)

        val blocks = viewModel.blocks.value
        assertEquals(1, blocks.size)
        assertEquals(BlockType.TEXT, blocks[0].type)
        assertEquals(citation, blocks[0].textContent)
        assertTrue(viewModel.isDirty.value)
    }

    @Test
    fun testInsertCitationAppendsToExistingTextBlock() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = LabNotebookViewModel(context)
        viewModel.loadNote(-1)

        val initialBlock = viewModel.blocks.value.first()
        viewModel.updateBlockText(initialBlock.id, "Observation: Gel formed after 10 min incubation.")

        val citation = "[Ref: Hydrogel Mechanics - Smith et al.]"
        viewModel.insertCitation(citation)

        val blocks = viewModel.blocks.value
        assertEquals(1, blocks.size)
        assertEquals(
            "Observation: Gel formed after 10 min incubation.\n[Ref: Hydrogel Mechanics - Smith et al.]",
            blocks[0].textContent
        )
    }

    @Test
    fun testSavedStateHandleNavigationContract() {
        val savedStateHandle = SavedStateHandle()
        val paper = PaperEntity(
            title = "Intelligent Hydrogels in Diagnostics and Therapeutics",
            authors = "Anujit Ghosal",
            uri = ""
        )
        val citationText = "[Ref: ${paper.title} - ${paper.author}]"

        // Simulate Reference Center setting result into savedStateHandle
        savedStateHandle.set("selectedCitation", citationText)

        // Simulate Note Screen reading and inserting into ViewModel
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = LabNotebookViewModel(context)
        viewModel.loadNote(-1)

        val retrievedCitation = savedStateHandle.get<String>("selectedCitation")
        assertEquals(citationText, retrievedCitation)

        retrievedCitation?.let {
            viewModel.insertCitation(it)
            savedStateHandle.remove<String>("selectedCitation")
        }

        assertEquals(citationText, viewModel.blocks.value.first().textContent)
        assertEquals(null, savedStateHandle.get<String>("selectedCitation"))
    }
}
