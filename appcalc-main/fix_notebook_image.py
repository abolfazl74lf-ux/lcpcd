import sys
import re

file_path = "app/src/main/java/com/example/ui/notebook/LabNotebookScreen.kt"

with open(file_path, "r") as f:
    content = f.read()

# Replace the galleryLauncher code
gallery_launcher_pattern = r"val galleryLauncher = rememberLauncherForActivityResult\(\s*contract = ActivityResultContracts.GetContent\(\),\s*onResult = \{ uri ->\s*uri\?\.let \{ viewModel\.addMediaBlock\(BlockType\.IMAGE, it\.toString\(\)\) \}\s*\}\s*\)"

replacement = """val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            uri?.let { 
                try {
                    val inputStream = context.contentResolver.openInputStream(it)
                    if (inputStream != null) {
                        val file = File(context.filesDir, "gallery_image_${System.currentTimeMillis()}.jpg")
                        file.outputStream().use { output ->
                            inputStream.copyTo(output)
                        }
                        inputStream.close()
                        viewModel.addMediaBlock(BlockType.IMAGE, Uri.fromFile(file).toString())
                    } else {
                        viewModel.addMediaBlock(BlockType.IMAGE, it.toString())
                    }
                } catch (e: Exception) {
                    viewModel.addMediaBlock(BlockType.IMAGE, it.toString())
                }
            }
        }
    )"""

new_content = re.sub(gallery_launcher_pattern, replacement, content)

# Also fix the camera image. Instead of saving the tempCameraUri, we should save the absolute file uri
# We need to find: 
# val file = File(context.cacheDir, "camera_image_${System.currentTimeMillis()}.jpg")
# val uri = FileProvider.getUriForFile(...)
# tempCameraUri = uri

camera_launcher_pattern = r"val cameraLauncher = rememberLauncherForActivityResult\(\s*contract = ActivityResultContracts\.TakePicture\(\),\s*onResult = \{ success ->\s*if \(success\) \{\s*tempCameraUri\?\.let \{ viewModel\.addMediaBlock\(BlockType\.IMAGE, it\.toString\(\)\) \}\s*\}\s*\}\s*\)"

camera_launcher_replacement = """val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success) {
                tempCameraUri?.let { 
                    viewModel.addMediaBlock(BlockType.IMAGE, it.toString()) 
                }
            }
        }
    )"""
# We'll just change the tempCameraUri to be a file:// URI by capturing the file?
# Actually, wait. It's easier to store the file instance in a separate mutableStateOf or remember.
# Let's see how tempCameraUri is set:

if "tempCameraUri" in new_content:
    pass

with open(file_path, "w") as f:
    f.write(new_content)
    
print("Updated gallery launcher")
