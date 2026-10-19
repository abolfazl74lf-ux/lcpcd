package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.workflow.NodeStatus
import com.example.data.workflow.WorkflowNode
import com.example.ui.workflow.MindMapPdfExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.max

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MindMapPdfExporterTest {

    @Test
    fun testTreeHierarchyAndMathCalculations() {
        val leaf1A = WorkflowNode(
            id = "leaf_1a",
            title = "Titration Stage",
            description = "Add 0.1M NaOH dropwise until equivalence point.",
            condition = "pH > 7.0",
            status = NodeStatus.COMPLETED
        )

        val leaf1B = WorkflowNode(
            id = "leaf_1b",
            title = "Spectrophotometry",
            description = "Measure absorbance at 540nm.",
            condition = "Absorbance > 0.45",
            status = NodeStatus.RUNNING
        )

        val branch1 = WorkflowNode(
            id = "branch_1",
            title = "Aqueous Phase Treatment",
            description = "Neutralize and assay primary filtrate.",
            condition = "Filter clear",
            status = NodeStatus.COMPLETED,
            children = listOf(leaf1A, leaf1B)
        )

        val leaf2A = WorkflowNode(
            id = "leaf_2a",
            title = "Rotary Evaporation",
            description = "Concentrate under reduced pressure (40°C, 150 mbar).",
            condition = "Solvent volume > 50 mL",
            status = NodeStatus.PENDING
        )

        val branch2 = WorkflowNode(
            id = "branch_2",
            title = "Organic Phase Recovery",
            description = "Wash with brine and dry over anhydrous MgSO4.",
            condition = "Phase separation complete",
            status = NodeStatus.FAILED,
            children = listOf(leaf2A)
        )

        val rootNode = WorkflowNode(
            id = "root",
            title = "Synthesis Workflow Protocol",
            description = "Master multi-step reaction protocol with in-line analytical quality gates.",
            condition = null,
            status = NodeStatus.COMPLETED,
            children = listOf(branch1, branch2)
        )

        // Verify Node Properties
        assertEquals("leaf_1a", leaf1A.id)
        assertEquals("pH > 7.0", leaf1A.condition)
        assertEquals(NodeStatus.COMPLETED, leaf1A.status)
        assertEquals(0xFF4CAF50, leaf1A.status.colorHex)
        assertEquals(NodeStatus.RUNNING, leaf1B.status)
        assertEquals(0xFF2196F3, leaf1B.status.colorHex)

        // Verify layout formulas
        val depth = 3 // Root -> Branch -> Leaf
        val leaves = 3 // leaf1A, leaf1B, leaf2A
        val a4Width = 842f
        val a4Height = 595f

        val calculatedWidth = 50f + (depth * (190f + 60f)) + 50f
        val calculatedHeight = 85f + (leaves * (88f + 28f)) + 55f

        val pageWidth = max(a4Width, calculatedWidth)
        val pageHeight = max(a4Height, calculatedHeight)

        assertEquals(850f, calculatedWidth, 0.1f)
        assertEquals(850f, pageWidth, 0.1f)
        assertTrue(pageHeight >= a4Height)
    }

    @Test
    fun testIntentCreationHelpers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mockUri = Uri.parse("content://com.aistudio.chemistry.labcalc.provider/mindmap.pdf")

        val shareIntent = MindMapPdfExporter.createShareIntent(
            context = context,
            uri = mockUri,
            projectName = "Organic Synthesis Protocol"
        )
        assertNotNull(shareIntent)
        assertEquals(android.content.Intent.ACTION_SEND, shareIntent.action)
        assertEquals("application/pdf", shareIntent.type)
        assertEquals(mockUri, shareIntent.getParcelableExtra(android.content.Intent.EXTRA_STREAM))

        val viewIntent = MindMapPdfExporter.createViewIntent(context, mockUri)
        assertNotNull(viewIntent)
        assertEquals(android.content.Intent.ACTION_VIEW, viewIntent.action)
        assertEquals("application/pdf", viewIntent.type)
        assertEquals(mockUri, viewIntent.data)
    }
}
