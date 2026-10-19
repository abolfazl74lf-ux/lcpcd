import re

file_path = "app/src/main/java/com/example/ui/calculators/dilution/DilutionCalculatorScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

import_str = "import com.example.ui.components.ShareAction\n"
if "import com.example.ui.components.ShareAction" not in content:
    content = content.replace("import androidx.compose.material3.*", "import androidx.compose.material3.*\n" + import_str)

share_text = 'val shareText = "Dilution (C1V1 = C2V2)\\n\\nInitial Concentration (C1): ${c1Input} M\\nInitial Volume (V1): ${v1Input} ${v1Unit.label}\\nFinal Concentration (C2): ${c2Input} M\\nFinal Volume (V2): ${v2Input} ${v2Unit.label}\\n\\nResult: ${result}"'

# find actions = {
actions_idx = content.find("actions = {")
if actions_idx != -1:
    insert_pos = actions_idx + len("actions = {")
    insert_str = f"""
                    {share_text}
                    ShareAction(text = shareText)"""
    content = content[:insert_pos] + insert_str + content[insert_pos:]

with open(file_path, "w") as f:
    f.write(content)
print("Dilution updated")
