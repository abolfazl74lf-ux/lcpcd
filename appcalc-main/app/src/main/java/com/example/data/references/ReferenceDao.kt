package com.example.data.references

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for scientific folders, paper references,
 * and page-level deep full-text search indexing with FTS4.
 */
@Dao
interface ReferenceDao {

    // =========================================================================
    // Folder CRUD Operations
    // =========================================================================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Delete
    suspend fun deleteFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: Int)

    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun getAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE id = :folderId LIMIT 1")
    suspend fun getFolderById(folderId: Int): FolderEntity?

    // =========================================================================
    // Paper CRUD Operations
    // =========================================================================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaper(paper: PaperEntity): Long

    @Update
    suspend fun updatePaper(paper: PaperEntity)

    @Delete
    suspend fun deletePaper(paper: PaperEntity)

    @Query("DELETE FROM papers WHERE id = :paperId")
    suspend fun deletePaperById(paperId: Int)

    @Query("SELECT * FROM papers ORDER BY addedDate DESC")
    fun getAllPapers(): Flow<List<PaperEntity>>

    @Query("SELECT * FROM papers WHERE folderId = :folderId ORDER BY addedDate DESC")
    fun getPapersByFolder(folderId: Int): Flow<List<PaperEntity>>

    @Query("SELECT * FROM papers WHERE id = :paperId LIMIT 1")
    suspend fun getPaperById(paperId: Int): PaperEntity?

    @Query("UPDATE papers SET folderId = :folderId WHERE id = :paperId")
    suspend fun updatePaperFolder(paperId: Int, folderId: Int?)

    // =========================================================================
    // Page-Level Full-Text Search (FTS4) Operations
    // =========================================================================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPagesFts(pagesFts: List<PageFtsEntity>)

    @Query("DELETE FROM pages_fts WHERE paperId = :paperId")
    suspend fun deletePagesFtsByPaperId(paperId: Int)

    /**
     * Page-level Deep Full-Text Search returning matched page numbers and highlighted snippets.
     * Joins matching virtual table page rows back with the parent papers table.
     */
    @Query("""
        SELECT papers.*, 
               pages_fts.pageNumber AS pageNumber, 
               snippet(pages_fts, '<b>', '</b>', '...', -1, 30) AS matchSnippet
        FROM papers 
        INNER JOIN pages_fts ON papers.id = pages_fts.paperId 
        WHERE pages_fts MATCH :query 
        ORDER BY papers.addedDate DESC, pages_fts.pageNumber ASC
    """)
    fun searchPagesWithSnippet(query: String): Flow<List<PageSearchResult>>

    /**
     * Scoped page-level FTS search restricted to a specific research folder.
     */
    @Query("""
        SELECT papers.*, 
               pages_fts.pageNumber AS pageNumber, 
               snippet(pages_fts, '<b>', '</b>', '...', -1, 30) AS matchSnippet
        FROM papers 
        INNER JOIN pages_fts ON papers.id = pages_fts.paperId 
        WHERE papers.folderId = :folderId AND pages_fts MATCH :query 
        ORDER BY papers.addedDate DESC, pages_fts.pageNumber ASC
    """)
    fun searchPagesInFolderWithSnippet(folderId: Int, query: String): Flow<List<PageSearchResult>>

    // =========================================================================
    // Atomic Compound Transactions
    // =========================================================================

    @Transaction
    suspend fun insertPaperWithPages(paper: PaperEntity, pages: List<ExtractedPdfPage>): Long {
        val insertedPaperId = insertPaper(paper).toInt()
        val ftsEntities = pages.map { page ->
            PageFtsEntity(
                paperId = insertedPaperId,
                pageNumber = page.pageNumber,
                pageText = page.text
            )
        }
        insertPagesFts(ftsEntities)
        return insertedPaperId.toLong()
    }

    @Transaction
    suspend fun deletePaperWithPages(paperId: Int) {
        deletePagesFtsByPaperId(paperId)
        deletePaperById(paperId)
    }
}
