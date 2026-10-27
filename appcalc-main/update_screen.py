import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    content = f.read()

# Update TopAppBar title
old_title_code = """val nodes by viewModel.nodes.collectAsState()"""
new_title_code = """val title by viewModel.currentWorkflowTitle.collectAsState()
    val nodes by viewModel.nodes.collectAsState()"""
content = content.replace(old_title_code, new_title_code)

old_top_bar_title = """title = { Text("Workflow Mind Map") }"""
new_top_bar_title = """title = { Text(title) }"""
content = content.replace(old_top_bar_title, new_top_bar_title)

# Update preset icon click
old_preset = """val presetJson = \"\"\"
                        {
                          "root_node_id": "root-1",
                          "nodes": {
                            "root-1": { "id": "root-1", "title": "Base Synthesis", "description": "Mix primary reagents.", "status": "COMPLETED", "child_ids": ["child-1", "child-2"], "depth_level": 0 },
                            "child-1": { "id": "child-1", "parent_id": "root-1", "title": "Heat Treatment", "branch_condition": "pH < 7", "status": "IN_PROGRESS", "child_ids": ["child-3"], "depth_level": 1 },
                            "child-2": { "id": "child-2", "parent_id": "root-1", "title": "Cooling Phase", "branch_condition": "pH >= 7", "status": "PENDING", "child_ids": [], "depth_level": 1 },
                            "child-3": { "id": "child-3", "parent_id": "child-1", "title": "Viscosity Test", "branch_condition": "Temp > 50°C", "status": "PENDING", "child_ids": [], "depth_level": 2 }
                          }
                        }
                        \"\"\".trimIndent()
                        viewModel.importTreeFromJson(presetJson)
                        collapsedNodeIds = emptySet()"""
                        
new_preset = """viewModel.loadHydrogelTemplate()
                        collapsedNodeIds = emptySet()"""

content = content.replace(old_preset, new_preset)

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "w") as f:
    f.write(content)
