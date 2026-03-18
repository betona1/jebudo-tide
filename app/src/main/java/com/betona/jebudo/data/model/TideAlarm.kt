package com.betona.jebudo.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tide_alarms")
data class TideAlarm(
    @PrimaryKey val id: String,
    val date: String,
    val session: Int, // 1 or 2
    val type: String, // "open" or "close"
    val targetTime: String, // HH:mm
    val offsetMinutes: Int,
    val triggerTimeMillis: Long,
    val soundId: String,
    val enabled: Boolean = true,
    val fired: Boolean = false
)
