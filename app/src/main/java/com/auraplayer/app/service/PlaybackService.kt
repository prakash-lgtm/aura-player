@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.auraplayer.app.service

import android.app.PendingIntent
import android.content.Intent
import android.media.MediaCodecList
import android.os.Build
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.auraplayer.app.MainActivity
import com.auraplayer.app.data.local.entity.MediaItemEntity
import com.auraplayer.app.data.repository.MediaRepository
import com.auraplayer.app.data.repository.PlaybackStateRepository
import com.auraplayer.app.data.vault.VaultDataSourceFactory
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Authoritative playback owner.
 *
 * No Activity or Composable creates an ExoPlayer. Every UI and platform
 * controller connects to this service's MediaSession.
 */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject
    lateinit var repository: MediaRepository

    @Inject
    lateinit var vaultDataSourceFactory: VaultDataSourceFactory

    @Inject
    lateinit var playbackStateRepository: PlaybackStateRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: ExoPlayer
    private var mediaSession: MediaSession? = null
    private var progressJob: Job? = null
    private var currentMediaId: String? = null
    private var lastKnownPositionMs = 0L
    private var playCountRecorded = false
    private var audioDecoder: DecoderDiagnostic? = null
    private var videoDecoder: DecoderDiagnostic? = null

    private val analyticsListener = object : AnalyticsListener {
        override fun onAudioDecoderInitialized(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long
        ) {
            audioDecoder = decoderDiagnostic(decoderName)
            publishDiagnostics()
        }

        override fun onVideoDecoderInitialized(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long
        ) {
            videoDecoder = decoderDiagnostic(decoderName)
            publishDiagnostics()
        }

        override fun onAudioDecoderReleased(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String
        ) {
            if (audioDecoder?.name == decoderName) {
                audioDecoder = null
                publishDiagnostics()
            }
        }

        override fun onVideoDecoderReleased(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String
        ) {
            if (videoDecoder?.name == decoderName) {
                videoDecoder = null
                publishDiagnostics()
            }
        }
    }

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            flushProgress()
            audioDecoder = null
            videoDecoder = null
            publishDiagnostics()
            currentMediaId = mediaItem?.mediaId?.takeIf(String::isNotBlank)
            lastKnownPositionMs = player.currentPosition.coerceAtLeast(0L)
            playCountRecorded = false
            if (player.isPlaying) startProgressPersistence()
            persistPlaybackState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                startProgressPersistence()
            } else {
                progressJob?.cancel()
                progressJob = null
                lastKnownPositionMs = player.currentPosition.coerceAtLeast(0L)
                maybeRecordPlay()
                flushProgress()
                persistPlaybackState()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                lastKnownPositionMs = player.duration
                    .takeIf { it != C.TIME_UNSET }
                    ?.coerceAtLeast(0L)
                    ?: player.currentPosition.coerceAtLeast(0L)
                maybeRecordPlay(force = true)
                flushProgress()
                persistPlaybackState()
            }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            if (
                events.contains(Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED) ||
                events.contains(Player.EVENT_REPEAT_MODE_CHANGED) ||
                events.contains(Player.EVENT_PLAYBACK_PARAMETERS_CHANGED)
            ) {
                persistPlaybackState()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val renderersFactory = DefaultRenderersFactory(this)
            .setExtensionRendererMode(
                DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
            )
            .setEnableDecoderFallback(true)

        player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(vaultDataSourceFactory))
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also {
                it.addListener(listener)
                it.addAnalyticsListener(analyticsListener)
            }

        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
        publishDiagnostics()
        restorePlaybackState()
    }

    override fun onGetSession(
        controllerInfo: MediaSession.ControllerInfo
    ): MediaSession? = mediaSession

    private fun startProgressPersistence() {
        if (progressJob?.isActive == true) return
        progressJob = serviceScope.launch {
            while (isActive) {
                delay(PROGRESS_WRITE_INTERVAL_MS)
                lastKnownPositionMs = player.currentPosition.coerceAtLeast(0L)
                maybeRecordPlay()
                flushProgress()
                persistPlaybackState()
            }
        }
    }

    private fun maybeRecordPlay(force: Boolean = false) {
        if (playCountRecorded || !hasReachedPlayThreshold(force)) return
        val id = currentMediaId ?: return
        playCountRecorded = true
        serviceScope.launch(Dispatchers.IO) { repository.recordPlay(id) }
    }

    private fun hasReachedPlayThreshold(force: Boolean): Boolean {
        val duration = player.duration.takeIf { it > 0L && it != C.TIME_UNSET }
        val threshold = duration?.let {
            minOf(PLAY_COUNT_THRESHOLD_MS, (it * PLAY_COUNT_FRACTION).toLong())
                .coerceAtLeast(MINIMUM_PLAY_THRESHOLD_MS)
        } ?: PLAY_COUNT_THRESHOLD_MS
        return force || lastKnownPositionMs >= threshold
    }

    private fun flushProgress() {
        val id = currentMediaId ?: return
        val position = lastKnownPositionMs.coerceAtLeast(0L)
        serviceScope.launch(Dispatchers.IO) {
            repository.updateProgress(id, position)
        }
    }

    private fun restorePlaybackState() {
        serviceScope.launch {
            val restored = withContext(Dispatchers.IO) {
                val saved = playbackStateRepository.load() ?: return@withContext null
                val savedCurrentId = saved.mediaIds.getOrNull(saved.currentIndex)
                val resolved = saved.mediaIds.mapNotNull { id ->
                    repository.getById(id)
                        ?.takeIf {
                            it.availability == MediaItemEntity.AVAILABILITY_AVAILABLE
                        }
                }
                val savedItemIndex = resolved.indexOfFirst { it.id == savedCurrentId }
                RestoredQueue(
                    state = saved,
                    items = resolved,
                    currentIndex = savedItemIndex.takeIf { it >= 0 } ?: 0,
                    positionMs = saved.positionMs.takeIf { savedItemIndex >= 0 } ?: 0L
                )
            } ?: return@launch

            if (player.mediaItemCount != 0 || restored.items.isEmpty()) return@launch
            player.setMediaItems(
                restored.items.map { it.toPlaybackMediaItem() },
                restored.currentIndex,
                restored.positionMs
            )
            player.shuffleModeEnabled = restored.state.shuffleEnabled
            player.repeatMode = restored.state.repeatMode
                .takeIf {
                    it in Player.REPEAT_MODE_OFF..Player.REPEAT_MODE_ALL
                }
                ?: Player.REPEAT_MODE_OFF
            player.setPlaybackSpeed(restored.state.speed)
        }
    }

    private fun persistPlaybackState() {
        if (!::player.isInitialized || player.mediaItemCount == 0) return
        val snapshot = capturePlaybackSnapshot()
        serviceScope.launch(Dispatchers.IO) {
            playbackStateRepository.save(
                mediaIds = snapshot.mediaIds,
                currentIndex = snapshot.currentIndex,
                positionMs = snapshot.positionMs,
                shuffleEnabled = snapshot.shuffleEnabled,
                repeatMode = snapshot.repeatMode,
                speed = snapshot.speed
            )
        }
    }

    private fun capturePlaybackSnapshot(): PlaybackPersistenceSnapshot =
        PlaybackPersistenceSnapshot(
            mediaIds = (0 until player.mediaItemCount)
                .map { player.getMediaItemAt(it).mediaId }
                .filter(String::isNotBlank),
            currentIndex = player.currentMediaItemIndex.coerceAtLeast(0),
            positionMs = player.currentPosition.coerceAtLeast(0L),
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            speed = player.playbackParameters.speed
        )

    private fun publishDiagnostics() {
        val extras = Bundle().apply {
            audioDecoder?.let { decoder ->
                putString(
                    PlaybackDiagnosticsContract.EXTRA_AUDIO_DECODER,
                    decoder.name
                )
                putString(
                    PlaybackDiagnosticsContract.EXTRA_AUDIO_ACCELERATION,
                    decoder.acceleration.name
                )
            }
            videoDecoder?.let { decoder ->
                putString(
                    PlaybackDiagnosticsContract.EXTRA_VIDEO_DECODER,
                    decoder.name
                )
                putString(
                    PlaybackDiagnosticsContract.EXTRA_VIDEO_ACCELERATION,
                    decoder.acceleration.name
                )
            }
        }
        mediaSession?.setSessionExtras(extras)
    }

    private fun decoderDiagnostic(name: String): DecoderDiagnostic {
        val acceleration = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                MediaCodecList(MediaCodecList.ALL_CODECS)
                    .codecInfos
                    .firstOrNull { it.name.equals(name, ignoreCase = true) }
                    ?.let { codec ->
                        if (codec.isHardwareAccelerated) {
                            DecoderAcceleration.HARDWARE
                        } else {
                            DecoderAcceleration.SOFTWARE
                        }
                    }
            }.getOrNull() ?: DecoderAcceleration.UNKNOWN
        } else {
            DecoderAcceleration.UNKNOWN
        }
        return DecoderDiagnostic(name, acceleration)
    }

    override fun onDestroy() {
        lastKnownPositionMs = player.currentPosition.coerceAtLeast(0L)
        val finalSnapshot = capturePlaybackSnapshot()
        val finalMediaId = currentMediaId
        val finalPosition = lastKnownPositionMs
        val shouldRecordFinalPlay =
            !playCountRecorded &&
                finalMediaId != null &&
                hasReachedPlayThreshold(force = false)
        if (shouldRecordFinalPlay) playCountRecorded = true
        progressJob?.cancel()
        serviceScope.cancel()
        runBlocking {
            withTimeoutOrNull(FINAL_PERSISTENCE_TIMEOUT_MS) {
                withContext(Dispatchers.IO) {
                    finalMediaId?.let {
                        if (shouldRecordFinalPlay) {
                            repository.recordPlay(it)
                        }
                        repository.updateProgress(it, finalPosition)
                    }
                    if (finalSnapshot.mediaIds.isNotEmpty()) {
                        playbackStateRepository.save(
                            mediaIds = finalSnapshot.mediaIds,
                            currentIndex = finalSnapshot.currentIndex,
                            positionMs = finalSnapshot.positionMs,
                            shuffleEnabled = finalSnapshot.shuffleEnabled,
                            repeatMode = finalSnapshot.repeatMode,
                            speed = finalSnapshot.speed
                        )
                    }
                }
            }
        }
        player.removeListener(listener)
        player.removeAnalyticsListener(analyticsListener)
        mediaSession?.release()
        mediaSession = null
        player.release()
        super.onDestroy()
    }

    companion object {
        private const val PROGRESS_WRITE_INTERVAL_MS = 10_000L
        private const val PLAY_COUNT_THRESHOLD_MS = 30_000L
        private const val MINIMUM_PLAY_THRESHOLD_MS = 5_000L
        private const val PLAY_COUNT_FRACTION = 0.5
        private const val FINAL_PERSISTENCE_TIMEOUT_MS = 1_000L
    }
}

private data class PlaybackPersistenceSnapshot(
    val mediaIds: List<String>,
    val currentIndex: Int,
    val positionMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: Int,
    val speed: Float
)

private data class RestoredQueue(
    val state: com.auraplayer.app.data.repository.RestoredPlaybackState,
    val items: List<MediaItemEntity>,
    val currentIndex: Int,
    val positionMs: Long
)
