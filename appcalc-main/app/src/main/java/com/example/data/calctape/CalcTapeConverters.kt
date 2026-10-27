package com.example.data.calctape

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Room TypeConverter transforming List<CalculationStep> to/from JSON String.
 */
class CalcTapeConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromStepsList(steps: List<CalculationStep>?): String {
        return gson.toJson(steps ?: emptyList<CalculationStep>())
    }

    @TypeConverter
    fun toStepsList(json: String?): List<CalculationStep> {
        if (json.isNullOrBlank()) return emptyList()
        val type = object : TypeToken<List<CalculationStep>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }
}
