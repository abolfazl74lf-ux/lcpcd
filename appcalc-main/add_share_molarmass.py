import re

file_path = "app/src/main/java/com/example/ui/calculators/molarmass/MolarMassCalculatorScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

import_str = "import com.example.ui.components.ShareAction\n"
if "import com.example.ui.components.ShareAction" not in content:
    content = content.replace("import androidx.compose.material3.*", "import androidx.compose.material3.*\n" + import_str)

share_text = 'val shareText = "Molar Mass Calculator\\n\\nFormula: ${state.formula}\\nMolar Mass: ${if (state.totalMass > 0) String.format("%.4f", state.totalMass) else "0.0000"} g/mol\\n\\nComposition:\\n" + state.elements.joinToString("\\n") { "- ${it.element.symbol}: ${it.count} x ${it.element.atomicMass} = ${String.format("%.4f", it.totalMass)} (${String.format("%.2f", it.percentage)}%)" }'

actions_idx = content.find("actions = {")
if actions_idx != -1:
    insert_pos = actions_idx + len("actions = {")
    insert_str = f"""
                    {share_text}
                    if (state.totalMass > 0) {{ ShareAction(text = shareText) }}"""
    content = content[:insert_pos] + insert_str + content[insert_pos:]

with open(file_path, "w") as f:
    f.write(content)
print("MolarMass updated")
