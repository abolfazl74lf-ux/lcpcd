import re

with open("app/src/main/java/com/example/ui/dashboard/DashboardScreen.kt", "r") as f:
    content = f.read()

# Add to Chemical Reactions
reactions = """            CalculatorItem("Theoretical & Actual Yield", "yield"),
            CalculatorItem("Percent Yield", "percent_yield"),
            CalculatorItem("Limiting Reactant & Molar Ratio", "limiting_reactant"),
            CalculatorItem("Titration Calculator", "titration"),
            CalculatorItem("Atom Economy Calculator", "atom_economy"),
            CalculatorItem("Reagent Selector", "reagent_selector_screen")"""
            
content = content.replace("""            CalculatorItem("Theoretical & Actual Yield", "yield"),
            CalculatorItem("Percent Yield", "percent_yield"),
            CalculatorItem("Limiting Reactant & Molar Ratio", "limiting_reactant"),
            CalculatorItem("Titration Calculator", "titration"),
            CalculatorItem("Atom Economy Calculator", "atom_economy")""", reactions)

with open("app/src/main/java/com/example/ui/dashboard/DashboardScreen.kt", "w") as f:
    f.write(content)
