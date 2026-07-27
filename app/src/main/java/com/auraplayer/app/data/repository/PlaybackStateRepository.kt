package com.auraplayer.app.data.repository

import com.auraplayer.app.data.local.dao.PlaybackStateDao
import com.auraplayer.app.data.local.entity.PlaybackQueueEntity
import com.auraplayer.app.data.local.entity.PlaybackStateEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class RestoredPlaybackState(
    val mediaIds: List<String>,
    val currentIndex: Int,
    val positionMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: Int,
    val speed: Float
)

@Singleton
class PlaybackStateRepository @Inject constructor(
    private val dao: PlaybackStateDao
) {
    private val writeMutex = Mutex()
    private var persistedQueue: List<String>? = null

    suspend fun load(): RestoredPlaybackState? {
        val snapshot = dao.getSnapshot()
        val state = snapshot.state ?: return null
        val ids = snapshot.queue.map(PlaybackQueueEntity::mediaId)
        persistedQueue = ids
        if (ids.isEmpty()) return null
        return RestoredPlaybackState(
            mediaIds = ids,
            currentIndex = state.currentIndex.coerceIn(ids.indices),
            positionMs = state.positionMs.coerceAtLeast(0L),
            shuffleEnabled = state.shuffleEnabled,
            repeatMode = state.repeatMode,
            speed = state.speed.coerceIn(0.25f, 3f)
        )
    }

    suspend fun save(
        mediaIds: List<String>,
        currentIndex: Int,
        positionMs: Long,
        shuffleEnabled: Boolean,
        repeatMode: Int,
        speed: Float
    ) = writeMutex.withLock {
        if (mediaIds != persistedQueue) {
            dao.replaceQueue(
                mediaIds.mapIndexed { index, mediaId ->
                    PlaybackQueueEntity(index, mediaId)
                }
            )
            persistedQueue = mediaIds
        }
        dao.upsertState(
            PlaybackStateEntity(
                currentIndex = currentIndex.coerceAtLeast(0),
                positionMs = positionMs.coerceAtLeast(0L),
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode,
                speed = speed.coerceIn(0.25f, 3f)
            )
        )
    }
}
