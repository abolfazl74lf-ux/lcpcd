import sys

with open("app/src/main/java/com/example/ui/dashboard/DashboardScreen.kt", "r") as f:
    text = f.read()

new_category = """    Category(
        name = "Lab Safety",
        icon = Icons.Default.Warning,
        color = Color(0xFFFFEBEE),
        calculators = listOf(
            CalculatorItem("NFPA 704 Diamond Guide", "nfpa_704"),
            CalculatorItem("Chemical Incompatibility", "chemical_incompatibility"),
            CalculatorItem("Emergency First-Aid", "emergency_first_aid"),
            CalculatorItem("GHS Hazard Symbols", "ghs_symbols")
        )
    ),
    Category(
        name = "Other Tools","""

text = text.replace('    Category(\n        name = "Other Tools",', new_category)

with open("app/src/main/java/com/example/ui/dashboard/DashboardScreen.kt", "w") as f:
    f.write(text)

