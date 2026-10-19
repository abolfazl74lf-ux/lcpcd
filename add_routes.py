import sys

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "r") as f:
    text = f.read()

imports = """import com.example.ui.calculators.multitimer.LabTimerScreen
import com.example.ui.calculators.multitimer.LabTimerViewModel
import com.example.ui.safety.Nfpa704Screen
import com.example.ui.safety.ChemicalIncompatibilityScreen
import com.example.ui.safety.EmergencyFirstAidScreen
import com.example.ui.safety.GhsHazardSymbolsScreen"""

text = text.replace('import com.example.ui.calculators.multitimer.LabTimerScreen\nimport com.example.ui.calculators.multitimer.LabTimerViewModel', imports)

routes = """        composable("multitimer") {
            val viewModel: LabTimerViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
            LabTimerScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() }
            )
        }
        
        composable("nfpa_704") {
            Nfpa704Screen(onBack = { navController.navigateUp() })
        }
        
        composable("chemical_incompatibility") {
            ChemicalIncompatibilityScreen(onBack = { navController.navigateUp() })
        }
        
        composable("emergency_first_aid") {
            EmergencyFirstAidScreen(onBack = { navController.navigateUp() })
        }
        
        composable("ghs_symbols") {
            GhsHazardSymbolsScreen(onBack = { navController.navigateUp() })
        }"""

text = text.replace('        composable("multitimer") {\n            val viewModel: LabTimerViewModel = androidx.lifecycle.viewmodel.compose.viewModel()\n            LabTimerScreen(\n                viewModel = viewModel,\n                onBack = { navController.navigateUp() }\n            )\n        }', routes)

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "w") as f:
    f.write(text)

