package com.example.data.db

import androidx.room.TypeConverter
import com.example.data.workflow.WorkflowNode
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class WorkflowNodeTypeConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromNodeMap(map: Map<String, WorkflowNode>?): String {
        if (map == null) return "{}"
        return gson.toJson(map)
    }

    @TypeConverter
    fun toNodeMap(json: String?): Map<String, WorkflowNode> {
        if (json.isNullOrBlank()) return emptyMap()
        val type = object : TypeToken<Map<String, WorkflowNode>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }
}
