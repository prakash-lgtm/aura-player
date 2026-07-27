package com.auraplayer.app.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auraplayer.app.service.AudioPlayerController

@Composable
fun MiniPlayer(
    playerController: AudioPlayerController,
    onExpand: () -> Unit
) {
    val currentMedia by playerController.currentMedia.collectAsStateWithLifecycle()
    val isPlaying by playerController.isPlaying.collectAsStateWithLifecycle()
    val currentPos by playerController.currentPosition.collectAsStateWithLifecycle()
    val duration by playerController.duration.collectAsStateWithLifecycle()

    AnimatedVisibility(
        visible = currentMedia != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onExpand)
        ) {
            // Progress line
            LinearProgressIndicator(
                progress = { if (duration > 0) currentPos.toFloat() / duration else 0f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Album art
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    currentMedia?.albumArtUri?.let { uri ->
                        AsyncImage(model = uri, contentDescription = null,
                            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } ?: Icon(Icons.Default.MusicNote, null,
                        modifier = Modifier.size(22.dp).align(Alignment.Center),
                        tint = MaterialTheme.colorScheme.primary)
                }

                Spacer(Modifier.width(12.dp))

                // Title + artist
                Column(Modifier.weight(1f)) {
                    Text(
                        currentMedia?.title ?: "Nothing playing",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        currentMedia?.artist ?: "—",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                // Controls
                IconButton(onClick = { playerController.skipPrevious() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.SkipPrevious, null, modifier = Modifier.size(22.dp))
                }
                IconButton(
                    onClick = { playerController.togglePlayPause() },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        null, modifier = Modifier.size(26.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { playerController.skipNext() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.SkipNext, null, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}
