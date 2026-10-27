package com.example.data.references

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Mendeley-style Full-Text Search on scientific references.
 */
@Dao
interface ScientificReferenceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReference(reference: ScientificReferenceEntity): Long

    @Update
    suspend fun updateReference(reference: ScientificReferenceEntity)

    @Delete
    suspend fun deleteReference(reference: ScientificReferenceEntity)

    @Query("DELETE FROM scientific_references_fts WHERE id = :paperId")
    suspend fun deleteById(paperId: String)

    @Query("SELECT rowid, * FROM scientific_references_fts ORDER BY dateAdded DESC")
    fun getAllReferences(): Flow<List<ScientificReferenceEntity>>

    @Query("SELECT rowid, * FROM scientific_references_fts WHERE folderId = :folderId ORDER BY dateAdded DESC")
    fun getReferencesByFolder(folderId: String): Flow<List<ScientificReferenceEntity>>

    /**
     * Executes Mendeley-style Full-Text Search (FTS) using SQLite's MATCH operator.
     * Searches inside title, authors, journal, DOI, and the full extracted text of the PDF.
     */
    @Query("""
        SELECT rowid, * FROM scientific_references_fts 
        WHERE scientific_references_fts MATCH :ftsQuery
        ORDER BY dateAdded DESC
    """)
    fun searchReferencesFts(ftsQuery: String): Flow<List<ScientificReferenceEntity>>

    @Query("SELECT rowid, * FROM scientific_references_fts WHERE id = :id LIMIT 1")
    suspend fun getReferenceById(id: String): ScientificReferenceEntity?

    @Query("UPDATE scientific_references_fts SET folderId = :folderId WHERE id = :paperId")
    suspend fun updateFolder(paperId: String, folderId: String?)
}
