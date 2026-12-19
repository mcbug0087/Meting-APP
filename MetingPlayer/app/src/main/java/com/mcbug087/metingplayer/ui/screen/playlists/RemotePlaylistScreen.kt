package com.mcbug087.metingplayer.ui.screen.playlists

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mcbug087.metingplayer.domain.model.Song
import com.mcbug087.metingplayer.ui.component.CreatePlaylistDialog
import com.mcbug087.metingplayer.ui.component.SongActionSheet
import com.mcbug087.metingplayer.ui.component.SongListItem
import com.mcbug087.metingplayer.ui.component.SongSkeletonList
import com.mcbug087.metingplayer.ui.component.StateMessage
import com.mcbug087.metingplayer.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemotePlaylistScreen(
    onBack: () -> Unit,
    viewModel: RemotePlaylistViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val currentKey by viewModel.currentSongKey.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var actionSong by remember { mutableStateOf<Song?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
            },
            title = {
                Column {
                    Text(viewModel.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = viewModel.platform.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )

        when {
            state.loading -> SongSkeletonList(count = 8)
            state.error != null -> {
                val error = state.error
                if (error?.isOffline == true) {
                    StateMessage(
                        icon = Icons.Rounded.WifiOff,
                        title = "网络不可用",
                        description = error.message,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    StateMessage(
                        icon = Icons.Rounded.ErrorOutline,
                        title = "歌单加载失败",
                        description = error?.message,
                        actionLabel = "重试",
                        onAction = viewModel::retry,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            state.songs.isEmpty() -> StateMessage(
                icon = Icons.Rounded.PlaylistAdd,
                title = "歌单为空",
                description = "该歌单没有返回任何歌曲，可能已失效",
                modifier = Modifier.weight(1f),
            )
            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        text = "共 ${state.songs.size} 首",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = viewModel::playAll) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Text("播放全部")
                    }
                    TextButton(onClick = {
                        // 还没有自建歌单时直接进入新建流程，无需先去歌单页创建
                        if (playlists.isEmpty()) showCreate = true else showPicker = true
                    }) {
                        Icon(Icons.Rounded.PlaylistAdd, contentDescription = null)
                        Text("加入歌单")
                    }
                }
                LazyColumn(modifier = Modifier.weight(1f)) {
                    itemsIndexed(state.songs, key = { _, song -> song.stableKey }) { index, song ->
                        SongListItem(
                            song = song,
                            isCurrent = song.stableKey == currentKey,
                            onClick = { viewModel.play(index) },
                            onMore = { actionSong = song },
                        )
                    }
                }
            }
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("全部加入歌单") },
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
                                viewModel.addAllToPlaylist(playlist.id) {
                                    Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                                }
                                showPicker = false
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
                viewModel.createPlaylistAndAddAll(name) {
                    Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                }
                showCreate = false
            },
            onDismiss = { showCreate = false },
        )
    }

    actionSong?.let { song ->
        SongActionSheet(song = song, onDismiss = { actionSong = null })
    }
}
