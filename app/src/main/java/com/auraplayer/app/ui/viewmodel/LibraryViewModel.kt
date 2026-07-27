package com.auraplayer.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.data.local.entity.PlaylistEntity
import com.auraplayer.app.data.repository.MediaRepository
import com.auraplayer.app.data.scanner.MediaScanRequest
import com.auraplayer.app.service.AudioPlayerController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repo: MediaRepository,
    val playerController: AudioPlayerController
) : ViewModel() {

    // Search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Tabs
    private val _selectedTab = MutableStateFlow(0) // 0=Songs,1=Videos,2=Albums,3=Artists,4=Genres,5=Folders
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // Library data
    val allAudio: StateFlow<List<MediaItemEntity>> = repo.getAllAudio()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allVideo: StateFlow<List<MediaItemEntity>> = repo.getAllVideo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<MediaItemEntity>> = repo.getFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<MediaItemEntity>> = repo.getRecentlyPlayed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mostPlayed: StateFlow<List<MediaItemEntity>> = repo.getMostPlayed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyAdded: StateFlow<List<MediaItemEntity>> = repo.getRecentlyAdded()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueWatching: StateFlow<List<MediaItemEntity>> = repo.getContinueWatching()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<String>> = repo.getAllAlbums()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<String>> = repo.getAllArtists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<String>> = repo.getAllGenres()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<String>> = repo.getAllFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = repo.getAllPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folderSourceUris: StateFlow<List<Uri>> = repo.getFolderSources()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Filtered songs based on search query
    val filteredAudio: StateFlow<List<MediaItemEntity>> = combine(_searchQuery, allAudio) { q, list ->
        if (q.isBlank()) list
        else list.filter {
            it.title.contains(q, true) ||
                it.artist.contains(q, true) ||
                it.album.contains(q, true) ||
                it.folderName.contains(q, true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredVideo: StateFlow<List<MediaItemEntity>> = combine(_searchQuery, allVideo) { q, list ->
        if (q.isBlank()) list
        else list.filter {
            it.title.contains(q, true) || it.folderName.contains(q, true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Loading
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // Toast messages
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setSearch(q: String) { _searchQuery.value = q }
    fun setTab(idx: Int) { _selectedTab.value = idx }

    fun refresh(includeAudio: Boolean, includeVideo: Boolean) {
        if (!includeAudio && !includeVideo && folderSourceUris.value.isEmpty()) {
            _message.value = "Choose library access or open individual media files."
            return
        }
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                val result = repo.refreshLibrary(
                    MediaScanRequest(
                        includeAudio = includeAudio,
                        includeVideo = includeVideo
                    )
                )
                _message.value = buildString {
                    append("Library scan found ${result.items.size} items")
                    if (result.warnings.isNotEmpty()) {
                        append(" with ${result.warnings.size} source warnings")
                    }
                    append(".")
                }
            } catch (_: SecurityException) {
                _message.value = "Media access was revoked. Grant access and try again."
            } catch (_: Exception) {
                _message.value = "The library scan could not be completed."
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun addDocument(
        uri: Uri,
        onAdded: (MediaItemEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val added = repo.addDocument(uri)
                _message.value = if (added != null) {
                    onAdded(added)
                    "${added.title} was added to the library."
                } else {
                    "This document is not available."
                }
            } catch (_: SecurityException) {
                _message.value = "AuraPlayer no longer has access to that document."
            } catch (_: Exception) {
                _message.value = "The selected document could not be added."
            }
        }
    }

    fun addFolderSource(
        uri: Uri,
        includeAudio: Boolean,
        includeVideo: Boolean
    ) {
        viewModelScope.launch {
            try {
                repo.addFolderSource(uri)
                _message.value = "Folder added. Scanning its media now."
                refresh(includeAudio, includeVideo)
            } catch (_: SecurityException) {
                _message.value = "AuraPlayer could not keep access to that folder."
            } catch (_: Exception) {
                _message.value = "The selected folder could not be added."
            }
        }
    }

    fun removeFolderSource(uri: Uri) {
        viewModelScope.launch {
            repo.removeFolderSource(uri)
            _message.value = "Folder removed from the library."
        }
    }

    fun loadMedia(
        id: String,
        onLoaded: (MediaItemEntity?) -> Unit
    ) {
        viewModelScope.launch {
            onLoaded(repo.getById(id))
        }
    }

    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch { repo.setFavorite(item.id, !item.isFavorite) }
    }

    fun createPlaylist(name: String) {
        val safeName = name.trim().take(MAX_PLAYLIST_NAME_LENGTH)
        if (safeName.isBlank()) {
            _message.value = "Enter a playlist name."
            return
        }
        viewModelScope.launch {
            repo.createPlaylist(safeName)
            _message.value = "Playlist '$safeName' created"
        }
    }

    fun renamePlaylist(pl: PlaylistEntity, newName: String) {
        val safeName = newName.trim().take(MAX_PLAYLIST_NAME_LENGTH)
        if (safeName.isBlank()) {
            _message.value = "Enter a playlist name."
            return
        }
        viewModelScope.launch { repo.renamePlaylist(pl.copy(name = safeName)) }
    }

    fun deletePlaylist(pl: PlaylistEntity) {
        viewModelScope.launch { repo.deletePlaylist(pl) }
    }

    fun addToPlaylist(pid: Long, mediaId: String) {
        viewModelScope.launch {
            _message.value = if (repo.addToPlaylist(pid, mediaId)) {
                "Added to playlist."
            } else {
                "This item is already in the playlist."
            }
        }
    }

    fun removeFromPlaylist(pid: Long, mediaId: String) {
        viewModelScope.launch { repo.removeFromPlaylist(pid, mediaId) }
    }

    fun getPlaylistSongs(pid: Long): kotlinx.coroutines.flow.Flow<List<MediaItemEntity>> =
        repo.getPlaylistMedia(pid)

    fun getAlbumMedia(album: String): Flow<List<MediaItemEntity>> =
        repo.getByAlbum(album)

    fun getArtistMedia(artist: String): Flow<List<MediaItemEntity>> =
        repo.getByArtist(artist)

    fun getGenreMedia(genre: String): Flow<List<MediaItemEntity>> =
        repo.getByGenre(genre)

    fun getFolderMedia(folder: String): Flow<List<MediaItemEntity>> =
        repo.getByFolder(folder)

    fun shuffleAndPlay(songs: List<MediaItemEntity>, onPlay: (List<MediaItemEntity>) -> Unit) {
        val shuffled = songs.shuffled()
        onPlay(shuffled)
    }

    fun updateProgress(id: String, posMs: Long) {
        viewModelScope.launch { repo.updateProgress(id, posMs) }
    }

    fun dismissMessage() { _message.value = null }

    companion object {
        private const val MAX_PLAYLIST_NAME_LENGTH = 100
    }
}
