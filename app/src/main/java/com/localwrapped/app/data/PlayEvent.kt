package com.localwrapped.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One counted listen. Stored only on this device. */
@Entity(tableName = "plays", indices = [Index("startedAt")])
data class PlayEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val album: String,
    val sourcePackage: String,
    val startedAt: Long,
    val listenedMs: Long,
    val durationMs: Long,
)
