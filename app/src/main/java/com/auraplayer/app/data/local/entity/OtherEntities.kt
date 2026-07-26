package com.auraplayer.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val playlistId: Long = 0,
    val name: String,
    val description: String = "",
    val createdDateMs: Long = System.currentTimeMillis(),
    val modifiedDateMs: Long = System.currentTimeMillis(),
    val isSmart: Boolean = false,
    val smartRuleJson: String = ""
)

@Entity(tableName = "playlist_media_cross_ref", primaryKeys = ["playlistId", "mediaId"])
data class PlaylistMediaCrossRef(
    val playlistId: Long,
    val mediaId: String,
    val orderIndex: Int = 0
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val url: String,
    val title: String,
    val destinationPath: String,
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val status: String = "queued",   // queued, downloading, paused, completed, failed
    val createdDateMs: Long = System.currentTimeMillis(),
    val completedDateMs: Long = 0L,
    val mimeType: String = "audio/mpeg",
    val isWifiOnly: Boolean = false,
    val errorMsg: String = ""
)

@Entity(tableName = "vault_items")
data class VaultEntity(
    @PrimaryKey val id: String,
    val originalPath: String,
    val encryptedPath: String,
    val title: String,
    val isVideo: Boolean = false,
    val encryptedDateMs: Long = System.currentTimeMillis()
)
