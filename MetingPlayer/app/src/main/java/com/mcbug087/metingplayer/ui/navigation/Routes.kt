package com.mcbug087.metingplayer.ui.navigation

import android.net.Uri
import com.mcbug087.metingplayer.domain.model.Platform

object Routes {
    const val ONBOARDING = "onboarding"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val HISTORY = "history"
    const val PLAYLISTS = "playlists"
    const val DOWNLOADS = "downloads"
    const val SETTINGS = "settings"
    const val PLAYER = "player"
    const val QUEUE = "queue"

    const val RESULTS = "results/{keyword}/{platform}/{searchType}"
    const val PLAYLIST_DETAIL = "playlist/{playlistId}"
    const val REMOTE_PLAYLIST = "remote/{platform}/{id}/{name}"

    fun results(keyword: String, platform: Platform, searchType: Int): String =
        "results/${Uri.encode(keyword)}/${platform.apiValue}/$searchType"

    fun playlistDetail(playlistId: Long): String = "playlist/$playlistId"

    fun remotePlaylist(platform: Platform, id: String, name: String): String =
        "remote/${platform.apiValue}/${Uri.encode(id)}/${Uri.encode(name)}"

    val topLevel = listOf(SEARCH, FAVORITES, PLAYLISTS, DOWNLOADS, SETTINGS)
}
