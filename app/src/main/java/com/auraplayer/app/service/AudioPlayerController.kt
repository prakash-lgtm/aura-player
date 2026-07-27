@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.auraplayer.app.service

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.data.repository.MediaRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class RepeatMode { NONE, ONE, ALL }

data class PlaybackIssue(
    val code: String,
    val userMessage: String,
    val retryable: Boolean
)

/**
 * Activity/UI-side connection to [PlaybackService].
 *
 * This class never creates a player. Its MediaController is a remote facade
 * for the single ExoPlayer owned by the MediaSessionService.
 */
@Singleton
class AudioPlayerController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: MediaRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val queuedActions = CopyOnWriteArrayList<(MediaController) -> Unit>()
    private val mediaById = linkedMapOf<String, MediaItemEntity>()

    private var controller: MediaController? = null
    private var sleepTimerJob: Job? = null
    private var lastQueueSyncIds: List<String> = emptyList()

    private val _player = MutableStateFlow<Player?>(null)
    val player: StateFlow<Player?> = _player.asStateFlow()

    private val _currentMedia = MutableStateFlow<MediaItemEntity?>(null)
    val currentMedia: StateFlow<MediaItemEntity?> = _currentMedia.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _queue = MutableStateFlow<List<MediaItemEntity>>(emptyList())
    val queue: StateFlow<List<MediaItemEntity>> = _queue.asStateFlow()

    private val _isShuffle = MutableStateFlow(false)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.NONE)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _speed = MutableStateFlow(1f)
    val speed: StateFlow<Float> = _speed.asStateFlow()

    private val _tracks = MutableStateFlow(Tracks.EMPTY)
    val tracks: StateFlow<Tracks> = _tracks.asStateFlow()

    private val _issue = MutableStateFlow<PlaybackIssue?>(null)
    val issue: StateFlow<PlaybackIssue?> = _issue.asStateFlow()

    private val _diagnostics = MutableStateFlow(PlaybackDiagnostics())
    val diagnostics: StateFlow<PlaybackDiagnostics> = _diagnostics.asStateFlow()

    private val _sleepTimerRemainingSeconds = MutableStateFlow<Long?>(null)
    val sleepTimerRemainingSeconds: StateFlow<Long?> =
        _sleepTimerRemainingSeconds.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            updateState(player)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            _currentMedia.value = mediaItem?.mediaId?.let(mediaById::get)
            updateState(controller)
        }

        override fun onTracksChanged(tracks: Tracks) {
            _tracks.value = tracks
        }

        override fun onPlayerError(error: PlaybackException) {
            _issue.value = PlaybackErrorMapper.map(error)
        }

    }

    private val controllerListener = object : MediaController.Listener {
        override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
            _diagnostics.value = PlaybackDiagnostics.fromExtras(extras)
        }
    }

    init {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken)
            .setListener(controllerListener)
            .buildAsync()
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { connected ->
                        controller = connected
                        connected.addListener(playerListener)
                        _player.value = connected
                        _diagnostics.value =
                            PlaybackDiagnostics.fromExtras(connected.sessionExtras)
                        updateState(connected)
                        queuedActions.forEach { it(connected) }
                        queuedActions.clear()
                    }
                    .onFailure {
                        _issue.value = PlaybackIssue(
                            code = "SESSION_CONNECTION_FAILED",
                            userMessage = "Playback service could not be started.",
                            retryable = true
                        )
                    }
            },
            ContextCompat.getMainExecutor(context)
        )

        scope.launch {
            while (isActive) {
                controller?.let(::updateState)
                delay(PROGRESS_INTERVAL_MS)
            }
        }
    }

    fun playQueue(items: List<MediaItemEntity>, startIndex: Int = 0) {
        if (items.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, items.lastIndex)
        _queue.value = items
        mediaById.clear()
        items.forEach { mediaById[it.id] = it }
        _currentMedia.value = items[safeIndex]
        _issue.value = null

        runWhenConnected { player ->
            val mediaItems = items.map { it.toPlaybackMediaItem() }
            val resumePosition = items[safeIndex].lastPositionMs
                .takeIf { it > 0L && it < items[safeIndex].durationMs - 5_000L }
                ?: 0L
            player.setMediaItems(mediaItems, safeIndex, resumePosition)
            player.prepare()
            player.play()
        }
    }

    fun playItem(item: MediaItemEntity) {
        val existingIndex = _queue.value.indexOfFirst { it.id == item.id }
        if (existingIndex >= 0) {
            runWhenConnected { player ->
                player.seekToDefaultPosition(existingIndex)
                player.play()
            }
        } else {
            playQueue(listOf(item))
        }
    }

    fun selectQueueIndex(index: Int) {
        if (index !in _queue.value.indices) return
        runWhenConnected { player ->
            player.seekToDefaultPosition(index)
            player.play()
        }
    }

    fun pause() = runWhenConnected(Player::pause)

    fun play() = runWhenConnected { player ->
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        player.play()
    }

    fun togglePlayPause() = runWhenConnected { player ->
        if (player.isPlaying) player.pause() else {
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
    }

    fun seekTo(positionMs: Long) = runWhenConnected { player ->
        player.seekTo(positionMs.coerceAtLeast(0L))
        _currentPosition.value = positionMs.coerceAtLeast(0L)
    }

    fun seekBy(deltaMs: Long) = runWhenConnected { player ->
        val upperBound = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        player.seekTo((player.currentPosition + deltaMs).coerceIn(0L, upperBound))
    }

    fun skipNext() = runWhenConnected { player ->
        if (player.hasNextMediaItem()) player.seekToNextMediaItem()
    }

    fun skipPrevious() = runWhenConnected { player ->
        if (player.currentPosition > RESTART_THRESHOLD_MS) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() = runWhenConnected { player ->
        player.shuffleModeEnabled = !player.shuffleModeEnabled
        updateState(player)
    }

    fun cycleRepeat() = runWhenConnected { player ->
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        updateState(player)
    }

    fun setSpeed(value: Float) = runWhenConnected { player ->
        val safeSpeed = value.coerceIn(MIN_SPEED, MAX_SPEED)
        player.playbackParameters = PlaybackParameters(
            safeSpeed,
            player.playbackParameters.pitch
        )
        updateState(player)
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _sleepTimerRemainingSeconds.value = null
            return
        }
        sleepTimerJob = scope.launch {
            var remaining = minutes * 60L
            while (remaining > 0L) {
                _sleepTimerRemainingSeconds.value = remaining
                delay(1_000L)
                remaining--
            }
            pause()
            _sleepTimerRemainingSeconds.value = null
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerRemainingSeconds.value = null
    }

    fun setTextTracksEnabled(enabled: Boolean) = runWhenConnected { player ->
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
            .build()
    }

    fun selectTrack(group: Tracks.Group, trackIndex: Int = 0) =
        runWhenConnected { player ->
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .clearOverridesOfType(group.type)
                .addOverride(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
                .build()
        }

    fun addExternalSubtitle(uri: Uri, mimeType: String?) =
        runWhenConnected { player ->
            val index = player.currentMediaItemIndex
            val current = player.currentMediaItem ?: return@runWhenConnected
            val position = player.currentPosition
            val wasPlaying = player.playWhenReady
            val subtitle = MediaItem.SubtitleConfiguration.Builder(uri)
                .setMimeType(mimeType ?: subtitleMimeFromUri(uri))
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            val updated = current.buildUpon()
                .setSubtitleConfigurations(
                    current.localConfiguration?.subtitleConfigurations.orEmpty() + subtitle
                )
                .build()
            player.replaceMediaItem(index, updated)
            player.seekTo(index, position)
            player.prepare()
            player.playWhenReady = wasPlaying
        }

    fun clearIssue() {
        _issue.value = null
    }

    fun retry() = runWhenConnected { player ->
        _issue.value = null
        player.prepare()
        player.play()
    }

    private fun runWhenConnected(action: (MediaController) -> Unit) {
        val connected = controller
        if (connected != null) {
            action(connected)
        } else {
            queuedActions += action
        }
    }

    private fun updateState(player: Player?) {
        if (player == null) return
        _isPlaying.value = player.isPlaying
        _currentPosition.value = player.currentPosition.coerceAtLeast(0L)
        _duration.value = player.duration.takeIf { it != C.TIME_UNSET }
            ?.coerceAtLeast(0L)
            ?: 0L
        _isShuffle.value = player.shuffleModeEnabled
        _repeatMode.value = when (player.repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            else -> RepeatMode.NONE
        }
        _speed.value = player.playbackParameters.speed
        _tracks.value = player.currentTracks
        _currentMedia.value = player.currentMediaItem?.mediaId?.let(mediaById::get)
            ?: _currentMedia.value
        syncQueueFromSession(player)
    }

    private fun syncQueueFromSession(player: Player) {
        val ids = (0 until player.mediaItemCount)
            .map { player.getMediaItemAt(it).mediaId }
            .filter(String::isNotBlank)
        if (ids.isEmpty() || ids == lastQueueSyncIds) return
        lastQueueSyncIds = ids
        val currentId = player.currentMediaItem?.mediaId
        scope.launch {
            val resolved = withContext(Dispatchers.IO) {
                ids.mapNotNull { repository.getById(it) }
            }
            if (resolved.isNotEmpty()) {
                mediaById.putAll(resolved.associateBy(MediaItemEntity::id))
                _queue.value = resolved
                _currentMedia.value = currentId?.let(mediaById::get)
            }
        }
    }

    private fun subtitleMimeFromUri(uri: Uri): String {
        val path = uri.lastPathSegment.orEmpty().lowercase()
        return when {
            path.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            path.endsWith(".ass") || path.endsWith(".ssa") -> MimeTypes.TEXT_SSA
            path.endsWith(".ttml") || path.endsWith(".xml") -> MimeTypes.APPLICATION_TTML
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }

    companion object {
        private const val PROGRESS_INTERVAL_MS = 500L
        private const val RESTART_THRESHOLD_MS = 3_000L
        private const val MIN_SPEED = 0.25f
        private const val MAX_SPEED = 3f
    }
}
