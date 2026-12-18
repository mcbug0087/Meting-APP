package com.mcbug087.metingplayer.ui.screen.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mcbug087.metingplayer.domain.model.UserSettings
import com.mcbug087.metingplayer.domain.util.QualityLadder
import com.mcbug087.metingplayer.ui.component.ChoiceChips
import com.mcbug087.metingplayer.ui.component.PlatformChips
import com.mcbug087.metingplayer.ui.theme.Spacing
import com.mcbug087.metingplayer.ui.util.formatBytes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenOnboarding: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val test by viewModel.test.collectAsStateWithLifecycle()
    val cacheBytes by viewModel.cacheBytes.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var baseUrl by rememberSaveable { mutableStateOf("") }
    var secret by rememberSaveable { mutableStateOf("") }
    var editingApi by rememberSaveable { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(settings.baseUrl) { baseUrl = settings.baseUrl }
    LaunchedEffect(settings.secret) { secret = settings.secret }
    LaunchedEffect(settings.baseUrl, settings.secret) {
        // 已保存配置后自动折叠，避免误触修改
        if (settings.isConfigured) editingApi = false
    }
    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.consumeMessage()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val payload = pendingExport
        if (uri != null && payload != null) {
            val success = runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(payload.toByteArray(Charsets.UTF_8))
                } ?: error("无法写入文件")
            }.isSuccess
            Toast.makeText(context, if (success) "已导出" else "导出失败", Toast.LENGTH_SHORT).show()
        }
        pendingExport = null
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text.isNullOrBlank()) {
                Toast.makeText(context, "读取文件失败", Toast.LENGTH_SHORT).show()
            } else {
                viewModel.importJson(text) { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("设置") })

        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            item { SectionTitle("API 配置") }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (settings.isConfigured && !editingApi) {
                        // 已配置后折叠展示，需点击“修改”才展开输入框
                        Text(
                            text = settings.baseUrl,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = if (settings.secret.isNotBlank()) "AUTH 已启用" else "未启用 AUTH",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { editingApi = true }) { Text("修改") }
                            TextButton(onClick = onOpenOnboarding) { Text("重新配置引导") }
                        }
                    } else {
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            label = { Text("API 地址") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = secret,
                            onValueChange = { secret = it },
                            label = { Text("AUTH secret（可选）") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (baseUrl.trim().lowercase().startsWith("http://")) {
                            Text(
                                text = "使用 HTTP 明文连接存在被窃听风险，建议改用 HTTPS。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Button(
                                onClick = { viewModel.testAndSave(baseUrl, secret) },
                                enabled = !test.testing && baseUrl.isNotBlank(),
                            ) {
                                if (test.testing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.padding(end = Spacing.sm),
                                        strokeWidth = 2.dp,
                                    )
                                }
                                Text("测试并保存")
                            }
                            if (settings.isConfigured) {
                                TextButton(
                                    onClick = {
                                        baseUrl = settings.baseUrl
                                        secret = settings.secret
                                        editingApi = false
                                    },
                                ) { Text("取消") }
                            } else {
                                TextButton(onClick = onOpenOnboarding) { Text("重新配置引导") }
                            }
                        }
                        test.message?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (test.isError) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        }
                    }
                }
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = Spacing.sm)) }
            item { SectionTitle("播放") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(
                        text = "默认平台",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = Spacing.lg),
                    )
                    PlatformChips(selected = settings.platform, onSelect = viewModel::setPlatform)
                    Text(
                        text = "默认音质",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = Spacing.lg),
                    )
                    ChoiceChips(
                        options = UserSettings.BR_OPTIONS.map { QualityLadder.label(it) },
                        selectedIndex = UserSettings.BR_OPTIONS
                            .indexOf(settings.br)
                            .coerceAtLeast(0),
                        onSelect = { viewModel.setBr(UserSettings.BR_OPTIONS[it]) },
                    )
                    Text(
                        text = "封面尺寸",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = Spacing.lg),
                    )
                    ChoiceChips(
                        options = UserSettings.COVER_OPTIONS.map { "${it}px" },
                        selectedIndex = UserSettings.COVER_OPTIONS
                            .indexOf(settings.cover)
                            .coerceAtLeast(0),
                        onSelect = { viewModel.setCover(UserSettings.COVER_OPTIONS[it]) },
                    )
                }
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = Spacing.sm)) }
            item { SectionTitle("外观与歌词") }
            item {
                SwitchRow(
                    title = "强制深色模式",
                    description = "关闭时跟随系统",
                    checked = settings.darkMode,
                    onCheckedChange = viewModel::setDarkMode,
                )
            }
            item {
                SwitchRow(
                    title = "歌词显示翻译",
                    description = "服务端把翻译追加在原文行尾",
                    checked = settings.showTranslation,
                    onCheckedChange = viewModel::setShowTranslation,
                )
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = Spacing.sm)) }
            item { SectionTitle("存储") }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "下载占用 ${formatBytes(cacheBytes)}",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = viewModel::refreshCacheSize) { Text("刷新") }
                    TextButton(onClick = viewModel::clearCache) { Text("清空缓存") }
                }
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = Spacing.sm)) }
            item { SectionTitle("数据") }
            item {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    TextButton(onClick = {
                        viewModel.exportJson { json ->
                            pendingExport = json
                            exportLauncher.launch("meting-backup.json")
                        }
                    }) { Text("导出数据") }
                    TextButton(onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/*"))
                    }) { Text("导入数据") }
                }
            }
            item {
                Text(
                    text = "导出内容包含全部收藏与自建歌单（JSON），不含下载的音频文件。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                )
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = Spacing.sm)) }
            item { SectionTitle("关于") }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(text = "MetingPlayer 1.0.0", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "第三方开源 Meting API 客户端，不内置任何 API 地址、密钥或 Cookie；不提供账号登录、云同步、付费绕过或破解功能。所有音乐内容与版权归各音乐平台所有。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
    )
}

@Composable
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
