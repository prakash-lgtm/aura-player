package com.auraplayer.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.data.local.entity.PlaylistEntity
import com.auraplayer.app.data.repository.MediaRepository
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

    // Filtered songs based on search query
    val filteredAudio: StateFlow<List<MediaItemEntity>> = combine(_searchQuery, allAudio) { q, list ->
        if (q.isBlank()) list
        else list.filter { it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredVideo: StateFlow<List<MediaItemEntity>> = combine(_searchQuery, allVideo) { q, list ->
        if (q.isBlank()) list
        else list.filter { it.title.contains(q, true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Loading
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // Toast messages
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setSearch(q: String) { _searchQuery.value = q }
    fun setTab(idx: Int) { _selectedTab.value = idx }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try { repo.refreshLibrary() } catch (e: Exception) {
                _message.value = "Scan failed: ${e.message}"
            }
            _isRefreshing.value = false
        }
    }

    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch { repo.setFavorite(item.id, !item.isFavorite) }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch { repo.createPlaylist(name); _message.value = "Playlist '$name' created" }
    }

    fun renamePlaylist(pl: PlaylistEntity, newName: String) {
        viewModelScope.launch { repo.renamePlaylist(pl.copy(name = newName)) }
    }

    fun deletePlaylist(pl: PlaylistEntity) {
        viewModelScope.launch { repo.deletePlaylist(pl) }
    }

    fun addToPlaylist(pid: Long, mediaId: String, order: Int) {
        viewModelScope.launch { repo.addToPlaylist(pid, mediaId, order) }
    }

    fun removeFromPlaylist(pid: Long, mediaId: String) {
        viewModelScope.launch { repo.removeFromPlaylist(pid, mediaId) }
    }

    fun getPlaylistSongs(pid: Long): kotlinx.coroutines.flow.Flow<List<MediaItemEntity>> =
        repo.getPlaylistMedia(pid)

    fun shuffleAndPlay(songs: List<MediaItemEntity>, onPlay: (List<MediaItemEntity>) -> Unit) {
        val shuffled = songs.shuffled()
        onPlay(shuffled)
    }

    fun updateProgress(id: String, posMs: Long) {
        viewModelScope.launch { repo.updateProgress(id, posMs) }
    }

    fun dismissMessage() { _message.value = null }
}
