package com.example.data.references

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey

/**
 * Mendeley-style Full-Text Search (FTS4) Room Entity for scientific papers.
 * Indexes metadata (Title, Authors, Journal, Year, DOI) alongside the entire
 * extracted PDF text content for instant full-text searching.
 */
@Entity(tableName = "scientific_references_fts")
@Fts4
data class ScientificReferenceEntity(
    @PrimaryKey
    @ColumnInfo(name = "rowid")
    val rowid: Int = 0,
    val id: String,
    val title: String,
    val authors: String,
    val journal: String = "",
    val year: String = "",
    val doi: String = "",
    val folderId: String? = null,
    val filePath: String = "",
    val fileSize: String = "",
    val dateAdded: Long = System.currentTimeMillis(),
    val pageCount: Int = 1,
    val fullText: String
) {
    @get:androidx.room.Ignore
    val author: String
        get() = authors.ifBlank { "Unknown Author" }
}
