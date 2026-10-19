import sys

with open("app/src/main/java/com/example/ui/calculators/calibration/CalibrationScreen.kt", "r") as f:
    content = f.read()

target = """                    Text(
                        text = "Linear Regression (Method of Least Squares):" +
                                "y = mx + b" +
                                "Where:" +
                                "• y = Instrument response (e.g., Absorbance)" +
                                "• x = Concentration of the analyte" +
                                "• m = Slope (Sensitivity)" +
                                "• b = y-intercept (Blank response)" +
                                "Beer-Lambert Law:" +
                                "A = εbc" +
                                "Where A is absorbance, ε is molar absorptivity, b is path length, and c is concentration.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,"""

replacement = '                    Text(\n                        text = """Linear Regression (Method of Least Squares):\ny = mx + b\n\nWhere:\n• y = Instrument response (e.g., Absorbance)\n• x = Concentration of the analyte\n• m = Slope (Sensitivity)\n• b = y-intercept (Blank response)\n\nBeer-Lambert Law:\nA = εbc\n\nWhere A is absorbance, ε is molar absorptivity, b is path length, and c is concentration.""",\n                        style = MaterialTheme.typography.bodyMedium,\n                        fontFamily = FontFamily.Monospace,'

if target in content:
    content = content.replace(target, replacement)
    with open("app/src/main/java/com/example/ui/calculators/calibration/CalibrationScreen.kt", "w") as f:
        f.write(content)
    print("SUCCESS")
else:
    print("TARGET NOT FOUND")

