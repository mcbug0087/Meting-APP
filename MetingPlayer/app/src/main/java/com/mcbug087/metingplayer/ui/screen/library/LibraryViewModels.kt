package com.mcbug087.metingplayer.ui.screen.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mcbug087.metingplayer.data.repository.LibraryRepository
import com.mcbug087.metingplayer.data.repository.PlaybackRepository
import com.mcbug087.metingplayer.domain.model.Song
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val playbackRepository: PlaybackRepository,
) : ViewModel() {
    val favorites: StateFlow<List<Song>> = libraryRepository.favorites.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    val currentSongKey: StateFlow<String?> = playbackRepository.state
        .map { it.currentSong?.stableKey }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun play(index: Int) {
        playbackRepository.playNow(favorites.value, index)
    }

    fun remove(song: Song) {
        viewModelScope.launch { libraryRepository.toggleFavorite(song) }
    }
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val playbackRepository: PlaybackRepository,
) : ViewModel() {
    val history: StateFlow<List<Song>> = libraryRepository.history.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    val currentSongKey: StateFlow<String?> = playbackRepository.state
        .map { it.currentSong?.stableKey }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun play(index: Int) {
        playbackRepository.playNow(history.value, index)
    }

    fun delete(song: Song) {
        viewModelScope.launch { libraryRepository.deleteHistory(song) }
    }

    fun clearAll() {
        viewModelScope.launch { libraryRepository.clearHistory() }
    }
}
