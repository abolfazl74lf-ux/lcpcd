package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LabNoteDao {
    @Query("SELECT * FROM lab_notes ORDER BY timestamp DESC")
    fun getAllNotes(): Flow<List<LabNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: LabNote)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<LabNote>)

    @Query("SELECT * FROM lab_notes WHERE id = :id")
    suspend fun getNoteById(id: Int): LabNote?

    @Query("DELETE FROM lab_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Int)
}
