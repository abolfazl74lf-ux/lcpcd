import sys
import re

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerViewModel.kt", "r") as f:
    content = f.read()

# Add Dispatchers import if not there
if "import kotlinx.coroutines.Dispatchers" not in content:
    content = content.replace("import kotlinx.coroutines.launch", "import kotlinx.coroutines.launch\nimport kotlinx.coroutines.Dispatchers")
    content = content.replace("import kotlinx.coroutines.withContext", "import kotlinx.coroutines.withContext") # just in case

# Replace database calls
content = content.replace("PhCalibrationDatabase.getDatabase(application)", "com.example.data.db.DatabaseProvider.getDatabase(application)")
content = content.replace("PhCalibrationDatabase.getDatabase(getApplication())", "com.example.data.db.DatabaseProvider.getDatabase(getApplication())")

# Ensure Dispatchers.IO is used
content = content.replace("viewModelScope.launch {", "viewModelScope.launch(Dispatchers.IO) {")

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerViewModel.kt", "w") as f:
    f.write(content)
