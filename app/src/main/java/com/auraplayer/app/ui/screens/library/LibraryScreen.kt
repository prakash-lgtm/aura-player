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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.ui.screens.home.formatDuration
import com.auraplayer.app.ui.viewmodel.LibraryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onPlayAudio: (MediaItemEntity) -> Unit,
    onPlayVideo: (MediaItemEntity) -> Unit,
    vm: LibraryViewModel = hiltViewModel()
) {
    val query by vm.searchQuery.collectAsState()
    val selectedTab by vm.selectedTab.collectAsState()
    val filteredAudio by vm.filteredAudio.collectAsState()
    val filteredVideo by vm.filteredVideo.collectAsState()
    val albums by vm.albums.collectAsState()
    val artists by vm.artists.collectAsState()
    val genres by vm.genres.collectAsState()
    val folders by vm.folders.collectAsState()
    val isRefreshing by vm.isRefreshing.collectAsState()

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
                        IconButton(onClick = { vm.refresh() }) {
                            if (isRefreshing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Default.Refresh, "Scan")
                        }
                    }
                )
                SearchBar(
                    query = query,
                    onQueryChange = { vm.setSearch(it) },
                    onSearch = {},
                    active = false,
                    onActiveChange = {},
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text("Search songs, artists, albums…") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { vm.setSearch("") }) {
                            Icon(Icons.Default.Close, null)
                        }
                    }
                ) {}
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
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
                2 -> GroupTab(albums, Icons.Default.Album) {}
                3 -> GroupTab(artists, Icons.Default.Person) {}
                4 -> GroupTab(genres, Icons.Default.Category) {}
                5 -> GroupTab(folders, Icons.Default.Folder) {}
            }
        }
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
fun EmptyTab(msg: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Icon(Icons.Default.SearchOff, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.4f))
            Spacer(Modifier.height(12.dp))
            Text(msg, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        }
    }
}
