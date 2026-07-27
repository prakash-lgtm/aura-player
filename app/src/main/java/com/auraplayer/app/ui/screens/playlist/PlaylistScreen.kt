package com.auraplayer.app.ui.screens.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.data.local.entity.PlaylistEntity
import com.auraplayer.app.ui.screens.home.formatDuration
import com.auraplayer.app.ui.viewmodel.LibraryViewModel

enum class PlaylistTab { ALL, DETAIL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    onPlayPlaylist: (List<MediaItemEntity>) -> Unit,
    onPlaySong: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    vm: LibraryViewModel = hiltViewModel()
) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val allAudio by vm.allAudio.collectAsStateWithLifecycle()

    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<PlaylistEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

    // Opened playlist detail
    var openedPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var showAddSongDialog by remember { mutableStateOf(false) }

    // ── Playlist detail view ──────────────────────────────────────────────
    if (openedPlaylist != null) {
        val pl = openedPlaylist!!
        val playlistSongs by vm.getPlaylistSongs(pl.playlistId)
            .collectAsStateWithLifecycle(emptyList())

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(pl.name, fontWeight = FontWeight.Bold)
                            Text("${playlistSongs.size} songs", fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { openedPlaylist = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                        }
                    },
                    actions = {
                        if (playlistSongs.isNotEmpty()) {
                            IconButton(onClick = { onPlayPlaylist(playlistSongs) }) {
                                Icon(Icons.Default.PlayArrow, null, tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { vm.shuffleAndPlay(playlistSongs, onPlayPlaylist) }) {
                                Icon(Icons.Default.Shuffle, null)
                            }
                        }
                        IconButton(onClick = { showAddSongDialog = true }) {
                            Icon(
                                Icons.AutoMirrored.Filled.PlaylistAdd,
                                "Add songs"
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { showAddSongDialog = true }) {
                    Icon(Icons.Default.Add, null)
                }
            }
        ) { padding ->
            if (playlistSongs.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                        Icon(Icons.Default.MusicNote, null, Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.3f))
                        Spacer(Modifier.height(12.dp))
                        Text("No songs yet", fontWeight = FontWeight.SemiBold)
                        Text("Tap + to add songs to this playlist",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
            } else {
                LazyColumn(contentPadding = padding) {
                    itemsIndexed(playlistSongs, key = { _, song -> song.id }) { _, song ->
                        PlaylistSongItem(
                            song = song,
                            onPlay = { onPlaySong(song, playlistSongs) },
                            onRemove = { vm.removeFromPlaylist(pl.playlistId, song.id) }
                        )
                    }
                }
            }
        }

        // ── Add Songs Dialog ──────────────────────────────────────────────
        if (showAddSongDialog) {
            val addedIds = remember(playlistSongs) { playlistSongs.map { it.id }.toSet() }
            var searchQuery by remember { mutableStateOf("") }
            val filtered = remember(allAudio, searchQuery) {
                if (searchQuery.isBlank()) allAudio
                else allAudio.filter { it.title.contains(searchQuery, true) || it.artist.contains(searchQuery, true) }
            }

            AlertDialog(
                onDismissRequest = { showAddSongDialog = false },
                title = { Text("Add Songs to \"${pl.name}\"") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = searchQuery, onValueChange = { searchQuery = it },
                            label = { Text("Search") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                            items(filtered, key = { it.id }) { song ->
                                val alreadyAdded = song.id in addedIds
                                ListItem(
                                    modifier = Modifier.clickable(enabled = !alreadyAdded) {
                                        vm.addToPlaylist(pl.playlistId, song.id)
                                    },
                                    headlineContent = {
                                        Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            color = if (alreadyAdded) MaterialTheme.colorScheme.onSurfaceVariant
                                                    else MaterialTheme.colorScheme.onSurface)
                                    },
                                    supportingContent = {
                                        Text("${song.artist} • ${formatDuration(song.durationMs)}", fontSize = 11.sp)
                                    },
                                    leadingContent = {
                                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)) {
                                            song.albumArtUri?.let { uri ->
                                                AsyncImage(model = uri, contentDescription = null,
                                                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                            } ?: Icon(Icons.Default.MusicNote, null,
                                                Modifier.size(20.dp).align(Alignment.Center),
                                                tint = MaterialTheme.colorScheme.primary)
                                        }
                                    },
                                    trailingContent = {
                                        if (alreadyAdded)
                                            Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                                        else
                                            Icon(Icons.Default.AddCircleOutline, null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                )
                                HorizontalDivider(thickness = 0.5.dp)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { showAddSongDialog = false }) { Text("Done") }
                }
            )
        }
        return
    }

    // ── All Playlists View ────────────────────────────────────────────────
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Playlists", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showCreate = true }) { Icon(Icons.Default.Add, null) }
                }
            )
        }
    ) { padding ->
        LazyColumn(contentPadding = padding) {
            items(playlists, key = { it.playlistId }) { pl ->
                PlaylistItem(
                    playlist = pl,
                    onOpen = { openedPlaylist = pl },
                    onRename = { renameTarget = pl; renameText = pl.name },
                    onDelete = { vm.deletePlaylist(pl) }
                )
            }
            if (playlists.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.AutoMirrored.Filled.QueueMusic,
                                null,
                                Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.3f))
                            Spacer(Modifier.height(12.dp))
                            Text("No playlists yet", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                            Text("Tap + to create one", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    // Create dialog
    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false; newName = "" },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it },
                    label = { Text("Playlist name") }, singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        vm.createPlaylist(newName.trim())
                        showCreate = false; newName = ""
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    // Rename dialog
    renameTarget?.let { pl ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Playlist") },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    if (renameText.isNotBlank()) { vm.renamePlaylist(pl, renameText.trim()); renameTarget = null }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun PlaylistSongItem(song: MediaItemEntity, onPlay: () -> Unit, onRemove: () -> Unit) {
    var showMenu by remember { mutableStateOf(false) }
    ListItem(
        modifier = Modifier.clickable(onClick = onPlay),
        headlineContent = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium) },
        supportingContent = {
            Text("${song.artist} • ${formatDuration(song.durationMs)}", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        leadingContent = {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                song.albumArtUri?.let { uri ->
                    AsyncImage(model = uri, contentDescription = null,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } ?: Icon(Icons.Default.MusicNote, null, Modifier.size(22.dp).align(Alignment.Center),
                    tint = MaterialTheme.colorScheme.primary)
            }
        },
        trailingContent = {
            Box {
                IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.MoreVert, null) }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(text = { Text("Play") }, onClick = { showMenu = false; onPlay() },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, null) })
                    DropdownMenuItem(text = { Text("Remove from playlist") }, onClick = { showMenu = false; onRemove() },
                        leadingIcon = { Icon(Icons.Default.RemoveCircleOutline, null) })
                }
            }
        }
    )
    HorizontalDivider(thickness = 0.5.dp)
}

@Composable
fun PlaylistItem(
    playlist: PlaylistEntity,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val createdDate = remember(playlist.createdDateMs, configuration) {
        android.text.format.DateFormat.getMediumDateFormat(context)
            .format(java.util.Date(playlist.createdDateMs))
    }
    ListItem(
        modifier = Modifier.clickable(onClick = onOpen),
        headlineContent = { Text(playlist.name, fontWeight = FontWeight.Medium) },
        supportingContent = {
            Text("Created $createdDate")
        },
        leadingContent = {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer)) {
                Icon(
                    Icons.AutoMirrored.Filled.PlaylistPlay,
                    null,
                    Modifier.size(28.dp).align(Alignment.Center),
                    tint = MaterialTheme.colorScheme.primary)
            }
        },
        trailingContent = {
            Box {
                IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.MoreVert, null) }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(text = { Text("Play") }, onClick = { showMenu = false; onOpen() },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, null) })
                    DropdownMenuItem(text = { Text("Rename") }, onClick = { showMenu = false; onRename() },
                        leadingIcon = { Icon(Icons.Default.Edit, null) })
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { showMenu = false; onDelete() },
                        leadingIcon = { Icon(Icons.Default.Delete, null) })
                }
            }
        }
    )
    HorizontalDivider(thickness = 0.5.dp)
}
