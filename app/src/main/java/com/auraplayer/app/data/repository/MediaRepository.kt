package com.auraplayer.app.data.repository

import com.auraplayer.app.data.local.dao.MediaDao
import com.auraplayer.app.data.local.dao.PlaylistDao
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.data.local.entity.PlaylistEntity
import com.auraplayer.app.data.local.entity.PlaylistMediaCrossRef
import com.auraplayer.app.data.scanner.MediaScannerManager
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepository @Inject constructor(
    private val mediaDao: MediaDao,
    private val playlistDao: PlaylistDao,
    private val scanner: MediaScannerManager
) {
    // ----- Library -----
    fun getAllAudio(): Flow<List<MediaItemEntity>> = mediaDao.getAllAudio()
    fun getAllVideo(): Flow<List<MediaItemEntity>> = mediaDao.getAllVideo()
    fun getAll(): Flow<List<MediaItemEntity>> = mediaDao.getAll()
    fun getFavorites(): Flow<List<MediaItemEntity>> = mediaDao.getFavorites()
    fun getRecentlyPlayed(): Flow<List<MediaItemEntity>> = mediaDao.getRecentlyPlayed()
    fun getMostPlayed(): Flow<List<MediaItemEntity>> = mediaDao.getMostPlayed()
    fun getRecentlyAdded(): Flow<List<MediaItemEntity>> = mediaDao.getRecentlyAdded()
    fun getContinueWatching(): Flow<List<MediaItemEntity>> = mediaDao.getContinueWatching()

    // ----- Views -----
    fun getAllFolders(): Flow<List<String>> = mediaDao.getAllFolders()
    fun getByFolder(folder: String): Flow<List<MediaItemEntity>> = mediaDao.getByFolder(folder)
    fun getAllAlbums(): Flow<List<String>> = mediaDao.getAllAlbums()
    fun getByAlbum(album: String): Flow<List<MediaItemEntity>> = mediaDao.getByAlbum(album)
    fun getAllArtists(): Flow<List<String>> = mediaDao.getAllArtists()
    fun getByArtist(artist: String): Flow<List<MediaItemEntity>> = mediaDao.getByArtist(artist)
    fun getAllGenres(): Flow<List<String>> = mediaDao.getAllGenres()
    fun getByGenre(genre: String): Flow<List<MediaItemEntity>> = mediaDao.getByGenre(genre)

    // ----- Mutations -----
    suspend fun refreshLibrary() {
        val audio = scanner.scanAudio()
        val video = scanner.scanVideo()
        mediaDao.insertAll(audio + video)
    }
    suspend fun updateProgress(id: String, posMs: Long) =
        mediaDao.updateProgress(id, posMs, System.currentTimeMillis())
    suspend fun setFavorite(id: String, fav: Boolean) = mediaDao.setFavorite(id, fav)
    suspend fun setHidden(id: String, hidden: Boolean) = mediaDao.setHidden(id, hidden)
    suspend fun deleteById(id: String) = mediaDao.deleteById(id)

    // ----- Playlists -----
    fun getAllPlaylists(): Flow<List<PlaylistEntity>> = playlistDao.getAll()
    fun getPlaylistMedia(pid: Long): Flow<List<MediaItemEntity>> = playlistDao.getPlaylistMedia(pid)
    suspend fun createPlaylist(name: String): Long = playlistDao.insert(PlaylistEntity(name = name))
    suspend fun renamePlaylist(pl: PlaylistEntity) = playlistDao.update(pl.copy(name = pl.name, modifiedDateMs = System.currentTimeMillis()))
    suspend fun deletePlaylist(pl: PlaylistEntity) {
        playlistDao.clearPlaylist(pl.playlistId)
        playlistDao.delete(pl)
    }
    suspend fun addToPlaylist(pid: Long, mediaId: String, order: Int) =
        playlistDao.addMedia(PlaylistMediaCrossRef(pid, mediaId, order))
    suspend fun removeFromPlaylist(pid: Long, mediaId: String) =
        playlistDao.removeMedia(pid, mediaId)
}
