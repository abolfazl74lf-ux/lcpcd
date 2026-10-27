import sys

with open("app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt", "r") as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    if "Card(modifier = Modifier.fillMaxSize()" in line:
        new_lines.append("                Card(\n")
        new_lines.append("                    modifier = Modifier.fillMaxSize(),\n")
    else:
        new_lines.append(line)

with open("app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt", "w") as f:
    f.writelines(new_lines)
