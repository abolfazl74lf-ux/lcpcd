import re

with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'r') as f:
    content = f.read()

# Add new states and imports
state_imports = """    var isAxisLocked by remember { mutableStateOf(false) }
    var imageRotation by remember { mutableFloatStateOf(0f) }
    var selectedUnit by remember { mutableStateOf("mm") }"""
content = content.replace("    var isAxisLocked by remember { mutableStateOf(false) }", state_imports)

content = content.replace("import androidx.compose.foundation.text.KeyboardOptions", 
"""import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll""")

# Fix the layout for scrollable buttons and instructions
layout_old = """            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (selectedMode) {
                        MeasurementMode.LINE -> "Drag to measure length."
                        MeasurementMode.CIRCLE -> "Drag from center to measure radius/area."
                        MeasurementMode.MASK_ERASER -> "Erase the mask around the object."
                        MeasurementMode.CALIBRATE -> "Draw or adjust the calibration line over a known reference (e.g., a real ruler in photo)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                
                Row {"""

layout_new = """            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, top = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {"""
content = content.replace(layout_old, layout_new)

# Insert the text after the Row
text_old = """                    FilterChip(
                        selected = selectedMode == MeasurementMode.MASK_ERASER,
                        onClick = { selectedMode = MeasurementMode.MASK_ERASER },
                        label = { Text("Eraser") }
                    )
                }
            }
            
            Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp, vertical = 8.dp)) {"""

text_new = """                    FilterChip(
                        selected = selectedMode == MeasurementMode.MASK_ERASER,
                        onClick = { selectedMode = MeasurementMode.MASK_ERASER },
                        label = { Text("Eraser") }
                    )
                }

            Text(
                text = when (selectedMode) {
                    MeasurementMode.LINE -> "Drag to measure length."
                    MeasurementMode.CIRCLE -> "Drag from center to measure radius/area."
                    MeasurementMode.MASK_ERASER -> "Erase the mask around the object."
                    MeasurementMode.CALIBRATE -> "Draw or adjust the calibration line over a known reference (e.g., a real ruler in photo)."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            
            Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp, vertical = 8.dp)) {"""
content = content.replace(text_old, text_new)

# Remove the inner spacers now that we have spacedBy
content = content.replace("                        Spacer(modifier = Modifier.width(4.dp))\n", "")

# Add Rotate Chip
rotate_chip = """                    if (backgroundImageBitmap != null) {
                        FilterChip(
                            selected = false,
                            onClick = { imageRotation = (imageRotation + 90f) % 360f },
                            label = { Text("Rotate") },
                            leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = "Rotate", modifier = Modifier.size(18.dp)) }
                        )
                        FilterChip("""
content = content.replace("""                    if (backgroundImageBitmap != null) {
                        FilterChip(""", rotate_chip)

# Update AndroidView properties
update_old = """                        view.currentMode = selectedMode
                        view.backgroundImage = backgroundImageBitmap
                        view.customPixelsPerMm = customPixelsPerMm
                        view.isAxisLocked = isAxisLocked
                        view.onMeasurementUpdated = { length, area ->"""
update_new = """                        view.currentMode = selectedMode
                        view.backgroundImage = backgroundImageBitmap
                        view.customPixelsPerUnit = customPixelsPerMm
                        view.measurementUnit = selectedUnit
                        view.imageRotation = imageRotation
                        view.isAxisLocked = isAxisLocked
                        view.onMeasurementUpdated = { length, area ->"""
content = content.replace(update_old, update_new)

# Update AndroidView init
init_old = """                        MeasurementCanvasView(context).apply {
                            currentMode = selectedMode
                            onMeasurementUpdated = { length, area ->
                                currentLengthMm = length
                                currentAreaMm2 = area
                            }
                            onCalibrationLineDrawn = { pixelDistance ->"""
init_new = """                        MeasurementCanvasView(context).apply {
                            currentMode = selectedMode
                            measurementUnit = selectedUnit
                            onMeasurementUpdated = { length, area ->
                                currentLengthMm = length
                                currentAreaMm2 = area
                            }
                            onCalibrationLineDrawn = { pixelDistance ->"""
content = content.replace(init_old, init_new)

# Update Calibration Dialog
dialog_old = """                    Text("Enter the real-world length of the line you just drew:")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = calibrationInputValue,
                        onValueChange = { calibrationInputValue = it },
                        label = { Text("Length (mm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )"""

dialog_new = """                    Text("Enter the real-world length of the line you just drew:")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = calibrationInputValue,
                        onValueChange = { calibrationInputValue = it },
                        label = { Text("Length") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("Select Unit:")
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("nm", "μm", "mm", "cm").forEach { unit ->
                            FilterChip(
                                selected = selectedUnit == unit,
                                onClick = { selectedUnit = unit },
                                label = { Text(unit) }
                            )
                        }
                    }"""
content = content.replace(dialog_old, dialog_new)

with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'w') as f:
    f.write(content)
