import sys

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "r") as f:
    content = f.read()

content = content.replace("viewModel(factory = PhAnalyzerViewModelFactory", "viewModel(factory = com.example.ui.calculators.phstrip.PhAnalyzerViewModelFactory")

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "w") as f:
    f.write(content)
