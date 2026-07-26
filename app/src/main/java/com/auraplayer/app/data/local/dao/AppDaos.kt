package com.auraplayer.app.data.local.dao

import androidx.room.*
import com.auraplayer.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items WHERE isHidden=0 AND isVideo=0 ORDER BY title ASC")
    fun getAllAudio(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isHidden=0 AND isVideo=1 ORDER BY title ASC")
    fun getAllVideo(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isHidden=0 ORDER BY title ASC")
    fun getAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isFavorite=1 AND isHidden=0 ORDER BY title ASC")
    fun getFavorites(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE lastPlayedDateMs>0 AND isHidden=0 ORDER BY lastPlayedDateMs DESC LIMIT 60")
    fun getRecentlyPlayed(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE playCount>0 AND isHidden=0 ORDER BY playCount DESC LIMIT 60")
    fun getMostPlayed(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isHidden=0 ORDER BY addedDateMs DESC LIMIT 60")
    fun getRecentlyAdded(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isVideo=1 AND lastPositionMs>0 AND lastPositionMs<(durationMs-5000) AND isHidden=0 ORDER BY lastPlayedDateMs DESC")
    fun getContinueWatching(): Flow<List<MediaItemEntity>>

    @Query("SELECT DISTINCT folderName FROM media_items WHERE isHidden=0 ORDER BY folderName ASC")
    fun getAllFolders(): Flow<List<String>>

    @Query("SELECT * FROM media_items WHERE folderName=:folder AND isHidden=0 ORDER BY title ASC")
    fun getByFolder(folder: String): Flow<List<MediaItemEntity>>

    @Query("SELECT DISTINCT album FROM media_items WHERE isVideo=0 AND isHidden=0 ORDER BY album ASC")
    fun getAllAlbums(): Flow<List<String>>

    @Query("SELECT * FROM media_items WHERE album=:album AND isVideo=0 AND isHidden=0 ORDER BY title ASC")
    fun getByAlbum(album: String): Flow<List<MediaItemEntity>>

    @Query("SELECT DISTINCT artist FROM media_items WHERE isVideo=0 AND isHidden=0 ORDER BY artist ASC")
    fun getAllArtists(): Flow<List<String>>

    @Query("SELECT * FROM media_items WHERE artist=:artist AND isVideo=0 AND isHidden=0 ORDER BY title ASC")
    fun getByArtist(artist: String): Flow<List<MediaItemEntity>>

    @Query("SELECT DISTINCT genre FROM media_items WHERE isVideo=0 AND isHidden=0 ORDER BY genre ASC")
    fun getAllGenres(): Flow<List<String>>

    @Query("SELECT * FROM media_items WHERE genre=:genre AND isVideo=0 AND isHidden=0 ORDER BY title ASC")
    fun getByGenre(genre: String): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id=:id LIMIT 1")
    suspend fun getById(id: String): MediaItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MediaItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MediaItemEntity)

    @Update
    suspend fun update(item: MediaItemEntity)

    @Query("UPDATE media_items SET lastPositionMs=:pos, lastPlayedDateMs=:ts, playCount=playCount+1 WHERE id=:id")
    suspend fun updateProgress(id: String, pos: Long, ts: Long)

    @Query("UPDATE media_items SET isFavorite=:fav WHERE id=:id")
    suspend fun setFavorite(id: String, fav: Boolean)

    @Query("UPDATE media_items SET isHidden=:hidden WHERE id=:id")
    suspend fun setHidden(id: String, hidden: Boolean)

    @Query("DELETE FROM media_items WHERE id=:id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM media_items")
    suspend fun deleteAll()
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdDateMs DESC")
    fun getAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE playlistId=:id LIMIT 1")
    suspend fun getById(id: Long): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pl: PlaylistEntity): Long

    @Update
    suspend fun update(pl: PlaylistEntity)

    @Delete
    suspend fun delete(pl: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addMedia(ref: PlaylistMediaCrossRef)

    @Query("DELETE FROM playlist_media_cross_ref WHERE playlistId=:pid AND mediaId=:mid")
    suspend fun removeMedia(pid: Long, mid: String)

    @Query("SELECT m.* FROM media_items m INNER JOIN playlist_media_cross_ref r ON m.id=r.mediaId WHERE r.playlistId=:pid ORDER BY r.orderIndex ASC")
    fun getPlaylistMedia(pid: Long): Flow<List<MediaItemEntity>>

    @Query("DELETE FROM playlist_media_cross_ref WHERE playlistId=:pid")
    suspend fun clearPlaylist(pid: Long)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdDateMs DESC")
    fun getAll(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(d: DownloadEntity)

    @Update
    suspend fun update(d: DownloadEntity)

    @Query("DELETE FROM downloads WHERE id=:id")
    suspend fun deleteById(id: String)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_items ORDER BY encryptedDateMs DESC")
    fun getAll(): Flow<List<VaultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(v: VaultEntity)

    @Query("DELETE FROM vault_items WHERE id=:id")
    suspend fun deleteById(id: String)
}
