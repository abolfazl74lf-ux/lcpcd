import sys

with open("app/src/main/java/com/example/data/db/AppDatabase.kt", "w") as f:
    f.write("""package com.example.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.ui.calculators.phstrip.PhCalibrationDao
import com.example.ui.calculators.phstrip.PhReferenceEntity
import com.example.ui.calculators.phstrip.PhReferenceTypeConverters

@Database(entities = [LabNote::class, PhReferenceEntity::class], version = 3, exportSchema = false)
@TypeConverters(NoteBlockConverters::class, PhReferenceTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun labNoteDao(): LabNoteDao
    abstract fun phCalibrationDao(): PhCalibrationDao
}
""")
