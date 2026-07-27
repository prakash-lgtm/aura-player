package com.auraplayer.app.ui.screens.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.auraplayer.app.service.AudioPlayerController
import com.auraplayer.app.service.RepeatMode
import com.auraplayer.app.ui.screens.home.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayerScreen(
    playerController: AudioPlayerController,
    onBack: () -> Unit
) {
    val currentMedia by playerController.currentMedia.collectAsStateWithLifecycle()
    val isPlaying by playerController.isPlaying.collectAsStateWithLifecycle()
    val currentPosition by playerController.currentPosition.collectAsStateWithLifecycle()
    val duration by playerController.duration.collectAsStateWithLifecycle()
    val isShuffle by playerController.isShuffle.collectAsStateWithLifecycle()
    val repeatMode by playerController.repeatMode.collectAsStateWithLifecycle()
    val speed by playerController.speed.collectAsStateWithLifecycle()
    val issue by playerController.issue.collectAsStateWithLifecycle()
    val tracks by playerController.tracks.collectAsStateWithLifecycle()
    val diagnostics by playerController.diagnostics.collectAsStateWithLifecycle()
    val timerRemaining by
        playerController.sleepTimerRemainingSeconds.collectAsStateWithLifecycle()

    var showQueueSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "album-art")
    val albumRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing)),
        label = "album-art-rotation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainer,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.KeyboardArrowDown, "Collapse player")
                }
                Spacer(Modifier.weight(1f))
                Text("Now playing", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { showDiagnostics = true }) {
                    Icon(Icons.Default.Info, "Playback details")
                }
                IconButton(onClick = { showQueueSheet = true }) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, "Open play queue")
                }
            }

            issue?.let {
                ListItem(
                    headlineContent = { Text(it.userMessage) },
                    supportingContent = { Text(it.code, fontSize = 11.sp) },
                    trailingContent = {
                        Row {
                            if (it.retryable) {
                                TextButton(onClick = playerController::retry) {
                                    Text("Try again")
                                }
                            }
                            TextButton(onClick = playerController::clearIssue) {
                                Text("Dismiss")
                            }
                        }
                    }
                )
            }

            Spacer(Modifier.height(20.dp))
            Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .rotate(if (isPlaying) albumRotation else 0f)
                ) {
                    val artwork = currentMedia?.albumArtUri
                    if (artwork != null) {
                        AsyncImage(
                            model = artwork,
                            contentDescription = "Album artwork",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Default.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(80.dp).align(Alignment.Center),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                )
            }

            Spacer(Modifier.height(28.dp))
            Text(
                text = currentMedia?.title ?: "No media selected",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = currentMedia?.artist ?: "Open a file or choose something from Library",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                currentMedia?.let { media ->
                    if (media.isLossless) {
                        AssistChip(
                            onClick = {},
                            label = { Text("Lossless source", fontSize = 10.sp) },
                            modifier = Modifier.height(28.dp)
                        )
                    }
                    if (media.format != "Unknown") {
                        SuggestionChip(
                            onClick = {},
                            label = { Text(media.format, fontSize = 10.sp) },
                            modifier = Modifier.height(28.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth()) {
                Slider(
                    value = if (duration > 0L) {
                        (currentPosition.toFloat() / duration).coerceIn(0f, 1f)
                    } else {
                        0f
                    },
                    onValueChange = {
                        if (duration > 0L) playerController.seekTo((it * duration).toLong())
                    }
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatDuration(currentPosition), fontSize = 12.sp)
                    Text(formatDuration(duration), fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = playerController::toggleShuffle) {
                    Icon(
                        Icons.Default.Shuffle,
                        "Shuffle",
                        tint = if (isShuffle) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
                IconButton(
                    onClick = playerController::skipPrevious,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.SkipPrevious, "Previous", Modifier.size(32.dp))
                }
                FloatingActionButton(
                    onClick = playerController::togglePlayPause,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(32.dp)
                    )
                }
                IconButton(
                    onClick = playerController::skipNext,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.SkipNext, "Next", Modifier.size(32.dp))
                }
                IconButton(onClick = playerController::cycleRepeat) {
                    Icon(
                        if (repeatMode == RepeatMode.ONE) {
                            Icons.Default.RepeatOne
                        } else {
                            Icons.Default.Repeat
                        },
                        "Repeat mode",
                        tint = if (repeatMode != RepeatMode.NONE) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showSpeedSheet = true }) {
                    Text("${speed}×")
                }
                TextButton(onClick = { showSleepTimer = true }) {
                    Icon(Icons.Default.Timer, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        timerRemaining?.let(::formatRemainingTime) ?: "Sleep timer"
                    )
                }
            }
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }) {
            QueueSheetContent(playerController) { showQueueSheet = false }
        }
    }
    if (showSpeedSheet) {
        ModalBottomSheet(onDismissRequest = { showSpeedSheet = false }) {
            SpeedSheetContent(speed) {
                playerController.setSpeed(it)
                showSpeedSheet = false
            }
        }
    }
    if (showSleepTimer) {
        SleepTimerDialog(
            hasActiveTimer = timerRemaining != null,
            onDismiss = { showSleepTimer = false },
            onSet = {
                playerController.setSleepTimer(it)
                showSleepTimer = false
            },
            onCancelTimer = {
                playerController.cancelSleepTimer()
                showSleepTimer = false
            }
        )
    }
    if (showDiagnostics) {
        ModalBottomSheet(onDismissRequest = { showDiagnostics = false }) {
            PlaybackDiagnosticsSheet(
                item = currentMedia,
                tracks = tracks,
                diagnostics = diagnostics,
                onDismiss = { showDiagnostics = false }
            )
        }
    }
}

@Composable
private fun QueueSheetContent(
    controller: AudioPlayerController,
    onDismiss: () -> Unit
) {
    val queue by controller.queue.collectAsStateWithLifecycle()
    val current by controller.currentMedia.collectAsStateWithLifecycle()
    Column(Modifier.padding(16.dp).navigationBarsPadding()) {
        Text("Play queue (${queue.size})", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        LazyColumn(Modifier.heightIn(max = 420.dp)) {
            items(queue.size, key = { queue[it].id }) { index ->
                val item = queue[index]
                ListItem(
                    modifier = Modifier.clickable {
                        controller.selectQueueIndex(index)
                        onDismiss()
                    },
                    headlineContent = {
                        Text(
                            item.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (item.id == current?.id) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Normal
                            }
                        )
                    },
                    supportingContent = { Text(item.artist, fontSize = 12.sp) },
                    leadingContent = {
                        Icon(
                            if (item.id == current?.id) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.Default.MusicNote
                            },
                            contentDescription = null
                        )
                    },
                    trailingContent = { Text(formatDuration(item.durationMs), fontSize = 11.sp) }
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun SpeedSheetContent(
    currentSpeed: Float,
    onSelect: (Float) -> Unit
) {
    val speeds = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)
    Column(Modifier.padding(16.dp).navigationBarsPadding()) {
        Text("Playback speed", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        speeds.forEach { speed ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(speed) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = speed == currentSpeed,
                    onClick = { onSelect(speed) }
                )
                Text("${speed}×")
            }
        }
    }
}

@Composable
private fun SleepTimerDialog(
    hasActiveTimer: Boolean,
    onDismiss: () -> Unit,
    onSet: (Int) -> Unit,
    onCancelTimer: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep timer") },
        text = {
            Column {
                listOf(5, 10, 15, 30, 45, 60, 90).forEach { minutes ->
                    TextButton(
                        onClick = { onSet(minutes) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("$minutes minutes")
                    }
                }
                if (hasActiveTimer) {
                    OutlinedButton(
                        onClick = onCancelTimer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel active timer")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun formatRemainingTime(seconds: Long): String =
    "%d:%02d".format(seconds / 60, seconds % 60)
