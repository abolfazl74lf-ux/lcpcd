import re
file_path = "app/src/main/java/com/example/ui/calculators/molarmass/MolarMassCalculatorScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

content = content.replace('${it.element.symbol}: ${it.count} x ${it.element.atomicMass} = ${String.format("%.4f", it.totalMass)} (${String.format("%.2f", it.percentage)}%)',
                          '${it.symbol}: ${it.count} x ${it.atomicWeight} = ${String.format("%.4f", it.mass)} (${String.format("%.2f", it.percentage)}%)')

with open(file_path, "w") as f:
    f.write(content)
