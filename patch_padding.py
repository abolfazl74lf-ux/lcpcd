with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'r') as f:
    content = f.read()

content = content.replace('.padding(horizontal = 16.dp, top = 8.dp)', '.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 0.dp)')

with open('app/src/main/java/com/example/ui/calculators/ruler/DigitalRulerScreen.kt', 'w') as f:
    f.write(content)
