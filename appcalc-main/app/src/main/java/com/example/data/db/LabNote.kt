package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lab_notes")
data class LabNote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val blocks: List<NoteBlock> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val imageUris: List<String> = emptyList()
) {
    // Keep these properties for backward compatibility with existing NoteListScreen
    val content: String
        get() = blocks.firstOrNull { it.type == BlockType.TEXT }?.textContent ?: ""
    val imageUri: String?
        get() = imageUris.firstOrNull() ?: blocks.firstOrNull { it.type == BlockType.IMAGE }?.getAllImageUris()?.firstOrNull()
    val audioUri: String?
        get() = blocks.firstOrNull { it.type == BlockType.AUDIO }?.mediaUri
}

typealias Note = LabNote
