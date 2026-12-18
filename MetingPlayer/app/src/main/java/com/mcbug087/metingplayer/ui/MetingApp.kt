package com.mcbug087.metingplayer.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mcbug087.metingplayer.domain.model.UserSettings
import com.mcbug087.metingplayer.ui.component.MiniPlayerBar
import com.mcbug087.metingplayer.ui.navigation.MetingNavHost
import com.mcbug087.metingplayer.ui.navigation.Routes
import com.mcbug087.metingplayer.ui.player.PlayerViewModel

private data class BottomItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomItems = listOf(
    BottomItem(Routes.SEARCH, "搜索", Icons.Rounded.Search),
    BottomItem(Routes.FAVORITES, "收藏", Icons.Rounded.Favorite),
    BottomItem(Routes.PLAYLISTS, "歌单", Icons.Rounded.QueueMusic),
    BottomItem(Routes.DOWNLOADS, "下载", Icons.Rounded.Download),
    BottomItem(Routes.SETTINGS, "设置", Icons.Rounded.Settings),
)

@Composable
fun MetingApp(settings: UserSettings) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val playerViewModel: PlayerViewModel = hiltViewModel()
    val playback by playerViewModel.playbackState.collectAsStateWithLifecycle()

    val showBottomBar = currentRoute in Routes.topLevel
    val showMiniPlayer = playback.currentSong != null &&
        currentRoute != Routes.PLAYER &&
        currentRoute != Routes.ONBOARDING

    Scaffold(
        bottomBar = {
            Column {
                if (showMiniPlayer) {
                    MiniPlayerBar(
                        state = playback,
                        onOpenPlayer = {
                            navController.navigate(Routes.PLAYER) { launchSingleTop = true }
                        },
                        onToggle = playerViewModel::toggle,
                        onNext = playerViewModel::next,
                    )
                }
                if (showBottomBar) {
                    NavigationBar {
                        bottomItems.forEach { item ->
                            NavigationBarItem(
                                selected = currentRoute == item.route,
                                onClick = {
                                    if (currentRoute != item.route) {
                                        // 设置页由搜索页进入，点底部“搜索”等价于返回上一级
                                        if (item.route == Routes.SEARCH &&
                                            currentRoute == Routes.SETTINGS &&
                                            navController.popBackStack(Routes.SEARCH, false)
                                        ) {
                                            return@NavigationBarItem
                                        }
                                        navController.navigate(item.route) {
                                            popUpTo(Routes.SEARCH) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        MetingNavHost(
            navController = navController,
            settings = settings,
            modifier = Modifier.padding(padding),
        )
    }
}
