package com.example

import com.example.ui.dashboard.ToolSearchCatalog
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardActionsTest {

    @Test
    fun testQuickAccessDestinationsInCatalog() {
        val tools = ToolSearchCatalog.getAllSearchableTools()

        // 1. Project Workflow Mind Map
        val workflowTool = tools.find { it.route == "project_workflow" }
        assertNotNull("Project Workflow Mind Map should exist in catalog", workflowTool)

        // 2. Lab Notebook
        val notebookTool = tools.find { it.route == "notebook" }
        assertNotNull("Lab Notebook should exist in catalog", notebookTool)

        // 3. Search tools catalog
        assertTrue("Catalog should contain searchable tools", tools.isNotEmpty())
    }
}
