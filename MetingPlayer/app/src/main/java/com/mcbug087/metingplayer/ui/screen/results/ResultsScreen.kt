package com.mcbug087.metingplayer.ui.screen.results

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mcbug087.metingplayer.domain.model.Song
import com.mcbug087.metingplayer.ui.component.SongActionSheet
import com.mcbug087.metingplayer.ui.component.SongListItem
import com.mcbug087.metingplayer.ui.component.SongSkeletonList
import com.mcbug087.metingplayer.ui.component.StateMessage
import com.mcbug087.metingplayer.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    onBack: () -> Unit,
    viewModel: ResultsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentKey by viewModel.currentSongKey.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var actionSong by remember { mutableStateOf<Song?>(null) }

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { lastIndex ->
                if (lastIndex >= state.songs.size - 3) viewModel.loadMore()
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
            },
            title = {
                Column {
                    Text(text = state.keyword, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${state.platform.displayName} · ${state.searchTypeLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )

        when {
            state.loading -> SongSkeletonList(count = 10)
            state.error != null && state.songs.isEmpty() -> {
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
                        title = "加载失败",
                        description = error?.message,
                        actionLabel = "重试",
                        onAction = viewModel::retry,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            state.songs.isEmpty() -> StateMessage(
                icon = Icons.Rounded.SearchOff,
                title = "没有找到结果",
                description = "换一个关键词或平台试试；部分平台的搜索类型语义不同",
                actionLabel = "重试",
                onAction = viewModel::retry,
                modifier = Modifier.weight(1f),
            )
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
            ) {
                itemsIndexed(state.songs, key = { _, song -> song.stableKey }) { index, song ->
                    SongListItem(
                        song = song,
                        isCurrent = song.stableKey == currentKey,
                        onClick = { viewModel.play(index) },
                        onMore = { actionSong = song },
                    )
                }
                if (state.loadingMore) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    }
                }
                if (state.endReached) {
                    item {
                        Text(
                            text = "已经到底了",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
        }
    }

    actionSong?.let { song ->
        SongActionSheet(song = song, onDismiss = { actionSong = null })
    }
}
