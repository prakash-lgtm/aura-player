@file:OptIn(
    androidx.media3.common.util.UnstableApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)
package com.auraplayer.app.ui.screens.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.media3.common.*
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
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

    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPos by remember { mutableStateOf(item.lastPositionMs) }
    var duration by remember { mutableStateOf(item.durationMs) }
    var resizeMode by remember { mutableStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var isLocked by remember { mutableStateOf(false) }
    var speed by remember { mutableStateOf(1f) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var subtitleEnabled by remember { mutableStateOf(true) }

    // Track info lists
    var audioTrackGroups by remember { mutableStateOf<List<Tracks.Group>>(emptyList()) }
    var subtitleTrackGroups by remember { mutableStateOf<List<Tracks.Group>>(emptyList()) }
    var selectedAudioGroupIdx by remember { mutableStateOf(0) }
    var playerNotice by remember { mutableStateOf<String?>(null) }

    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setAllowVideoMixedDecoderSupportAdaptiveness(true)
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowAudioMixedMimeTypeAdaptiveness(true)
                    .setExceedVideoConstraintsIfNecessary(true)
                    .setExceedRendererCapabilitiesIfNecessary(true)
                    .build()
            )
        }
    }

    val playerViewRef = remember { mutableStateOf<PlayerView?>(null) }

    val exoPlayer = remember {
        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)

        val extractorsFactory = androidx.media3.extractor.DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)

        ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context, extractorsFactory))
            .build()
            .also { player ->
                player.addListener(object : Player.Listener {
                    override fun onTracksChanged(tracks: Tracks) {
                        audioTrackGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                        subtitleTrackGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        // Retry playback smoothly on format transition
                        playerNotice = "Optimizing playback (${error.errorCodeName})..."
                        player.prepare()
                        player.play()
                    }

                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }
                })
                player.setMediaItem(MediaItem.fromUri(Uri.parse(item.path)))
                player.prepare()
                if (item.lastPositionMs > 0) player.seekTo(item.lastPositionMs)
                player.play()
            }
    }

    // Pause audio player when video starts; resume when leaving video screen
    DisposableEffect(Unit) {
        val wasAudioPlaying = playerController.isPlaying.value
        if (wasAudioPlaying) playerController.pause()
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.release()
            trackSelector.release()
            if (wasAudioPlaying) playerController.play()
        }
    }

    // Position update loop
    LaunchedEffect(exoPlayer) {
        while (true) {
            isPlaying = exoPlayer.isPlaying
            currentPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0) duration = exoPlayer.duration
            delay(500)
        }
    }

    // Auto-hide controls
    LaunchedEffect(controlsVisible) {
        if (controlsVisible && !isLocked) {
            delay(4000)
            controlsVisible = false
        }
    }

    LaunchedEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    BackHandler {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onBack()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { if (!isLocked) controlsVisible = !controlsVisible },
                    onDoubleTap = { offset ->
                        if (!isLocked) {
                            val dur = exoPlayer.duration.coerceAtLeast(0)
                            if (offset.x < size.width / 2)
                                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0))
                            else
                                exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(dur))
                        }
                    }
                )
            }
    ) {
        // ── Video Surface ────────────────────────────────────────────────
        // PlayerView renders subtitles automatically via its internal SubtitleView
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false              // we draw our own controls
                    this.resizeMode = resizeMode
                    // Make sure subtitle rendering is ON
                    setShowSubtitleButton(false)       // hide built-in button; we handle it
                    subtitleView?.setStyle(
                        androidx.media3.ui.CaptionStyleCompat(
                            android.graphics.Color.WHITE,
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                            androidx.media3.ui.CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                            android.graphics.Color.BLACK,
                            null
                        )
                    )
                    subtitleView?.setFractionalTextSize(0.065f)
                }.also { playerViewRef.value = it }
            },
            update = { pv ->
                pv.resizeMode = resizeMode
                // Show/hide subtitle view based on toggle
                pv.subtitleView?.visibility = if (subtitleEnabled)
                    android.view.View.VISIBLE else android.view.View.GONE
            },
            modifier = Modifier.fillMaxSize()
        )

        // ── Notice Banner ─────────────────────────────────────────────────
        playerNotice?.let { notice ->
            Box(
                Modifier.align(Alignment.TopCenter).padding(top = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(0.9f))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(notice, color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // ── Overlay Controls ─────────────────────────────────────────────
        AnimatedVisibility(
            visible = controlsVisible && !isLocked,
            enter = fadeIn(), exit = fadeOut()
        ) {
            Box(Modifier.fillMaxSize()) {

                // Top bar
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(0.55f))
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        onBack()
                    }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) }

                    Column(Modifier.weight(1f).padding(start = 4.dp)) {
                        Text(item.title, color = Color.White, fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("${item.format} • ${item.width}×${item.height}",
                            color = Color.White.copy(0.65f), fontSize = 11.sp)
                    }

                    // Subtitle toggle
                    IconButton(onClick = { showSubtitleSheet = true }) {
                        Icon(Icons.Default.ClosedCaption, null,
                            tint = if (subtitleEnabled) MaterialTheme.colorScheme.primary else Color.White)
                    }

                    // Audio track switch
                    IconButton(onClick = { showAudioSheet = true }) {
                        Icon(Icons.Default.Audiotrack, null, tint = Color.White)
                    }

                    // Resize mode cycle
                    IconButton(onClick = {
                        resizeMode = when (resizeMode) {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT  -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                            else                                     -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                    }) {
                        Icon(when (resizeMode) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> Icons.Default.ZoomIn
                            AspectRatioFrameLayout.RESIZE_MODE_FILL -> Icons.Default.AspectRatio
                            else -> Icons.Default.Fullscreen
                        }, null, tint = Color.White)
                    }

                    // PiP
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        IconButton(onClick = {
                            activity?.enterPictureInPictureMode(
                                PictureInPictureParams.Builder()
                                    .setAspectRatio(Rational(16, 9)).build()
                            )
                        }) { Icon(Icons.Default.PictureInPicture, null, tint = Color.White) }
                    }

                    // Speed
                    TextButton(onClick = { showSpeedDialog = true }) {
                        Text("${speed}×", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    // Lock controls
                    IconButton(onClick = { isLocked = true; controlsVisible = false }) {
                        Icon(Icons.Default.LockOpen, null, tint = Color.White)
                    }
                }

                // Center play/pause + seek
                Row(
                    Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0)) },
                        modifier = Modifier.size(56.dp).clip(CircleShape).background(Color.Black.copy(0.4f))
                    ) { Icon(Icons.Default.Replay10, null, tint = Color.White, modifier = Modifier.size(30.dp)) }

                    IconButton(
                        onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                        modifier = Modifier.size(72.dp).clip(CircleShape).background(Color.White.copy(0.18f))
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            null, tint = Color.White, modifier = Modifier.size(42.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val dur = exoPlayer.duration.coerceAtLeast(0)
                            exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(dur))
                        },
                        modifier = Modifier.size(56.dp).clip(CircleShape).background(Color.Black.copy(0.4f))
                    ) { Icon(Icons.Default.Forward10, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                }

                // Bottom seek bar
                Column(
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(0.55f))
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Slider(
                        value = if (duration > 0) currentPos.toFloat() / duration else 0f,
                        onValueChange = { exoPlayer.seekTo((it * duration).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatDuration(currentPos), color = Color.White, fontSize = 11.sp)
                        Text(formatDuration(duration),   color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }

        // Lock overlay
        AnimatedVisibility(visible = isLocked, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize()) {
                IconButton(
                    onClick = { isLocked = false; controlsVisible = true },
                    modifier = Modifier.align(Alignment.CenterEnd).padding(16.dp)
                        .clip(CircleShape).background(Color.Black.copy(0.5f)).size(52.dp)
                ) { Icon(Icons.Default.Lock, null, tint = Color.White) }
            }
        }
    }

    // ── Speed dialog ─────────────────────────────────────────────────────
    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                LazyColumn {
                    items(listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)) { s ->
                        TextButton(
                            onClick = { speed = s; exoPlayer.setPlaybackSpeed(s); showSpeedDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${s}×",
                                fontWeight = if (s == speed) FontWeight.Bold else FontWeight.Normal,
                                color = if (s == speed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Close") } }
        )
    }

    // ── Subtitle sheet ───────────────────────────────────────────────────
    if (showSubtitleSheet) {
        ModalBottomSheet(onDismissRequest = { showSubtitleSheet = false }) {
            SubtitleBottomSheet(
                subtitleEnabled = subtitleEnabled,
                subtitleGroups = subtitleTrackGroups,
                trackSelector = trackSelector,
                onToggle = { enabled ->
                    subtitleEnabled = enabled
                    // Show/hide all text tracks via track selector
                    val params = trackSelector.buildUponParameters()
                    if (enabled) {
                        params.setIgnoredTextSelectionFlags(0)
                        params.setDisabledTrackTypes(
                            trackSelector.parameters.disabledTrackTypes - C.TRACK_TYPE_TEXT
                        )
                    } else {
                        params.setDisabledTrackTypes(
                            trackSelector.parameters.disabledTrackTypes + C.TRACK_TYPE_TEXT
                        )
                    }
                    trackSelector.setParameters(params)
                    showSubtitleSheet = false
                },
                onDismiss = { showSubtitleSheet = false }
            )
        }
    }

    // ── Audio track sheet ────────────────────────────────────────────────
    if (showAudioSheet) {
        ModalBottomSheet(onDismissRequest = { showAudioSheet = false }) {
            AudioTrackBottomSheet(
                audioGroups = audioTrackGroups,
                selectedIdx = selectedAudioGroupIdx,
                onSelect = { groupIdx ->
                    selectedAudioGroupIdx = groupIdx
                    // Override track selector to force this audio group
                    val group = audioTrackGroups.getOrNull(groupIdx)
                    if (group != null) {
                        val override = TrackSelectionOverride(group.mediaTrackGroup, 0)
                        trackSelector.setParameters(
                            trackSelector.buildUponParameters()
                                .addOverride(override)
                                .build()
                        )
                    }
                    showAudioSheet = false
                },
                onDismiss = { showAudioSheet = false }
            )
        }
    }
}

// Needed to avoid duplicate extension function; no-op since video manages its own player
fun AudioPlayerController.updateProgress(id: String, posMs: Long) { }

// ── Subtitle bottom sheet ────────────────────────────────────────────────
@Composable
fun SubtitleBottomSheet(
    subtitleEnabled: Boolean,
    subtitleGroups: List<Tracks.Group>,
    trackSelector: DefaultTrackSelector,
    onToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("Subtitles", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Show Subtitles", fontWeight = FontWeight.Medium)
                Text("Toggle subtitle overlay", fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = subtitleEnabled, onCheckedChange = onToggle)
        }

        Spacer(Modifier.height(16.dp))

        if (subtitleGroups.isEmpty()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("No embedded subtitle tracks found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
            Spacer(Modifier.height(4.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(12.dp)) {
                    Text("💡 Tip", fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.height(4.dp))
                    Text("Place a .srt or .ass file with the same name as the video in the same folder to load subtitles automatically.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        } else {
            Text("Embedded Tracks", fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            subtitleGroups.forEachIndexed { idx, group ->
                val fmt = group.getTrackFormat(0)
                val label = fmt.label ?: fmt.language ?: "Subtitle ${idx + 1}"
                ListItem(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                        val override = TrackSelectionOverride(group.mediaTrackGroup, 0)
                        trackSelector.setParameters(
                            trackSelector.buildUponParameters().addOverride(override).build()
                        )
                        onDismiss()
                    },
                    headlineContent = { Text(label) },
                    supportingContent = { fmt.language?.let { Text(it, fontSize = 11.sp) } },
                    leadingContent = { Icon(Icons.Default.Subtitles, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { if (group.isSelected) Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary) }
                )
                HorizontalDivider(thickness = 0.5.dp)
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
        Spacer(Modifier.height(8.dp))
    }
}

// ── Audio track bottom sheet ──────────────────────────────────────────────
@Composable
fun AudioTrackBottomSheet(
    audioGroups: List<Tracks.Group>,
    selectedIdx: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("Audio Tracks", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(12.dp))

        if (audioGroups.isEmpty()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("No additional audio tracks found.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        } else {
            audioGroups.forEachIndexed { idx, group ->
                val fmt = group.getTrackFormat(0)
                val lang = fmt.language ?: "Audio ${idx + 1}"
                val label = fmt.label ?: lang
                val channels = if (fmt.channelCount > 0) "${fmt.channelCount}ch" else ""
                val sampleRate = if (fmt.sampleRate > 0) " ${fmt.sampleRate / 1000}kHz" else ""
                val codec = fmt.codecs ?: ""

                ListItem(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onSelect(idx) },
                    headlineContent = { Text(label, fontWeight = if (idx == selectedIdx) FontWeight.Bold else FontWeight.Normal) },
                    supportingContent = { Text(listOf(channels, sampleRate, codec).filter { it.isNotBlank() }.joinToString(" • "), fontSize = 11.sp) },
                    leadingContent = { Icon(Icons.Default.Audiotrack, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = {
                        if (idx == selectedIdx || group.isSelected)
                            Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                    }
                )
                HorizontalDivider(thickness = 0.5.dp)
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
        Spacer(Modifier.height(8.dp))
    }
}
