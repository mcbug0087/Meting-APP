package com.mcbug087.metingplayer.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mcbug087.metingplayer.data.remote.ApiResult
import com.mcbug087.metingplayer.data.repository.DownloadRepository
import com.mcbug087.metingplayer.data.repository.LibraryRepository
import com.mcbug087.metingplayer.data.repository.LyricsRepository
import com.mcbug087.metingplayer.data.repository.PlaybackRepository
import com.mcbug087.metingplayer.data.repository.SettingsRepository
import com.mcbug087.metingplayer.domain.model.PlaybackState
import com.mcbug087.metingplayer.domain.model.UserSettings
import com.mcbug087.metingplayer.domain.util.LrcDocument
import com.mcbug087.metingplayer.domain.util.PlaybackSpeed
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LyricsUiState(
    val document: LrcDocument = LrcDocument.EMPTY,
    val loading: Boolean = false,
    val error: String? = null,
)

data class PlayerUiState(
    val playback: PlaybackState = PlaybackState(),
    val lyrics: LyricsUiState = LyricsUiState(),
    val isFavorite: Boolean = false,
    val showTranslation: Boolean = true,
    val message: String? = null,
)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val playbackRepository: PlaybackRepository,
    private val lyricsRepository: LyricsRepository,
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    val playbackState: StateFlow<PlaybackState> = playbackRepository.state

    private val lyrics = MutableStateFlow(LyricsUiState())
    private val favorite = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PlayerUiState> = combine(
        playbackState,
        lyrics,
        favorite,
        settingsRepository.settings,
        message,
    ) { playback, lyricState, isFavorite, settings, currentMessage ->
        PlayerUiState(
            playback = playback,
            lyrics = lyricState,
            isFavorite = isFavorite,
            showTranslation = settings.showTranslation,
            message = currentMessage,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerUiState())

    init {
        viewModelScope.launch {
            playbackState.map { it.currentSong }.distinctUntilChanged().collectLatest { song ->
                if (song == null) {
                    lyrics.value = LyricsUiState()
                    favorite.value = false
                    return@collectLatest
                }
                favorite.value = libraryRepository.isFavorite(song)
                lyrics.value = LyricsUiState(loading = true)
                when (val result = lyricsRepository.load(song)) {
                    is ApiResult.Success -> lyrics.value = LyricsUiState(document = result.data)
                    is ApiResult.Failure -> lyrics.value = LyricsUiState(error = result.error.message)
                }
            }
        }
    }

    fun toggle() = playbackRepository.toggle()

    fun next() = playbackRepository.next()

    fun previous() = playbackRepository.previous()

    fun seekTo(positionMs: Long) = playbackRepository.seekTo(positionMs)

    fun setSpeed(speed: Float) = playbackRepository.setSpeed(speed)

    fun cycleSpeed() {
        playbackRepository.setSpeed(PlaybackSpeed.next(playbackState.value.speed))
    }

    fun cycleRepeat() = playbackRepository.cycleRepeat()

    fun toggleShuffle() = playbackRepository.toggleShuffle()

    fun playAt(index: Int) = playbackRepository.playAt(index)

    fun removeAt(index: Int) = playbackRepository.removeAt(index)

    fun retry() = playbackRepository.retry()

    fun clearError() = playbackRepository.clearError()

    fun toggleFavorite() {
        val song = playbackState.value.currentSong ?: return
        viewModelScope.launch {
            val nowFavorite = libraryRepository.toggleFavorite(song)
            favorite.value = nowFavorite
            message.value = if (nowFavorite) "已收藏" else "已取消收藏"
        }
    }

    fun downloadCurrent() {
        val song = playbackState.value.currentSong ?: return
        viewModelScope.launch {
            if (!settingsRepository.settings.value.isConfigured) {
                message.value = "请先在设置中配置 API 地址"
                return@launch
            }
            downloadRepository.enqueue(song)
            message.value = "已加入下载队列"
        }
    }

    fun addToPlaylist(playlistId: Long) {
        val song = playbackState.value.currentSong ?: return
        viewModelScope.launch {
            val added = libraryRepository.addToPlaylist(playlistId, song)
            message.value = if (added) "已加入歌单" else "歌曲已在歌单中"
        }
    }

    fun reloadLyrics() {
        val song = playbackState.value.currentSong ?: return
        viewModelScope.launch {
            lyrics.value = LyricsUiState(loading = true)
            when (val result = lyricsRepository.load(song)) {
                is ApiResult.Success -> lyrics.value = LyricsUiState(document = result.data)
                is ApiResult.Failure -> lyrics.value = LyricsUiState(error = result.error.message)
            }
        }
    }

    fun consumeMessage() {
        message.value = null
    }
}
