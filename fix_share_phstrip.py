import re
file_path = "app/src/main/java/com/example/ui/calculators/phstrip/PhStripScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

content = content.replace('${String.format("%.2f", res.phValue)}\\nConfidence Score: ${String.format("%.2f", res.confidence)}',
                          '${String.format("%.2f", res.predictedPh)}')

with open(file_path, "w") as f:
    f.write(content)
