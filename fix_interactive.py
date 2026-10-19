import sys

with open("app/src/main/java/com/example/ui/calculators/phstrip/InteractiveCalibrationScreen.kt", "r") as f:
    content = f.read()

target = """            Row(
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

            // =================================================================
            // UNIFIED CANVAS ROI VIEWPORT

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
            }"""

replacement = """            // =================================================================
            // UNIFIED CANVAS ROI VIEWPORT

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ROI Size: ", style = MaterialTheme.typography.labelMedium)
                listOf(60, 100, 150).forEach { size ->
                    FilterChip(
                        selected = selectedRoiSize == size,
                        onClick = { selectedRoiSize = size },
                        label = { Text(when(size) {
                            60 -> "Small (60px)"
                            150 -> "Large (150px)"
                            else -> "Medium (100px)"
                        }) }
                    )
                }
            }"""

if target in content:
    content = content.replace(target, replacement)
    with open("app/src/main/java/com/example/ui/calculators/phstrip/InteractiveCalibrationScreen.kt", "w") as f:
        f.write(content)
    print("SUCCESS")
else:
    print("TARGET NOT FOUND")

