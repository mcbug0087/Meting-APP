package com.mcbug087.metingplayer.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.mcbug087.metingplayer.domain.model.UserSettings
import com.mcbug087.metingplayer.ui.player.PlayerScreen
import com.mcbug087.metingplayer.ui.screen.downloads.DownloadsScreen
import com.mcbug087.metingplayer.ui.screen.library.FavoritesScreen
import com.mcbug087.metingplayer.ui.screen.library.HistoryScreen
import com.mcbug087.metingplayer.ui.screen.onboarding.OnboardingScreen
import com.mcbug087.metingplayer.ui.screen.playlists.PlaylistDetailScreen
import com.mcbug087.metingplayer.ui.screen.playlists.PlaylistsScreen
import com.mcbug087.metingplayer.ui.screen.playlists.RemotePlaylistScreen
import com.mcbug087.metingplayer.ui.screen.queue.QueueScreen
import com.mcbug087.metingplayer.ui.screen.results.ResultsScreen
import com.mcbug087.metingplayer.ui.screen.search.SearchScreen
import com.mcbug087.metingplayer.ui.screen.settings.SettingsScreen

@Composable
fun MetingNavHost(
    navController: NavHostController,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val startDestination = remember {
        if (settings.isConfigured) Routes.SEARCH else Routes.ONBOARDING
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onDone = {
                    navController.navigate(Routes.SEARCH) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(Routes.SEARCH) {
            SearchScreen(
                onOpenResults = { keyword, platform, searchType ->
                    navController.navigate(Routes.results(keyword, platform, searchType))
                },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenOnboarding = { navController.navigate(Routes.ONBOARDING) },
            )
        }

        composable(
            route = Routes.RESULTS,
            arguments = listOf(
                navArgument("keyword") { type = NavType.StringType },
                navArgument("platform") { type = NavType.StringType },
                navArgument("searchType") { type = NavType.StringType },
            ),
        ) {
            ResultsScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.FAVORITES) {
            FavoritesScreen(
                onOpenHistory = { navController.navigate(Routes.HISTORY) },
            )
        }

        composable(Routes.HISTORY) {
            HistoryScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.PLAYLISTS) {
            PlaylistsScreen(
                onOpenPlaylist = { playlistId ->
                    navController.navigate(Routes.playlistDetail(playlistId))
                },
                onImportPlaylist = { platform, id, name ->
                    navController.navigate(Routes.remotePlaylist(platform, id, name))
                },
            )
        }

        composable(
            route = Routes.PLAYLIST_DETAIL,
            arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
        ) {
            PlaylistDetailScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.REMOTE_PLAYLIST,
            arguments = listOf(
                navArgument("platform") { type = NavType.StringType },
                navArgument("id") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType },
            ),
        ) {
            RemotePlaylistScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.DOWNLOADS) {
            DownloadsScreen()
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onOpenOnboarding = { navController.navigate(Routes.ONBOARDING) },
            )
        }

        composable(Routes.PLAYER) {
            PlayerScreen(
                onBack = { navController.popBackStack() },
                onOpenQueue = { navController.navigate(Routes.QUEUE) },
            )
        }

        composable(Routes.QUEUE) {
            QueueScreen(onBack = { navController.popBackStack() })
        }
    }
}
