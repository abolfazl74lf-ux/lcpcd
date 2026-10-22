package com.example

import com.example.ui.dashboard.ToolSearchCatalog
import org.junit.Assert.*
import org.junit.Test

class ToolSearchCatalogTest {

    @Test
    fun testAllSearchableToolsPopulated() {
        val tools = ToolSearchCatalog.getAllSearchableTools()
        assertTrue("Catalog should contain tools", tools.isNotEmpty())
        assertTrue("Catalog should contain at least 40 tools", tools.size >= 40)

        // Verify key tools are present
        val molarityTool = tools.find { it.route == "molarity" }
        assertNotNull("Molarity tool should exist", molarityTool)
        assertEquals("Molarity Calculator", molarityTool?.name)

        val nmrTool = tools.find { it.route == "nmr_analyzer" }
        assertNotNull("NMR tool should exist", nmrTool)

        val bufferTool = tools.find { it.route == "buffer_ph" }
        assertNotNull("Buffer tool should exist", bufferTool)

        val sdsTool = tools.find { it.route == "offline_sds" }
        assertNotNull("SDS tool should exist", sdsTool)
    }

    @Test
    fun testKeywordSearchMatching() {
        val tools = ToolSearchCatalog.getAllSearchableTools()

        // Search "c1v1" -> should find dilution
        val dilutionMatches = tools.filter { tool ->
            tool.keywords.any { it.contains("c1v1", ignoreCase = true) } ||
            tool.name.contains("dilution", ignoreCase = true)
        }
        assertTrue("Searching for c1v1 should match dilution tools", dilutionMatches.isNotEmpty())

        // Search "henderson" -> should match buffer
        val bufferMatches = tools.filter { tool ->
            tool.keywords.any { it.contains("henderson", ignoreCase = true) } ||
            tool.name.contains("henderson", ignoreCase = true)
        }
        assertTrue("Searching for henderson should match buffer", bufferMatches.isNotEmpty())

        // Search "sds" -> should match safety data sheet
        val sdsMatches = tools.filter { tool ->
            tool.keywords.any { it.contains("sds", ignoreCase = true) } ||
            tool.name.contains("sds", ignoreCase = true)
        }
        assertTrue("Searching for sds should match offline SDS", sdsMatches.isNotEmpty())
    }

    @Test
    fun testCoreToolsIncluded() {
        val tools = ToolSearchCatalog.getAllSearchableTools()
        val tapeTool = tools.find { it.id == "smart_tape" }
        assertNotNull("Smart tape tool should be included", tapeTool)

        val workflowTool = tools.find { it.id == "project_workflow" }
        assertNotNull("Workflow tool should be included", workflowTool)

        val notebookTool = tools.find { it.id == "notebook" }
        assertNotNull("Notebook tool should be included", notebookTool)
    }

    @Test
    fun testUniqueToolRoutes() {
        val tools = ToolSearchCatalog.getAllSearchableTools()
        val routes = tools.map { it.route }
        assertEquals("All searchable tools must have unique routes", routes.size, routes.distinct().size)
    }
}
