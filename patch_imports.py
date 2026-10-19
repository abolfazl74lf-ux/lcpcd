import re

with open("app/src/main/java/com/example/ui/calculators/reagentselector/ReagentSelectorScreen.kt", "r") as f:
    content = f.read()

# Add missing imports for visualizer
if "import androidx.compose.ui.text.style.TextOverflow" not in content:
    content = content.replace("import androidx.compose.ui.text.style.TextAlign", "import androidx.compose.ui.text.style.TextOverflow\nimport androidx.compose.ui.text.style.TextAlign")
if "import androidx.compose.foundation.background" not in content:
    content = content.replace("import androidx.compose.foundation.clickable", "import androidx.compose.foundation.clickable\nimport androidx.compose.foundation.background")
if "import androidx.compose.ui.text.style.TextAlign" not in content:
    content = content.replace("import androidx.compose.ui.text.font.FontWeight", "import androidx.compose.ui.text.font.FontWeight\nimport androidx.compose.ui.text.style.TextAlign\nimport androidx.compose.ui.text.style.TextOverflow")

with open("app/src/main/java/com/example/ui/calculators/reagentselector/ReagentSelectorScreen.kt", "w") as f:
    f.write(content)
