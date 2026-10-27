import re

with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'r') as f:
    content = f.read()

content = content.replace('Icons.Default.Build', 'Icons.Default.Lock')
content = content.replace('Icons.Default.Clear', 'Icons.Default.LockOpen')
content = content.replace('import androidx.compose.material.icons.filled.Refresh', 'import androidx.compose.material.icons.filled.Refresh\nimport androidx.compose.material.icons.filled.Lock\nimport androidx.compose.material.icons.filled.LockOpen')

with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'w') as f:
    f.write(content)
