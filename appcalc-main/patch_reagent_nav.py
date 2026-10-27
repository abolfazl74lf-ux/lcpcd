import re

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "r") as f:
    content = f.read()

# Add imports
imports = """import com.example.ui.calculators.reagentselector.ReagentSelectorScreen
import com.example.ui.calculators.reagentselector.ReagentSelectorViewModel
"""
content = content.replace("import com.example.ui.dashboard.DashboardScreen", imports + "import com.example.ui.dashboard.DashboardScreen")

# Add the composable
route = """
        composable("reagent_selector_screen") {
            val viewModel: ReagentSelectorViewModel = viewModel()
            ReagentSelectorScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() }
            )
        }
"""
content = content.replace('composable("project_workflow") {', route + '\n        composable("project_workflow") {')

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "w") as f:
    f.write(content)
