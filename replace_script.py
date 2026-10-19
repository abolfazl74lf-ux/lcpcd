import sys

with open("app/src/main/java/com/example/ui/calculators/phstrip/InteractiveCalibrationScreen.kt", "r") as f:
    lines = f.readlines()

# find index of "// Step-by-Step Prompt & Row Indicator Cards"
start_idx = -1
for i, line in enumerate(lines):
    if "// Step-by-Step Prompt & Row Indicator Cards" in line:
        start_idx = i
        break

# find index of "            // 5. Pixel Extraction Button:"
end_idx = -1
for i, line in enumerate(lines):
    if "// 5. Pixel Extraction Button:" in line:
        end_idx = i
        break

if start_idx != -1 and end_idx != -1:
    new_content = """            // Step-by-Step Instructions
            val instructionText = when (roiCenters.size) {
                0 -> "👆 Tap Row 0 (Red) on the image"
                1 -> "👆 Tap Row 1 (Green) on the image"
                2 -> "👆 Tap Row 2 (Blue) on the image"
                3 -> "👆 Tap Row 3 (Pink) on the image"
                else -> "✅ All 4 ROIs placed. Ready to Save."
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = instructionText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (roiCenters.size == 4) Color(0xFF2E7D32) else PrimaryPurple
                        )
                        OutlinedButton(
                            onClick = { roiCenters.clear() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("calib_reset_rois_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset ROIs", modifier = Modifier.size(16.dp))
                        }
                    }

                    if (calibrationMessage != null) {
                        Text(
                            text = calibrationMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // =================================================================
            // UNIFIED CANVAS ROI VIEWPORT
            // =================================================================
            PhStripRoiOverlay(
                bitmap = bitmap,
                roiCenters = roiCenters,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(390.dp)
            )

"""
    lines[start_idx:end_idx] = [new_content]
    
    with open("app/src/main/java/com/example/ui/calculators/phstrip/InteractiveCalibrationScreen.kt", "w") as f:
        f.writelines(lines)
    print("Replaced successfully!")
else:
    print("Could not find start/end indices")
