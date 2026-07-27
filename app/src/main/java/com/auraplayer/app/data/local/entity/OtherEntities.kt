package com.auraplayer.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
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

@Entity(
    tableName = "playlist_media_cross_ref",
    primaryKeys = ["playlistId", "mediaId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["playlistId"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["mediaId"])]
)
data class PlaylistMediaCrossRef(
    val playlistId: Long,
    val mediaId: String,
    val orderIndex: Int = 0
)

@Entity(tableName = "vault_items")
data class VaultEntity(
    @PrimaryKey val id: String,
    val encryptedFileName: String,
    val encryptedTitle: String,
    val mimeType: String,
    val isVideo: Boolean = false,
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val encryptedDateMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playback_queue")
data class PlaybackQueueEntity(
    @PrimaryKey val position: Int,
    val mediaId: String
)

@Entity(tableName = "playback_state")
data class PlaybackStateEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val currentIndex: Int = 0,
    val positionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0,
    val speed: Float = 1f,
    val updatedDateMs: Long = System.currentTimeMillis()
) {
    companion object {
        const val SINGLETON_ID = 0
    }
}
