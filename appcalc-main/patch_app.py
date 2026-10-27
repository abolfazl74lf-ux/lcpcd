import re

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "r") as f:
    content = f.read()

old_call = """            DashboardScreen(
                dashboardViewModel = dashboardViewModel,
                onNavigateToCategory = { categoryName ->
                    navController.navigate("category/$categoryName")
                },
                onNavigateToCalculator = { route ->
                    navController.navigate(route)
                },
                onNavigateToFavorites = {
                    navController.navigate("favorites")
                },
                onNavigateToNotebook = {
                    navController.navigate("notebook")
                }
            )"""

new_call = """            DashboardScreen(
                dashboardViewModel = dashboardViewModel,
                onNavigateToCategory = { categoryName ->
                    navController.navigate("category/$categoryName")
                },
                onNavigateToCalculator = { route ->
                    navController.navigate(route)
                },
                onNavigateToFavorites = {
                    navController.navigate("favorites")
                },
                onNavigateToNotebook = {
                    navController.navigate("notebook")
                },
                onNavigateToWorkflow = {
                    navController.navigate("project_workflow")
                }
            )"""

content = content.replace(old_call, new_call)

with open("app/src/main/java/com/example/ui/LabCalculatorApp.kt", "w") as f:
    f.write(content)
