import re

# Update ViewModel
vm_path = "app/src/main/java/com/example/ui/notebook/LabNotebookViewModel.kt"
with open(vm_path, "r") as f:
    vm_content = f.read()

# Add timestamp flow
timestamp_flow = """    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _noteTimestamp = MutableStateFlow(System.currentTimeMillis())
    val noteTimestamp: StateFlow<Long> = _noteTimestamp.asStateFlow()"""
vm_content = vm_content.replace('    private val _title = MutableStateFlow("")\n    val title: StateFlow<String> = _title.asStateFlow()', timestamp_flow)

# Update loadNote
load_note_old = """                note?.let {
                    _title.value = it.title
                    _blocks.value = if (it.blocks.isEmpty()) listOf(NoteBlock(type = BlockType.TEXT)) else it.blocks
                }"""
load_note_new = """                note?.let {
                    _title.value = it.title
                    _noteTimestamp.value = it.timestamp
                    _blocks.value = if (it.blocks.isEmpty()) listOf(NoteBlock(type = BlockType.TEXT)) else it.blocks
                }"""
vm_content = vm_content.replace(load_note_old, load_note_new)

# Update reset inside saveNote
reset_old = """                // Reset form after saving
                _title.value = ""
                _blocks.value = listOf(NoteBlock(type = BlockType.TEXT))
                _currentNoteId.value = -1"""
reset_new = """                // Reset form after saving
                _title.value = ""
                _noteTimestamp.value = System.currentTimeMillis()
                _blocks.value = listOf(NoteBlock(type = BlockType.TEXT))
                _currentNoteId.value = -1"""
vm_content = vm_content.replace(reset_old, reset_new)

# Keep the timestamp when saving
save_old = """                val note = LabNote(
                    id = if (_currentNoteId.value != -1) _currentNoteId.value else 0,
                    title = currentTitle,
                    blocks = currentBlocks // Save all blocks as they are currently in the UI
                )"""
save_new = """                val note = LabNote(
                    id = if (_currentNoteId.value != -1) _currentNoteId.value else 0,
                    title = currentTitle,
                    blocks = currentBlocks, // Save all blocks as they are currently in the UI
                    timestamp = if (_currentNoteId.value != -1) _noteTimestamp.value else System.currentTimeMillis()
                )"""
vm_content = vm_content.replace(save_old, save_new)

with open(vm_path, "w") as f:
    f.write(vm_content)

# Update UI
ui_path = "app/src/main/java/com/example/ui/notebook/LabNotebookScreen.kt"
with open(ui_path, "r") as f:
    ui_content = f.read()

# Add noteTimestamp state collection
collect_old = """    val title by viewModel.title.collectAsStateWithLifecycle()
    val blocks by viewModel.blocks.collectAsStateWithLifecycle()"""
collect_new = """    val title by viewModel.title.collectAsStateWithLifecycle()
    val noteTimestamp by viewModel.noteTimestamp.collectAsStateWithLifecycle()
    val blocks by viewModel.blocks.collectAsStateWithLifecycle()"""
ui_content = ui_content.replace(collect_old, collect_new)

# Add it under Title
title_old = """                OutlinedTextField(
                    value = title,
                    onValueChange = { viewModel.updateTitle(it) },
                    placeholder = { Text("Title", style = MaterialTheme.typography.headlineMedium) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    textStyle = MaterialTheme.typography.headlineMedium.copy(color = PrimaryPurple),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                    )
                )"""
title_new = title_old + """
                Text(
                    text = "Last Edited: ${formatTimestamp(Instant.ofEpochMilli(noteTimestamp).toString())}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )"""
ui_content = ui_content.replace(title_old, title_new)

with open(ui_path, "w") as f:
    f.write(ui_content)

print("Updates applied")
