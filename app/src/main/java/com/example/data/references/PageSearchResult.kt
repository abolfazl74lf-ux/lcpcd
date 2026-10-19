package com.example.data.references

import androidx.room.ColumnInfo
import androidx.room.Embedded

/**
 * Result data class combining the matched [PaperEntity] with specific page numbers
 * and SQLite FTS4 contextual snippets.
 */
data class PageSearchResult(
    @Embedded
    val paper: PaperEntity,
    @ColumnInfo(name = "pageNumber")
    val pageNumber: Int,
    @ColumnInfo(name = "matchSnippet")
    val matchSnippet: String
)

/**
 * Helper container representing a single PDF page's extracted content.
 */
data class ExtractedPdfPage(
    val pageNumber: Int,
    val text: String
)
