with open('app/src/main/java/com/example/ui/LabCalculatorApp.kt', 'r') as f:
    content = f.read()

import_stat = """import com.example.ui.audiologger.AudioLoggerScreen"""
new_import = import_stat + """\nimport com.example.ui.project.ProjectWorkflowScreen"""
content = content.replace(import_stat, new_import)

route_stat = """        composable("audio_logger") {"""
new_route = """        composable("project_workflow") {
            ProjectWorkflowScreen(onBack = { navController.navigateUp() })
        }
""" + route_stat
content = content.replace(route_stat, new_route)

with open('app/src/main/java/com/example/ui/LabCalculatorApp.kt', 'w') as f:
    f.write(content)
