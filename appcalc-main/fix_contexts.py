import sys

def fix_file(filename, replacement_height):
    with open(filename, "r") as f:
        content = f.read()

    # ensure context is declared inside the composable, before the onClick
    if "val context = LocalContext.current" not in content:
        content = content.replace("fun PhStripScreen(", "fun PhStripScreen(\n    val context = LocalContext.current\n") # not robust

    content = content.replace(
        "val screenWidth = LocalContext.current.resources.displayMetrics.widthPixels - (32 * LocalContext.current.resources.displayMetrics.density)",
        "val screenWidth = context.resources.displayMetrics.widthPixels - (32 * context.resources.displayMetrics.density)"
    )
    content = content.replace(
        "val screenHeight = " + str(replacement_height) + " * LocalContext.current.resources.displayMetrics.density",
        "val screenHeight = " + str(replacement_height) + " * context.resources.displayMetrics.density"
    )

    with open(filename, "w") as f:
        f.write(content)

fix_file("app/src/main/java/com/example/ui/calculators/phstrip/PhStripScreen.kt", 340)
fix_file("app/src/main/java/com/example/ui/calculators/phstrip/InteractiveCalibrationScreen.kt", 390)

print("Fixed contexts!")
