package com.mcbug087.metingplayer.ui.screen.playlists

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mcbug087.metingplayer.data.remote.ApiResult
import com.mcbug087.metingplayer.data.remote.MetingApi
import com.mcbug087.metingplayer.data.repository.LibraryRepository
import com.mcbug087.metingplayer.data.repository.PlaybackRepository
import com.mcbug087.metingplayer.data.repository.SettingsRepository
import com.mcbug087.metingplayer.domain.model.AppError
import com.mcbug087.metingplayer.domain.model.LocalPlaylist
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.model.PlaylistSongEntry
import com.mcbug087.metingplayer.domain.model.Song
import com.mcbug087.metingplayer.domain.model.UserSettings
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

@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    val playlists: StateFlow<List<LocalPlaylist>> = libraryRepository.playlists.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    val settings: StateFlow<UserSettings> = settingsRepository.settings

    fun create(name: String) {
        viewModelScope.launch { libraryRepository.createPlaylist(name) }
    }

    fun rename(id: Long, name: String) {
        viewModelScope.launch { libraryRepository.renamePlaylist(id, name) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { libraryRepository.deletePlaylist(id) }
    }
}

@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val libraryRepository: LibraryRepository,
    private val playbackRepository: PlaybackRepository,
) : ViewModel() {
    private val playlistId: Long = savedStateHandle.get<Long>("playlistId") ?: 0L

    val entries: StateFlow<List<PlaylistSongEntry>> =
        libraryRepository.observePlaylistSongs(playlistId).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList(),
        )

    val playlist: StateFlow<LocalPlaylist?> = libraryRepository.playlists
        .map { list -> list.firstOrNull { it.id == playlistId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val currentSongKey: StateFlow<String?> = playbackRepository.state
        .map { it.currentSong?.stableKey }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun play(index: Int) {
        playbackRepository.playNow(entries.value.map { it.song }, index)
    }

    fun playAll() {
        playbackRepository.playNow(entries.value.map { it.song })
    }

    fun remove(entry: PlaylistSongEntry) {
        viewModelScope.launch { libraryRepository.removeFromPlaylist(entry.entryId) }
    }

    fun rename(name: String) {
        viewModelScope.launch { libraryRepository.renamePlaylist(playlistId, name) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            libraryRepository.deletePlaylist(playlistId)
            onDeleted()
        }
    }
}

data class RemotePlaylistUiState(
    val songs: List<Song> = emptyList(),
    val loading: Boolean = true,
    val error: AppError? = null,
)

@HiltViewModel
class RemotePlaylistViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val api: MetingApi,
    private val playbackRepository: PlaybackRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {
    val platform: Platform = Platform.fromApiValue(savedStateHandle.get<String>("platform"))
        ?: Platform.NETEASE
    val title: String = savedStateHandle.get<String>("name")?.takeIf { it.isNotBlank() } ?: "导入的歌单"
    private val playlistId: String = savedStateHandle.get<String>("id").orEmpty()

    private val _state = MutableStateFlow(RemotePlaylistUiState())
    val state: StateFlow<RemotePlaylistUiState> = _state.asStateFlow()

    val playlists: StateFlow<List<LocalPlaylist>> = libraryRepository.playlists.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    val currentSongKey: StateFlow<String?> = playbackRepository.state
        .map { it.currentSong?.stableKey }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        load()
    }

    fun retry() = load()

    fun play(index: Int) {
        playbackRepository.playNow(_state.value.songs, index)
    }

    fun playAll() {
        playbackRepository.playNow(_state.value.songs)
    }

    fun addAllToPlaylist(playlistId: Long, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val added = libraryRepository.addAllToPlaylist(playlistId, _state.value.songs)
            onDone(if (added > 0) "已加入 $added 首" else "歌曲都已在歌单中")
        }
    }

    fun createPlaylistAndAddAll(name: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val id = libraryRepository.createPlaylist(name, _state.value.songs.firstOrNull()?.picEndpoint)
            val added = libraryRepository.addAllToPlaylist(id, _state.value.songs)
            onDone(if (added > 0) "已新建歌单并加入 $added 首" else "已新建歌单")
        }
    }

    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (val result = api.playlist(platform, playlistId)) {
                is ApiResult.Success -> _state.update {
                    it.copy(songs = result.data, loading = false, error = null)
                }
                is ApiResult.Failure -> _state.update {
                    it.copy(loading = false, error = result.error)
                }
            }
        }
    }
}
