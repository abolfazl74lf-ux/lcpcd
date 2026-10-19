package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dual_voice_logs")
data class VoicePairLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val labelAudioPath: String? = null,
    val labelDurationMs: Long = 0L,
    val dataAudioPath: String? = null,
    val dataDurationMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)
