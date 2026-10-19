package com.example.data.db

import java.util.UUID

enum class BlockType { TEXT, IMAGE, AUDIO }

data class NoteBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: BlockType,
    val textContent: String = "",
    val mediaUri: String? = null,
    val imageUris: List<String> = emptyList(),
    val timestamp: String? = java.time.Instant.now().toString()
) {
    fun getAllImageUris(): List<String> {
        return if (imageUris.isNotEmpty()) {
            imageUris
        } else if (!mediaUri.isNullOrBlank()) {
            listOf(mediaUri)
        } else {
            emptyList()
        }
    }
}
