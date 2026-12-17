package com.mcbug087.metingplayer.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.ui.theme.Spacing

@Composable
fun PlatformChips(
    selected: Platform,
    onSelect: (Platform) -> Unit,
    modifier: Modifier = Modifier,
    platforms: List<Platform> = Platform.entries,
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        contentPadding = PaddingValues(horizontal = Spacing.lg),
    ) {
        items(platforms, key = { it.apiValue }) { platform ->
            FilterChip(
                selected = platform == selected,
                onClick = { onSelect(platform) },
                label = { Text(platform.displayName) },
            )
        }
    }
}

@Composable
fun OptionChips(
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        contentPadding = PaddingValues(horizontal = Spacing.lg),
    ) {
        items(options.size) { index ->
            FilterChip(
                selected = options[index].second,
                onClick = { onSelect(index) },
                label = { Text(options[index].first) },
            )
        }
    }
}

@Composable
fun ChoiceChips(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        contentPadding = PaddingValues(horizontal = Spacing.lg),
    ) {
        items(options.size) { index ->
            FilterChip(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                label = { Text(options[index]) },
            )
        }
    }
}
