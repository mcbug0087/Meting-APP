package com.mcbug087.metingplayer.ui.screen.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.ui.component.ChoiceChips
import com.mcbug087.metingplayer.ui.component.PlatformChips
import com.mcbug087.metingplayer.ui.component.StateMessage
import com.mcbug087.metingplayer.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onOpenResults: (String, Platform, Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOnboarding: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val keyword by viewModel.keyword.collectAsStateWithLifecycle()
    val platform by viewModel.platform.collectAsStateWithLifecycle()
    val searchType by viewModel.searchType.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val options = platform.searchTypeOptions
    val selectedIndex = options.indexOfFirst { it.value == searchType }.coerceAtLeast(0)

    fun submit(customKeyword: String = keyword, customPlatform: Platform = platform, customType: Int = searchType) {
        val trimmed = customKeyword.trim()
        if (trimmed.isEmpty()) return
        onOpenResults(trimmed, customPlatform, customType)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        TopAppBar(
            title = { Text("MetingPlayer") },
            actions = {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "设置")
                }
            },
        )

        OutlinedTextField(
            value = keyword,
            onValueChange = viewModel::updateKeyword,
            placeholder = { Text("搜索歌曲、歌手") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (keyword.isNotEmpty()) {
                    IconButton(onClick = { viewModel.updateKeyword("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "清空")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit() }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
        )

        Spacer(modifier = Modifier.padding(top = Spacing.sm))
        PlatformChips(selected = platform, onSelect = viewModel::selectPlatform)

        if (options.size > 1) {
            ChoiceChips(
                options = options.map { it.label },
                selectedIndex = selectedIndex,
                onSelect = { index -> viewModel.selectSearchType(options[index].value) },
                modifier = Modifier.padding(top = Spacing.sm),
            )
            Text(
                text = "各平台搜索类型语义不同，默认单曲",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            )
        }

        if (!settings.isConfigured) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "尚未配置 API 地址",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = onOpenOnboarding) { Text("去配置") }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "搜索历史", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.weight(1f))
            if (history.isNotEmpty()) {
                TextButton(onClick = viewModel::clearHistory) { Text("清空") }
            }
        }

        if (history.isEmpty()) {
            StateMessage(
                icon = Icons.Rounded.History,
                title = "暂无搜索历史",
                description = "输入关键词后按回车或点击搜索按钮",
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(history, key = { "${it.platform.apiValue}:${it.keyword}" }) { entry ->
                    ListItem(
                        headlineContent = { Text(entry.keyword) },
                        supportingContent = { Text(entry.platform.displayName) },
                        leadingContent = { Icon(Icons.Rounded.History, contentDescription = null) },
                        trailingContent = {
                            IconButton(
                                onClick = { viewModel.deleteHistory(entry) },
                            ) {
                                Icon(Icons.Rounded.Clear, contentDescription = "删除")
                            }
                        },
                        modifier = Modifier.clickable {
                            viewModel.updateKeyword(entry.keyword)
                            submit(
                                customKeyword = entry.keyword,
                                customPlatform = entry.platform,
                                customType = entry.platform.searchTypeOptions.first().value,
                            )
                        },
                    )
                }
            }
        }
    }
}
