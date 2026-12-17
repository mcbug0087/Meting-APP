package com.mcbug087.metingplayer.domain.model

import kotlinx.serialization.Serializable

/**
 * 一首歌。API 不提供专辑/时长/songId，这里也不假设存在。
 * url/pic/lrc 都保存服务端返回的完整链接，原样透传。
 */
@Serializable
data class Song(
    val platform: Platform,
    val urlId: String,
    val picId: String,
    val lyricId: String,
    val name: String,
    val artists: List<String>,
    val urlEndpoint: String,
    val picEndpoint: String,
    val lyricEndpoint: String,
    val album: String? = null,
    val durationMs: Long? = null,
    val localPath: String? = null,
) {
    val artistText: String get() = artists.joinToString("/")

    val stableKey: String get() = "${platform.apiValue}:$urlId"
}
