package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String = "USAD Audio",
    val durationMs: Long = 0,
    val audioUrl: String,
    val imageUrl: String? = null,
    val isDownloaded: Boolean = false,
    val localFilePath: String? = null,
    val isFavorite: Boolean = false,
    val lastPlayedTime: Long = 0,
    val dateAdded: Long = System.currentTimeMillis()
)
