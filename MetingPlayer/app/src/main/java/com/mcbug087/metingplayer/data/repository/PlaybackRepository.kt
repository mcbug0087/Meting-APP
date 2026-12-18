package com.mcbug087.metingplayer.data.repository

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.mcbug087.metingplayer.data.player.PlaybackService
import com.mcbug087.metingplayer.data.player.SongCodec
import com.mcbug087.metingplayer.di.ApplicationScope
import com.mcbug087.metingplayer.domain.model.PlaybackState
import com.mcbug087.metingplayer.domain.model.RepeatMode
import com.mcbug087.metingplayer.domain.model.Song
import com.mcbug087.metingplayer.domain.util.PlaybackSpeed
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 播放状态的唯一入口：持有 MediaController，向外暴露可观察状态并负责队列/进度的持久化恢复。
 */
@Singleton
class PlaybackRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val libraryRepository: LibraryRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var pendingActions = mutableListOf<(MediaController) -> Unit>()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromPlayer()
            val song = SongCodec.fromMediaItem(mediaItem)
            if (song != null && reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                scope.launch { libraryRepository.recordPlay(song) }
            }
            persistQueue()
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    errorMessage = mapPlaybackError(error),
                )
            }
        }
    }

    init {
        // MediaController 只能在其 application looper（主线程）上访问，
        // 否则任何读写都会抛 IllegalStateException("MediaController method is called from a wrong thread")。
        scope.launch(Dispatchers.Main.immediate) { connectController() }
        scope.launch(Dispatchers.Main.immediate) { positionTicker() }
    }

    fun playNow(songs: List<Song>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        val index = startIndex.coerceIn(0, songs.lastIndex)
        withController { controller ->
            controller.setMediaItems(songs.map(SongCodec::toMediaItem), index, 0L)
            controller.prepare()
            controller.play()
            _state.update { it.copy(errorMessage = null) }
            syncFromPlayer()
            persistQueue()
        }
    }

    fun enqueue(song: Song) {
        withController { controller ->
            val wasEmpty = controller.mediaItemCount == 0
            controller.addMediaItems(listOf(SongCodec.toMediaItem(song)))
            _state.update { it.copy(queue = it.queue + song, errorMessage = null) }
            if (wasEmpty) {
                controller.prepare()
                controller.play()
            }
            syncFromPlayer()
            persistQueue()
        }
    }

    fun playAt(index: Int) {
        withController { controller ->
            if (index !in 0 until controller.mediaItemCount) return@withController
            controller.seekTo(index, 0L)
            controller.prepare()
            controller.play()
            _state.update { it.copy(errorMessage = null) }
        }
    }

    fun toggle() = withController { controller ->
        if (controller.playbackState == Player.STATE_IDLE) controller.prepare()
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun next() = withController { controller -> controller.seekToNext() }

    fun previous() = withController { controller ->
        if (controller.currentPosition > 3_000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPrevious()
        } else {
            controller.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) = withController { controller ->
        controller.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun setSpeed(speed: Float) {
        val normalized = PlaybackSpeed.normalize(speed)
        controller?.setPlaybackSpeed(normalized)
        _state.update { it.copy(speed = normalized) }
        scope.launch { settingsRepository.updatePlaybackSpeed(normalized) }
    }

    fun cycleRepeat() {
        val next = _state.value.repeatMode.next()
        controller?.repeatMode = when (next) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        _state.update { it.copy(repeatMode = next) }
        scope.launch { settingsRepository.savePlaybackMode(next, _state.value.shuffle) }
    }

    fun toggleShuffle() {
        val enabled = !_state.value.shuffle
        controller?.shuffleModeEnabled = enabled
        _state.update { it.copy(shuffle = enabled) }
        scope.launch { settingsRepository.savePlaybackMode(_state.value.repeatMode, enabled) }
    }

    fun removeAt(index: Int) {
        withController { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.removeMediaItem(index)
                syncFromPlayer()
                persistQueue()
            }
        }
    }

    fun retry() {
        withController { controller ->
            _state.update { it.copy(errorMessage = null) }
            controller.prepare()
            controller.play()
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun withController(block: (MediaController) -> Unit) {
        val current = controller
        if (current != null) block(current) else pendingActions += block
    }

    private suspend fun connectController() {
        try {
            val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            val connected = suspendCancellableCoroutine { continuation ->
                future.addListener(
                    {
                        runCatching { future.get() }
                            .onSuccess { continuation.resume(it) }
                            .onFailure { continuation.resumeWithException(it) }
                    },
                    MoreExecutors.directExecutor(),
                )
                continuation.invokeOnCancellation { MediaController.releaseFuture(future) }
            }
            controller = connected
            connected.addListener(listener)
            restore(connected)
            val actions = pendingActions
            pendingActions = mutableListOf()
            actions.forEach { it(connected) }
        } catch (t: Throwable) {
            // 播放服务不可用（例如单元测试环境）：保持空状态
        }
    }

    private suspend fun restore(controller: MediaController) {
        val snapshot = settingsRepository.readPlaybackSnapshot()
        val settings = settingsRepository.readSettings()
        controller.setPlaybackSpeed(settings.playbackSpeed)
        controller.repeatMode = when (snapshot.repeatMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        controller.shuffleModeEnabled = snapshot.shuffle

        val songs = SongCodec.queueFromJson(snapshot.queueJson)
        val index = if (songs.isEmpty()) -1 else snapshot.index.coerceIn(0, songs.lastIndex)
        if (songs.isNotEmpty()) {
            controller.setMediaItems(songs.map(SongCodec::toMediaItem), index, snapshot.positionMs)
            controller.prepare()
        }
        _state.value = PlaybackState(
            queue = songs,
            currentIndex = index,
            currentSong = songs.getOrNull(index),
            positionMs = if (index >= 0) snapshot.positionMs else 0L,
            durationMs = songs.getOrNull(index)?.durationMs ?: 0L,
            speed = settings.playbackSpeed,
            repeatMode = snapshot.repeatMode,
            shuffle = snapshot.shuffle,
        )
        syncFromPlayer()
    }

    private fun syncFromPlayer() {
        val current = controller ?: return
        val queue = buildList {
            for (index in 0 until current.mediaItemCount) {
                SongCodec.fromMediaItem(current.getMediaItemAt(index))?.let { add(it) }
            }
        }
        val mediaIndex = current.currentMediaItemIndex
        _state.update { old ->
            old.copy(
                queue = queue.ifEmpty { old.queue },
                currentIndex = if (queue.isEmpty()) -1 else mediaIndex,
                currentSong = SongCodec.fromMediaItem(current.currentMediaItem)
                    ?: if (queue.isEmpty()) null else old.currentSong,
                isPlaying = current.isPlaying,
                positionMs = current.currentPosition.coerceAtLeast(0L),
                durationMs = current.duration.takeIf { it > 0 } ?: old.durationMs,
                bufferedMs = current.bufferedPosition.coerceAtLeast(0L),
                speed = current.playbackParameters.speed,
                repeatMode = when (current.repeatMode) {
                    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                    else -> RepeatMode.OFF
                },
                shuffle = current.shuffleModeEnabled,
                isBuffering = current.playbackState == Player.STATE_BUFFERING,
            )
        }
    }

    private suspend fun positionTicker() {
        var ticks = 0
        while (true) {
            delay(500)
            val current = controller ?: continue
            if (current.isPlaying) {
                _state.update {
                    it.copy(
                        positionMs = current.currentPosition.coerceAtLeast(0L),
                        bufferedMs = current.bufferedPosition.coerceAtLeast(0L),
                        durationMs = current.duration.takeIf { duration -> duration > 0 } ?: it.durationMs,
                    )
                }
            }
            ticks += 1
            if (ticks % 10 == 0 && current.isPlaying) {
                persistQueue()
            }
        }
    }

    private fun persistQueue() {
        val current = controller ?: return
        val songs = _state.value.queue
        if (songs.isEmpty()) return
        // 在主线程序列化控制器状态，再切到后台写 DataStore。
        val index = current.currentMediaItemIndex
        val positionMs = current.currentPosition.coerceAtLeast(0L)
        val wasPlaying = current.isPlaying
        scope.launch {
            settingsRepository.saveQueue(
                queueJson = SongCodec.queueToJson(songs),
                index = index,
                positionMs = positionMs,
                wasPlaying = wasPlaying,
            )
        }
    }

    private fun mapPlaybackError(error: PlaybackException): String = when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
        -> "网络异常，无法加载音频"
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE,
        -> "音频地址无效或已失效（可能无版权）"
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
        PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
        -> "音频文件不可用"
        PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED -> "服务端为 HTTP，系统禁止明文连接"
        PlaybackException.ERROR_CODE_DECODING_FAILED -> "音频解码失败"
        else -> "播放失败：${error.errorCodeName}"
    }
}
