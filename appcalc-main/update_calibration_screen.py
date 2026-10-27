import sys

with open("app/src/main/java/com/example/ui/calculators/calibration/CalibrationScreen.kt", "r") as f:
    content = f.read()

# Add import
if "import androidx.compose.material.icons.outlined.Info" not in content:
    content = content.replace("import androidx.compose.material.icons.outlined.StarOutline", "import androidx.compose.material.icons.outlined.StarOutline\nimport androidx.compose.material.icons.outlined.Info")

# Add state variable
target_state = "val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()"
replacement_state = """var showTheorySheet by remember { mutableStateOf(false) }
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()"""

content = content.replace(target_state, replacement_state)

# Add icon to top bar
target_actions = """                actions = {
                    IconButton("""
replacement_actions = """                actions = {
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "Theory")
                    }
                    IconButton("""

content = content.replace(target_actions, replacement_actions)

# Add bottom sheet at the end
# The end of the file looks like:
#                 }
#             }
#         }
#     }
# }

bottom_sheet_code = """
    if (showTheorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showTheorySheet = false }
        ) {
            LazyColumn(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(
                        text = "The Science Behind It",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                item {
                    Text(
                        text = "Principle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "A calibration curve (or standard curve) is a method used in analytical chemistry to determine the concentration of an unknown sample by comparing it to a set of standard samples of known concentration. It often relies on principles like the Beer-Lambert Law (Absorbance ∝ Concentration), assuming a linear relationship within a specific dynamic range.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                item {
                    Text(
                        text = "Formulas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Linear Regression (Method of Least Squares):\n" +
                                "y = mx + b\n\n" +
                                "Where:\n" +
                                "• y = Instrument response (e.g., Absorbance)\n" +
                                "• x = Concentration of the analyte\n" +
                                "• m = Slope (Sensitivity)\n" +
                                "• b = y-intercept (Blank response)\n\n" +
                                "Beer-Lambert Law:\n" +
                                "A = εbc\n\n" +
                                "Where A is absorbance, ε is molar absorptivity, b is path length, and c is concentration.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    )
                }
                item {
                    Text(
                        text = "Practical Lab Tip",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Always blank your instrument and ensure your unknown samples fall within the linear dynamic range of your standard curve. Extrapolating beyond the highest standard often leads to inaccurate results due to detector saturation or chemical deviations.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                item { Spacer(modifier = Modifier.height(32.dp)) }
            }
        }
    }
}
"""

content = content.replace("    }\n}", "    }\n" + bottom_sheet_code)

with open("app/src/main/java/com/example/ui/calculators/calibration/CalibrationScreen.kt", "w") as f:
    f.write(content)

print("SUCCESS")
