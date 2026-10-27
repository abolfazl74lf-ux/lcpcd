import re

file_path = "app/src/main/java/com/example/ui/calculators/ppmtomolarity/PpmToMolarityCalculatorScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

import_str = "import com.example.ui.components.ShareAction\n"
if "import com.example.ui.components.ShareAction" not in content:
    content = content.replace("import androidx.compose.material3.*", "import androidx.compose.material3.*\n" + import_str)

share_text = 'val shareText = "PPM & Units Converter\\n\\nTrace (PPM): ${uiState.trace.text} ${uiState.traceUnit.label}\\nMolarity: ${uiState.molarity.text} ${uiState.molarityUnit.label}\\n% (w/w): ${uiState.ww.text} ${uiState.wwUnit.label}\\n% (w/v): ${uiState.wv.text} ${uiState.wvUnit.label}\\n% (v/v): ${uiState.vv.text} ${uiState.vvUnit.label}\\nMolar Mass: ${uiState.mm.text} ${uiState.mmUnit.label}\\nDensity Solution: ${uiState.ds.text} ${uiState.dsUnit.label}\\nDensity Solute: ${uiState.dsolute.text} ${uiState.dsoluteUnit.label}"'

actions_idx = content.find("actions = {")
if actions_idx != -1:
    insert_pos = actions_idx + len("actions = {")
    insert_str = f"""
                    {share_text}
                    ShareAction(text = shareText)"""
    content = content[:insert_pos] + insert_str + content[insert_pos:]

with open(file_path, "w") as f:
    f.write(content)
print("PpmToMolarity updated")
