import re

with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'r') as f:
    content = f.read()

# Add isAxisLocked
new_vars = """    var showCalibrationDialog by remember { mutableStateOf(false) }
    var pendingCalibrationPixelDistance by remember { mutableStateOf(0f) }
    var calibrationInputValue by remember { mutableStateOf("") }
    
    var isAxisLocked by remember { mutableStateOf(false) }"""
content = re.sub(r'    var showCalibrationDialog.*?\n    var pendingCalibrationPixelDistance.*?\n    var calibrationInputValue.*?\n', new_vars + '\n', content, count=1, flags=re.DOTALL)

# Fix icon
content = content.replace('Icons.Default.BuildOpen', 'Icons.Default.Clear')

with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'w') as f:
    f.write(content)
