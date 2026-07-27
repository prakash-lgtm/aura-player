package com.auraplayer.app.ui.screens.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.ui.screens.home.formatDuration
import com.auraplayer.app.ui.viewmodel.LibraryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onPlayAudio: (MediaItemEntity) -> Unit,
    onPlayVideo: (MediaItemEntity) -> Unit,
    onRequestScan: () -> Unit,
    onOpenDocument: () -> Unit,
    onAddFolder: () -> Unit,
    vm: LibraryViewModel = hiltViewModel()
) {
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val filteredAudio by vm.filteredAudio.collectAsStateWithLifecycle()
    val filteredVideo by vm.filteredVideo.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val genres by vm.genres.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val folderSourceUris by vm.folderSourceUris.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    var showFolderSources by rememberSaveable { mutableStateOf(false) }
    var selectedGroup by rememberSaveable(selectedTab) { mutableStateOf<String?>(null) }
    val selectedGroupFlow = remember(selectedTab, selectedGroup) {
        val label = selectedGroup
        if (label == null) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            when (selectedTab) {
                2 -> vm.getAlbumMedia(label)
                3 -> vm.getArtistMedia(label)
                4 -> vm.getGenreMedia(label)
                5 -> vm.getFolderMedia(label)
                else -> kotlinx.coroutines.flow.flowOf(emptyList())
            }
        }
    }
    val selectedGroupItems by selectedGroupFlow.collectAsStateWithLifecycle(emptyList())

    val tabs = listOf(
        Pair("Songs", Icons.Default.MusicNote),
        Pair("Videos", Icons.Default.VideoFile),
        Pair("Albums", Icons.Default.Album),
        Pair("Artists", Icons.Default.Person),
        Pair("Genres", Icons.Default.Category),
        Pair("Folders", Icons.Default.Folder)
    )

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Library", fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = onOpenDocument) {
                            Icon(Icons.Default.FileOpen, "Open media file")
                        }
                        IconButton(onClick = { showFolderSources = true }) {
                            Icon(Icons.Default.CreateNewFolder, "Add media folder")
                        }
                        IconButton(onClick = onRequestScan) {
                            if (isRefreshing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Default.Refresh, "Scan media library")
                        }
                    }
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = vm::setSearch,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text("Search songs, artists, albums…") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { vm.setSearch("") }) {
                            Icon(Icons.Default.Close, null)
                        }
                    },
                    singleLine = true
                )
                PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
                    tabs.forEachIndexed { idx, (label, icon) ->
                        Tab(selected = selectedTab == idx, onClick = { vm.setTab(idx) },
                            text = { Text(label, fontSize = 12.sp) },
                            icon = { Icon(icon, null, Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                0 -> AudioListTab(filteredAudio, onPlayAudio, vm)
                1 -> VideoListTab(filteredVideo, onPlayVideo)
                2 -> selectedGroup?.let { label ->
                    GroupMediaTab(
                        title = label,
                        items = selectedGroupItems.filterByQuery(query),
                        onBack = { selectedGroup = null },
                        onPlayAudio = onPlayAudio,
                        onPlayVideo = onPlayVideo,
                        vm = vm
                    )
                } ?: GroupTab(albums, Icons.Default.Album) { selectedGroup = it }
                3 -> selectedGroup?.let { label ->
                    GroupMediaTab(
                        title = label,
                        items = selectedGroupItems.filterByQuery(query),
                        onBack = { selectedGroup = null },
                        onPlayAudio = onPlayAudio,
                        onPlayVideo = onPlayVideo,
                        vm = vm
                    )
                } ?: GroupTab(artists, Icons.Default.Person) { selectedGroup = it }
                4 -> selectedGroup?.let { label ->
                    GroupMediaTab(
                        title = label,
                        items = selectedGroupItems.filterByQuery(query),
                        onBack = { selectedGroup = null },
                        onPlayAudio = onPlayAudio,
                        onPlayVideo = onPlayVideo,
                        vm = vm
                    )
                } ?: GroupTab(genres, Icons.Default.Category) { selectedGroup = it }
                5 -> selectedGroup?.let { label ->
                    GroupMediaTab(
                        title = label,
                        items = selectedGroupItems.filterByQuery(query),
                        onBack = { selectedGroup = null },
                        onPlayAudio = onPlayAudio,
                        onPlayVideo = onPlayVideo,
                        vm = vm
                    )
                } ?: GroupTab(folders, Icons.Default.Folder) { selectedGroup = it }
            }
        }
    }

    if (showFolderSources) {
        AlertDialog(
            onDismissRequest = { showFolderSources = false },
            title = { Text("Media folders") },
            text = {
                if (folderSourceUris.isEmpty()) {
                    Text(
                        "No folders have been added. AuraPlayer only scans a folder " +
                            "after you select it."
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(folderSourceUris, key = { it.toString() }) { uri ->
                            ListItem(
                                headlineContent = {
                                    Text(
                                        uri.lastPathSegment ?: "Selected folder",
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingContent = {
                                    Icon(Icons.Default.Folder, contentDescription = null)
                                },
                                trailingContent = {
                                    IconButton(onClick = {
                                        vm.removeFolderSource(uri)
                                    }) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Remove folder"
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFolderSources = false
                        onAddFolder()
                    }
                ) {
                    Text("Add folder")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFolderSources = false }) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
fun AudioListTab(items: List<MediaItemEntity>, onPlay: (MediaItemEntity) -> Unit, vm: LibraryViewModel) {
    if (items.isEmpty()) {
        EmptyTab("No songs found. Tap the scan button to find your music.")
    } else {
        LazyColumn {
            items(items, key = { it.id }) { item ->
                AudioListItem(item,
                    onPlay = { onPlay(item) },
                    onFavorite = { vm.toggleFavorite(item) }
                )
            }
        }
    }
}

@Composable
fun AudioListItem(item: MediaItemEntity, onPlay: () -> Unit, onFavorite: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onPlay),
        headlineContent = {
            Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
        },
        supportingContent = {
            Text("${item.artist} • ${item.album}", maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        },
        leadingContent = {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                if (item.albumArtUri != null) {
                    AsyncImage(model = item.albumArtUri, contentDescription = null,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(Icons.Default.MusicNote, null, Modifier.size(24.dp).align(Alignment.Center),
                        tint = MaterialTheme.colorScheme.primary)
                }
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.isHiRes) Badge { Text("HiRes", fontSize = 9.sp) }
                else if (item.isLossless) Badge(containerColor = MaterialTheme.colorScheme.secondary) { Text("FLAC", fontSize = 9.sp) }
                Spacer(Modifier.width(4.dp))
                Text(formatDuration(item.durationMs), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(onClick = onFavorite, modifier = Modifier.size(32.dp)) {
                    Icon(if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        null, Modifier.size(18.dp), tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    )
    HorizontalDivider(thickness = 0.5.dp)
}

@Composable
fun VideoListTab(items: List<MediaItemEntity>, onPlay: (MediaItemEntity) -> Unit) {
    if (items.isEmpty()) {
        EmptyTab("No videos found on your device.")
    } else {
        LazyColumn {
            items(items, key = { it.id }) { item ->
                VideoListItem(item) { onPlay(item) }
            }
        }
    }
}

@Composable
fun VideoListItem(item: MediaItemEntity, onPlay: () -> Unit) {
    val progress = if (item.durationMs > 0) item.lastPositionMs.toFloat() / item.durationMs else 0f
    ListItem(
        modifier = Modifier.clickable(onClick = onPlay),
        headlineContent = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium) },
        supportingContent = {
            Column {
                Text("${item.format} • ${formatDuration(item.durationMs)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (progress > 0.01f) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp))
                }
            }
        },
        leadingContent = {
            Box(Modifier.size(72.dp, 48.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Icon(Icons.Default.VideoFile, null, Modifier.size(28.dp).align(Alignment.Center), tint = MaterialTheme.colorScheme.primary)
                if (item.width > 0) {
                    Box(Modifier.align(Alignment.BottomEnd).padding(2.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.surface.copy(0.8f)).padding(horizontal = 3.dp, vertical = 1.dp)) {
                        Text(if (item.height >= 2160) "4K" else if (item.height >= 1080) "FHD" else if (item.height >= 720) "HD" else "SD",
                            fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    )
    HorizontalDivider(thickness = 0.5.dp)
}

@Composable
fun GroupTab(items: List<String>, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: (String) -> Unit) {
    if (items.isEmpty()) {
        EmptyTab("Nothing found here yet. Scan your library first.")
    } else {
        LazyColumn {
            items(items, key = { it }) { label ->
                ListItem(
                    modifier = Modifier.clickable { onClick(label) },
                    headlineContent = { Text(label, fontWeight = FontWeight.Medium) },
                    leadingContent = {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer)) {
                            Icon(icon, null, Modifier.size(20.dp).align(Alignment.Center), tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    trailingContent = { Icon(Icons.Default.ChevronRight, null) }
                )
                HorizontalDivider(thickness = 0.5.dp)
            }
        }
    }
}

@Composable
private fun GroupMediaTab(
    title: String,
    items: List<MediaItemEntity>,
    onBack: () -> Unit,
    onPlayAudio: (MediaItemEntity) -> Unit,
    onPlayVideo: (MediaItemEntity) -> Unit,
    vm: LibraryViewModel
) {
    Column(Modifier.fillMaxSize()) {
        ListItem(
            headlineContent = {
                Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1)
            },
            supportingContent = { Text("${items.size} media item(s)") },
            leadingContent = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to groups")
                }
            }
        )
        HorizontalDivider()
        if (items.isEmpty()) {
            EmptyTab("No available media remains in this group.")
        } else {
            LazyColumn {
                items(items, key = { it.id }) { item ->
                    if (item.isVideo) {
                        VideoListItem(item) { onPlayVideo(item) }
                    } else {
                        AudioListItem(
                            item = item,
                            onPlay = { onPlayAudio(item) },
                            onFavorite = { vm.toggleFavorite(item) }
                        )
                    }
                }
            }
        }
    }
}

private fun List<MediaItemEntity>.filterByQuery(query: String): List<MediaItemEntity> {
    if (query.isBlank()) return this
    return filter { item ->
        item.title.contains(query, ignoreCase = true) ||
            item.artist.contains(query, ignoreCase = true) ||
            item.album.contains(query, ignoreCase = true) ||
            item.folderName.contains(query, ignoreCase = true)
    }
}

@Composable
fun EmptyTab(msg: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Icon(Icons.Default.SearchOff, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.4f))
            Spacer(Modifier.height(12.dp))
            Text(msg, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        }
    }
}
