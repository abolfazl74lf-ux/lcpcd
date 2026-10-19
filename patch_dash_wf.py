with open('app/src/main/java/com/example/ui/dashboard/DashboardScreen.kt', 'r') as f:
    content = f.read()

content = content.replace('CalculatorItem("Voice Data Logger", "audio_logger"),',
                          'CalculatorItem("Voice Data Logger", "audio_logger"),\n            CalculatorItem("Project Workflow Mind Map", "project_workflow"),')

with open('app/src/main/java/com/example/ui/dashboard/DashboardScreen.kt', 'w') as f:
    f.write(content)
