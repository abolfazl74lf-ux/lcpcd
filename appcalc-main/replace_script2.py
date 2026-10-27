import sys

with open("app/src/main/java/com/example/ui/calculators/phstrip/InteractiveCalibrationScreen.kt", "r") as f:
    lines = f.readlines()

start_idx = -1
for i, line in enumerate(lines):
    if "// 5. Pixel Extraction Button:" in line:
        start_idx = i
        break

end_idx = -1
for i, line in enumerate(lines):
    if "// Summary of Calibrated References" in line:
        end_idx = i
        break

if start_idx != -1 and end_idx != -1:
    new_content = """            // 5. Pixel Extraction Button: 100% mathematical precision using Bitmap space Rect
            Button(
                onClick = {
                    val bmp = bitmap ?: return@Button

                    val roiHalf = (minOf(bmp.width, bmp.height) / 14f).coerceAtLeast(16f)

                    try {
                        val extractedColors = roiCenters.take(4).map { center ->
                            val left = (center.x - roiHalf).roundToInt().coerceIn(0, bmp.width - 1)
                            val top = (center.y - roiHalf).roundToInt().coerceIn(0, bmp.height - 1)
                            val right = (center.x + roiHalf).roundToInt().coerceIn(0, bmp.width - 1)
                            val bottom = (center.y + roiHalf).roundToInt().coerceIn(0, bmp.height - 1)
                            val rect = Rect(left, top, right, bottom)
                            PhColorMath.extractAverageRgb(bmp, rect) ?: throw IllegalArgumentException("ROI out of bounds")
                        }

                        viewModel.addReference(targetPh, extractedColors)
                        roiCenters.clear()
                        scope.launch {
                            snackbarHostState.showSnackbar("pH ${String.format(java.util.Locale.US, "%.1f", targetPh)} Calibrated! All 4 rows registered.")
                        }
                    } catch (e: Exception) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Error: ${e.message}")
                        }
                    }
                },
                enabled = bitmap != null && roiCenters.size == 4,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryPurple
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("calib_extract_color_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save Calibration for pH ${String.format(java.util.Locale.US, "%.1f", targetPh)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

"""
    lines[start_idx:end_idx] = [new_content]
    
    with open("app/src/main/java/com/example/ui/calculators/phstrip/InteractiveCalibrationScreen.kt", "w") as f:
        f.writelines(lines)
    print("Replaced successfully!")
else:
    print(f"Could not find start/end indices: {start_idx}, {end_idx}")
