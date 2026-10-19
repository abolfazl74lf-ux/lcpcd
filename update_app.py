import sys
import re

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "r") as f:
    content = f.read()

content = content.replace(
    "val viewModel: PhAnalyzerViewModel = viewModel()",
    "val context = androidx.compose.ui.platform.LocalContext.current\n            val viewModel: PhAnalyzerViewModel = viewModel(factory = PhAnalyzerViewModelFactory(context.applicationContext as android.app.Application))"
)

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "w") as f:
    f.write(content)
