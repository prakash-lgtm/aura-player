package com.auraplayer.app.service

import android.content.Context
import android.graphics.Bitmap
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.auraplayer.app.data.local.entity.MediaItemEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class AspectRatioMode {
    FIT, CROP, STRETCH, RATIO_16_9, RATIO_4_3, ROTATE_90, MIRROR
}

@Singleton
class VideoPlayerController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context).build()

    private val _currentVideo = MutableStateFlow<MediaItemEntity?>(null)
    val currentVideo: StateFlow<MediaItemEntity?> = _currentVideo.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _aspectRatioMode = MutableStateFlow(AspectRatioMode.FIT)
    val aspectRatioMode: StateFlow<AspectRatioMode> = _aspectRatioMode.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
            }
        })
    }

    fun playVideo(video: MediaItemEntity) {
        _currentVideo.value = video
        val mediaItem = MediaItem.Builder()
            .setUri(video.path)
            .setMediaId(video.id)
            .build()
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        exoPlayer.play()
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            exoPlayer.play()
        }
    }

    fun setAspectRatio(mode: AspectRatioMode) {
        _aspectRatioMode.value = mode
    }

    fun toggleLock() {
        _isLocked.value = !_isLocked.value
    }

    fun seekForward(ms: Long = 10000) {
        exoPlayer.seekTo(exoPlayer.currentPosition + ms)
    }

    fun seekBackward(ms: Long = 10000) {
        exoPlayer.seekTo((exoPlayer.currentPosition - ms).coerceAtLeast(0))
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer.setPlaybackSpeed(speed)
    }
}
