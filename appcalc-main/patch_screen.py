import re

with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'r') as f:
    content = f.read()

# Add state
state_import = """    var showCalibrationDialog by remember { mutableStateOf(false) }
    var calibrationInputValue by remember { mutableStateOf("") }
    var pendingCalibrationPixelDistance by remember { mutableFloatStateOf(0f) }
    var customPixelsPerMm by remember { mutableStateOf<Float?>(null) }
    
    var isAxisLocked by remember { mutableStateOf(false) }"""
content = re.sub(r'    var showCalibrationDialog.*?customPixelsPerMm by remember.*?\(null\).*?\n', state_import + '\n', content, flags=re.DOTALL)

# Add lock icon to chips row
chips_row = """                    if (backgroundImageBitmap != null) {
                        FilterChip(
                            selected = selectedMode == MeasurementMode.CALIBRATE,
                            onClick = { selectedMode = MeasurementMode.CALIBRATE },
                            label = { Text("Calibrate") }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    if (selectedMode == MeasurementMode.LINE) {
                        FilterChip(
                            selected = isAxisLocked,
                            onClick = { isAxisLocked = !isAxisLocked },
                            label = { Text("Lock Axis") },
                            leadingIcon = { 
                                Icon(
                                    imageVector = if (isAxisLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = "Lock Axis",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    FilterChip("""
content = content.replace("""                    if (backgroundImageBitmap != null) {
                        FilterChip(
                            selected = selectedMode == MeasurementMode.CALIBRATE,
                            onClick = { selectedMode = MeasurementMode.CALIBRATE },
                            label = { Text("Calibrate") }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    FilterChip(""", chips_row)

# Update view in AndroidView update block
update_block = """                    update = { view ->
                        view.currentMode = selectedMode
                        view.backgroundImage = backgroundImageBitmap
                        view.customPixelsPerMm = customPixelsPerMm
                        view.isAxisLocked = isAxisLocked
                        view.onMeasurementUpdated = { length, area ->"""
content = content.replace("""                    update = { view ->
                        view.currentMode = selectedMode
                        view.backgroundImage = backgroundImageBitmap
                        view.customPixelsPerMm = customPixelsPerMm
                        view.onMeasurementUpdated = { length, area ->""", update_block)

with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'w') as f:
    f.write(content)
