@file:OptIn(androidx.media3.common.util.UnstableApi::class)
package com.auraplayer.app.service

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import com.auraplayer.app.data.local.entity.MediaItemEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class RepeatMode { NONE, ONE, ALL }

@Singleton
class AudioPlayerController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context,
        DefaultRenderersFactory(context).setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
    )
        .setAudioAttributes(AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build(), true)
        .setHandleAudioBecomingNoisy(true)
        .build()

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

    private val _speed = MutableStateFlow(1.0f)
    val speed: StateFlow<Float> = _speed.asStateFlow()

    private val _equalizerEnabled = MutableStateFlow(false)
    val equalizerEnabled: StateFlow<Boolean> = _equalizerEnabled.asStateFlow()

    private val _bandLevels = MutableStateFlow(intArrayOf(0, 0, 0, 0, 0))
    val bandLevels: StateFlow<IntArray> = _bandLevels.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var progressJob: Job? = null

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
                if (playing) startProgressLoop() else stopProgressLoop()
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    _duration.value = exoPlayer.duration.coerceAtLeast(0L)
                    initAudioFx(exoPlayer.audioSessionId)
                }
            }
            override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                item?.mediaId?.let { id -> _currentMedia.value = _queue.value.find { it.id == id } }
            }
        })
    }

    fun playQueue(items: List<MediaItemEntity>, startIndex: Int = 0) {
        if (items.isEmpty()) return
        _queue.value = items
        val mi = items.map { MediaItem.Builder().setMediaId(it.id).setUri(Uri.parse(it.path)).build() }
        exoPlayer.setMediaItems(mi, startIndex.coerceIn(0, items.size - 1), 0L)
        exoPlayer.prepare()
        exoPlayer.play()
        _currentMedia.value = items[startIndex.coerceIn(0, items.size - 1)]
    }

    fun playItem(item: MediaItemEntity) {
        val existing = _queue.value
        val idx = existing.indexOfFirst { it.id == item.id }
        if (idx >= 0) {
            exoPlayer.seekToDefaultPosition(idx)
            exoPlayer.play()
        } else {
            playQueue(listOf(item), 0)
        }
    }

    fun pause() {
        if (exoPlayer.isPlaying) exoPlayer.pause()
    }

    fun play() {
        if (!exoPlayer.isPlaying && exoPlayer.mediaItemCount > 0) {
            if (exoPlayer.playbackState == Player.STATE_IDLE) exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) pause()
        else play()
    }

    fun seekTo(ms: Long) { exoPlayer.seekTo(ms); _currentPosition.value = ms }

    fun skipNext() { if (exoPlayer.hasNextMediaItem()) exoPlayer.seekToNextMediaItem() }
    fun skipPrevious() {
        if (exoPlayer.currentPosition > 3000) exoPlayer.seekTo(0)
        else if (exoPlayer.hasPreviousMediaItem()) exoPlayer.seekToPreviousMediaItem()
    }

    fun toggleShuffle() {
        val sh = !_isShuffle.value
        _isShuffle.value = sh
        exoPlayer.shuffleModeEnabled = sh
    }

    fun cycleRepeat() {
        val next = when (_repeatMode.value) {
            RepeatMode.NONE -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.NONE
        }
        _repeatMode.value = next
        exoPlayer.repeatMode = when (next) {
            RepeatMode.NONE -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
    }

    fun setSpeed(spd: Float) {
        _speed.value = spd
        exoPlayer.playbackParameters = PlaybackParameters(spd, exoPlayer.playbackParameters.pitch)
    }

    fun setPitch(pitch: Float) {
        exoPlayer.playbackParameters = PlaybackParameters(exoPlayer.playbackParameters.speed, pitch)
    }

    fun setBandLevel(band: Short, level: Short) {
        try {
            equalizer?.setBandLevel(band, level)
            val a = _bandLevels.value.clone()
            if (band < a.size) { a[band.toInt()] = level.toInt(); _bandLevels.value = a }
        } catch (_: Exception) {}
    }

    fun setBassBoostStrength(strength: Short) {
        try { bassBoost?.setStrength(strength) } catch (_: Exception) {}
    }

    fun setVirtualizerStrength(strength: Short) {
        try { virtualizer?.setStrength(strength) } catch (_: Exception) {}
    }

    private fun initAudioFx(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET) return
        try {
            equalizer?.release(); bassBoost?.release(); virtualizer?.release()
            equalizer = Equalizer(0, sessionId).also { it.enabled = true }
            bassBoost = BassBoost(0, sessionId).also { it.enabled = true }
            virtualizer = Virtualizer(0, sessionId).also { it.enabled = true }
            _equalizerEnabled.value = true
        } catch (_: Exception) {}
    }

    private fun startProgressLoop() {
        stopProgressLoop()
        progressJob = scope.launch {
            while (isActive) {
                _currentPosition.value = exoPlayer.currentPosition.coerceAtLeast(0L)
                delay(500)
            }
        }
    }

    private fun stopProgressLoop() { progressJob?.cancel(); progressJob = null }
}
