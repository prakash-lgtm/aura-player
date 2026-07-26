package com.auraplayer.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val path: String,                           // content:// URI string
    val title: String,
    val artist: String = "Unknown Artist",
    val album: String = "Unknown Album",
    val genre: String = "Unknown Genre",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val format: String = "mp3",
    val mimeType: String = "audio/mpeg",
    val isVideo: Boolean = false,
    val width: Int = 0,
    val height: Int = 0,
    val folderPath: String = "",
    val folderName: String = "",
    val addedDateMs: Long = System.currentTimeMillis(),
    val lastPlayedDateMs: Long = 0L,
    val playCount: Int = 0,
    val lastPositionMs: Long = 0L,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val albumArtUri: String? = null,
    val lyrics: String? = null,
    val sampleRateHz: Int = 44100,
    val bitDepth: Int = 16,
    val bitrateKbps: Int = 320,
    val isHiRes: Boolean = false,
    val isLossless: Boolean = false
)
