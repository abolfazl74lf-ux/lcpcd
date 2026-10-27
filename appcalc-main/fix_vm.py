import sys

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerViewModel.kt", "r") as f:
    content = f.read()

# Fix init loading
content = content.replace("val labColors = labArrays.map { LabColor(it[0], it[1], it[2]) }", "val labColors = labArrays")
content = content.replace("PhReference(entity.phValue, labColors)", "PhReference(entity.phValue, labColors)")

# Fix addReference saving
content = content.replace("val labArrays = ref.rowColors.map { doubleArrayOf(it.l, it.a, it.b) }", "val labArrays = ref.rowColorsLab")

# Fix deleteReference saving
content = content.replace("val labArrays = ref.rowColors.map { doubleArrayOf(it.l, it.a, it.b) }", "val labArrays = ref.rowColorsLab")

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerViewModel.kt", "w") as f:
    f.write(content)

print("Fixed ViewModel successfully!")
