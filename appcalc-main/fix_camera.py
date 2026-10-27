import sys
import re

file_path = "app/src/main/java/com/example/ui/notebook/LabNotebookScreen.kt"

with open(file_path, "r") as f:
    content = f.read()

# Replace tempCameraUri with tempCameraFile
content = content.replace("var tempCameraUri by remember { mutableStateOf<Uri?>(null) }", "var tempCameraFile by remember { mutableStateOf<File?>(null) }")

# Update cameraLauncher
old_launcher = """val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success) {
                tempCameraUri?.let { viewModel.addMediaBlock(BlockType.IMAGE, it.toString()) }
            }
        }
    )"""

new_launcher = """val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success) {
                tempCameraFile?.let { viewModel.addMediaBlock(BlockType.IMAGE, Uri.fromFile(it).toString()) }
            }
        }
    )"""

content = content.replace(old_launcher, new_launcher)

# Update the IconButton onClick
old_icon_button = """IconButton(onClick = {
                        val file = File(context.cacheDir, "camera_image_${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                        tempCameraUri = uri
                        cameraLauncher.launch(uri)
                    })"""

new_icon_button = """IconButton(onClick = {
                        val file = File(context.filesDir, "camera_image_${System.currentTimeMillis()}.jpg")
                        tempCameraFile = file
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                        cameraLauncher.launch(uri)
                    })"""
                    
content = content.replace(old_icon_button, new_icon_button)

with open(file_path, "w") as f:
    f.write(content)
    
print("Updated camera launcher")
