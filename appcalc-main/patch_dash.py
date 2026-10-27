with open('app/src/main/java/com/example/ui/dashboard/DashboardScreen.kt', 'r') as f:
    content = f.read()

content = content.replace('CalculatorItem("Salt Formation & Dissolution", "salt_dissolution"),',
                          'CalculatorItem("Salt Formation & Dissolution", "salt_dissolution"),\n            CalculatorItem("Chemical Solubility Predictor", "solubility_predictor"),')

with open('app/src/main/java/com/example/ui/dashboard/DashboardScreen.kt', 'w') as f:
    f.write(content)
