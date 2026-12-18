package com.mcbug087.metingplayer.domain.model

data class SearchPage(
    val songs: List<Song>,
    val page: Int,
)

data class SearchHistoryEntry(
    val keyword: String,
    val platform: Platform,
    val searchedAt: Long,
)

data class ConnectionInfo(
    val elapsedMs: Long,
    val sampleUrl: String,
)
