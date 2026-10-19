import sys

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "r") as f:
    text = f.read()

imports = """import com.example.ui.safety.sds.OfflineSdsScreen
import com.example.ui.safety.sds.OfflineSdsViewModel
import com.example.ui.safety.GhsHazardSymbolsScreen"""

text = text.replace('import com.example.ui.safety.GhsHazardSymbolsScreen', imports)

routes = """        composable("ghs_symbols") {
            GhsHazardSymbolsScreen(onBack = { navController.navigateUp() })
        }
        
        composable("offline_sds") {
            val viewModel: OfflineSdsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
            OfflineSdsScreen(
                viewModel = viewModel,
                onBack = { navController.navigateUp() }
            )
        }"""

text = text.replace('        composable("ghs_symbols") {\n            GhsHazardSymbolsScreen(onBack = { navController.navigateUp() })\n        }', routes)

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "w") as f:
    f.write(text)

