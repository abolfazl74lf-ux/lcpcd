with open('app/src/main/java/com/example/ui/LabCalculatorApp.kt', 'r') as f:
    content = f.read()

content = content.replace('import com.example.ui.audiologger.VoiceDataLoggerScreen', 'import com.example.ui.audiologger.DualVoiceLoggerScreen')
content = content.replace('VoiceDataLoggerScreen(onBack = { navController.navigateUp() })', 'DualVoiceLoggerScreen(onBack = { navController.navigateUp() })')

with open('app/src/main/java/com/example/ui/LabCalculatorApp.kt', 'w') as f:
    f.write(content)
