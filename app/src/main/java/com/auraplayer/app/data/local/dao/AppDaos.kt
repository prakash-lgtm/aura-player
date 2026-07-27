package com.auraplayer.app.data.local.dao

import androidx.room.*
import com.auraplayer.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items WHERE isHidden=0 AND availability='AVAILABLE' AND isVideo=0 ORDER BY title COLLATE NOCASE ASC")
    fun getAllAudio(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isHidden=0 AND availability='AVAILABLE' AND isVideo=1 ORDER BY title COLLATE NOCASE ASC")
    fun getAllVideo(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isHidden=0 AND availability='AVAILABLE' ORDER BY title COLLATE NOCASE ASC")
    fun getAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isFavorite=1 AND isHidden=0 AND availability='AVAILABLE' ORDER BY title COLLATE NOCASE ASC")
    fun getFavorites(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE lastPlayedDateMs>0 AND isHidden=0 AND availability='AVAILABLE' ORDER BY lastPlayedDateMs DESC LIMIT 60")
    fun getRecentlyPlayed(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE playCount>0 AND isHidden=0 AND availability='AVAILABLE' ORDER BY playCount DESC LIMIT 60")
    fun getMostPlayed(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isHidden=0 AND availability='AVAILABLE' ORDER BY addedDateMs DESC LIMIT 60")
    fun getRecentlyAdded(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isVideo=1 AND lastPositionMs>0 AND lastPositionMs<(durationMs-5000) AND isHidden=0 AND availability='AVAILABLE' ORDER BY lastPlayedDateMs DESC")
    fun getContinueWatching(): Flow<List<MediaItemEntity>>

    @Query("SELECT DISTINCT folderName FROM media_items WHERE isHidden=0 AND availability='AVAILABLE' AND folderName!='' ORDER BY folderName COLLATE NOCASE ASC")
    fun getAllFolders(): Flow<List<String>>

    @Query("SELECT * FROM media_items WHERE folderName=:folder AND isHidden=0 AND availability='AVAILABLE' ORDER BY title COLLATE NOCASE ASC")
    fun getByFolder(folder: String): Flow<List<MediaItemEntity>>

    @Query("SELECT DISTINCT album FROM media_items WHERE isVideo=0 AND isHidden=0 AND availability='AVAILABLE' ORDER BY album COLLATE NOCASE ASC")
    fun getAllAlbums(): Flow<List<String>>

    @Query("SELECT * FROM media_items WHERE album=:album AND isVideo=0 AND isHidden=0 AND availability='AVAILABLE' ORDER BY title COLLATE NOCASE ASC")
    fun getByAlbum(album: String): Flow<List<MediaItemEntity>>

    @Query("SELECT DISTINCT artist FROM media_items WHERE isVideo=0 AND isHidden=0 AND availability='AVAILABLE' ORDER BY artist COLLATE NOCASE ASC")
    fun getAllArtists(): Flow<List<String>>

    @Query("SELECT * FROM media_items WHERE artist=:artist AND isVideo=0 AND isHidden=0 AND availability='AVAILABLE' ORDER BY title COLLATE NOCASE ASC")
    fun getByArtist(artist: String): Flow<List<MediaItemEntity>>

    @Query("SELECT DISTINCT genre FROM media_items WHERE isVideo=0 AND isHidden=0 AND availability='AVAILABLE' ORDER BY genre COLLATE NOCASE ASC")
    fun getAllGenres(): Flow<List<String>>

    @Query("SELECT * FROM media_items WHERE genre=:genre AND isVideo=0 AND isHidden=0 AND availability='AVAILABLE' ORDER BY title COLLATE NOCASE ASC")
    fun getByGenre(genre: String): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id=:id LIMIT 1")
    suspend fun getById(id: String): MediaItemEntity?

    @Query("SELECT * FROM media_items")
    suspend fun getAllSnapshot(): List<MediaItemEntity>

    @Upsert
    suspend fun upsertAll(items: List<MediaItemEntity>)

    @Upsert
    suspend fun upsert(item: MediaItemEntity)

    @Update
    suspend fun update(item: MediaItemEntity)

    @Query("UPDATE media_items SET lastPositionMs=:pos, lastPlayedDateMs=:ts WHERE id=:id")
    suspend fun updateProgress(id: String, pos: Long, ts: Long)

    @Query("UPDATE media_items SET playCount=playCount+1, lastPlayedDateMs=:ts WHERE id=:id")
    suspend fun recordPlay(id: String, ts: Long)

    @Query("UPDATE media_items SET isFavorite=:fav WHERE id=:id")
    suspend fun setFavorite(id: String, fav: Boolean)

    @Query("UPDATE media_items SET isHidden=:hidden WHERE id=:id")
    suspend fun setHidden(id: String, hidden: Boolean)

    @Query("DELETE FROM media_items WHERE id=:id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM media_items")
    suspend fun deleteAll()

    @Query("UPDATE media_items SET availability='MISSING' WHERE sourceId=:sourceId AND scanGeneration!=:generation")
    suspend fun markUnseenMissing(sourceId: String, generation: String)

    @Query("UPDATE media_items SET availability=:availability WHERE sourceId=:sourceId")
    suspend fun markSourceUnavailable(sourceId: String, availability: String)

    @Transaction
    suspend fun reconcileScan(
        scanned: List<MediaItemEntity>,
        successfulSourceIds: Set<String>,
        generation: String
    ) {
        val existing = getAllSnapshot().associateBy(MediaItemEntity::id)
        val merged = scanned.map { fresh ->
            val old = existing[fresh.id]
            if (old == null) {
                fresh
            } else {
                fresh.copy(
                    lastPlayedDateMs = old.lastPlayedDateMs,
                    playCount = old.playCount,
                    lastPositionMs = old.lastPositionMs,
                    isFavorite = old.isFavorite,
                    isHidden = old.isHidden,
                    lyrics = old.lyrics
                )
            }
        }
        if (merged.isNotEmpty()) upsertAll(merged)
        successfulSourceIds.forEach { sourceId ->
            markUnseenMissing(sourceId, generation)
        }
    }
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdDateMs DESC")
    fun getAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE playlistId=:id LIMIT 1")
    suspend fun getById(id: Long): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(pl: PlaylistEntity): Long

    @Update
    suspend fun update(pl: PlaylistEntity)

    @Delete
    suspend fun delete(pl: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMedia(ref: PlaylistMediaCrossRef): Long

    @Query("SELECT COALESCE(MAX(orderIndex), -1) + 1 FROM playlist_media_cross_ref WHERE playlistId=:pid")
    suspend fun nextOrderIndex(pid: Long): Int

    @Query("UPDATE playlists SET modifiedDateMs=:modifiedDateMs WHERE playlistId=:pid")
    suspend fun touch(pid: Long, modifiedDateMs: Long)

    @Transaction
    suspend fun appendMedia(pid: Long, mediaId: String): Boolean {
        val inserted = addMedia(
            PlaylistMediaCrossRef(
                playlistId = pid,
                mediaId = mediaId,
                orderIndex = nextOrderIndex(pid)
            )
        ) != -1L
        if (inserted) touch(pid, System.currentTimeMillis())
        return inserted
    }

    @Query("DELETE FROM playlist_media_cross_ref WHERE playlistId=:pid AND mediaId=:mid")
    suspend fun removeMedia(pid: Long, mid: String)

    @Query("SELECT m.* FROM media_items m INNER JOIN playlist_media_cross_ref r ON m.id=r.mediaId WHERE r.playlistId=:pid ORDER BY r.orderIndex ASC")
    fun getPlaylistMedia(pid: Long): Flow<List<MediaItemEntity>>

    @Query("DELETE FROM playlists WHERE playlistId=:pid")
    suspend fun deleteById(pid: Long)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_items ORDER BY encryptedDateMs DESC")
    fun getAll(): Flow<List<VaultEntity>>

    @Query("SELECT * FROM vault_items")
    suspend fun getAllSnapshot(): List<VaultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(v: VaultEntity)

    @Query("SELECT * FROM vault_items WHERE id=:id LIMIT 1")
    suspend fun getById(id: String): VaultEntity?

    @Query("DELETE FROM vault_items WHERE id=:id")
    suspend fun deleteById(id: String)
}

data class SavedPlaybackSnapshot(
    val state: PlaybackStateEntity?,
    val queue: List<PlaybackQueueEntity>
)

@Dao
interface PlaybackStateDao {
    @Query("SELECT * FROM playback_state WHERE id=0 LIMIT 1")
    suspend fun getState(): PlaybackStateEntity?

    @Query("SELECT * FROM playback_queue ORDER BY position ASC")
    suspend fun getQueue(): List<PlaybackQueueEntity>

    @Upsert
    suspend fun upsertState(state: PlaybackStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQueue(items: List<PlaybackQueueEntity>)

    @Query("DELETE FROM playback_queue")
    suspend fun clearQueue()

    @Transaction
    suspend fun getSnapshot(): SavedPlaybackSnapshot =
        SavedPlaybackSnapshot(getState(), getQueue())

    @Transaction
    suspend fun replaceQueue(items: List<PlaybackQueueEntity>) {
        clearQueue()
        if (items.isNotEmpty()) insertQueue(items)
    }
}
