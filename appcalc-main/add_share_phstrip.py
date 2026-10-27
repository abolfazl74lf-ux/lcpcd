import re

file_path = "app/src/main/java/com/example/ui/calculators/phstrip/PhStripScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

import_str = "import com.example.ui.components.ShareAction\n"
if "import com.example.ui.components.ShareAction" not in content:
    content = content.replace("import androidx.compose.material3.*", "import androidx.compose.material3.*\n" + import_str)

share_text = 'val shareText = predictionResult?.let { res -> "pH Strip Analysis Result\\n\\nEstimated pH: ${String.format("%.2f", res.phValue)}\\nConfidence Score: ${String.format("%.2f", res.confidence)}\\nMethod: Euclidean Distance Interpolation" } ?: "No pH result calculated"'

actions_idx = content.find("actions = {")
if actions_idx != -1:
    insert_pos = actions_idx + len("actions = {")
    insert_str = f"""
                    {share_text}
                    if (predictionResult != null) {{ ShareAction(text = shareText) }}"""
    content = content[:insert_pos] + insert_str + content[insert_pos:]

with open(file_path, "w") as f:
    f.write(content)
print("PhStrip updated")
