package com.mcbug087.metingplayer.ui.screen.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mcbug087.metingplayer.data.repository.DownloadRepository
import com.mcbug087.metingplayer.data.repository.PlaybackRepository
import com.mcbug087.metingplayer.domain.model.DownloadTaskInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    private val downloadRepository: DownloadRepository,
    private val playbackRepository: PlaybackRepository,
) : ViewModel() {
    val tasks: StateFlow<List<DownloadTaskInfo>> = downloadRepository.tasks.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    private val _cacheBytes = MutableStateFlow(0L)
    val cacheBytes: StateFlow<Long> = _cacheBytes.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        refreshCacheSize()
    }

    fun refreshCacheSize() {
        viewModelScope.launch { _cacheBytes.value = downloadRepository.cacheSizeBytes() }
    }

    fun retry(songKey: String) {
        viewModelScope.launch {
            downloadRepository.retry(songKey)
            _message.value = "已重新加入下载队列"
        }
    }

    fun cancel(songKey: String) {
        viewModelScope.launch {
            downloadRepository.cancel(songKey)
            _message.value = "已取消下载"
        }
    }

    fun remove(songKey: String) {
        viewModelScope.launch {
            downloadRepository.remove(songKey)
            _message.value = "已删除下载"
            refreshCacheSize()
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            downloadRepository.clearAll()
            _message.value = "下载缓存已清空"
            refreshCacheSize()
        }
    }

    fun play(task: DownloadTaskInfo) {
        if (task.audioPath.isNullOrBlank()) {
            _message.value = "文件不存在，请重新下载"
            return
        }
        playbackRepository.playNow(listOf(task.toSong()))
    }

    fun consumeMessage() {
        _message.value = null
    }
}
