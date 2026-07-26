package com.auraplayer.app.ui.screens.player

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.service.AudioPlayerController
import com.auraplayer.app.service.RepeatMode
import com.auraplayer.app.ui.screens.home.formatDuration
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayerScreen(
    playerController: AudioPlayerController,
    onBack: () -> Unit
) {
    val currentMedia by playerController.currentMedia.collectAsState()
    val isPlaying by playerController.isPlaying.collectAsState()
    val currentPos by playerController.currentPosition.collectAsState()
    val duration by playerController.duration.collectAsState()
    val isShuffle by playerController.isShuffle.collectAsState()
    val repeatMode by playerController.repeatMode.collectAsState()
    val speed by playerController.speed.collectAsState()

    var showEqSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }

    // Vinyl rotation animation
    val infiniteTransition = rememberInfiniteTransition(label = "vinyl")
    val vinylRotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(12000, easing = LinearEasing)),
        label = "vinyl_rotate"
    )

    Box(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(
                MaterialTheme.colorScheme.surfaceContainer,
                MaterialTheme.colorScheme.surface
            )))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.KeyboardArrowDown, null) }
                Spacer(Modifier.weight(1f))
                Text("Now Playing", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { showQueueSheet = true }) { Icon(Icons.Default.QueueMusic, null) }
            }

            Spacer(Modifier.height(24.dp))

            // Album Art (vinyl disc effect)
            Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                // Vinyl disc
                Box(
                    Modifier.size(260.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .rotate(if (isPlaying) vinylRotation else vinylRotation)
                ) {
                    currentMedia?.albumArtUri?.let { uri ->
                        AsyncImage(model = uri, contentDescription = null,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop)
                    } ?: Icon(Icons.Default.MusicNote, null, Modifier.size(80.dp).align(Alignment.Center),
                        tint = MaterialTheme.colorScheme.primary)
                }
                // Center hole
                Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface))
                Box(Modifier.size(12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(0.4f)))
            }

            Spacer(Modifier.height(32.dp))

            // Title & Artist
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    currentMedia?.title ?: "No song selected",
                    fontWeight = FontWeight.Bold, fontSize = 20.sp,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    currentMedia?.artist ?: "—",
                    fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                // HiRes / Lossless badge
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    currentMedia?.let { m ->
                        if (m.isHiRes) AssistChip(onClick = {}, label = { Text("Hi-Res", fontSize = 10.sp) }, modifier = Modifier.height(24.dp))
                        else if (m.isLossless) AssistChip(onClick = {}, label = { Text("Lossless", fontSize = 10.sp) }, modifier = Modifier.height(24.dp))
                        if (m.format.isNotEmpty()) SuggestionChip(onClick = {}, label = { Text(m.format, fontSize = 10.sp) }, modifier = Modifier.height(24.dp))
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Seek bar
            Column(Modifier.fillMaxWidth()) {
                Slider(
                    value = if (duration > 0) currentPos.toFloat() / duration else 0f,
                    onValueChange = { playerController.seekTo((it * duration).toLong()) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatDuration(currentPos), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatDuration(duration), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Main controls
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                // Shuffle
                IconButton(onClick = { playerController.toggleShuffle() }) {
                    Icon(Icons.Default.Shuffle, null,
                        tint = if (isShuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
                // Previous
                IconButton(onClick = { playerController.skipPrevious() }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.SkipPrevious, null, modifier = Modifier.size(32.dp))
                }
                // Play / Pause
                FloatingActionButton(
                    onClick = { playerController.togglePlayPause() },
                    modifier = Modifier.size(64.dp),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                // Next
                IconButton(onClick = { playerController.skipNext() }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.SkipNext, null, modifier = Modifier.size(32.dp))
                }
                // Repeat
                IconButton(onClick = { playerController.cycleRepeat() }) {
                    Icon(
                        when (repeatMode) {
                            RepeatMode.ONE -> Icons.Default.RepeatOne
                            else -> Icons.Default.Repeat
                        },
                        null,
                        tint = if (repeatMode != RepeatMode.NONE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Secondary controls
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showEqSheet = true }) {
                    Icon(Icons.Default.Equalizer, null, tint = MaterialTheme.colorScheme.primary)
                }
                TextButton(onClick = { showSpeedSheet = true }) {
                    Text("${speed}×", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                IconButton(onClick = { showSleepTimer = true }) {
                    Icon(Icons.Default.Timer, null)
                }
                IconButton(onClick = { /* lyrics */ }) {
                    Icon(Icons.Default.Lyrics, null)
                }
            }
        }
    }

    // Equalizer Bottom Sheet
    if (showEqSheet) {
        ModalBottomSheet(onDismissRequest = { showEqSheet = false }) {
            EqualizerSheetContent(playerController)
        }
    }

    // Queue Bottom Sheet
    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }) {
            QueueSheetContent(playerController) { showQueueSheet = false }
        }
    }

    // Speed Bottom Sheet
    if (showSpeedSheet) {
        ModalBottomSheet(onDismissRequest = { showSpeedSheet = false }) {
            SpeedSheetContent(speed) { s ->
                playerController.setSpeed(s)
                showSpeedSheet = false
            }
        }
    }

    // Sleep Timer
    if (showSleepTimer) {
        SleepTimerDialog(onDismiss = { showSleepTimer = false }, onSet = { showSleepTimer = false })
    }
}

@Composable
fun EqualizerSheetContent(controller: AudioPlayerController) {
    val bandLevels by controller.bandLevels.collectAsState()
    val bands = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    var bassBoost by remember { mutableStateOf(0f) }
    var virtualizer by remember { mutableStateOf(0f) }

    Column(Modifier.padding(16.dp).navigationBarsPadding()) {
        Text("Equalizer", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(16.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            bands.forEachIndexed { idx, label ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("+${bandLevels.getOrElse(idx){0} / 100}dB", fontSize = 10.sp)
                    Slider(
                        value = bandLevels.getOrElse(idx) { 0 }.toFloat(),
                        onValueChange = { controller.setBandLevel(idx.toShort(), it.toInt().toShort()) },
                        valueRange = -1500f..1500f,
                        modifier = Modifier.height(120.dp).width(40.dp),
                        steps = 29
                    )
                    Text(label, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Bass Boost", fontWeight = FontWeight.Medium)
        Slider(value = bassBoost, onValueChange = { bassBoost = it; controller.setBassBoostStrength((it * 1000).toInt().toShort()) }, valueRange = 0f..1f)
        Text("Virtualizer (Surround)", fontWeight = FontWeight.Medium)
        Slider(value = virtualizer, onValueChange = { virtualizer = it; controller.setVirtualizerStrength((it * 1000).toInt().toShort()) }, valueRange = 0f..1f)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun QueueSheetContent(controller: AudioPlayerController, onDismiss: () -> Unit) {
    val queue by controller.queue.collectAsState()
    val current by controller.currentMedia.collectAsState()

    Column(Modifier.padding(16.dp)) {
        Text("Play Queue (${queue.size} songs)", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.heightIn(max = 400.dp)) {
            items(queue, key = { it.id }) { item ->
                ListItem(
                    modifier = Modifier.clickable { controller.playItem(item); onDismiss() },
                    headlineContent = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontWeight = if (item.id == current?.id) FontWeight.Bold else FontWeight.Normal,
                        color = if (item.id == current?.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) },
                    supportingContent = { Text(item.artist, fontSize = 12.sp) },
                    leadingContent = {
                        if (item.id == current?.id) Icon(Icons.Default.VolumeUp, null, tint = MaterialTheme.colorScheme.primary)
                        else Icon(Icons.Default.MusicNote, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    trailingContent = { Text(formatDuration(item.durationMs), fontSize = 11.sp) }
                )
                HorizontalDivider(thickness = 0.5.dp)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun SpeedSheetContent(currentSpeed: Float, onSelect: (Float) -> Unit) {
    val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
    Column(Modifier.padding(16.dp).navigationBarsPadding()) {
        Text("Playback Speed", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        speeds.forEach { s ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onSelect(s) }.padding(vertical = 12.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = s == currentSpeed, onClick = { onSelect(s) })
                Spacer(Modifier.width(8.dp))
                Text("${s}×", fontWeight = if (s == currentSpeed) FontWeight.Bold else FontWeight.Normal,
                    color = if (s == currentSpeed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SleepTimerDialog(onDismiss: () -> Unit, onSet: (Int) -> Unit) {
    val options = listOf(5, 10, 15, 20, 30, 45, 60, 90, 120)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep Timer") },
        text = {
            Column {
                options.forEach { mins ->
                    TextButton(onClick = { onSet(mins); onDismiss() }, Modifier.fillMaxWidth()) {
                        Text("$mins minutes")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
