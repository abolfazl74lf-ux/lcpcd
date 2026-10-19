package com.example.data.references

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity representing a scientific paper reference with metadata and PDF file reference.
 */
@Entity(
    tableName = "papers",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["folderId"])]
)
data class PaperEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val folderId: Int? = null,
    val title: String,
    val authors: String,
    val journal: String = "",
    val year: String = "",
    val uri: String,
    val addedDate: Long = System.currentTimeMillis(),
    val doi: String = "",
    val fileSize: String = "",
    val abstractText: String = "",
    val keywords: String = "",
    val volume: String = "",
    val issue: String = "",
    val pagesRange: String = "",
    val publisher: String = ""
) {
    @get:Ignore
    val author: String
        get() = authors.ifBlank { "Unknown Author" }
}
