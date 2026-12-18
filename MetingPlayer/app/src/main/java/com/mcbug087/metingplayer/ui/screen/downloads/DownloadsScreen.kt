package com.mcbug087.metingplayer.ui.screen.downloads

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mcbug087.metingplayer.domain.model.DownloadStatus
import com.mcbug087.metingplayer.domain.model.DownloadTaskInfo
import com.mcbug087.metingplayer.ui.component.CoverImage
import com.mcbug087.metingplayer.ui.component.StateMessage
import com.mcbug087.metingplayer.ui.theme.Spacing
import com.mcbug087.metingplayer.ui.util.formatBytes
import com.mcbug087.metingplayer.ui.util.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    viewModel: DownloadsViewModel = hiltViewModel(),
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val cacheBytes by viewModel.cacheBytes.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showClear by remember { mutableStateOf(false) }

    LaunchedEffect(tasks) { viewModel.refreshCacheSize() }
    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.consumeMessage()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("下载") },
            actions = {
                if (tasks.isNotEmpty()) {
                    IconButton(onClick = { showClear = true }) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "清空下载")
                    }
                }
            },
        )

        Text(
            text = "本地占用 ${formatBytes(cacheBytes)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        )

        if (tasks.isEmpty()) {
            StateMessage(
                icon = Icons.Rounded.Download,
                title = "暂无下载任务",
                description = "在歌曲菜单中选择“下载到本地”，支持断点续传",
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(tasks, key = { it.songKey }) { task ->
                    DownloadRow(
                        task = task,
                        onClick = { viewModel.play(task) },
                        onRetry = { viewModel.retry(task.songKey) },
                        onCancel = { viewModel.cancel(task.songKey) },
                        onRemove = { viewModel.remove(task.songKey) },
                    )
                }
            }
        }
    }

    if (showClear) {
        AlertDialog(
            onDismissRequest = { showClear = false },
            title = { Text("清空下载？") },
            text = { Text("将删除 ${formatBytes(cacheBytes)} 本地音频、封面与歌词，且不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAll()
                    showClear = false
                }) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { showClear = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun DownloadRow(
    task: DownloadTaskInfo,
    onClick: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = task.status == DownloadStatus.COMPLETED, onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            CoverImage(url = task.picUrl, size = 48.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(task.artist.ifBlank { "未知歌手" })
                        if (task.status == DownloadStatus.COMPLETED) {
                            append(" · ")
                            append(formatDuration(task.durationMs ?: 0L))
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = statusText(task),
                    style = MaterialTheme.typography.bodyMedium,
                    color = when (task.status) {
                        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
                        DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            when (task.status) {
                DownloadStatus.COMPLETED -> {
                    IconButton(onClick = onClick) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "播放")
                    }
                }
                DownloadStatus.RUNNING, DownloadStatus.QUEUED -> {
                    TextButton(onClick = onCancel) { Text("取消") }
                }
                else -> {
                    TextButton(onClick = onRetry) { Text("重试") }
                }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除")
            }
        }
        if (task.status == DownloadStatus.RUNNING || task.status == DownloadStatus.QUEUED) {
            LinearProgressIndicator(
                progress = { (task.progress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
            )
        }
        task.errorMessage?.takeIf { task.status == DownloadStatus.FAILED }?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun statusText(task: DownloadTaskInfo): String = when (task.status) {
    DownloadStatus.QUEUED -> "排队中"
    DownloadStatus.RUNNING -> "下载中 ${task.progress}%"
    DownloadStatus.PAUSED -> "已暂停"
    DownloadStatus.COMPLETED -> "已完成"
    DownloadStatus.FAILED -> "下载失败"
    DownloadStatus.CANCELED -> "已取消"
}
