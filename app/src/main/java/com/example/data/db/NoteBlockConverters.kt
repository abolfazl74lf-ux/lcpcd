package com.example.data.db

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class NoteBlockConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromNoteBlockList(blocks: List<NoteBlock>?): String {
        return gson.toJson(blocks ?: emptyList<NoteBlock>())
    }

    @TypeConverter
    fun toNoteBlockList(blocksString: String?): List<NoteBlock> {
        if (blocksString.isNullOrEmpty()) {
            return emptyList()
        }
        val listType = object : TypeToken<List<NoteBlock>>() {}.type
        return gson.fromJson(blocksString, listType) ?: emptyList()
    }
}
