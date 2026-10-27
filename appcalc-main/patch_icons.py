import re

with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'r') as f:
    content = f.read()

content = content.replace('Icons.Default.Lock', 'Icons.Default.Build')
content = content.replace('Icons.Default.LockOpen', 'Icons.Default.Clear')

with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'w') as f:
    f.write(content)
