import re

file_path = "app/src/main/java/com/example/ui/calculators/eds/EdsAnalyzerScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

import_str = "import com.example.ui.components.ShareAction\n"
if "import com.example.ui.components.ShareAction" not in content:
    content = content.replace("import androidx.compose.material3.*", "import androidx.compose.material3.*\n" + import_str)

share_text = 'val shareText = "EDS Analyzer Result\\n\\nTarget Energy: ${inputEnergy} keV\\nTolerance: ±${tolerance} keV\\n\\nMatches:\\n" + filteredLines.joinToString("\\n") { "${it.element} (${it.symbol}) - ${it.line}: ${it.energy} keV" }'

actions_idx = content.find("actions = {")
if actions_idx != -1:
    insert_pos = actions_idx + len("actions = {")
    insert_str = f"""
                    {share_text}
                    if (filteredLines.isNotEmpty()) {{ ShareAction(text = shareText) }}"""
    content = content[:insert_pos] + insert_str + content[insert_pos:]

with open(file_path, "w") as f:
    f.write(content)
print("EdsAnalyzer updated")
