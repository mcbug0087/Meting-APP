package com.mcbug087.metingplayer.ui.screen.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mcbug087.metingplayer.data.repository.SearchRepository
import com.mcbug087.metingplayer.data.repository.SettingsRepository
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.model.SearchHistoryEntry
import com.mcbug087.metingplayer.domain.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchRepository: SearchRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _keyword = MutableStateFlow("")
    val keyword: StateFlow<String> = _keyword.asStateFlow()

    private val _platform = MutableStateFlow(settingsRepository.settings.value.platform)
    val platform: StateFlow<Platform> = _platform.asStateFlow()

    private val _searchType = MutableStateFlow(1)
    val searchType: StateFlow<Int> = _searchType.asStateFlow()

    val history: StateFlow<List<SearchHistoryEntry>> = searchRepository.history.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    val settings: StateFlow<UserSettings> = settingsRepository.settings

    init {
        viewModelScope.launch {
            val saved = settingsRepository.readSettings()
            _platform.value = saved.platform
        }
    }

    fun updateKeyword(value: String) {
        _keyword.value = value
    }

    fun selectPlatform(platform: Platform) {
        _platform.value = platform
        _searchType.value = platform.searchTypeOptions.first().value
        viewModelScope.launch { settingsRepository.updatePlatform(platform) }
    }

    fun selectSearchType(value: Int) {
        _searchType.value = value
    }

    fun deleteHistory(entry: SearchHistoryEntry) {
        viewModelScope.launch { searchRepository.deleteHistory(entry.keyword, entry.platform) }
    }

    fun clearHistory() {
        viewModelScope.launch { searchRepository.clearHistory() }
    }
}
