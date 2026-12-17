package com.mcbug087.metingplayer.ui.screen.playlists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mcbug087.metingplayer.domain.model.LocalPlaylist
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.util.PlaylistIdExtractor
import com.mcbug087.metingplayer.ui.component.CoverImage
import com.mcbug087.metingplayer.ui.component.CreatePlaylistDialog
import com.mcbug087.metingplayer.ui.component.StateMessage
import com.mcbug087.metingplayer.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    onOpenPlaylist: (Long) -> Unit,
    onImportPlaylist: (Platform, String, String) -> Unit,
    viewModel: PlaylistsViewModel = hiltViewModel(),
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var menuFor by remember { mutableStateOf<LocalPlaylist?>(null) }
    var renameTarget by remember { mutableStateOf<LocalPlaylist?>(null) }
    var deleteTarget by remember { mutableStateOf<LocalPlaylist?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("我的歌单") },
                actions = {
                    IconButton(onClick = { showImport = true }) {
                        Icon(Icons.Rounded.DownloadDone, contentDescription = "导入歌单")
                    }
                },
            )

            if (playlists.isEmpty()) {
                StateMessage(
                    icon = Icons.Rounded.QueueMusic,
                    title = "还没有歌单",
                    description = "新建歌单，或粘贴歌单链接导入",
                    actionLabel = "导入歌单",
                    onAction = { showImport = true },
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 96.dp),
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(playlist.id) }
                                .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        ) {
                            CoverImage(url = playlist.coverUrl, size = 56.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${playlist.songCount} 首",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Box {
                                IconButton(onClick = { menuFor = playlist }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "更多")
                                }
                                DropdownMenu(
                                    expanded = menuFor?.id == playlist.id,
                                    onDismissRequest = { menuFor = null },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("重命名") },
                                        onClick = {
                                            menuFor = null
                                            renameTarget = playlist
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("删除") },
                                        onClick = {
                                            menuFor = null
                                            deleteTarget = playlist
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreate = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("新建歌单") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Spacing.lg),
        )
    }

    if (showCreate) {
        CreatePlaylistDialog(
            onConfirm = { name -> viewModel.create(name) },
            onDismiss = { showCreate = false },
        )
    }

    renameTarget?.let { target ->
        CreatePlaylistDialog(
            title = "重命名歌单",
            initialName = target.name,
            onConfirm = { name -> viewModel.rename(target.id, name) },
            onDismiss = { renameTarget = null },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除歌单？") },
            text = { Text("将删除“${target.name}”及其 ${target.songCount} 首歌曲记录（不会删除本地文件）。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(target.id)
                    deleteTarget = null
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("取消") }
            },
        )
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("导入歌单") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    OutlinedTextField(
                        value = importText,
                        onValueChange = {
                            importText = it
                            importError = null
                        },
                        label = { Text("歌单 ID 或链接") },
                        placeholder = { Text("https://music.163.com/#/playlist?id=...") },
                        singleLine = true,
                    )
                    Text(
                        text = "支持网易云、QQ音乐、酷狗、酷我、百度、虾米的歌单链接，或纯数字 ID。默认使用平台：${settings.platform.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    importError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = PlaylistIdExtractor.extract(importText)
                        if (parsed == null) {
                            importError = "无法识别歌单 ID，请粘贴完整链接或数字 ID"
                        } else {
                            showImport = false
                            val platform = parsed.platform ?: settings.platform
                            onImportPlaylist(platform, parsed.id, "导入的歌单 ${parsed.id}")
                            importText = ""
                        }
                    },
                ) { Text("导入") }
            },
            dismissButton = {
                TextButton(onClick = { showImport = false }) { Text("取消") }
            },
        )
    }
}
