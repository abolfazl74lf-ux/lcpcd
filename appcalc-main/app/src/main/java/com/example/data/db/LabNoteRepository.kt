package com.example.data.db

import kotlinx.coroutines.flow.Flow

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

class LabNoteRepository(private val labNoteDao: LabNoteDao) {
    val allNotes: Flow<List<LabNote>> = labNoteDao.getAllNotes()

    suspend fun getNoteById(id: Int): LabNote? = labNoteDao.getNoteById(id)

    suspend fun insertNote(note: LabNote) = labNoteDao.insertNote(note)

    suspend fun insertNotes(notes: List<LabNote>) = labNoteDao.insertNotes(notes)

    suspend fun deleteNoteById(id: Int) = labNoteDao.deleteNoteById(id)

    suspend fun importNoteFromZip(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        val contentResolver = context.contentResolver
        val tempDir = File(context.cacheDir, "import_${System.currentTimeMillis()}").apply { mkdirs() }
        
        try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                ZipInputStream(inputStream).use { zis ->
                    var zipEntry = zis.nextEntry
                    while (zipEntry != null) {
                        val newFile = File(tempDir, zipEntry.name)
                        if (zipEntry.isDirectory) {
                            newFile.mkdirs()
                        } else {
                            newFile.parentFile?.mkdirs()
                            java.io.FileOutputStream(newFile).use { fos ->
                                zis.copyTo(fos)
                            }
                        }
                        zipEntry = zis.nextEntry
                    }
                    zis.closeEntry()
                }
            }
            
            val reportFile = File(tempDir, "report.md")
            if (!reportFile.exists()) throw Exception("report.md not found. Invalid zip file format.")
            
            val lines = reportFile.readLines()
            var title = "Imported Note"
            var timestamp = System.currentTimeMillis()
            var lineIndex = 0
            
            if (lines.isNotEmpty() && lines[0] == "---") {
                lineIndex = 1
                while (lineIndex < lines.size && lines[lineIndex] != "---") {
                    val line = lines[lineIndex]
                    if (line.startsWith("title:")) {
                        title = line.substringAfter("title:").trim().removeSurrounding("\"")
                    } else if (line.startsWith("date:")) {
                        val dateStr = line.substringAfter("date:").trim().removeSurrounding("\"")
                        try { timestamp = java.time.Instant.parse(dateStr).toEpochMilli() } catch (e: Exception) {}
                    }
                    lineIndex++
                }
                if (lineIndex < lines.size && lines[lineIndex] == "---") lineIndex++
            }
            
            val blocks = mutableListOf<NoteBlock>()
            var currentType: BlockType? = null
            val currentText = java.lang.StringBuilder()
            var currentTimestamp: String? = null
            
            while (lineIndex < lines.size) {
                val line = lines[lineIndex]
                val headerMatch = Regex("""^###\s+(.*)\s+-\s+(Text|Image|Audio)""").find(line)
                
                if (headerMatch != null) {
                    saveBlock(context, tempDir, currentType, currentText.toString(), currentTimestamp, blocks)
                    currentTimestamp = headerMatch.groupValues[1].trim()
                    currentType = when(headerMatch.groupValues[2].trim()) {
                        "Image" -> BlockType.IMAGE
                        "Audio" -> BlockType.AUDIO
                        else -> BlockType.TEXT
                    }
                    currentText.clear()
                } else if (!line.startsWith("# ") || currentType != null) {
                    if (currentType != null) currentText.append(line).append("\n")
                }
                lineIndex++
            }
            
            saveBlock(context, tempDir, currentType, currentText.toString(), currentTimestamp, blocks)
            
            val note = LabNote(title = title, timestamp = timestamp, blocks = blocks)
            insertNote(note)
            1 // Successfully imported 1 note
        } finally {
            tempDir.deleteRecursively()
        }
    }
    
    private fun saveBlock(context: Context, tempDir: File, type: BlockType?, content: String, timestamp: String?, blocks: MutableList<NoteBlock>) {
        if (type == null) return
        val trimmed = content.trim()
        
        when (type) {
            BlockType.TEXT -> {
                if (trimmed.isNotEmpty()) blocks.add(NoteBlock(type = type, textContent = trimmed, timestamp = timestamp))
            }
            BlockType.IMAGE -> {
                Regex("""\!\[.*\]\((media/.*)\)""").find(trimmed)?.let {
                    val uri = copyMediaToInternal(context, tempDir, it.groupValues[1])
                    if (uri != null) blocks.add(NoteBlock(type = type, mediaUri = uri, timestamp = timestamp))
                }
            }
            BlockType.AUDIO -> {
                Regex("""\[.*\]\((media/.*)\)""").find(trimmed)?.let {
                    val uri = copyMediaToInternal(context, tempDir, it.groupValues[1])
                    if (uri != null) blocks.add(NoteBlock(type = type, mediaUri = uri, timestamp = timestamp))
                }
            }
        }
    }
    
    private fun copyMediaToInternal(context: Context, tempDir: File, relativePath: String): String? {
        val src = File(tempDir, relativePath)
        if (!src.exists()) return null
        val dest = File(context.filesDir, "imported_${System.currentTimeMillis()}_${src.name}")
        src.copyTo(dest, overwrite = true)
        return Uri.fromFile(dest).toString()
    }

    suspend fun importNotesFromJson(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        val contentResolver = context.contentResolver
        val inputStream = contentResolver.openInputStream(uri)
            ?: throw Exception("Cannot open file")
        
        val jsonString = BufferedReader(InputStreamReader(inputStream)).use { it.readText() }
        
        val type = object : TypeToken<List<LabNote>>() {}.type
        val notes: List<LabNote> = Gson().fromJson(jsonString, type)
            ?: throw Exception("Invalid file format")
            
        // Reset IDs to 0 if you want them to be auto-generated, or keep them if you want true sync
        // Using REPLACE conflict strategy, keeping IDs will overwrite existing ones with same ID.
        // For import, we'll keep the IDs from the JSON.
        
        insertNotes(notes)
        notes.size
    }
}
