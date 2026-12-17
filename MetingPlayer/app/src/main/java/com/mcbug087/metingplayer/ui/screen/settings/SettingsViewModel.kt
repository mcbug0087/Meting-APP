package com.mcbug087.metingplayer.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mcbug087.metingplayer.data.remote.ApiResult
import com.mcbug087.metingplayer.data.remote.MetingApi
import com.mcbug087.metingplayer.data.remote.MetingUrlBuilder
import com.mcbug087.metingplayer.data.repository.DownloadRepository
import com.mcbug087.metingplayer.data.repository.LibraryRepository
import com.mcbug087.metingplayer.data.repository.SettingsRepository
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConnectionTestState(
    val testing: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val downloadRepository: DownloadRepository,
    private val libraryRepository: LibraryRepository,
    private val api: MetingApi,
) : ViewModel() {
    val settings: StateFlow<UserSettings> = settingsRepository.settings

    private val _test = MutableStateFlow(ConnectionTestState())
    val test: StateFlow<ConnectionTestState> = _test.asStateFlow()

    private val _cacheBytes = MutableStateFlow(0L)
    val cacheBytes: StateFlow<Long> = _cacheBytes.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        refreshCacheSize()
    }

    fun testAndSave(baseUrl: String, secret: String) {
        if (_test.value.testing) return
        viewModelScope.launch {
            _test.value = ConnectionTestState(testing = true)
            when (val result = api.testConnection(baseUrl, secret)) {
                is ApiResult.Success -> {
                    val normalized = MetingUrlBuilder.normalizeBaseUrl(baseUrl) ?: baseUrl.trim()
                    settingsRepository.updateBaseUrl(normalized)
                    settingsRepository.updateSecret(secret.trim())
                    _test.value = ConnectionTestState(
                        message = "连接成功 · ${result.data.elapsedMs} ms",
                        isError = false,
                    )
                }
                is ApiResult.Failure -> _test.value = ConnectionTestState(
                    message = result.error.message,
                    isError = true,
                )
            }
        }
    }

    fun saveBaseUrl(url: String) {
        viewModelScope.launch { settingsRepository.updateBaseUrl(url.trim()) }
    }

    fun saveSecret(secret: String) {
        viewModelScope.launch { settingsRepository.updateSecret(secret.trim()) }
    }

    fun setPlatform(platform: Platform) {
        viewModelScope.launch { settingsRepository.updatePlatform(platform) }
    }

    fun setBr(br: Int) {
        viewModelScope.launch { settingsRepository.updateBr(br) }
    }

    fun setCover(cover: Int) {
        viewModelScope.launch { settingsRepository.updateCover(cover) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateDarkMode(enabled) }
    }

    fun setShowTranslation(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowTranslation(enabled) }
    }

    fun refreshCacheSize() {
        viewModelScope.launch { _cacheBytes.value = downloadRepository.cacheSizeBytes() }
    }

    fun clearCache() {
        viewModelScope.launch {
            downloadRepository.clearAll()
            _cacheBytes.value = 0L
            _message.value = "下载缓存已清空"
        }
    }

    fun exportJson(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(libraryRepository.exportJson()) }
    }

    fun importJson(raw: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            libraryRepository.importJson(raw)
                .onSuccess { onDone("导入完成：收藏 ${it.favorites} 首，歌单 ${it.playlists} 个") }
                .onFailure { onDone("导入失败：${it.message ?: "文件格式不正确"}") }
        }
    }

    fun showMessage(message: String) {
        _message.value = message
    }

    fun consumeMessage() {
        _message.value = null
    }
}
