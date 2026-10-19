import sys

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerViewModel.kt", "r") as f:
    content = f.read()

content = content.replace(
    "class PhAnalyzerViewModel(\n    val numRows: Int = 4\n) : androidx.lifecycle.AndroidViewModel(application) {",
    "class PhAnalyzerViewModel(\n    application: android.app.Application,\n    val numRows: Int = 4\n) : androidx.lifecycle.AndroidViewModel(application) {"
)

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerViewModel.kt", "w") as f:
    f.write(content)
