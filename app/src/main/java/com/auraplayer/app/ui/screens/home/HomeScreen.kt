package com.auraplayer.app.ui.screens.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.ui.viewmodel.LibraryViewModel
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onPlayAudio: (MediaItemEntity) -> Unit,
    onPlayVideo: (MediaItemEntity) -> Unit,
    onNavigateToLibrary: () -> Unit,
    onRequestScan: () -> Unit,
    vm: LibraryViewModel = hiltViewModel()
) {
    val recentlyPlayed by vm.recentlyPlayed.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val recentlyAdded by vm.recentlyAdded.collectAsStateWithLifecycle()
    val mostPlayed by vm.mostPlayed.collectAsStateWithLifecycle()
    val continueWatching by vm.continueWatching.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.GraphicEq, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("AuraPlayer", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    }
                },
                actions = {
                    if (isRefreshing) {
                        CircularProgressIndicator(Modifier.size(24.dp).padding(end = 8.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = onRequestScan) {
                            Icon(Icons.Default.Refresh, "Scan media library")
                        }
                    }
                    IconButton(onClick = onNavigateToLibrary) { Icon(Icons.Default.Search, null) }
                }
            )
        }
    ) { padding ->
        LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxSize()) {

            // Continue Watching
            if (continueWatching.isNotEmpty()) {
                item {
                    AnimatedSectionHeader("Continue Watching", Icons.Default.PlayCircle)
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(continueWatching.take(10)) { item ->
                            AnimatedCard { ContinueWatchingCard(item) { if (item.isVideo) onPlayVideo(item) else onPlayAudio(item) } }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            // Recently Played
            if (recentlyPlayed.isNotEmpty()) {
                item {
                    AnimatedSectionHeader("Recently Played", Icons.Default.History)
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentlyPlayed.take(15)) { item ->
                            AnimatedCard { MediaCard(item) { if (item.isVideo) onPlayVideo(item) else onPlayAudio(item) } }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            // Favorites
            if (favorites.isNotEmpty()) {
                item {
                    AnimatedSectionHeader("Favorites", Icons.Default.Favorite)
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(favorites.take(15)) { item ->
                            AnimatedCard { MediaCard(item) { if (item.isVideo) onPlayVideo(item) else onPlayAudio(item) } }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            // Recently Added
            if (recentlyAdded.isNotEmpty()) {
                item {
                    AnimatedSectionHeader("Recently Added", Icons.Default.NewReleases)
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentlyAdded.take(15)) { item ->
                            AnimatedCard { MediaCard(item) { if (item.isVideo) onPlayVideo(item) else onPlayAudio(item) } }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            // Most Played
            if (mostPlayed.isNotEmpty()) {
                item {
                    AnimatedSectionHeader(
                        "Most Played",
                        Icons.AutoMirrored.Filled.TrendingUp
                    )
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(mostPlayed.take(15)) { item ->
                            AnimatedCard { MediaCard(item) { if (item.isVideo) onPlayVideo(item) else onPlayAudio(item) } }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            if (recentlyPlayed.isEmpty() && mostPlayed.isEmpty() && favorites.isEmpty() && recentlyAdded.isEmpty()) {
                item { EmptyHomeState(isRefreshing, onRequestScan) }
            }
        }
    }
}

// ── Animated Section Header with slide-in animation ──────────────────────────
@Composable
fun AnimatedSectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(300)) + slideInHorizontally(tween(300, easing = EaseOut)) { -40 }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
    }
}

// Keep old name for backward compat
@Composable
fun SectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    AnimatedSectionHeader(title, icon)
}

// ── Wrapper adding press-scale spring animation to any card ──────────────────
@Composable
fun AnimatedCard(content: @Composable () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "card_scale"
    )
    Box(
        Modifier
            .scale(scale)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false }
                )
            }
    ) { content() }
}

// ── Media Card with crossfade image and shimmer placeholder ──────────────────
@Composable
fun MediaCard(item: MediaItemEntity, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.width(140.dp).shadow(6.dp, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            Box(
                Modifier.fillMaxWidth().height(100.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (item.albumArtUri != null) {
                    // CrossFade image load for smooth appearance
                    SubcomposeAsyncImage(
                        model = item.albumArtUri,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        loading = {
                            ShimmerBox(Modifier.fillMaxSize())
                        },
                        success = { state ->
                            androidx.compose.animation.Crossfade(
                                targetState = state.painter,
                                animationSpec = tween(300),
                                label = "art_crossfade"
                            ) { painter ->
                                androidx.compose.foundation.Image(
                                    painter = painter,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    )
                } else {
                    Icon(
                        if (item.isVideo) Icons.Default.VideoFile else Icons.Default.MusicNote,
                        null,
                        modifier = Modifier.size(40.dp).align(Alignment.Center),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Badge overlay
                if (item.isHiRes || item.isLossless) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (item.isHiRes) Color(0xFFFFD700) else Color(0xFF00C853))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(if (item.isHiRes) "HiRes" else "FLAC", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                }

                // Bottom gradient
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.55f))))
                )
            }
            Column(Modifier.padding(8.dp)) {
                Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text(item.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatDuration(item.durationMs), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ── Continue Watching Card ────────────────────────────────────────────────────
@Composable
fun ContinueWatchingCard(item: MediaItemEntity, onClick: () -> Unit) {
    val progress = if (item.durationMs > 0) item.lastPositionMs.toFloat() / item.durationMs else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(600, easing = EaseOutCubic),
        label = "progress_anim"
    )
    Card(
        onClick = onClick,
        modifier = Modifier.width(200.dp).shadow(6.dp, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(110.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Icon(Icons.Default.VideoFile, null,
                    modifier = Modifier.size(48.dp).align(Alignment.Center),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp)
                )
                Box(Modifier.align(Alignment.Center).clip(CircleShape).background(Color.Black.copy(0.5f)).padding(6.dp)) {
                    Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
            Column(Modifier.padding(8.dp)) {
                Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text("${formatDuration(item.lastPositionMs)} / ${formatDuration(item.durationMs)}",
                    fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ── Shimmer loading placeholder ───────────────────────────────────────────────
@Composable
fun ShimmerBox(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val shimmerX by infiniteTransition.animateFloat(
        initialValue = -1f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer_x"
    )
    val brush = Brush.horizontalGradient(
        colors = listOf(
            Color.White.copy(0.04f),
            Color.White.copy(0.12f),
            Color.White.copy(0.04f)
        ),
        startX = shimmerX * 300f,
        endX = (shimmerX + 1f) * 300f
    )
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(modifier.background(brush))
    }
}

// ── Empty state ───────────────────────────────────────────────────────────────
@Composable
fun EmptyHomeState(isRefreshing: Boolean, onRefresh: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(500)) + scaleIn(tween(500, easing = EaseOut), 0.85f)) {
        Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Default.MusicNote, null, modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary.copy(0.4f))
            Spacer(Modifier.height(16.dp))
            Text("Your library is empty", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            Text("Tap refresh to scan your device for media files", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Spacer(Modifier.height(24.dp))
            Button(onClick = onRefresh, enabled = !isRefreshing) {
                if (isRefreshing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Icon(Icons.Default.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text(if (isRefreshing) "Scanning..." else "Scan Library")
            }
        }
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0) return "0:00"
    val h = TimeUnit.MILLISECONDS.toHours(ms)
    val m = TimeUnit.MILLISECONDS.toMinutes(ms) % 60
    val s = TimeUnit.MILLISECONDS.toSeconds(ms) % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
