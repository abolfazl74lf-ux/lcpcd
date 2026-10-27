import sys
import re

with open("app/src/main/java/com/example/ui/calculators/phstrip/InteractiveCalibrationScreen.kt", "r") as f:
    content = f.read()

# Add state
if "var selectedRoiSize by remember" not in content:
    content = content.replace(
        "val roiCenters = remember { mutableStateListOf<Offset>() }",
        "val roiCenters = remember { mutableStateListOf<Offset>() }\n    var selectedRoiSize by remember { mutableIntStateOf(100) }"
    )
    content = content.replace("import androidx.compose.runtime.remember", "import androidx.compose.runtime.remember\nimport androidx.compose.runtime.mutableIntStateOf")
    content = content.replace("import androidx.compose.material3.Text", "import androidx.compose.material3.Text\nimport androidx.compose.material3.FilterChip")

# Add UI component
ui_component = """
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ROI Size: ", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(8.dp))
                listOf(60, 100, 150).forEach { size ->
                    FilterChip(
                        selected = selectedRoiSize == size,
                        onClick = { selectedRoiSize = size },
                        label = { Text(when(size) {
                            60 -> "Small (60px)"
                            150 -> "Large (150px)"
                            else -> "Medium (100px)"
                        }) },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
"""

content = content.replace(
    "            // =================================================================",
    ui_component + "\n            // ================================================================="
)

# Pass selectedRoiSize to Overlay
content = content.replace(
    "roiCenters = roiCenters,",
    "roiCenters = roiCenters,\n                selectedRoiSize = selectedRoiSize,"
)

# Update Pixel Extraction
content = content.replace(
    "val roiHalf = (minOf(bmp.width, bmp.height) / 14f).coerceAtLeast(16f)",
    """val screenWidth = LocalContext.current.resources.displayMetrics.widthPixels - (32 * LocalContext.current.resources.displayMetrics.density)
                    val screenHeight = 390 * LocalContext.current.resources.displayMetrics.density
                    val scale = minOf(screenWidth / bmp.width.toFloat(), screenHeight / bmp.height.toFloat())
                    val roiHalf = (selectedRoiSize / 2f / scale)"""
)

with open("app/src/main/java/com/example/ui/calculators/phstrip/InteractiveCalibrationScreen.kt", "w") as f:
    f.write(content)
