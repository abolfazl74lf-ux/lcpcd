with open('app/src/main/java/com/example/ui/LabCalculatorApp.kt', 'r') as f:
    content = f.read()

content = content.replace('import com.example.ui.audiologger.AudioLoggerScreen', 'import com.example.ui.audiologger.VoiceDataLoggerScreen')
content = content.replace('AudioLoggerScreen(onBack = { navController.navigateUp() })', 'VoiceDataLoggerScreen(onBack = { navController.navigateUp() })')

with open('app/src/main/java/com/example/ui/LabCalculatorApp.kt', 'w') as f:
    f.write(content)
