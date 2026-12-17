package com.mcbug087.metingplayer.ui.screen.queue

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mcbug087.metingplayer.ui.component.StateMessage
import com.mcbug087.metingplayer.ui.component.SongListItem
import com.mcbug087.metingplayer.ui.player.PlayerViewModel
import com.mcbug087.metingplayer.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(
    onBack: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playback = state.playback

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
            },
            title = { Text("播放队列（${playback.queue.size}）") },
        )

        if (playback.queue.isEmpty()) {
            StateMessage(
                icon = Icons.Rounded.DeleteOutline,
                title = "队列为空",
                description = "从搜索结果或歌单中添加歌曲",
                modifier = Modifier.weight(1f),
            )
        } else {
            Text(
                text = "当前：${playback.currentSong?.name ?: "-"} · ${playback.repeatMode.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            )
            LazyColumn(modifier = Modifier.weight(1f)) {
                itemsIndexed(playback.queue, key = { _, song -> song.stableKey }) { index, song ->
                    SongListItem(
                        song = song,
                        isCurrent = index == playback.currentIndex,
                        onClick = { viewModel.playAt(index) },
                        trailing = {
                            IconButton(onClick = { viewModel.removeAt(index) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "从队列移除")
                            }
                        },
                    )
                }
            }
        }
    }
}
