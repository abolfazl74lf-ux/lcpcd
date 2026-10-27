import re
file_path = "app/src/main/java/com/example/ui/calculators/ir/IrLookupScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

content = content.replace('${it.functionalGroup} (${it.bondType})\\nRange: ${it.minWavenumber}-${it.maxWavenumber} cm⁻¹\\nAppearance: ${it.appearance}\\nNote: ${it.notes}',
                          '${it.functionalGroup} (${it.assignment})\\nRange: ${it.minWavenumber}-${it.maxWavenumber} cm⁻¹\\nIntensity: ${it.intensity}')

with open(file_path, "w") as f:
    f.write(content)
