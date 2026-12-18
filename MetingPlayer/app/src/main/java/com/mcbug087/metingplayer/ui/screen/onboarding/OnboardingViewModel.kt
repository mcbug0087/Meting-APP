package com.mcbug087.metingplayer.ui.screen.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mcbug087.metingplayer.data.remote.ApiResult
import com.mcbug087.metingplayer.data.remote.MetingApi
import com.mcbug087.metingplayer.data.remote.MetingUrlBuilder
import com.mcbug087.metingplayer.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val baseUrl: String = "",
    val secret: String = "",
    val testing: Boolean = false,
    val error: String? = null,
    val success: String? = null,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val api: MetingApi,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = settingsRepository.readSettings()
            _state.update {
                it.copy(
                    baseUrl = settings.baseUrl.ifBlank { SAMPLE },
                    secret = settings.secret,
                )
            }
        }
    }

    fun updateUrl(value: String) {
        _state.update { it.copy(baseUrl = value, error = null, success = null) }
    }

    fun updateSecret(value: String) {
        _state.update { it.copy(secret = value, error = null, success = null) }
    }

    fun testAndSave() {
        val current = _state.value
        if (current.testing) return
        viewModelScope.launch {
            _state.update { it.copy(testing = true, error = null, success = null) }
            when (val result = api.testConnection(current.baseUrl, current.secret)) {
                is ApiResult.Success -> {
                    val normalized = MetingUrlBuilder.normalizeBaseUrl(current.baseUrl)
                        ?: current.baseUrl.trim()
                    settingsRepository.updateBaseUrl(normalized)
                    settingsRepository.updateSecret(current.secret.trim())
                    _state.update {
                        it.copy(
                            baseUrl = normalized,
                            testing = false,
                            success = "连接成功 · ${result.data.elapsedMs} ms",
                        )
                    }
                }
                is ApiResult.Failure -> _state.update {
                    it.copy(testing = false, error = result.error.message)
                }
            }
        }
    }

    companion object {
        const val SAMPLE = "https://your-meting-server.example.com/api.php"
    }
}
