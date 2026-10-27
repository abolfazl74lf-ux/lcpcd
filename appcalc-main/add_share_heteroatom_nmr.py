import re

file_path = "app/src/main/java/com/example/ui/calculators/heteroatomnmr/HeteroatomNmrScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

import_str = "import com.example.ui.components.ShareAction\n"
if "import com.example.ui.components.ShareAction" not in content:
    content = content.replace("import androidx.compose.material3.*", "import androidx.compose.material3.*\n" + import_str)

share_text = 'val shareText = "Heteroatom NMR Analysis\\n\\nNucleus: ${selectedNucleus.isotope}\\nTarget Shift: ${inputShift} ppm\\n\\nMatches:\\n" + searchResults.joinToString("\\n\\n") { "${it.environment} (${it.compoundClass})\\nRange: ${it.shiftRange} ppm\\nNote: ${it.note}" }'

actions_idx = content.find("actions = {")
if actions_idx != -1:
    insert_pos = actions_idx + len("actions = {")
    insert_str = f"""
                    {share_text}
                    if (searchResults.isNotEmpty()) {{ ShareAction(text = shareText) }}"""
    content = content[:insert_pos] + insert_str + content[insert_pos:]

with open(file_path, "w") as f:
    f.write(content)
print("HeteroatomNmr updated")
