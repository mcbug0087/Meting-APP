package com.mcbug087.metingplayer.ui.screen.results

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mcbug087.metingplayer.data.remote.ApiResult
import com.mcbug087.metingplayer.data.repository.PlaybackRepository
import com.mcbug087.metingplayer.data.repository.SearchRepository
import com.mcbug087.metingplayer.domain.model.AppError
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.model.Song
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ResultsUiState(
    val songs: List<Song> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val endReached: Boolean = false,
    val error: AppError? = null,
    val keyword: String = "",
    val platform: Platform = Platform.NETEASE,
    val searchTypeLabel: String = "单曲",
)

@HiltViewModel
class ResultsViewModel @Inject constructor(
    private val searchRepository: SearchRepository,
    private val playbackRepository: PlaybackRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val keyword: String = savedStateHandle.get<String>("keyword").orEmpty()
    val platform: Platform = Platform.fromApiValue(savedStateHandle.get<String>("platform"))
        ?: Platform.NETEASE
    private val searchType: Int = savedStateHandle.get<String>("searchType")?.toIntOrNull() ?: 1

    private val _state = MutableStateFlow(
        ResultsUiState(
            keyword = keyword,
            platform = platform,
            searchTypeLabel = platform.searchTypeOptions
                .firstOrNull { it.value == searchType }?.label ?: "单曲",
        ),
    )
    val state: StateFlow<ResultsUiState> = _state.asStateFlow()

    val currentSongKey: StateFlow<String?> = playbackRepository.state
        .map { it.currentSong?.stableKey }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var nextPage = 1
    private var requestInFlight = false
    private val seenKeys = mutableSetOf<String>()

    init {
        loadPage(reset = true)
    }

    fun retry() = loadPage(reset = true)

    fun loadMore() {
        val snapshot = _state.value
        if (requestInFlight || snapshot.loading || snapshot.loadingMore ||
            snapshot.endReached || snapshot.error != null
        ) {
            return
        }
        loadPage(reset = false)
    }

    fun play(index: Int) {
        playbackRepository.playNow(_state.value.songs, index)
    }

    fun enqueue(song: Song) {
        playbackRepository.enqueue(song)
    }

    private fun loadPage(reset: Boolean) {
        if (requestInFlight) return
        requestInFlight = true
        viewModelScope.launch {
            if (reset) {
                nextPage = 1
                seenKeys.clear()
                _state.update {
                    it.copy(songs = emptyList(), loading = true, loadingMore = false, endReached = false, error = null)
                }
            } else {
                _state.update { it.copy(loadingMore = true) }
            }
            val requestedPage = nextPage
            when (val result = searchRepository.search(keyword, platform, requestedPage, PAGE_SIZE, searchType)) {
                is ApiResult.Success -> {
                    val fresh = result.data.songs.filter { seenKeys.add(it.stableKey) }
                    val reachedEnd = result.data.songs.isEmpty() || fresh.isEmpty()
                    nextPage = requestedPage + 1
                    _state.update {
                        it.copy(
                            songs = if (reset) fresh else it.songs + fresh,
                            loading = false,
                            loadingMore = false,
                            endReached = reachedEnd,
                            error = null,
                        )
                    }
                }
                is ApiResult.Failure -> _state.update {
                    it.copy(loading = false, loadingMore = false, error = result.error)
                }
            }
            requestInFlight = false
        }
    }

    companion object {
        private const val PAGE_SIZE = 30
    }
}
