import re
file_path = "app/src/main/java/com/example/ui/calculators/unitconverter/UnitConverterScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

content = content.replace('${selectedCategory.name}', '${selectedCategory.categoryName}')

with open(file_path, "w") as f:
    f.write(content)
