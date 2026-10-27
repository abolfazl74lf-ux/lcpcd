package com.example.data.references

import androidx.room.ColumnInfo
import androidx.room.Embedded

/**
 * Result model combining the matched [PaperEntity] with an SQLite FTS4 snippet
 * showing matching keyword context with <b>...</b> highlighting.
 */
data class PaperSearchResult(
    @Embedded
    val paper: PaperEntity,
    @ColumnInfo(name = "snippet")
    val snippet: String = ""
)
