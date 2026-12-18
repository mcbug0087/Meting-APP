package com.mcbug087.metingplayer.ui.component

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mcbug087.metingplayer.data.repository.DownloadRepository
import com.mcbug087.metingplayer.data.repository.LibraryRepository
import com.mcbug087.metingplayer.data.repository.PlaybackRepository
import com.mcbug087.metingplayer.data.repository.SettingsRepository
import com.mcbug087.metingplayer.domain.model.LocalPlaylist
import com.mcbug087.metingplayer.domain.model.Song
import com.mcbug087.metingplayer.ui.theme.Spacing
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SongActionsViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val playbackRepository: PlaybackRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    val playlists: StateFlow<List<LocalPlaylist>> = libraryRepository.playlists.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    fun toggleFavorite(song: Song, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val favorite = libraryRepository.toggleFavorite(song)
            onDone(if (favorite) "已收藏" else "已取消收藏")
        }
    }

    fun download(song: Song, onDone: (String) -> Unit) {
        viewModelScope.launch {
            if (!settingsRepository.settings.value.isConfigured) {
                onDone("请先在设置中配置 API 地址")
                return@launch
            }
            downloadRepository.enqueue(song)
            onDone("已加入下载队列")
        }
    }

    fun addToPlaylist(playlistId: Long, song: Song, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val added = libraryRepository.addToPlaylist(playlistId, song)
            onDone(if (added) "已加入歌单" else "歌曲已在歌单中")
        }
    }

    fun createPlaylistAndAdd(name: String, song: Song, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val id = libraryRepository.createPlaylist(name)
            libraryRepository.addToPlaylist(id, song)
            onDone("已新建歌单并加入")
        }
    }

    fun playNext(song: Song, onDone: (String) -> Unit) {
        playbackRepository.enqueue(song)
        onDone("已加入播放队列")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionSheet(
    song: Song,
    onDismiss: () -> Unit,
    viewModel: SongActionsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverImage(url = song.picEndpoint, size = 52.dp)
                Column(modifier = Modifier.padding(start = Spacing.md)) {
                    Text(
                        text = song.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = song.artistText.ifBlank { "未知歌手" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider()
            ActionRow(Icons.Rounded.FavoriteBorder, "收藏 / 取消收藏") {
                viewModel.toggleFavorite(song) { toast(context, it) }
                onDismiss()
            }
            ActionRow(Icons.Rounded.PlaylistAdd, "添加到歌单") {
                // 还没有歌单时直接进入新建流程；已有歌单时选择列表首项也提供“新建歌单”
                if (playlists.isEmpty()) showCreate = true else showPicker = true
            }
            ActionRow(Icons.Rounded.Download, "下载到本地") {
                viewModel.download(song) { toast(context, it) }
                onDismiss()
            }
            ActionRow(Icons.Rounded.QueueMusic, "下一首播放") {
                viewModel.playNext(song) { toast(context, it) }
                onDismiss()
            }
            Spacer(modifier = Modifier.height(Spacing.lg))
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("添加到歌单") },
            text = {
                LazyColumn {
                    item {
                        ListItem(
                            headlineContent = { Text("新建歌单") },
                            leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            modifier = Modifier.clickable {
                                showPicker = false
                                showCreate = true
                            },
                        )
                    }
                    items(playlists, key = { it.id }) { playlist ->
                        ListItem(
                            headlineContent = { Text(playlist.name) },
                            supportingContent = { Text("${playlist.songCount} 首") },
                            modifier = Modifier.clickable {
                                viewModel.addToPlaylist(playlist.id, song) { toast(context, it) }
                                showPicker = false
                                onDismiss()
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text("关闭") }
            },
        )
    }

    if (showCreate) {
        CreatePlaylistDialog(
            onConfirm = { name ->
                viewModel.createPlaylistAndAdd(name, song) { toast(context, it) }
                onDismiss()
            },
            onDismiss = { showCreate = false },
        )
    }
}

@Composable
private fun ActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = Spacing.md),
        )
    }
}

private fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
