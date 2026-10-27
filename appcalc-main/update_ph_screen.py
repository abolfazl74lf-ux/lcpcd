import sys
import re

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhStripScreen.kt", "r") as f:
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
    "                                // Interactive ROI Canvas",
    ui_component + "\n                                // Interactive ROI Canvas"
)

# Pass selectedRoiSize to Overlay
content = content.replace(
    "roiCenters = roiCenters,",
    "roiCenters = roiCenters,\n                                    selectedRoiSize = selectedRoiSize,"
)

# Update Pixel Extraction
content = content.replace(
    "val roiHalf = (minOf(bmp.width, bmp.height) / 14).coerceAtLeast(16)",
    "// We must scale the UI selectedRoiSize into Bitmap coordinates based on how it's rendered.\n                                        // The overlay uses modifier.fillMaxWidth().height(340.dp) to draw the bitmap with ContentScale.Fit.\n                                        // Wait, the easiest way to scale is to calculate the scale factor:\n                                        // But actually, we don't have the scale factor here. \n                                        // Let's pass the scale factor out? Or just calculate it locally based on standard sizes.\n                                        // Wait, `PhStripRoiOverlay` knows the scale. Since we don't have the screen width here easily, we can use the same logic:\n                                        val screenWidth = LocalContext.current.resources.displayMetrics.widthPixels - (32 * LocalContext.current.resources.displayMetrics.density)\n                                        val screenHeight = 340 * LocalContext.current.resources.displayMetrics.density\n                                        val scale = minOf(screenWidth / bmp.width.toFloat(), screenHeight / bmp.height.toFloat())\n                                        val roiHalf = (selectedRoiSize / 2f / scale)\n"
)
content = content.replace(
    "val left = (center.x - roiHalf).roundToInt().coerceIn(0, bmp.width - 1)",
    "val left = (center.x - roiHalf).roundToInt().coerceIn(0, bmp.width - 1)"
)

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhStripScreen.kt", "w") as f:
    f.write(content)
