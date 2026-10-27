package com.example.ui.calculators.phstrip

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "ph_calibration_table")
data class PhReferenceEntity(
    @PrimaryKey val phValue: Double,
    val colorsLabJson: String
)

class PhReferenceTypeConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromList(list: List<DoubleArray>?): String? {
        return gson.toJson(list)
    }

    @TypeConverter
    fun toList(json: String?): List<DoubleArray>? {
        if (json == null) return null
        val type = object : TypeToken<List<List<Double>>>() {}.type
        val listOfLists: List<List<Double>> = gson.fromJson(json, type)
        return listOfLists.map { it.toDoubleArray() }
    }
}

@Dao
interface PhCalibrationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalibration(points: List<PhReferenceEntity>)

    @Query("SELECT * FROM ph_calibration_table ORDER BY phValue ASC")
    fun getAllCalibrationPoints(): Flow<List<PhReferenceEntity>>
    
    @Query("DELETE FROM ph_calibration_table")
    suspend fun deleteAll()
}

