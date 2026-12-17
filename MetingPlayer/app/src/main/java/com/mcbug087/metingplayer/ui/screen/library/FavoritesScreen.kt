package com.mcbug087.metingplayer.ui.screen.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mcbug087.metingplayer.domain.model.Song
import com.mcbug087.metingplayer.ui.component.SongActionSheet
import com.mcbug087.metingplayer.ui.component.SongListItem
import com.mcbug087.metingplayer.ui.component.StateMessage
import com.mcbug087.metingplayer.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onOpenHistory: () -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val currentKey by viewModel.currentSongKey.collectAsStateWithLifecycle()
    var actionSong by remember { mutableStateOf<Song?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("收藏") },
            actions = {
                IconButton(onClick = onOpenHistory) {
                    Icon(Icons.Rounded.History, contentDescription = "播放历史")
                }
            },
        )

        if (favorites.isEmpty()) {
            StateMessage(
                icon = Icons.Rounded.FavoriteBorder,
                title = "还没有收藏",
                description = "在歌曲菜单中选择“收藏”即可在这里找到",
                modifier = Modifier.weight(1f),
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = "共 ${favorites.size} 首",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { viewModel.play(0) }) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Text("播放全部")
                }
            }
            LazyColumn(modifier = Modifier.weight(1f)) {
                itemsIndexed(favorites, key = { _, song -> song.stableKey }) { index, song ->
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

    actionSong?.let { song ->
        SongActionSheet(song = song, onDismiss = { actionSong = null })
    }
}
