import sys

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerDatabase.kt", "r") as f:
    content = f.read()

# find @Database and everything after it, and delete it.
idx = content.find("@Database(entities =")
if idx != -1:
    content = content[:idx]

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerDatabase.kt", "w") as f:
    f.write(content)
