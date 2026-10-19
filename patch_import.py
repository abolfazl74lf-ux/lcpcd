import re

with open('app/src/main/java/com/example/ui/LabCalculatorApp.kt', 'r') as f:
    content = f.read()

content = content.replace('import com.example.ui.dashboard.LocalDashboardViewModel', 'import com.example.ui.dashboard.LocalDashboardViewModel\nimport com.example.ui.audiologger.AudioLoggerScreen')

with open('app/src/main/java/com/example/ui/LabCalculatorApp.kt', 'w') as f:
    f.write(content)
