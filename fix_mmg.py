import sys

with open("app/src/main/java/com/example/ui/calculators/molarmassgas/MolarMassGasViewModel.kt", "r") as f:
    content = f.read()

content = content.replace("combine(", "combine<Any, String>(")

with open("app/src/main/java/com/example/ui/calculators/molarmassgas/MolarMassGasViewModel.kt", "w") as f:
    f.write(content)
