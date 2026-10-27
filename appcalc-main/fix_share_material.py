import re
file_path = "app/src/main/java/com/example/ui/calculators/materialanalysis/MaterialAnalysisScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

content = content.replace('${selectedCategory.displayName}', '${selectedCategory}')
content = content.replace('${it.name} (${it.abbreviation})\\nMeasures: ${it.whatItMeasures}\\nSample Suitability: ${it.sampleSuitability}',
                          '${it.name}\\nMeasures: ${it.targetProperty}\\nSample Suitability: ${it.sampleRequirements}')

with open(file_path, "w") as f:
    f.write(content)
