@file:androidx.annotation.OptIn(
    androidx.media3.common.util.UnstableApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.auraplayer.app.ui.screens.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.util.Rational
import android.view.View
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.Tracks
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.service.AudioPlayerController
import com.auraplayer.app.ui.screens.home.formatDuration
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerScreen(
    item: MediaItemEntity,
    playerController: AudioPlayerController,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val player by playerController.player.collectAsStateWithLifecycle()
    val isPlaying by playerController.isPlaying.collectAsStateWithLifecycle()
    val currentPosition by playerController.currentPosition.collectAsStateWithLifecycle()
    val duration by playerController.duration.collectAsStateWithLifecycle()
    val speed by playerController.speed.collectAsStateWithLifecycle()
    val tracks by playerController.tracks.collectAsStateWithLifecycle()
    val issue by playerController.issue.collectAsStateWithLifecycle()
    val diagnostics by playerController.diagnostics.collectAsStateWithLifecycle()

    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var isLocked by rememberSaveable { mutableStateOf(false) }
    var resizeMode by rememberSaveable {
        mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT)
    }
    var subtitleEnabled by rememberSaveable { mutableStateOf(true) }
    var showSpeedDialog by rememberSaveable { mutableStateOf(false) }
    var showSubtitleSheet by rememberSaveable { mutableStateOf(false) }
    var showAudioSheet by rememberSaveable { mutableStateOf(false) }
    var showDiagnosticsSheet by rememberSaveable { mutableStateOf(false) }

    val subtitleGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }

    val subtitlePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            playerController.addExternalSubtitle(
                uri,
                context.contentResolver.getType(uri)
            )
            subtitleEnabled = true
            playerController.setTextTracksEnabled(true)
        }
    }

    LaunchedEffect(item.id) {
        playerController.playItem(item)
    }

    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(controlsVisible, isLocked) {
        if (controlsVisible && !isLocked) {
            delay(CONTROLS_TIMEOUT_MS)
            controlsVisible = false
        }
    }

    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(isLocked, duration) {
                detectTapGestures(
                    onTap = {
                        if (!isLocked) controlsVisible = !controlsVisible
                    },
                    onDoubleTap = { offset ->
                        if (!isLocked) {
                            playerController.seekBy(
                                if (offset.x < size.width / 2) -SEEK_STEP_MS else SEEK_STEP_MS
                            )
                        }
                    }
                )
            }
    ) {
        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    subtitleView?.setStyle(
                        CaptionStyleCompat(
                            android.graphics.Color.WHITE,
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                            android.graphics.Color.BLACK,
                            null
                        )
                    )
                    subtitleView?.setFractionalTextSize(0.06f)
                }
            },
            update = { playerView ->
                playerView.player = player
                playerView.resizeMode = resizeMode
                playerView.subtitleView?.visibility =
                    if (subtitleEnabled) View.VISIBLE else View.GONE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && activity != null) {
                    val sourceRect = Rect()
                    if (playerView.getGlobalVisibleRect(sourceRect)) {
                        activity.setPictureInPictureParams(
                            PictureInPictureParams.Builder()
                                .setAspectRatio(videoAspectRatio(item))
                                .setSourceRectHint(sourceRect)
                                .setAutoEnterEnabled(isPlaying)
                                .build()
                        )
                    }
                }
            },
            onRelease = { playerView ->
                playerView.player = null
            },
            modifier = Modifier.fillMaxSize()
        )

        issue?.let { playbackIssue ->
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        playbackIssue.userMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Row {
                        if (playbackIssue.retryable) {
                            TextButton(onClick = playerController::retry) {
                                Text("Try again")
                            }
                        }
                        TextButton(onClick = playerController::clearIssue) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !isLocked,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "Back",
                            tint = Color.White
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.title,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        val details = buildList {
                            if (item.format != "Unknown") add(item.format)
                            if (item.width > 0 && item.height > 0) {
                                add("${item.width}×${item.height}")
                            }
                        }.joinToString(" • ")
                        if (details.isNotEmpty()) {
                            Text(details, color = Color.White.copy(0.7f), fontSize = 11.sp)
                        }
                    }
                    IconButton(onClick = { showSubtitleSheet = true }) {
                        Icon(
                            Icons.Default.ClosedCaption,
                            "Subtitle tracks",
                            tint = if (subtitleEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.White
                            }
                        )
                    }
                    IconButton(onClick = { showAudioSheet = true }) {
                        Icon(Icons.Default.Audiotrack, "Audio tracks", tint = Color.White)
                    }
                    IconButton(onClick = { showDiagnosticsSheet = true }) {
                        Icon(Icons.Default.Info, "Playback details", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            resizeMode = when (resizeMode) {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT ->
                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM ->
                                    AspectRatioFrameLayout.RESIZE_MODE_FILL
                                else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        }
                    ) {
                        Icon(
                            when (resizeMode) {
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> Icons.Default.ZoomIn
                                AspectRatioFrameLayout.RESIZE_MODE_FILL -> Icons.Default.AspectRatio
                                else -> Icons.Default.Fullscreen
                            },
                            "Change aspect mode",
                            tint = Color.White
                        )
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        IconButton(
                            onClick = {
                                controlsVisible = false
                                activity?.enterPictureInPictureMode(
                                    PictureInPictureParams.Builder()
                                        .setAspectRatio(videoAspectRatio(item))
                                        .build()
                                )
                            }
                        ) {
                            Icon(
                                Icons.Default.PictureInPicture,
                                "Picture in picture",
                                tint = Color.White
                            )
                        }
                    }
                    TextButton(onClick = { showSpeedDialog = true }) {
                        Text("${speed}×", color = Color.White)
                    }
                    IconButton(
                        onClick = {
                            isLocked = true
                            controlsVisible = false
                        }
                    ) {
                        Icon(Icons.Default.LockOpen, "Lock controls", tint = Color.White)
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(30.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VideoControlButton(
                        icon = Icons.Default.Replay10,
                        description = "Back 10 seconds",
                        onClick = { playerController.seekBy(-SEEK_STEP_MS) }
                    )
                    VideoControlButton(
                        icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        description = if (isPlaying) "Pause" else "Play",
                        large = true,
                        onClick = playerController::togglePlayPause
                    )
                    VideoControlButton(
                        icon = Icons.Default.Forward10,
                        description = "Forward 10 seconds",
                        onClick = { playerController.seekBy(SEEK_STEP_MS) }
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Slider(
                        value = if (duration > 0L) {
                            (currentPosition.toFloat() / duration).coerceIn(0f, 1f)
                        } else {
                            0f
                        },
                        onValueChange = {
                            if (duration > 0L) {
                                playerController.seekTo((it * duration).toLong())
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                        )
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(currentPosition), color = Color.White, fontSize = 11.sp)
                        Text(formatDuration(duration), color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }

        AnimatedVisibility(visible = isLocked, enter = fadeIn(), exit = fadeOut()) {
            IconButton(
                onClick = {
                    isLocked = false
                    controlsVisible = true
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .size(52.dp)
            ) {
                Icon(Icons.Default.Lock, "Unlock controls", tint = Color.White)
            }
        }
    }

    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback speed") },
            text = {
                LazyColumn {
                    items(listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 2.5f, 3f)) {
                        value ->
                        TextButton(
                            onClick = {
                                playerController.setSpeed(value)
                                showSpeedDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "$value×",
                                fontWeight = if (value == speed) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
            }
        )
    }

    if (showSubtitleSheet) {
        ModalBottomSheet(onDismissRequest = { showSubtitleSheet = false }) {
            SubtitleTrackSheet(
                enabled = subtitleEnabled,
                groups = subtitleGroups,
                onEnabledChange = {
                    subtitleEnabled = it
                    playerController.setTextTracksEnabled(it)
                },
                onSelect = {
                    playerController.selectTrack(it)
                    subtitleEnabled = true
                    showSubtitleSheet = false
                },
                onOpenExternal = {
                    showSubtitleSheet = false
                    subtitlePicker.launch(
                        arrayOf(
                            "application/x-subrip",
                            "text/vtt",
                            "text/x-ssa",
                            "application/ttml+xml",
                            "text/plain"
                        )
                    )
                },
                onDismiss = { showSubtitleSheet = false }
            )
        }
    }

    if (showAudioSheet) {
        ModalBottomSheet(onDismissRequest = { showAudioSheet = false }) {
            AudioTrackSheet(
                groups = audioGroups,
                onSelect = {
                    playerController.selectTrack(it)
                    showAudioSheet = false
                },
                onDismiss = { showAudioSheet = false }
            )
        }
    }
    if (showDiagnosticsSheet) {
        ModalBottomSheet(onDismissRequest = { showDiagnosticsSheet = false }) {
            PlaybackDiagnosticsSheet(
                item = item,
                tracks = tracks,
                diagnostics = diagnostics,
                onDismiss = { showDiagnosticsSheet = false }
            )
        }
    }
}

@Composable
private fun VideoControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    large: Boolean = false,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(if (large) 72.dp else 56.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
    ) {
        Icon(
            icon,
            description,
            tint = Color.White,
            modifier = Modifier.size(if (large) 42.dp else 30.dp)
        )
    }
}

@Composable
private fun SubtitleTrackSheet(
    enabled: Boolean,
    groups: List<Tracks.Group>,
    onEnabledChange: (Boolean) -> Unit,
    onSelect: (Tracks.Group) -> Unit,
    onOpenExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Text("Subtitles", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        ListItem(
            headlineContent = { Text("Show subtitles") },
            trailingContent = {
                Switch(checked = enabled, onCheckedChange = onEnabledChange)
            }
        )
        OutlinedButton(onClick = onOpenExternal, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.FileOpen, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Open external subtitle")
        }
        if (groups.isEmpty()) {
            Row(Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("No embedded subtitle tracks were reported.")
            }
        } else {
            groups.forEachIndexed { index, group ->
                val format = group.getTrackFormat(0)
                ListItem(
                    modifier = Modifier.clickable { onSelect(group) },
                    headlineContent = {
                        Text(format.label ?: format.language ?: "Subtitle ${index + 1}")
                    },
                    supportingContent = {
                        Text(
                            listOfNotNull(format.language, format.sampleMimeType)
                                .joinToString(" • "),
                            fontSize = 11.sp
                        )
                    },
                    leadingContent = {
                        Icon(Icons.Default.Subtitles, contentDescription = null)
                    },
                    trailingContent = {
                        if (group.isSelected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Selected")
                        }
                    }
                )
                HorizontalDivider()
            }
        }
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text("Close")
        }
    }
}

@Composable
private fun AudioTrackSheet(
    groups: List<Tracks.Group>,
    onSelect: (Tracks.Group) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Text("Audio tracks", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        if (groups.isEmpty()) {
            Text("No audio tracks were reported.", Modifier.padding(vertical = 16.dp))
        }
        groups.forEachIndexed { index, group ->
            val format = group.getTrackFormat(0)
            val details = buildList {
                format.language?.let(::add)
                format.sampleMimeType?.let(::add)
                if (format.channelCount > 0) add("${format.channelCount} channels")
                if (format.sampleRate > 0) add("${format.sampleRate} Hz")
            }.joinToString(" • ")
            ListItem(
                modifier = Modifier.clickable { onSelect(group) },
                headlineContent = {
                    Text(format.label ?: format.language ?: "Audio ${index + 1}")
                },
                supportingContent = { Text(details, fontSize = 11.sp) },
                leadingContent = {
                    Icon(Icons.Default.Audiotrack, contentDescription = null)
                },
                trailingContent = {
                    if (group.isSelected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Selected")
                    }
                }
            )
            HorizontalDivider()
        }
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text("Close")
        }
    }
}

private fun videoAspectRatio(item: MediaItemEntity): Rational {
    val width = item.width.takeIf { it > 0 } ?: 16
    val height = item.height.takeIf { it > 0 } ?: 9
    val ratio = width.toFloat() / height
    return if (ratio in 0.42f..2.39f) Rational(width, height) else Rational(16, 9)
}

private const val SEEK_STEP_MS = 10_000L
private const val CONTROLS_TIMEOUT_MS = 4_000L
