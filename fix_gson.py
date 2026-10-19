import sys

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerDatabase.kt", "r") as f:
    content = f.read()

target = """val type = object : TypeToken<List<DoubleArray>>() {}.type
        return gson.fromJson(json, type)"""
        
replacement = """val type = object : TypeToken<List<List<Double>>>() {}.type
        val listOfLists: List<List<Double>> = gson.fromJson(json, type)
        return listOfLists.map { it.toDoubleArray() }"""

content = content.replace(target, replacement)

with open("app/src/main/java/com/example/ui/calculators/phstrip/PhAnalyzerDatabase.kt", "w") as f:
    f.write(content)
