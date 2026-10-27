import re

with open("app/src/main/java/com/example/ui/dashboard/DashboardScreen.kt", "r") as f:
    content = f.read()

# Add import
content = content.replace("import androidx.compose.material.icons.filled.Book", "import androidx.compose.material.icons.filled.Book\nimport androidx.compose.material.icons.filled.AccountTree")

# Add parameter
old_params = """fun DashboardScreen(
    dashboardViewModel: DashboardViewModel,
    onNavigateToCategory: (String) -> Unit,
    onNavigateToCalculator: (String) -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToNotebook: () -> Unit
)"""
new_params = """fun DashboardScreen(
    dashboardViewModel: DashboardViewModel,
    onNavigateToCategory: (String) -> Unit,
    onNavigateToCalculator: (String) -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToNotebook: () -> Unit,
    onNavigateToWorkflow: () -> Unit
)"""
content = content.replace(old_params, new_params)

# Add icon
old_actions = """                actions = {
                    IconButton(onClick = onNavigateToNotebook) {
                        Icon(Icons.Default.Book, contentDescription = "Lab Notebook", tint = PrimaryPurple)
                    }
                    IconButton(onClick = onNavigateToFavorites) {
                        Icon(Icons.Default.Star, contentDescription = "Favorites", tint = Color(0xFFFFC107))
                    }
                },"""
new_actions = """                actions = {
                    IconButton(onClick = onNavigateToWorkflow) {
                        Icon(Icons.Default.AccountTree, contentDescription = "Project Workflow Mind Map", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onNavigateToNotebook) {
                        Icon(Icons.Default.Book, contentDescription = "Lab Notebook", tint = PrimaryPurple)
                    }
                    IconButton(onClick = onNavigateToFavorites) {
                        Icon(Icons.Default.Star, contentDescription = "Favorites", tint = Color(0xFFFFC107))
                    }
                },"""
content = content.replace(old_actions, new_actions)

with open("app/src/main/java/com/example/ui/dashboard/DashboardScreen.kt", "w") as f:
    f.write(content)
