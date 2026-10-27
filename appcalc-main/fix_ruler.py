import sys

with open("app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt", "r") as f:
    lines = f.readlines()

new_lines = []
for i, line in enumerate(lines):
    if "padding ->modifier = Modifier.fillMaxSize()" in line:
        new_lines.append("    ) { padding ->\n")
        new_lines.append("        Column(modifier = Modifier.fillMaxSize().padding(padding)) {\n")
        continue
    new_lines.append(line)
    
with open("app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt", "w") as f:
    f.writelines(new_lines)
